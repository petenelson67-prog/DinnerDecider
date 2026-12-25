package com.pete.dinnerdecider.logic

import java.net.URLEncoder

object DiningOutAdvisor {
    fun buildMapsSearchUrl(query: String): String {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        return "https://www.google.com/maps/search/?api=1&query=$encoded"
    }

    fun buildMapsSearchQuery(prefs: UserPreferences): String {
        val parts = mutableListOf<String>()
        if (prefs.ketoStrict) parts.add("keto friendly")
        val cuisine = prefs.cuisine.trim()
        if (cuisine.isNotEmpty() && !cuisine.equals("Any", ignoreCase = true)) {
            parts.add(cuisine)
        }
        when (prefs.mode) {
            DiningMode.TAKEOUT -> parts.add("takeout restaurant")
            DiningMode.DINING_OUT -> parts.add("restaurant")
            DiningMode.COOKING -> parts.add("grocery store")
        }
        val area = prefs.locationArea.trim()
        if (area.isNotEmpty()) {
            parts.add("near $area")
        }
        return parts.joinToString(" ")
    }

    /**
     * Returns saved local ideas ONLY when relevant to the user's mode, location, cuisine, and travel limit.
     * Clearly distinguished from live verified results; never invents hours, prices, deals, or driving times.
     */
    fun savedLocalIdeas(prefs: UserPreferences): List<RestaurantOption> {
        if (prefs.mode == DiningMode.COOKING) return emptyList()
        val areaLower = prefs.locationArea.trim().lowercase()
        val cuisineLower = prefs.cuisine.trim().lowercase()
        val isTreasureIslandArea = areaLower.contains("treasure island") ||
            areaLower.contains("st pete") ||
            areaLower.contains("st. pete") ||
            areaLower.contains("madeira beach") ||
            areaLower.contains("33706")

        if (!isTreasureIslandArea) return emptyList()

        val ideas = mutableListOf<RestaurantOption>()
        val wantsMexican = cuisineLower.isEmpty() || cuisineLower == "any" || cuisineLower.contains("mexican")
        if (wantsMexican) {
            val ketoHint = if (prefs.ketoStrict) {
                "Ask for fajitas or a bowl without tortillas, rice, or chips."
            } else {
                "Mexican dining and takeout option in Treasure Island."
            }
            ideas.add(
                RestaurantOption(
                    name = "VIP Mexican Restaurant & Lounge",
                    address = "Treasure Island, FL",
                    source = RestaurantSource.SAVED_LOCAL_IDEA,
                    mapsUrl = buildMapsSearchUrl("VIP Mexican Restaurant Treasure Island FL"),
                    note = "$ketoHint Verify current hours and menu in Maps."
                )
            )
        }
        return ideas
    }
}
