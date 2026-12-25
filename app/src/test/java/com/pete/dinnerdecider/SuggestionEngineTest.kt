package com.pete.dinnerdecider

import com.pete.dinnerdecider.logic.ConstraintAdjustmentKind
import com.pete.dinnerdecider.logic.DiningMode
import com.pete.dinnerdecider.logic.IngredientMatcher
import com.pete.dinnerdecider.logic.KetoSuitability
import com.pete.dinnerdecider.logic.RecipeCatalog
import com.pete.dinnerdecider.logic.SuggestionEngine
import com.pete.dinnerdecider.logic.SuggestionQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SuggestionEngineTest {
    @Test
    fun catalogHasVariedCompleteStructuredRecipes() {
        val all = RecipeCatalog.all
        assertTrue("Expected at least 24 recipes, got ${all.size}", all.size >= 24)
        assertEquals("Recipe IDs must be unique", all.size, all.map { it.id }.toSet().size)
        for (r in all) {
            assertTrue(r.id.isNotBlank())
            assertTrue(r.title.isNotBlank())
            assertTrue(r.ingredients.size >= 4)
            assertTrue(r.prepSteps.size >= 3)
            assertTrue(r.cookTimeMinutes in 10..90)
            assertTrue(r.servings >= 1)
            assertTrue(r.ketoNote.isNotBlank())
        }
    }

    @Test
    fun sortsByActualNumericScoreDescending() {
        val result = SuggestionEngine.suggest(
            SuggestionQuery(
                mode = DiningMode.COOKING,
                ketoStrict = false,
                cuisine = "Any",
                pantry = listOf("chicken breast", "bell peppers", "onion", "olive oil", "lime", "avocado", "lettuce"),
                maxCookMinutes = 60,
                limit = 10
            )
        )
        assertTrue(result.picks.size >= 5)
        for (i in 0 until result.picks.size - 1) {
            assertTrue(
                "Expected descending numeric score at index $i: ${result.picks[i].score} >= ${result.picks[i + 1].score}",
                result.picks[i].score >= result.picks[i + 1].score
            )
        }
        assertEquals("recipe_chicken_fajita_bowl", result.picks.first().recipe.id)
    }

    @Test
    fun strictKetoExcludesNonKetoAndAdaptableUnlessOptedIn() {
        val strictOnly = SuggestionEngine.suggest(
            SuggestionQuery(
                ketoStrict = true,
                includeAdaptableKeto = false,
                cuisine = "Any",
                maxCookMinutes = 90,
                limit = 50
            )
        )
        assertTrue(strictOnly.picks.isNotEmpty())
        assertTrue(strictOnly.picks.all { it.recipe.ketoSuitability == KetoSuitability.STRICT_KETO })

        val withAdaptable = SuggestionEngine.suggest(
            SuggestionQuery(
                ketoStrict = true,
                includeAdaptableKeto = true,
                cuisine = "Any",
                maxCookMinutes = 90,
                limit = 50
            )
        )
        assertTrue(withAdaptable.picks.any { it.recipe.ketoSuitability == KetoSuitability.ADAPTABLE })
        assertTrue(withAdaptable.picks.none { it.recipe.ketoSuitability == KetoSuitability.NOT_KETO })
    }

    @Test
    fun pantryNormalizationSynonymsAndFalsePositiveGuards() {
        assertTrue(IngredientMatcher.matches("Scallions", "green onion"))
        assertTrue(IngredientMatcher.matches("Chicken Breasts", "chicken"))
        assertTrue(IngredientMatcher.matches("Roma Tomatoes", "tomato"))
        assertTrue(IngredientMatcher.matches("Ribeye Steak", "steak"))
        assertTrue(IngredientMatcher.matches("EVOO", "olive oil"))
        assertTrue(IngredientMatcher.matches("Riced Cauliflower", "cauliflower rice"))

        // False-positive guards
        assertFalse(IngredientMatcher.matches("chicken broth", "chicken"))
        assertFalse(IngredientMatcher.matches("peanut butter", "butter"))
        assertFalse(IngredientMatcher.matches("almond milk", "milk"))
        assertFalse(IngredientMatcher.matches("cauliflower rice", "rice"))
        assertFalse(IngredientMatcher.matches("olive oil", "olive"))
        assertFalse(IngredientMatcher.matches("garlic powder", "garlic"))
    }

    @Test
    fun reportsRealPantryMatchesAndMissingIngredientsWithNoFalseUsesPantryText() {
        val result = SuggestionEngine.suggest(
            SuggestionQuery(
                ketoStrict = true,
                cuisine = "American",
                pantry = listOf("unmatched_exotic_spice_xyz"),
                maxCookMinutes = 45
            )
        )
        assertTrue(result.picks.isNotEmpty())
        for (pick in result.picks) {
            assertTrue(pick.matchedPantryIngredients.isEmpty())
            assertTrue(pick.missingIngredients.isNotEmpty())
            assertFalse(
                "Must not claim pantry usage when 0 ingredients matched",
                pick.reasonSummary.contains("pantry", ignoreCase = true)
            )
        }
    }

    @Test
    fun zeroMatchExplainsConstraintsAndOffersExplicitAdjustments() {
        val result = SuggestionEngine.suggest(
            SuggestionQuery(
                ketoStrict = true,
                includeAdaptableKeto = false,
                cuisine = "Mexican",
                maxCookMinutes = 10
            )
        )
        assertTrue(result.picks.isEmpty())
        assertEquals(0, result.totalEligibleCount)
        assertFalse(result.poolExhausted)
        assertNotNull(result.explanation)
        assertTrue(result.adjustments.any { it.kind == ConstraintAdjustmentKind.INCREASE_COOK_TIME })
        assertTrue(result.adjustments.any { it.kind == ConstraintAdjustmentKind.ANY_CUISINE })
    }

    @Test
    fun rerollExcludesShownPicksWithoutMutatingConstraintsAndReportsExhaustion() {
        val baseQuery = SuggestionQuery(
            ketoStrict = true,
            includeAdaptableKeto = false,
            cuisine = "Mexican",
            maxCookMinutes = 40,
            travelLimitMiles = 7,
            limit = 2
        )
        val first = SuggestionEngine.suggest(baseQuery)
        assertEquals(2, first.picks.size)
        val seen = first.picks.map { it.recipe.id }.toMutableSet()

        val second = SuggestionEngine.suggest(baseQuery.copy(excludeRecipeIds = seen))
        assertTrue(second.picks.all { it.recipe.id !in seen })
        seen.addAll(second.picks.map { it.recipe.id })

        // Exhaust all remaining eligible Mexican strict keto recipes
        val exhausted = SuggestionEngine.suggest(baseQuery.copy(excludeRecipeIds = seen))
        assertTrue(exhausted.picks.isEmpty())
        assertTrue(exhausted.poolExhausted)
        assertTrue(exhausted.explanation!!.contains("7 mi"))
        assertTrue(exhausted.adjustments.any { it.kind == ConstraintAdjustmentKind.RESET_SHOWN_PICKS })
    }
}
