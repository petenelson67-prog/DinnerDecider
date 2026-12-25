package com.pete.dinnerdecider.logic

import com.pete.dinnerdecider.grocery.OfferIngredientMatcher
import com.pete.dinnerdecider.grocery.StoreOffer
import java.util.Locale

data class SuggestionQuery(
    val mode: DiningMode = DiningMode.COOKING,
    val ketoStrict: Boolean = true,
    val includeAdaptableKeto: Boolean = false,
    val cuisine: String? = null,
    val pantry: List<String> = emptyList(),
    val maxCookMinutes: Int = 35,
    val travelLimitMiles: Int = 5,
    val locationArea: String = "Treasure Island, FL",
    val excludeRecipeIds: Set<String> = emptySet(),
    val limit: Int = 5,
    val validStoreOffers: List<StoreOffer> = emptyList()
)

data class ScoredRecipe(
    val recipe: Recipe,
    val score: Int,
    val matchedPantryIngredients: List<String>,
    val missingIngredients: List<String>,
    val reasonSummary: String,
    val matchedMissingOfferCount: Int = 0,
    val partialCheckoutEstimateDollars: Double? = null
)

enum class ConstraintAdjustmentKind {
    INCREASE_COOK_TIME,
    INCLUDE_ADAPTABLE_KETO,
    RELAX_STRICT_KETO,
    ANY_CUISINE,
    RESET_SHOWN_PICKS
}

data class ConstraintAdjustment(
    val kind: ConstraintAdjustmentKind,
    val label: String,
    val newMaxCookMinutes: Int? = null
)

data class SuggestionResult(
    val picks: List<ScoredRecipe>,
    val totalEligibleCount: Int,
    val poolExhausted: Boolean,
    val explanation: String?,
    val adjustments: List<ConstraintAdjustment>
)

object SuggestionEngine {
    fun suggest(
        q: SuggestionQuery,
        catalog: List<Recipe> = RecipeCatalog.all
    ): SuggestionResult {
        val normalizedCuisine = q.cuisine?.trim()?.takeIf { it.isNotEmpty() && !it.equals("Any", ignoreCase = true) }

        val eligible = catalog.filter { recipe ->
            KetoRules.isEligible(recipe.ketoSuitability, q.ketoStrict, q.includeAdaptableKeto) &&
                recipe.cookTimeMinutes <= q.maxCookMinutes &&
                matchesCuisine(recipe, normalizedCuisine)
        }

        if (eligible.isEmpty()) {
            val (explanation, adjustments) = diagnoseZeroMatches(q, normalizedCuisine, catalog)
            return SuggestionResult(
                picks = emptyList(),
                totalEligibleCount = 0,
                poolExhausted = false,
                explanation = explanation,
                adjustments = adjustments
            )
        }

        val unseen = eligible.filter { it.id !in q.excludeRecipeIds }
        if (unseen.isEmpty()) {
            val adjustments = mutableListOf(
                ConstraintAdjustment(
                    kind = ConstraintAdjustmentKind.RESET_SHOWN_PICKS,
                    label = "Show all ${eligible.size} matching recipes again"
                )
            )
            if (q.ketoStrict && !q.includeAdaptableKeto) {
                adjustments.add(
                    ConstraintAdjustment(
                        kind = ConstraintAdjustmentKind.INCLUDE_ADAPTABLE_KETO,
                        label = "Include adaptable keto recipes"
                    )
                )
            }
            if (normalizedCuisine != null) {
                adjustments.add(
                    ConstraintAdjustment(
                        kind = ConstraintAdjustmentKind.ANY_CUISINE,
                        label = "Switch cuisine to Any"
                    )
                )
            }
            if (q.maxCookMinutes < 45) {
                adjustments.add(
                    ConstraintAdjustment(
                        kind = ConstraintAdjustmentKind.INCREASE_COOK_TIME,
                        label = "Allow up to 45 min",
                        newMaxCookMinutes = 45
                    )
                )
            }
            return SuggestionResult(
                picks = emptyList(),
                totalEligibleCount = eligible.size,
                poolExhausted = true,
                explanation = "You have seen all ${eligible.size} recipes that match your current filters. Your travel limit (${q.travelLimitMiles} mi) and other filters were kept unchanged.",
                adjustments = adjustments
            )
        }

        val scored = unseen.map { recipe -> scoreRecipe(recipe, q, normalizedCuisine) }
            .sortedWith(
                compareByDescending<ScoredRecipe> { it.score }
                    .thenBy { it.missingIngredients.size }
                    .thenByDescending { it.matchedPantryIngredients.size }
                    .thenBy { it.recipe.cookTimeMinutes }
                    .thenBy { it.recipe.id }
            )
            .take(q.limit)

        return SuggestionResult(
            picks = scored,
            totalEligibleCount = eligible.size,
            poolExhausted = false,
            explanation = null,
            adjustments = emptyList()
        )
    }

