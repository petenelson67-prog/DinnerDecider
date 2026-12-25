package com.pete.dinnerdecider.grocery

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

open class PublixSavingsClient(
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    open fun fetchStoreOffers(
        storeNumber: String,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): Result<List<StoreOffer>> {
        val cleanStore = storeNumber.trim().trimStart('#')
        if (cleanStore.isEmpty() || !cleanStore.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Enter a numeric Publix store number (for example, 1305)."))
        }

        return try {
            val req = Request.Builder()
                .url(ENDPOINT)
                .header("PublixStore", cleanStore)
                .header("Accept", "application/json")
                .header("User-Agent", "DinnerDecider/2.1 (Android)")
                .build()

            http.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return Result.failure(
                        IllegalStateException("Publix savings feed returned HTTP ${resp.code}.")
                    )
                }
                parseSavingsJson(body, cleanStore, nowEpochMillis)
            }
        } catch (t: Throwable) {
            Result.failure(
                IllegalStateException("Could not reach Publix savings feed (${t.javaClass.simpleName}).", t)
            )
        }
    }

    internal fun parseSavingsJson(
        body: String,
        storeNumber: String,
        fetchedAtMillis: Long
    ): Result<List<StoreOffer>> {
        if (body.isBlank()) {
            return Result.failure(IllegalStateException("Publix savings feed returned an empty response."))
        }
        return try {
            val root = JSONObject(body)
            val savingsArr = root.optJSONArray("Savings")
                ?: return Result.failure(IllegalStateException("Publix savings response did not contain a Savings list."))

            val out = ArrayList<StoreOffer>(savingsArr.length())
            for (i in 0 until savingsArr.length()) {
                val o = savingsArr.optJSONObject(i) ?: continue
                val parsed = parseOfferObject(o, storeNumber, fetchedAtMillis)
                if (parsed != null) out.add(parsed)
            }
            Result.success(out)
        } catch (t: Throwable) {
            Result.failure(IllegalStateException("Could not parse Publix savings feed: ${t.message ?: t.javaClass.simpleName}", t))
        }
    }

    private fun parseOfferObject(
        o: JSONObject,
        storeNumber: String,
        fetchedAtMillis: Long
    ): StoreOffer? {
        val title = decodeHtml(o.optString("title", "")).trim()
        if (title.isEmpty()) return null

        val id = o.optString("id", "").trim().ifEmpty { "${storeNumber}_${title.hashCode()}" }
        val description = decodeHtml(o.optString("description", "")).trim()
        val priceLine = decodeHtml(o.optString("savings", "")).trim()
        val additionalSavings = o.optStringOrNull("additionalSavings")?.let(::decodeHtml)
        val additionalDealInfo = o.optStringOrNull("additionalDealInfo")?.let(::decodeHtml)
        val priceQualifier = o.optStringOrNull("priceQualifier")?.let(::decodeHtml)
        val terms = listOfNotNull(
            o.optStringOrNull("Terms")?.let(::decodeHtml),
            o.optStringOrNull("finePrint")?.let(::decodeHtml)
        ).joinToString(" ").trim().takeIf { it.isNotEmpty() }

        val rawFinal = if (o.has("finalPrice") && !o.isNull("finalPrice")) o.optDouble("finalPrice", Double.NaN) else Double.NaN
        val finalPrice = if (!rawFinal.isNaN() && rawFinal > 0.0) rawFinal else null

        val validFrom = ShopDate.parseIso(o.optStringOrNull("wa_startDate"))
            ?: ShopDate.parseIso(o.optStringOrNull("WA_promotionSaleStartDate"))
            ?: ShopDate.parseIso(o.optStringOrNull("dc_startDate"))
        val validTo = ShopDate.parseIso(o.optStringOrNull("wa_endDate"))
            ?: ShopDate.parseIso(o.optStringOrNull("WA_promotionSaleEndDate"))
            ?: ShopDate.parseIso(o.optStringOrNull("dc_endDate"))

        val minimumPurchase = o.optInt("minimumPurchase", 0).coerceAtLeast(0)
        val dcId = o.optInt("dcId", 0)
        val savingType = o.optString("savingType", "WeeklyAd").trim()
        val isSneakPeek = o.optBoolean("isSneakPeek", false)
        val categories = parseCategories(o.optJSONArray("categories"))

        val combinedForFlags = "$priceLine $description ${terms.orEmpty()} ${additionalDealInfo.orEmpty()}".lowercase()
        val isBogo = combinedForFlags.contains("buy 1 get 1") ||
            combinedForFlags.contains("buy 2 get") ||
            combinedForFlags.contains("bogo") ||
            categories.any { it.equals("bogo", ignoreCase = true) }
        val isDigitalCoupon = dcId > 0 ||
            savingType.contains("DigitalCoupon", ignoreCase = true) ||
            savingType.equals("Stacked", ignoreCase = true)

        val (multiBuyReq, multiBuyNote) = classifyMultiBuy(
            priceLine = priceLine,
            minimumPurchase = minimumPurchase,
            isBogo = isBogo,
            termsAndDesc = "$description ${terms.orEmpty()} ${additionalDealInfo.orEmpty()}"
        )

        return StoreOffer(
            id = id,
            storeNumber = storeNumber,
            title = title,
            description = description,
            priceLine = priceLine,
            additionalSavings = additionalSavings,
            additionalDealInfo = additionalDealInfo,
            finalPrice = finalPrice,
            priceQualifier = priceQualifier,
            validFrom = validFrom,
            validTo = validTo,
            minimumPurchase = minimumPurchase,
            multiBuyRequirement = multiBuyReq,
            multiBuyNote = multiBuyNote,
            isBogo = isBogo,
            isDigitalCoupon = isDigitalCoupon,
            isSneakPeek = isSneakPeek,
            savingType = savingType,
            categories = categories,
            terms = terms,
            sourceUrl = KnownStores.PUBLIX_WEEKLY_AD_URL,
            fetchedAtEpochMillis = fetchedAtMillis
        )
    }

    internal fun classifyMultiBuy(
        priceLine: String,
        minimumPurchase: Int,
        isBogo: Boolean,
        termsAndDesc: String
    ): Pair<MultiBuyRequirement, String> {
        val explicitMatch = EXPLICIT_MIN_REGEX.find(termsAndDesc)
        if (minimumPurchase > 1) {
            return MultiBuyRequirement.EXPLICIT_MINIMUM to "Explicit minimum purchase: must buy $minimumPurchase"
        }
        if (explicitMatch != null) {
            val qty = explicitMatch.groupValues[1]
            return MultiBuyRequirement.EXPLICIT_MINIMUM to "Explicit minimum purchase stated in terms: must buy $qty"
        }

        if (isBogo) {
            return MultiBuyRequirement.BOGO to "BOGO offer — verify single-item pricing policy at your store"
        }

        val multiMatch = MULTI_FOR_PRICE_REGEX.find(priceLine)
        if (multiMatch != null) {
            return MultiBuyRequirement.NOT_STATED to "Minimum purchase requirement not stated (single-item price unverified)"
        }

        return MultiBuyRequirement.NONE to ""
    }

    private fun parseCategories(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val list = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val s = arr.optString(i, "").trim()
            if (s.isNotEmpty()) list.add(s)
        }
        return list
    }

    private fun JSONObject.optStringOrNull(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key, "").trim().takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
    }

    private fun decodeHtml(raw: String): String =
        raw.replace("&#13;&#10;", " ")
            .replace("&#10;", " ")
            .replace("&#13;", " ")
            .replace("&amp;", "&")
            .replace("&cent;", "¢")
            .replace("&nbsp;", " ")
            .replace("&quot;", "\"")
            .replace(WHITESPACE_REGEX, " ")
            .trim()

    companion object {
        const val ENDPOINT = "https://services.publix.com/api/v4/savings"
        private val MULTI_FOR_PRICE_REGEX = Regex("""(\d+)\s+for\s+\$(\d+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE)
        private val WHITESPACE_REGEX = Regex("""\s+""")
        private val EXPLICIT_MIN_REGEX = Regex("""(?:must buy|when you buy|minimum purchase of|min\.?\s*purchase)\s+(\d+)""", RegexOption.IGNORE_CASE)
    }
}
