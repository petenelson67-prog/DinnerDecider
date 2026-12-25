package com.pete.dinnerdecider.data

import android.content.Context
import android.content.SharedPreferences
import com.pete.dinnerdecider.logic.DiningMode
import com.pete.dinnerdecider.logic.UserPreferences

class PreferencesStore(private val prefs: SharedPreferences) {
    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    )

    fun load(): UserPreferences {
        val modeName = prefs.getString(KEY_MODE, DiningMode.COOKING.name) ?: DiningMode.COOKING.name
        val mode = try {
            DiningMode.valueOf(modeName)
        } catch (_: IllegalArgumentException) {
            DiningMode.COOKING
        }
        return UserPreferences(
            mode = mode,
            ketoStrict = prefs.getBoolean(KEY_KETO_STRICT, true),
            includeAdaptableKeto = prefs.getBoolean(KEY_INCLUDE_ADAPTABLE, false),
            cuisine = prefs.getString(KEY_CUISINE, "Any") ?: "Any",
            maxCookMinutes = prefs.getInt(KEY_MAX_COOK_MINUTES, 35).coerceIn(10, 90),
            travelLimitMiles = prefs.getInt(KEY_TRAVEL_MILES, 5).coerceIn(1, 25),
            locationArea = prefs.getString(KEY_LOCATION_AREA, "Treasure Island, FL") ?: "Treasure Island, FL",
            hasConfigured = prefs.getBoolean(KEY_HAS_CONFIGURED, false),
            preferredStoreChain = prefs.getString(KEY_PREFERRED_STORE_CHAIN, "PUBLIX") ?: "PUBLIX",
            preferredStoreNumber = prefs.getString(KEY_PREFERRED_STORE_NUMBER, "1305") ?: "1305"
        )
    }

    fun save(userPrefs: UserPreferences) {
        prefs.edit()
            .putString(KEY_MODE, userPrefs.mode.name)
            .putBoolean(KEY_KETO_STRICT, userPrefs.ketoStrict)
            .putBoolean(KEY_INCLUDE_ADAPTABLE, userPrefs.includeAdaptableKeto)
            .putString(KEY_CUISINE, userPrefs.cuisine)
            .putInt(KEY_MAX_COOK_MINUTES, userPrefs.maxCookMinutes.coerceIn(10, 90))
            .putInt(KEY_TRAVEL_MILES, userPrefs.travelLimitMiles.coerceIn(1, 25))
            .putString(KEY_LOCATION_AREA, userPrefs.locationArea)
            .putBoolean(KEY_HAS_CONFIGURED, userPrefs.hasConfigured)
            .putString(KEY_PREFERRED_STORE_CHAIN, userPrefs.preferredStoreChain)
            .putString(KEY_PREFERRED_STORE_NUMBER, userPrefs.preferredStoreNumber)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "dinner_decider_prefs"
        private const val KEY_MODE = "mode"
        private const val KEY_KETO_STRICT = "keto_strict"
        private const val KEY_INCLUDE_ADAPTABLE = "include_adaptable"
        private const val KEY_CUISINE = "cuisine"
        private const val KEY_MAX_COOK_MINUTES = "max_cook_minutes"
        private const val KEY_TRAVEL_MILES = "travel_miles"
        private const val KEY_LOCATION_AREA = "location_area"
        private const val KEY_HAS_CONFIGURED = "has_configured"
        private const val KEY_PREFERRED_STORE_CHAIN = "preferred_store_chain"
        private const val KEY_PREFERRED_STORE_NUMBER = "preferred_store_number"
    }
}
