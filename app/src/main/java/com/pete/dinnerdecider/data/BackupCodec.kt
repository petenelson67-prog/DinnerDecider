package com.pete.dinnerdecider.data

import com.pete.dinnerdecider.logic.DiningMode
import com.pete.dinnerdecider.logic.RecipeCatalog
import com.pete.dinnerdecider.logic.UserPreferences
import org.json.JSONArray
import org.json.JSONObject

data class BackupPantryEntry(val name: String, val qty: Int = 1)
data class BackupFavoriteEntry(
    val title: String,
    val keto: Boolean,
    val cuisine: String,
    val recipeId: String? = null
)

data class BackupData(
    val schemaVersion: Int = 1,
    val pantry: List<BackupPantryEntry>,
    val favorites: List<BackupFavoriteEntry>,
    val preferences: UserPreferences? = null
)

sealed class BackupParseResult {
    data class Success(val data: BackupData) : BackupParseResult()
    data class Error(val message: String) : BackupParseResult()
}

object BackupCodec {
    fun encode(
        pantry: List<PantryItem>,
        favorites: List<FavoriteMeal>,
        preferences: UserPreferences?
    ): String {
        val root = JSONObject()
        root.put("app", "DinnerDecider")
        root.put("schemaVersion", 1)

        val pantryArr = JSONArray()
        for (item in pantry) {
            val obj = JSONObject()
            obj.put("name", item.name)
            obj.put("qty", item.qty)
            pantryArr.put(obj)
        }
        root.put("pantry", pantryArr)

        val favArr = JSONArray()
        for (fav in favorites) {
            val obj = JSONObject()
            obj.put("title", fav.title)
            obj.put("keto", fav.keto)
            obj.put("cuisine", fav.cuisine)
            if (fav.recipeId != null) obj.put("recipeId", fav.recipeId)
            favArr.put(obj)
        }
        root.put("favorites", favArr)

        if (preferences != null) {
            val p = JSONObject()
            p.put("mode", preferences.mode.name)
            p.put("ketoStrict", preferences.ketoStrict)
            p.put("includeAdaptableKeto", preferences.includeAdaptableKeto)
            p.put("cuisine", preferences.cuisine)
            p.put("maxCookMinutes", preferences.maxCookMinutes)
            p.put("travelLimitMiles", preferences.travelLimitMiles)
            p.put("locationArea", preferences.locationArea)
            root.put("preferences", p)
        }
        return root.toString(2)
    }

    fun decode(rawJson: String): BackupParseResult {
        if (rawJson.isBlank()) {
            return BackupParseResult.Error("Backup text is empty.")
        }
        return try {
            val root = JSONObject(rawJson.trim())
            val version = root.optInt("schemaVersion", 1)
            if (version > 2) {
                return BackupParseResult.Error("Unsupported backup schema version ($version).")
            }

            val pantryList = mutableListOf<BackupPantryEntry>()
            val pantryArr = root.optJSONArray("pantry")
            if (pantryArr != null) {
                for (i in 0 until pantryArr.length()) {
                    val o = pantryArr.optJSONObject(i) ?: continue
                    val name = o.optString("name", "").trim()
                    if (name.isNotEmpty()) {
                        pantryList.add(BackupPantryEntry(name = name, qty = o.optInt("qty", 1).coerceAtLeast(1)))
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
                        val rawId = o.optString("recipeId", "").trim().takeIf { it.isNotEmpty() }
                            ?: RecipeCatalog.mapLegacyTitleToId(title)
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
                    hasConfigured = true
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