    private fun matchesCuisine(recipe: Recipe, normalizedCuisine: String?): Boolean {
        if (normalizedCuisine == null) return true
        return recipe.cuisine.equals(normalizedCuisine, ignoreCase = true) ||
            recipe.cuisine.contains(normalizedCuisine, ignoreCase = true) ||
            recipe.tags.any { it.equals(normalizedCuisine, ignoreCase = true) }
    }

    /**
     * Practical dinner ranking:
     * 1. Confirmed pantry coverage & fewer missing purchases needed (dominant)
     * 2. Cuisine preference, prep time fit, keto suitability
     * 3. Modest bonus (capped at +6) ONLY when verified current offers match missing required items.
     *    A sale NEVER automatically outranks a meal with better pantry coverage or fewer missing buys.
     */
    private fun scoreRecipe(
        recipe: Recipe,
        q: SuggestionQuery,
        normalizedCuisine: String?
    ): ScoredRecipe {
        val (matched, missing) = IngredientMatcher.matchRecipeIngredients(q.pantry, recipe.ingredients)
        val required = recipe.ingredients.filter { !it.optional }
        val requiredTotal = required.size.coerceAtLeast(1)
        val matchedRequiredCount = matched.count { !it.optional }
        val missingRequired = missing.filter { !it.optional }
        val missingRequiredCount = missingRequired.size

        var score = 20 // Base score for meeting all constraints
        score += (matchedRequiredCount * 45) / requiredTotal
        score += matchedRequiredCount * 10
        score -= missingRequiredCount * 8
        if (missingRequiredCount == 0) {
            score += 18
        }

        if (normalizedCuisine != null && matchesCuisine(recipe, normalizedCuisine)) {
            score += 22
        }
        if (recipe.cookTimeMinutes <= 25) {
            score += 10
        } else if (recipe.cookTimeMinutes <= q.maxCookMinutes - 10) {
            score += 5
        }
        if (q.ketoStrict && recipe.ketoSuitability == KetoSuitability.STRICT_KETO) {
            score += 8
        }

        // Modest verified-offer bonus on missing required items ONLY (capped at +6)
        var matchedOfferCount = 0
        var checkoutSum = 0.0
        var hasCheckout = false
        if (q.validStoreOffers.isNotEmpty() && missingRequired.isNotEmpty()) {
            for (ing in missingRequired) {
                val m = OfferIngredientMatcher.findBestOfferForIngredient(ing, q.validStoreOffers)
                if (m != null) {
                    matchedOfferCount++
                    m.pricing.checkoutCostDollars?.let {
                        checkoutSum += it
                        hasCheckout = true
                    }
                }
            }
            if (matchedOfferCount > 0) {
                score += (matchedOfferCount * 2).coerceAtMost(6)
            }
        }

        val matchedNames = matched.map { it.name }
        val missingNames = missingRequired.map { it.name }

        val parts = mutableListOf<String>()
        if (matchedRequiredCount > 0) parts.add("$matchedRequiredCount/$requiredTotal in pantry")
        if (missingRequiredCount == 0) {
            parts.add("0 to buy")
        } else {
            parts.add("$missingRequiredCount to buy")
        }
        parts.add("${recipe.cookTimeMinutes} min")
        parts.add(recipe.ketoSuitability.label)
        if (matchedOfferCount > 0) {
            val est = if (hasCheckout) " (~$" + String.format(Locale.US, "%.2f", checkoutSum) + " partial)" else ""
            parts.add("$matchedOfferCount on ad$est")
        }

        return ScoredRecipe(
            recipe = recipe,
            score = score,
            matchedPantryIngredients = matchedNames,
            missingIngredients = missingNames,
            reasonSummary = parts.joinToString(" · "),
            matchedMissingOfferCount = matchedOfferCount,
            partialCheckoutEstimateDollars = if (hasCheckout) checkoutSum else null
        )
    }

