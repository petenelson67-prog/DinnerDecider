package com.pete.dinnerdecider

import com.pete.dinnerdecider.grocery.KnownStores
import com.pete.dinnerdecider.grocery.MultiBuyRequirement
import com.pete.dinnerdecider.grocery.OfferIngredientMatcher
import com.pete.dinnerdecider.grocery.PublixSavingsClient
import com.pete.dinnerdecider.grocery.ShopDate
import com.pete.dinnerdecider.grocery.ShoppingListBuilder
import com.pete.dinnerdecider.grocery.StoreOffer
import com.pete.dinnerdecider.logic.KetoSuitability
import com.pete.dinnerdecider.logic.RecipeCatalog
import com.pete.dinnerdecider.logic.RecipeIngredient
import com.pete.dinnerdecider.logic.SuggestionEngine
import com.pete.dinnerdecider.logic.SuggestionQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PublixGroceryFlowTest {

    private fun sampleOffer(
        id: String = "o1",
        storeNumber: String = "1305",
        title: String,
        description: String = "",
        priceLine: String = "$3.99",
        finalPrice: Double? = 3.99,
        priceQualifier: String? = null,
        validFrom: ShopDate? = ShopDate(2026, 12, 17),
        validTo: ShopDate? = ShopDate(2026, 12, 25),
        minimumPurchase: Int = 0,
        multiBuyReq: MultiBuyRequirement = MultiBuyRequirement.NONE,
        multiBuyNote: String = "Single-item price",
        isBogo: Boolean = false
    ) = StoreOffer(
        id = id,
        storeNumber = storeNumber,
        title = title,
        description = description,
        priceLine = priceLine,
        additionalSavings = null,
        additionalDealInfo = null,
        finalPrice = finalPrice,
        priceQualifier = priceQualifier,
        validFrom = validFrom,
        validTo = validTo,
        minimumPurchase = minimumPurchase,
        multiBuyRequirement = multiBuyReq,
        multiBuyNote = multiBuyNote,
        isBogo = isBogo,
        isDigitalCoupon = false,
        isSneakPeek = false,
        savingType = "WeeklyAd",
        categories = emptyList(),
        terms = null,
        sourceUrl = KnownStores.PUBLIX_WEEKLY_AD_URL,
        fetchedAtEpochMillis = 1_766_640_000_000L
    )

    @Test
    fun localDateFilteringSeparatesTonightFutureAndExpiredOffers() {
        val tonight = ShopDate(2026, 12, 25)
        val futureTrip = ShopDate(2026, 12, 28)

        val currentOffer = sampleOffer(
            id = "cur",
            title = "Publix Yellow Onions 3 lb bag",
            validFrom = ShopDate(2026, 12, 17),
            validTo = ShopDate(2026, 12, 25)
        )
        val futureOffer = sampleOffer(
            id = "fut",
            title = "Fresh Atlantic Salmon Fillets",
            validFrom = ShopDate(2026, 12, 26),
            validTo = ShopDate(2027, 1, 1)
        )
        val expiredOffer = sampleOffer(
            id = "exp",
            title = "GreenWise Chicken Breast",
            validFrom = ShopDate(2026, 12, 10),
            validTo = ShopDate(2026, 12, 16)
        )

        val all = listOf(currentOffer, futureOffer, expiredOffer)

        val validTonight = all.filter { it.isValidOn(tonight) }
        assertEquals(listOf("cur"), validTonight.map { it.id })
        assertTrue(futureOffer.isFutureFor(tonight))
        assertTrue(expiredOffer.isExpiredFor(tonight))

        val validFuture = all.filter { it.isValidOn(futureTrip) }
        assertEquals(listOf("fut"), validFuture.map { it.id })
        assertTrue(currentOffer.isExpiredFor(futureTrip))
    }

    @Test
    fun multiBuyHonestyDoesNotInferMinimumFromTwoForSixAlone() {
        val json = """
        {
          "PersonalizedStoreNumber": "1305",
          "Savings": [
            {
              "id": "mb_unknown",
              "waId": 1001,
              "dcId": 0,
              "title": "Publix Baby Spinach 5 oz",
              "description": "Fresh salad greens",
              "savings": "2 for $6.00",
              "finalPrice": 3.0,
              "minimumPurchase": 0,
              "wa_startDate": "2026-12-17T00:00:00Z",
              "wa_endDate": "2026-12-25T23:59:59Z",
              "savingType": "WeeklyAd"
            },
            {
              "id": "mb_explicit",
              "waId": 1002,
              "dcId": 0,
              "title": "Sparkling Water 12-pk",
              "description": "Assorted",
              "savings": "Buy 2 Get 2 FREE",
              "finalPrice": 0.0,
              "minimumPurchase": 4,
              "Terms": "Must buy 4 packages to receive discount.",
              "wa_startDate": "2026-12-17T00:00:00Z",
              "wa_endDate": "2026-12-25T23:59:59Z",
              "savingType": "WeeklyAd"
            },
            {
              "id": "bogo_item",
              "waId": 1003,
              "dcId": 0,
              "title": "Publix Broccoli Florets 12 oz",
              "description": "Fresh cut",
              "savings": "Buy 1 Get 1 FREE",
              "finalPrice": 0.0,
              "minimumPurchase": 0,
              "wa_startDate": "2026-12-17T00:00:00Z",
              "wa_endDate": "2026-12-25T23:59:59Z",
              "savingType": "WeeklyAd"
            }
          ]
        }
        """.trimIndent()

        val parsed = PublixSavingsClient().parseSavingsJson(json, "1305", 1_766_640_000_000L)
        assertTrue(parsed.isSuccess)
        val offers = parsed.getOrThrow()
        assertEquals(3, offers.size)

        val twoForSix = offers.first { it.id == "mb_unknown" }
        assertEquals(MultiBuyRequirement.NOT_STATED, twoForSix.multiBuyRequirement)
        assertFalse(twoForSix.multiBuyNote.lowercase().contains("must buy 2"))
        assertTrue(twoForSix.multiBuyNote.lowercase().contains("not stated"))

        val explicit = offers.first { it.id == "mb_explicit" }
        assertEquals(MultiBuyRequirement.EXPLICIT_MINIMUM, explicit.multiBuyRequirement)
        assertTrue(explicit.multiBuyNote.contains("4"))

        val bogo = offers.first { it.id == "bogo_item" }
        assertEquals(MultiBuyRequirement.BOGO, bogo.multiBuyRequirement)
        assertTrue(bogo.isBogo)
    }

    @Test
    fun pricingDistinguishesAdvertisedCheckoutWithSurplusAndRecipeUseAndPartialCoverage() {
        val onionBag = sampleOffer(
            id = "onion_bag",
            title = "Publix Yellow Onions, 3 lb bag",
            priceLine = "$3.99",
            finalPrice = 3.99
        )
        val steakPerLb = sampleOffer(
            id = "steak_lb",
            title = "Publix Ribeye Steak",
            priceLine = "$12.99/lb",
            finalPrice = 12.99,
            priceQualifier = "/lb"
        )

        val onionIng = RecipeIngredient("Yellow onion", "1/2 lb", "onion")
        val onionMatch = OfferIngredientMatcher.findBestOfferForIngredient(onionIng, listOf(onionBag))
        assertNotNull(onionMatch)
        assertEquals(3.99, onionMatch!!.pricing.checkoutCostDollars!!, 0.01)
        assertNotNull(onionMatch.pricing.surplusNote)
        assertTrue(onionMatch.pricing.surplusNote!!.lowercase().contains("surplus"))
        // 0.5 lb out of 3 lb bag -> ~$0.67 recipe-use
        assertEquals(0.665, onionMatch.pricing.recipeUseCostDollars!!, 0.02)

        // When recipe uses count ("1/2 medium") against a 3 lb bag, omit recipe-use rather than guessing!
        val onionCountIng = RecipeIngredient("Yellow onion", "1/2 medium", "onion")
        val onionCountMatch = OfferIngredientMatcher.findBestOfferForIngredient(onionCountIng, listOf(onionBag))
        assertNotNull(onionCountMatch)
        assertEquals(3.99, onionCountMatch!!.pricing.checkoutCostDollars!!, 0.01)
        assertNull(onionCountMatch.pricing.recipeUseCostDollars)

        // Per-lb pricing matches 1.25 lb steak cleanly
        val steakIng = RecipeIngredient("Ribeye or sirloin steak", "1.25 lb", "steak")
        val steakMatch = OfferIngredientMatcher.findBestOfferForIngredient(steakIng, listOf(steakPerLb))
        assertNotNull(steakMatch)
        assertEquals(16.24, steakMatch!!.pricing.checkoutCostDollars!!, 0.02)
        assertEquals(16.24, steakMatch.pricing.recipeUseCostDollars!!, 0.02)

        // Consolidated shopping list tracks partial coverage honestly
        val steakRecipe = RecipeCatalog.findById("recipe_steak_garlic_butter")!!
        val list = ShoppingListBuilder.build(
            recipes = listOf(steakRecipe),
            confirmedPantryNames = listOf("butter", "salt"),
            validOffersForDate = listOf(steakPerLb),
            shoppingDate = ShopDate(2026, 12, 25),
            store = KnownStores.PUBLIX_DEFAULT
        )
        assertTrue(list.inConfirmedPantry.any { it.canonicalKey == "butter" })
        assertEquals(1, list.pricedBuyCount)
        assertTrue(list.totalBuyCount > 1)
        assertTrue(list.isPartialPricing)
        assertNotNull(list.estimatedCheckoutTotal)
    }

    @Test
    fun carefulProductMatchingRejectsMateriallyDifferentProcessedSubstitutions() {
        val badOffers = listOf(
            sampleOffer(id = "b1", title = "Publix Deli Breaded Chicken Tenders"),
            sampleOffer(id = "b2", title = "Sabra Roasted Garlic Hummus 10 oz"),
            sampleOffer(id = "b3", title = "Alexia Crispy Onion Rings 11 oz"),
            sampleOffer(id = "b4", title = "Publix Smoked Salmon Dip 8 oz"),
            sampleOffer(id = "b5", title = "Panera Broccoli Cheddar Soup 16 oz"),
            sampleOffer(id = "b6", title = "Publix Marinated Sirloin Steak Tips")
        )

        assertNull(OfferIngredientMatcher.findBestOfferForIngredient(RecipeIngredient("Chicken breast", "1 lb", "chicken"), badOffers))
        assertNull(OfferIngredientMatcher.findBestOfferForIngredient(RecipeIngredient("Garlic cloves", "4 cloves", "garlic"), badOffers))
        assertNull(OfferIngredientMatcher.findBestOfferForIngredient(RecipeIngredient("Yellow onion", "1 medium", "onion"), badOffers))
        assertNull(OfferIngredientMatcher.findBestOfferForIngredient(RecipeIngredient("Salmon fillets", "1.25 lb", "salmon"), badOffers))
        assertNull(OfferIngredientMatcher.findBestOfferForIngredient(RecipeIngredient("Broccoli florets", "4 cups", "broccoli"), badOffers))
        assertNull(OfferIngredientMatcher.findBestOfferForIngredient(RecipeIngredient("Ribeye steak", "1.25 lb", "steak"), badOffers))

        val goodOffers = listOf(
            sampleOffer(id = "g1", title = "GreenWise Boneless Skinless Chicken Breast", priceLine = "$4.99/lb", finalPrice = 4.99, priceQualifier = "/lb"),
            sampleOffer(id = "g2", title = "Fresh Atlantic Salmon Fillets", priceLine = "$9.99/lb", finalPrice = 9.99, priceQualifier = "/lb")
        )
        assertEquals("g1", OfferIngredientMatcher.findBestOfferForIngredient(RecipeIngredient("Chicken breast", "1 lb", "chicken"), goodOffers)?.offer?.id)
        assertEquals("g2", OfferIngredientMatcher.findBestOfferForIngredient(RecipeIngredient("Salmon fillets", "1.25 lb", "salmon"), goodOffers)?.offer?.id)
    }

    @Test
    fun practicalRankingPrefersStrongPantryCoverageOverSaleCountAlone() {
        // Pete has almost everything for Garlic Butter Skillet Steak (zero or 1 item to buy)
        val pantry = listOf("steak", "butter", "garlic", "olive oil", "salt", "asparagus")
        // Meanwhile, salmon + broccoli + lemon are ALL on sale for Lemon Herb Salmon
        val saleOffers = listOf(
            sampleOffer(id = "s1", title = "Fresh Atlantic Salmon Fillets", priceLine = "$9.99/lb", finalPrice = 9.99, priceQualifier = "/lb"),
            sampleOffer(id = "s2", title = "Publix Broccoli Florets 12 oz", priceLine = "$2.50", finalPrice = 2.50),
            sampleOffer(id = "s3", title = "Fresh Lemons 2 lb bag", priceLine = "$2.99", finalPrice = 2.99)
        )

        val result = SuggestionEngine.suggest(
            SuggestionQuery(
                ketoStrict = true,
                pantry = pantry,
                maxCookMinutes = 35,
                limit = 10,
                validStoreOffers = saleOffers
            )
        )

        assertTrue(result.picks.isNotEmpty())
        val top = result.picks.first()
        assertEquals("recipe_steak_garlic_butter", top.recipe.id)
        assertEquals(0, top.missingIngredients.size)
    }

    @Test
    fun recipeCatalogHasCompleteIngredientsAndGroundedKetoRationale() {
        assertTrue(RecipeCatalog.all.size >= 25)
        for (recipe in RecipeCatalog.all) {
            assertTrue("Recipe ${recipe.id} has empty ingredients", recipe.ingredients.isNotEmpty())
            assertTrue("Recipe ${recipe.id} has blank ketoNote", recipe.ketoNote.isNotBlank())
            assertTrue("Recipe ${recipe.id} ketoNote should mention servings", recipe.ketoNote.lowercase().contains("serving"))
            for (ing in recipe.ingredients) {
                assertTrue("Recipe ${recipe.id} ingredient ${ing.name} missing quantity", ing.quantity.isNotBlank())
                assertTrue("Recipe ${recipe.id} ingredient ${ing.name} missing matchKey", ing.matchKey.isNotBlank())
            }
            if (recipe.ketoSuitability == KetoSuitability.STRICT_KETO) {
                assertTrue("Strict keto recipe ${recipe.id} should note strict keto", recipe.ketoNote.lowercase().contains("strict keto"))
            }
        }
    }

    @Test
    fun malformedJsonAndMissingSavingsArrayFailGracefully() {
        assertTrue(PublixSavingsClient().parseSavingsJson("{not valid json", "1305", 1_766_640_000_000L).isFailure)
        assertTrue(PublixSavingsClient().parseSavingsJson("""{"PersonalizedStoreNumber":"1305"}""", "1305", 1_766_640_000_000L).isFailure)
        assertTrue(PublixSavingsClient().parseSavingsJson("", "1305", 1_766_640_000_000L).isFailure)
    }
}
