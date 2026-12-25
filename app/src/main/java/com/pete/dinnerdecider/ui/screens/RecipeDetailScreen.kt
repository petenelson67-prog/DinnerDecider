package com.pete.dinnerdecider.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pete.dinnerdecider.logic.IngredientMatcher
import com.pete.dinnerdecider.viewmodel.DinnerViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecipeDetailScreen(
    vm: DinnerViewModel,
    recipeId: String?,
    onBack: () -> Unit,
    onOpenShop: () -> Unit = {}
) {
    val recipe = remember(recipeId) { vm.findRecipeById(recipeId) }
    val pantry by vm.pantry.collectAsState()
    val favorites by vm.favorites.collectAsState()
    val shopPlanIds by vm.shoppingPlanRecipeIds.collectAsState()
    val scope = rememberCoroutineScope()

    if (recipe == null) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Recipe not found", style = MaterialTheme.typography.titleLarge)
            Text("This saved item does not have a structured recipe in the offline catalog.")
            Button(onClick = onBack) { Text("Back") }
        }
        return
    }

    val isFavorite = favorites.any { it.recipeId == recipe.id }
    val inShopList = recipe.id in shopPlanIds
    val (matched, missing) = remember(pantry, recipe) {
        IngredientMatcher.matchRecipeIngredients(pantry.map { it.name }, recipe.ingredients)
    }
    val matchedKeys = remember(matched) { matched.map { it.matchKey }.toSet() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(recipe.title, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "${recipe.cuisine} · ${recipe.cookTimeMinutes} min · Serves ${recipe.servings}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(recipe.ketoSuitability.label, style = MaterialTheme.typography.titleSmall)
                    Text(recipe.ketoNote, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = { vm.toggleRecipeInShoppingPlan(recipe.id) }) {
                    Text(if (inShopList) "In Shop List ✓" else "Add to Shop List")
                }
                if (inShopList) {
                    OutlinedButton(onClick = onOpenShop) {
                        Text("Open Shop List")
                    }
                }
                OutlinedButton(onClick = { scope.launch { vm.toggleFavorite(recipe) } }) {
                    Text(if (isFavorite) "Saved Favorite" else "Save Favorite")
                }
                OutlinedButton(onClick = onBack) {
                    Text("Back")
                }
            }
        }

        item {
            val matchLine = if (matched.isEmpty()) {
                "Pantry check: 0 ingredients matched · ${missing.count { !it.optional }} needed"
            } else {
                "Pantry check (Serves ${recipe.servings}): ${matched.size} matched in pantry (confirm quantities) · ${missing.count { !it.optional }} needed"
            }
            Text("Ingredients", style = MaterialTheme.typography.titleMedium)
            Text(matchLine, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        itemsIndexed(recipe.ingredients) { _, ing ->
            val inPantry = ing.matchKey in matchedKeys
            ElevatedCard(Modifier.fillMaxWidth()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(ing.name, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            ing.quantity + if (ing.optional) " (optional)" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = if (inPantry) "In pantry (confirm qty)" else if (ing.optional) "Optional" else "Need",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (inPantry) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text("Preparation Steps", style = MaterialTheme.typography.titleMedium)
        }

        itemsIndexed(recipe.prepSteps) { index, step ->
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("Step ${index + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(2.dp))
                    Text(step, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}
