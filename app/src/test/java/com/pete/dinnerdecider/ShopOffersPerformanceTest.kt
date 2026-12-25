package com.pete.dinnerdecider

import com.pete.dinnerdecider.grocery.KnownStores
import com.pete.dinnerdecider.grocery.OfferIngredientMatcher
import com.pete.dinnerdecider.grocery.PublixSavingsClient
import com.pete.dinnerdecider.grocery.ShopDate
import com.pete.dinnerdecider.grocery.ShoppingListBuilder
import com.pete.dinnerdecider.logic.RecipeCatalog
import com.pete.dinnerdecider.logic.RecipeIngredient
import com.pete.dinnerdecider.logic.SuggestionEngine
import com.pete.dinnerdecider.logic.SuggestionQuery
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShopOffersPerformanceTest {

    @Test
    fun thousandRealisticOffersParseFilterMatchAndRankQuickly() {
        val json = buildFeed(1000)
        val today = ShopDate(2026, 12, 25)

        val started = System.nanoTime()
        val parsed = PublixSavingsClient().parseSavingsJson(json, "1305", 1_766_640_000_000L)
        assertTrue(parsed.isSuccess)
        val offers = parsed.getOrThrow()
        assertEquals(1000, offers.size)

        val validToday = offers.filter { it.isValidOn(today) }
        val futureToday = offers.count { it.isFutureFor(today) }
        val expiredToday = offers.count { it.isExpiredFor(today) }
        assertTrue("expected a substantial set of current offers", validToday.size >= 400)
        assertTrue("future offers must be separated from tonight", futureToday > 0)
        assertTrue("expired offers must be excluded from current", expiredToday > 0)
        assertTrue(validToday.none { it.isFutureFor(today) || it.isExpiredFor(today) })

        val ranked = SuggestionEngine.suggest(
            SuggestionQuery(
                ketoStrict = false,
                pantry = listOf("butter", "salt", "olive oil"),
                maxCookMinutes = 60,
                limit = 26,
                validStoreOffers = validToday
            )
        )
        assertTrue(ranked.picks.isNotEmpty())

        val shopping = ShoppingListBuilder.build(
            recipes = RecipeCatalog.all,
            confirmedPantryNames = listOf("butter", "salt"),
            store = KnownStores.PUBLIX_DEFAULT,
            shoppingDate = today,
            validOffersForDate = validToday
        )
        assertTrue(shopping.needToBuy.isNotEmpty())

        val chicken = OfferIngredientMatcher.findBestOfferForIngredient(
            RecipeIngredient("Chicken breast", "1 lb", "chicken"),
            validToday
        )
        assertTrue(chicken == null || !chicken.offer.title.lowercase().contains("breaded"))

        val elapsedMs = (System.nanoTime() - started) / 1_000_000.0
        println("ShopOffersPerformanceTest elapsedMs=$elapsedMs validToday=${validToday.size} future=$futureToday expired=$expiredToday picks=${ranked.picks.size} buy=${shopping.needToBuy.size}")
        assertTrue("pipeline took ${elapsedMs} ms, expected well under 1000 ms", elapsedMs < 1000.0)
    }

    private fun buildFeed(count: Int): String {
        val titles = listOf(
            "GreenWise Boneless Skinless Chicken Breast",
            "Publix Yellow Onions, 3 lb bag",
            "Fresh Atlantic Salmon Fillets",
            "Publix Ribeye Steak",
            "Publix Broccoli Florets 12 oz",
            "Publix Baby Spinach 5 oz",
            "Publix Deli Breaded Chicken Tenders",
            "Sabra Roasted Garlic Hummus 10 oz",
            "Alexia Crispy Onion Rings 11 oz",
            "Panera Broccoli Cheddar Soup 16 oz",
            "Publix Large Eggs",
            "Publix Butter",
            "Hass Avocados",
            "Fresh Lemons 2 lb bag",
            "Ground Beef 80% Lean"
        )
        val savings = newArray()
        for (i in 0 until count) {
            val bucket = i % 10
            val start: String
            val end: String
            when {
                bucket < 6 -> {
                    start = "2026-12-17T00:00:00Z"
                    end = "2026-12-25T23:59:59Z"
                }
                bucket < 8 -> {
                    start = "2026-12-26T00:00:00Z"
                    end = "2027-01-01T23:59:59Z"
                }
                else -> {
                    start = "2026-12-10T00:00:00Z"
                    end = "2026-12-16T23:59:59Z"
                }
            }
            val o = JSONObject()
            o.put("id", "offer_$i")
            o.put("waId", 1000 + i)
            o.put("dcId", 0)
            o.put("title", titles[i % titles.size])
            o.put("description", "Fresh grocery item &#13;&#10; package")
            o.put("savings", if (i % 7 == 0) "2 for \$6.00" else "\$3.99")
            o.put("finalPrice", if (i % 7 == 0) 3.0 else 3.99)
            o.put("minimumPurchase", 0)
            o.put("priceQualifier", if (i % 5 == 0) "/lb" else "")
            o.put("wa_startDate", start)
            o.put("wa_endDate", end)
            o.put("dc_startDate", "0001-01-01T00:00:00Z")
            o.put("dc_endDate", "0001-01-01T00:00:00Z")
            o.put("savingType", "WeeklyAd")
            o.put("categories", JSONArray().put("Meat"))
            savings.put(o)
        }
        val root = JSONObject()
        root.put("PersonalizedStoreNumber", "1305")
        root.put("Savings", savings)
        return root.toString()
    }

    private fun newArray(): JSONArray = JSONArray()
}
