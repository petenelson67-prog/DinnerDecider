package com.pete.dinnerdecider.net

import com.pete.dinnerdecider.logic.DiningOutAdvisor
import com.pete.dinnerdecider.logic.RestaurantLookupResult
import com.pete.dinnerdecider.logic.RestaurantOption
import com.pete.dinnerdecider.logic.RestaurantSource
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class PlacesClient(
    private val apiKey: String,
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
) {
    fun searchRestaurants(
        area: String,
        cuisine: String,
        ketoStrict: Boolean,
        isTakeout: Boolean
    ): RestaurantLookupResult {
        if (apiKey.isBlank()) {
            return RestaurantLookupResult.Unavailable(
                "Live restaurant lookup is not enabled in this build. Use Google Maps search below or saved local ideas."
            )
        }
        val cleanArea = area.trim()
        if (cleanArea.isEmpty()) {
            return RestaurantLookupResult.Error("Enter a city, neighborhood, or ZIP code to search nearby restaurants.")
        }

        val queryParts = mutableListOf<String>()
        if (ketoStrict) queryParts.add("keto")
        val cleanCuisine = cuisine.trim()
        if (cleanCuisine.isNotEmpty() && !cleanCuisine.equals("Any", ignoreCase = true)) {
            queryParts.add(cleanCuisine)
        }
        queryParts.add(if (isTakeout) "takeout restaurant" else "restaurant")
        queryParts.add("in")
        queryParts.add(cleanArea)

        val encodedQuery = URLEncoder.encode(queryParts.joinToString(" "), "UTF-8")
        val encodedKey = URLEncoder.encode(apiKey.trim(), "UTF-8")
        val url = "https://maps.googleapis.com/maps/api/place/textsearch/json?query=$encodedQuery&key=$encodedKey"

        return try {
            val req = Request.Builder().url(url).build()
            http.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return RestaurantLookupResult.Error("Restaurant lookup failed (HTTP ${resp.code}). Offline features and Maps links remain available.")
                }
                parsePlacesJson(body)
            }
        } catch (t: Throwable) {
            RestaurantLookupResult.Error(
                "Could not reach restaurant search right now (${t.javaClass.simpleName}). Offline features and Maps links remain available."
            )
        }
    }

    internal fun parsePlacesJson(body: String): RestaurantLookupResult {
        if (body.isBlank()) {
            return RestaurantLookupResult.Error("Restaurant search returned an empty response.")
        }
        return try {
            val json = JSONObject(body)
            val status = json.optString("status", "")
            if (status == "ZERO_RESULTS") {
                return RestaurantLookupResult.LiveVerified(emptyList())
            }
            if (status.isNotEmpty() && status != "OK") {
                return RestaurantLookupResult.Error("Live restaurant search is temporarily unavailable ($status). Use Maps links below.")
            }
            val results = json.optJSONArray("results") ?: return RestaurantLookupResult.LiveVerified(emptyList())
            val parsed = (0 until results.length()).mapNotNull { i ->
                val o = results.optJSONObject(i) ?: return@mapNotNull null
                val name = o.optString("name", "").trim()
                val addr = o.optString("formatted_address", "").trim()
                if (name.isEmpty()) return@mapNotNull null
                val mapsQuery = if (addr.isNotEmpty()) "$name $addr" else name
                RestaurantOption(
                    name = name,
                    address = addr,
                    source = RestaurantSource.LIVE_VERIFIED,
                    mapsUrl = DiningOutAdvisor.buildMapsSearchUrl(mapsQuery),
                    note = "Live search result — verify current hours and menu in Maps."
                )
            }
            RestaurantLookupResult.LiveVerified(parsed)
        } catch (t: Throwable) {
            RestaurantLookupResult.Error("Could not read restaurant search results. Use Maps links below.")
        }
    }
}