    private fun diagnoseZeroMatches(
        q: SuggestionQuery,
        normalizedCuisine: String?,
        catalog: List<Recipe>
    ): Pair<String, List<ConstraintAdjustment>> {
        val adjustments = mutableListOf<ConstraintAdjustment>()
        val reasons = mutableListOf<String>()

        val byKeto = catalog.filter { KetoRules.isEligible(it.ketoSuitability, q.ketoStrict, q.includeAdaptableKeto) }
        val byKetoAndCuisine = byKeto.filter { matchesCuisine(it, normalizedCuisine) }

        if (q.ketoStrict && !q.includeAdaptableKeto) {
            val withAdaptable = catalog.filter {
                KetoRules.isEligible(it.ketoSuitability, true, true) &&
                    it.cookTimeMinutes <= q.maxCookMinutes &&
                    matchesCuisine(it, normalizedCuisine)
            }
            if (withAdaptable.isNotEmpty()) {
                reasons.add("strict keto excludes adaptable recipes")
                adjustments.add(
                    ConstraintAdjustment(
                        kind = ConstraintAdjustmentKind.INCLUDE_ADAPTABLE_KETO,
                        label = "Include adaptable keto (+${withAdaptable.size})"
                    )
                )
            }
        }

        if (byKetoAndCuisine.isNotEmpty()) {
            val minTime = byKetoAndCuisine.minOf { it.cookTimeMinutes }
            val targetTime = maxOf(minTime, minOf(45, q.maxCookMinutes + 15))
            reasons.add("max cook time (${q.maxCookMinutes} min) is shorter than the quickest matching recipe ($minTime min)")
            adjustments.add(
                ConstraintAdjustment(
                    kind = ConstraintAdjustmentKind.INCREASE_COOK_TIME,
                    label = "Allow up to $targetTime min",
                    newMaxCookMinutes = targetTime
                )
            )
        }

        if (normalizedCuisine != null) {
            val anyCuisineCount = byKeto.count { it.cookTimeMinutes <= q.maxCookMinutes }
            if (anyCuisineCount > 0) {
                reasons.add("cuisine filter \"$normalizedCuisine\" has no matches under your other filters")
                adjustments.add(
                    ConstraintAdjustment(
                        kind = ConstraintAdjustmentKind.ANY_CUISINE,
                        label = "Any cuisine ($anyCuisineCount available)"
                    )
                )
            } else {
                adjustments.add(
                    ConstraintAdjustment(
                        kind = ConstraintAdjustmentKind.ANY_CUISINE,
                        label = "Any cuisine"
                    )
                )
            }
        }

        if (q.ketoStrict) {
            val nonKetoCount = catalog.count { it.cookTimeMinutes <= q.maxCookMinutes && matchesCuisine(it, normalizedCuisine) }
            if (nonKetoCount > 0) {
                reasons.add("strict keto excludes non-keto dishes")
                adjustments.add(
                    ConstraintAdjustment(
                        kind = ConstraintAdjustmentKind.RELAX_STRICT_KETO,
                        label = "Open to break keto ($nonKetoCount available)"
                    )
                )
            }
        }

        if (adjustments.isEmpty()) {
            adjustments.add(
                ConstraintAdjustment(
                    kind = ConstraintAdjustmentKind.INCREASE_COOK_TIME,
                    label = "Allow up to 45 min",
                    newMaxCookMinutes = 45
                )
            )
            if (normalizedCuisine != null) {
                adjustments.add(
                    ConstraintAdjustment(
                        kind = ConstraintAdjustmentKind.ANY_CUISINE,
                        label = "Any cuisine"
                    )
                )
            }
        }

        val summary = if (reasons.isEmpty()) {
            "No offline recipes match your current combination of filters."
        } else {
            "No recipes match your current filters because ${reasons.joinToString("; ")}."
        }
        return summary to adjustments
    }
}
