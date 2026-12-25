package com.pete.dinnerdecider.grocery

enum class StoreChain(val label: String) {
    PUBLIX("Publix"),
    DETWILERS("Detwiler's Farm Market")
}

data class PreferredStore(
    val chain: StoreChain,
    val storeNumber: String,
    val displayName: String,
    val area: String,
    val officialUrl: String
)

object KnownStores {
    const val PUBLIX_WEEKLY_AD_URL = "https://www.publix.com/savings/weekly-ad"
    const val DETWILERS_OFFICIAL_URL = "https://detwilermarket.com/"

    val publixParrishEllenton: List<PreferredStore> = listOf(
        PreferredStore(StoreChain.PUBLIX, "1305", "Publix #1305 — Parkwood Square", "Ellenton / Parrish, FL", PUBLIX_WEEKLY_AD_URL),
        PreferredStore(StoreChain.PUBLIX, "1152", "Publix #1152 — Silver Leaf", "Parrish, FL", PUBLIX_WEEKLY_AD_URL),
        PreferredStore(StoreChain.PUBLIX, "1848", "Publix #1848 — North River Ranch", "Parrish, FL", PUBLIX_WEEKLY_AD_URL),
        PreferredStore(StoreChain.PUBLIX, "1666", "Publix #1666 — Gateway Commons", "Palmetto / Ellenton, FL", PUBLIX_WEEKLY_AD_URL),
        PreferredStore(StoreChain.PUBLIX, "1342", "Publix #1342 — Palmetto", "Palmetto, FL", PUBLIX_WEEKLY_AD_URL),
        PreferredStore(StoreChain.PUBLIX, "746", "Publix #746 — Rivers Edge", "Bradenton, FL", PUBLIX_WEEKLY_AD_URL)
    )

    val detwilersPalmetto = PreferredStore(
        chain = StoreChain.DETWILERS,
        storeNumber = "palmetto",
        displayName = "Detwiler's Farm Market — Palmetto (1800 US-301)",
        area = "Palmetto, FL",
        officialUrl = DETWILERS_OFFICIAL_URL
    )

    val allPresets: List<PreferredStore> = publixParrishEllenton + detwilersPalmetto

    val PUBLIX_DEFAULT: PreferredStore get() = publixParrishEllenton.first()
    val PUBLIX_PRESETS: List<PreferredStore> get() = publixParrishEllenton
    val DETWILERS_PALMETTO: PreferredStore get() = detwilersPalmetto

    fun customPublix(storeNumber: String): PreferredStore = resolve(StoreChain.PUBLIX, storeNumber)

    fun resolve(chainName: String, storeNumber: String): PreferredStore {
        val chain = try { StoreChain.valueOf(chainName) } catch (_: IllegalArgumentException) { StoreChain.PUBLIX }
        return resolve(chain, storeNumber)
    }

    fun resolve(chain: StoreChain, storeNumber: String): PreferredStore {
        if (chain == StoreChain.DETWILERS) return detwilersPalmetto
        val clean = storeNumber.trim().trimStart('#')
        return publixParrishEllenton.firstOrNull { it.storeNumber == clean }
            ?: PreferredStore(
                chain = StoreChain.PUBLIX,
                storeNumber = clean.ifBlank { "1305" },
                displayName = "Publix #${clean.ifBlank { "1305" }} (Custom)",
                area = "Custom store",
                officialUrl = PUBLIX_WEEKLY_AD_URL
            )
    }
}

enum class MultiBuyRequirement(val label: String) {
    NONE("Standard price"),
    EXPLICIT_MINIMUM("Minimum purchase required"),
    BOGO("BOGO offer"),
    NOT_STATED("Minimum purchase requirement not stated")
}

data class StoreOffer(
    val id: String,
    val storeNumber: String,
    val title: String,
    val description: String,
    val priceLine: String,
    val additionalSavings: String?,
    val additionalDealInfo: String?,
    val finalPrice: Double?,
    val priceQualifier: String?,
    val validFrom: ShopDate?,
    val validTo: ShopDate?,
    val minimumPurchase: Int,
    val multiBuyRequirement: MultiBuyRequirement,
    val multiBuyNote: String,
    val isBogo: Boolean,
    val isDigitalCoupon: Boolean,
    val isSneakPeek: Boolean,
    val savingType: String,
    val categories: List<String>,
    val terms: String?,
    val sourceUrl: String,
    val fetchedAtEpochMillis: Long
) {
    fun isValidOn(date: ShopDate): Boolean = date.isWithin(validFrom, validTo)
    fun isFutureFor(date: ShopDate): Boolean = validFrom != null && validFrom > date
    fun isExpiredFor(date: ShopDate): Boolean = validTo != null && validTo < date
}

data class OfferPriceBreakdown(
    val advertisedPriceText: String,
    val checkoutCostDollars: Double?,
    val checkoutNote: String,
    val recipeUseCostDollars: Double?,
    val recipeUseNote: String?,
    val surplusNote: String?
)

data class MatchedOffer(
    val offer: StoreOffer,
    val pricing: OfferPriceBreakdown
)

sealed class StoreOffersLoadResult {
    data class Fresh(
        val store: PreferredStore,
        val validOffers: List<StoreOffer>,
        val upcomingOfferCount: Int,
        val fetchedAtMillis: Long,
        val sourceUrl: String
    ) : StoreOffersLoadResult()

    data class CachedOffline(
        val store: PreferredStore,
        val validOffers: List<StoreOffer>,
        val upcomingOfferCount: Int,
        val fetchedAtMillis: Long,
        val sourceUrl: String,
        val reason: String
    ) : StoreOffersLoadResult()

    data class Unavailable(
        val store: PreferredStore,
        val message: String,
        val officialUrl: String
    ) : StoreOffersLoadResult()

    data class Error(
        val store: PreferredStore,
        val message: String,
        val officialUrl: String
    ) : StoreOffersLoadResult()
}
