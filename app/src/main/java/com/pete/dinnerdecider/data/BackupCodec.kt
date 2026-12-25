package com.pete.dinnerdecider.data

import com.pete.dinnerdecider.logic.DiningMode
import com.pete.dinnerdecider.logic.UserPreferences
import org.json.JSONArray
import org.json.JSONObject

data class BackupPantryEntry(
    val name: String,
    val qty: Int
)

data class BackupFavoriteEntry(
    val title: String,
    val keto: Boolean,
    val cuisine: String,
    val recipeId: String?
)

data class BackupData(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val pantry: List<BackupPantryEntry>,
    val favorites: List<BackupFavoriteEntry>,
    val preferences: UserPreferences?
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

sealed class BackupParseResult {
    data class Success(val data: BackupData) : BackupParseResult()
    data class Error(val message: String) : BackupParseResult()
}

object BackupCodec {
    fun encode(
        pantry: List<PantryItem>,
        favorites: List<FavoriteMeal>,
        preferences: UserPreferences
    ): String {
        val root = JSONObject()
        root.put("schemaVersion", BackupData.CURRENT_SCHEMA_VERSION)
        root.put("exportedAtMillis", System.currentTimeMillis())

        val pantryArr = JSONArray()
        for (item in pantry) {
            val o = JSONObject()
            o.put("name", item.name)
            o.put("qty", item.qty.coerceAtLeast(1))
            pantryArr.put(o)
        }
        root.put("pantry", pantryArr)

        val favArr = JSONArray()
        for (fav in favorites) {
            val o = JSONObject()
            o.put("title", fav.title)
            o.put("keto", fav.keto)
            o.put("cuisine", fav.cuisine)
            if (!fav.recipeId.isNullOrBlank()) {
                o.put("recipeId", fav.recipeId)
            }
            favArr.put(o)
        }
        root.put("favorites", favArr)

        val prefsObj = JSONObject()
        prefsObj.put("mode", preferences.mode.name)
        prefsObj.put("ketoStrict", preferences.ketoStrict)
        prefsObj.put("includeAdaptableKeto", preferences.includeAdaptableKeto)
        prefsObj.put("cuisine", preferences.cuisine)
        prefsObj.put("maxCookMinutes", preferences.maxCookMinutes)
        prefsObj.put("travelLimitMiles", preferences.travelLimitMiles)
        prefsObj.put("locationArea", preferences.locationArea)
        prefsObj.put("preferredStoreChain", preferences.preferredStoreChain)
        prefsObj.put("preferredStoreNumber", preferences.preferredStoreNumber)
        root.put("preferences", prefsObj)

        return root.toString(2)
    }

    fun decode(json: String): BackupParseResult {
        return try {
            val trimmed = json.trim()
            if (trimmed.isEmpty()) {
                return BackupParseResult.Error("Backup JSON is empty.")
            }
            val root = JSONObject(trimmed)
            val version = root.optInt("schemaVersion", 0)
            if (version <= 0) {
                return BackupParseResult.Error("Missing or invalid schemaVersion in backup.")
            }
            if (version > BackupData.CURRENT_SCHEMA_VERSION) {
                return BackupParseResult.Error("Backup version $version is newer than this app supports.")
            }

            val pantryList = mutableListOf<BackupPantryEntry>()
            val pantryArr = root.optJSONArray("pantry")
            if (pantryArr != null) {
                for (i in 0 until pantryArr.length()) {
                    val o = pantryArr.optJSONObject(i) ?: continue
                    val name = o.optString("name", "").trim()
                    if (name.isNotEmpty()) {
                        pantryList.add(
                            BackupPantryEntry(
                                name = name,
                                qty = o.optInt("qty", 1).coerceAtLeast(1)
                            )
                        )
                    }
                }
            }

            val favList = mutableListOf<BackupFavoriteEntry>()
            val favArr = root.optJSONArray("favorites")
            if (favArr != null) {
                for (i in 0 until favArr.length()) {
                    val o = favArr.optJSONObject(i) ?: continue
                    val title = o.optString("title", "").trim()
                    if (title.isNotEmpty()) {
                        val rawId = o.optString("recipeId", "").trim().ifEmpty { null }
                        favList.add(
                            BackupFavoriteEntry(
                                title = title,
                                keto = o.optBoolean("keto", false),
                                cuisine = o.optString("cuisine", "Any"),
                                recipeId = rawId
                            )
                        )
                    }
                }
            }

            val prefsObj = root.optJSONObject("preferences")
            val prefs = if (prefsObj != null) {
                val modeStr = prefsObj.optString("mode", DiningMode.COOKING.name)
                val mode = try {
                    DiningMode.valueOf(modeStr)
                } catch (_: IllegalArgumentException) {
                    DiningMode.COOKING
                }
                UserPreferences(
                    mode = mode,
                    ketoStrict = prefsObj.optBoolean("ketoStrict", true),
                    includeAdaptableKeto = prefsObj.optBoolean("includeAdaptableKeto", false),
                    cuisine = prefsObj.optString("cuisine", "Any"),
                    maxCookMinutes = prefsObj.optInt("maxCookMinutes", 35).coerceIn(10, 90),
                    travelLimitMiles = prefsObj.optInt("travelLimitMiles", 5).coerceIn(1, 25),
                    locationArea = prefsObj.optString("locationArea", "Treasure Island, FL"),
                    hasConfigured = true,
                    preferredStoreChain = prefsObj.optString("preferredStoreChain", "PUBLIX"),
                    preferredStoreNumber = prefsObj.optString("preferredStoreNumber", "1305")
                )
            } else null

            BackupParseResult.Success(
                BackupData(
                    schemaVersion = version,
                    pantry = pantryList,
                    favorites = favList,
                    preferences = prefs
                )
            )
        } catch (t: Throwable) {
            BackupParseResult.Error("Invalid backup JSON: ${t.message ?: t.javaClass.simpleName}")
        }
    }
}
