package com.pete.dinnerdecider.grocery

import com.pete.dinnerdecider.logic.IngredientMatcher
import com.pete.dinnerdecider.logic.Recipe
import com.pete.dinnerdecider.logic.RecipeIngredient

data class ShoppingItem(
    val canonicalKey: String,
    val displayName: String,
    val neededQuantities: List<String>,
    val fromRecipes: List<String>,
    val optionalOnly: Boolean,
    val inConfirmedPantry: Boolean,
    val matchedOffer: MatchedOffer?
)

data class ConsolidatedShoppingList(
    val selectedRecipes: List<Recipe>,
    val store: PreferredStore,
    val shoppingDate: ShopDate,
    val inConfirmedPantry: List<ShoppingItem>,
    val needToBuy: List<ShoppingItem>,
    val pricedBuyCount: Int,
    val totalBuyCount: Int,
    val isPartialPricing: Boolean,
    val estimatedCheckoutTotal: Double?,
    val estimatedRecipeUseTotal: Double?,
    val recipeUsePricedCount: Int
)

object ShoppingListBuilder {
    fun build(
        recipes: List<Recipe>,
        confirmedPantryNames: List<String>,
        store: PreferredStore,
        shoppingDate: ShopDate,
        validOffersForDate: List<StoreOffer>
    ): ConsolidatedShoppingList {
        val normalizedPantry = confirmedPantryNames
            .map { IngredientMatcher.normalize(it) }
            .filter { it.isNotEmpty() }
            .toSet()

        // Group ingredients across all selected recipes by canonical key
        class Acc(
            val key: String,
            val sampleIngredient: RecipeIngredient,
            val quantities: MutableList<String> = mutableListOf(),
            val recipeTitles: MutableSet<String> = linkedSetOf(),
            var anyRequired: Boolean = false
        )

        val grouped = linkedMapOf<String, Acc>()
        for (recipe in recipes) {
            for (ing in recipe.ingredients) {
                val key = IngredientMatcher.normalize(ing.matchKey)
                if (key.isEmpty()) continue
                val acc = grouped.getOrPut(key) { Acc(key, ing) }
                acc.quantities.add("${ing.quantity} (${recipe.title})")
                acc.recipeTitles.add(recipe.title)
                if (!ing.optional) acc.anyRequired = true
            }
        }

        val inPantry = mutableListOf<ShoppingItem>()
        val toBuy = mutableListOf<ShoppingItem>()

        for (acc in grouped.values) {
            val hasIt = acc.key in normalizedPantry
            if (hasIt) {
                inPantry.add(
                    ShoppingItem(
                        canonicalKey = acc.key,
                        displayName = acc.sampleIngredient.name,
                        neededQuantities = acc.quantities,
                        fromRecipes = acc.recipeTitles.toList(),
                        optionalOnly = !acc.anyRequired,
                        inConfirmedPantry = true,
                        matchedOffer = null
                    )
                )
            } else {
                val matched = OfferIngredientMatcher.findBestOfferForIngredient(
                    ingredient = acc.sampleIngredient,
                    validOffers = validOffersForDate
                )
                toBuy.add(
                    ShoppingItem(
                        canonicalKey = acc.key,
                        displayName = acc.sampleIngredient.name,
                        neededQuantities = acc.quantities,
                        fromRecipes = acc.recipeTitles.toList(),
                        optionalOnly = !acc.anyRequired,
                        inConfirmedPantry = false,
                        matchedOffer = matched
                    )
                )
            }
        }

        val requiredBuyItems = toBuy.filter { !it.optionalOnly }
        val pricedCheckoutItems = requiredBuyItems.mapNotNull { it.matchedOffer?.pricing?.checkoutCostDollars }
        val pricedRecipeUseItems = requiredBuyItems.mapNotNull { it.matchedOffer?.pricing?.recipeUseCostDollars }

        val totalBuyCount = requiredBuyItems.size
        val pricedBuyCount = pricedCheckoutItems.size

        return ConsolidatedShoppingList(
            selectedRecipes = recipes,
            store = store,
            shoppingDate = shoppingDate,
            inConfirmedPantry = inPantry,
            needToBuy = toBuy,
            pricedBuyCount = pricedBuyCount,
            totalBuyCount = totalBuyCount,
            isPartialPricing = pricedBuyCount < totalBuyCount,
            estimatedCheckoutTotal = if (pricedCheckoutItems.isNotEmpty()) pricedCheckoutItems.sum() else null,
            estimatedRecipeUseTotal = if (pricedRecipeUseItems.isNotEmpty()) pricedRecipeUseItems.sum() else null,
            recipeUsePricedCount = pricedRecipeUseItems.size
        )
    }
}
