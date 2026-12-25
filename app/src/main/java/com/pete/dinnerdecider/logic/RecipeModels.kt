package com.pete.dinnerdecider.logic

enum class DiningMode(val label: String) {
    COOKING("Cook at Home"),
    TAKEOUT("Takeout"),
    DINING_OUT("Dining Out")
}

enum class KetoSuitability(val label: String) {
    STRICT_KETO("Strict Keto"),
    ADAPTABLE("Adaptable for Keto"),
    NOT_KETO("Not Keto")
}

data class RecipeIngredient(
    val name: String,
    val quantity: String,
    val matchKey: String,
    val optional: Boolean = false
)

data class Recipe(
    val id: String,
    val title: String,
    val cuisine: String,
    val cookTimeMinutes: Int,
    val servings: Int,
    val ketoSuitability: KetoSuitability,
    val ketoNote: String,
    val summary: String,
    val ingredients: List<RecipeIngredient>,
    val prepSteps: List<String>,
    val tags: Set<String> = emptySet()
)

data class UserPreferences(
    val mode: DiningMode = DiningMode.COOKING,
    val ketoStrict: Boolean = true,
    val includeAdaptableKeto: Boolean = false,
    val cuisine: String = "Any",
    val maxCookMinutes: Int = 35,
    val travelLimitMiles: Int = 5,
    val locationArea: String = "Treasure Island, FL",
    val hasConfigured: Boolean = false,
    val preferredStoreChain: String = "PUBLIX",
    val preferredStoreNumber: String = "1305"
)

enum class RestaurantSource(val label: String) {
    SAVED_LOCAL_IDEA("Saved local idea"),
    LIVE_VERIFIED("Live verified result")
}

data class RestaurantOption(
    val name: String,
    val address: String,
    val source: RestaurantSource,
    val mapsUrl: String,
    val note: String? = null
)

sealed class RestaurantLookupResult {
    data class LiveVerified(val places: List<RestaurantOption>) : RestaurantLookupResult()
    data class Unavailable(val userMessage: String) : RestaurantLookupResult()
    data class Error(val userMessage: String) : RestaurantLookupResult()
}
