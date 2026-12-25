package com.pete.dinnerdecider.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pete.dinnerdecider.logic.DiningMode
import com.pete.dinnerdecider.logic.RestaurantLookupResult
import com.pete.dinnerdecider.logic.RestaurantOption
import com.pete.dinnerdecider.logic.ScoredRecipe
import com.pete.dinnerdecider.viewmodel.DinnerViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SuggestionsScreen(
    vm: DinnerViewModel,
    onOpenRecipe: (String) -> Unit,
    onEditPreferences: () -> Unit,
    onOpenShop: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by vm.preferences.collectAsState()
    val result by vm.suggestionResult.collectAsState()
    val favorites by vm.favorites.collectAsState()
    val shopPlanIds by vm.shoppingPlanRecipeIds.collectAsState()
    val excludedIds by vm.excludedRecipeIds.collectAsState()
    val liveResult by vm.liveRestaurantResult.collectAsState()
    val isSearching by vm.isSearchingRestaurants.collectAsState()
    var linkError by remember { mutableStateOf<String?>(null) }

    val favoriteRecipeIds = remember(favorites) {
        favorites.mapNotNull { it.recipeId }.toSet()
    }

    fun openExternalUrl(url: String) {
        linkError = null
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (t: Throwable) {
            linkError = "Could not open Maps or browser on this device."
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val ketoSummary = when {
                        !prefs.ketoStrict -> "Open to break keto"
                        prefs.includeAdaptableKeto -> "Strict keto (+ adaptable)"
                        else -> "Strict keto"
                    }
                    Text(
                        "${prefs.mode.label} · $ketoSummary · ${prefs.cuisine.ifBlank { "Any" }}",
                        style = MaterialTheme.typography.titleSmall
                    )
                    if (prefs.mode == DiningMode.COOKING) {
                        Text(
                            "Max cook time: ${prefs.maxCookMinutes} min · ${result.totalEligibleCount} eligible recipes",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        Text(
                            "Area: ${prefs.locationArea.ifBlank { "Not set" }} · Travel limit: up to ${prefs.travelLimitMiles} mi",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onEditPreferences) {
                            Text("Edit Preferences")
                        }
                        TextButton(onClick = onOpenShop) {
                            Text(if (shopPlanIds.isEmpty()) "Shop for Tonight" else "Shop List (${shopPlanIds.size})")
                        }
                    }
                }
            }
        }

        if (prefs.mode != DiningMode.COOKING) {
            item {
                Text(
                    if (prefs.mode == DiningMode.TAKEOUT) "Takeout options" else "Dining out options",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            item {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Search nearby in Google Maps",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            "Opens Maps for ${prefs.cuisine.ifBlank { "any" }} ${prefs.mode.label.lowercase()} near ${prefs.locationArea.ifBlank { "your area" }} (your travel limit: ${prefs.travelLimitMiles} mi). Verify current hours and menus in Maps.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(onClick = { openExternalUrl(vm.mapsSearchUrl()) }) {
                                Text("Open in Google Maps")
                            }
                            if (vm.hasLiveRestaurantLookup) {
                                OutlinedButton(
                                    enabled = !isSearching,
                                    onClick = { vm.searchLiveRestaurants() }
                                ) {
                                    Text(if (isSearching) "Searching..." else "Search Live Places")
                                }
                            }
                        }
                        if (isSearching) {
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                        }
                        linkError?.let {
                            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            val savedIdeas = vm.savedLocalRestaurantIdeas()
            if (savedIdeas.isNotEmpty()) {
                item {
                    Text("Saved local ideas", style = MaterialTheme.typography.titleSmall)
                }
                items(savedIdeas, key = { "saved_" + it.name }) { option ->
                    RestaurantOptionCard(option = option, onOpenMaps = { openExternalUrl(option.mapsUrl) })
                }
            }

            when (val lr = liveResult) {
                is RestaurantLookupResult.LiveVerified -> {
                    item {
                        Text("Live verified results", style = MaterialTheme.typography.titleSmall)
                    }
                    if (lr.places.isEmpty()) {
                        item {
                            Text(
                                "No live results found for that search. Try opening Google Maps above.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    } else {
                        items(lr.places, key = { "live_" + it.name + it.address }) { option ->
                            RestaurantOptionCard(option = option, onOpenMaps = { openExternalUrl(option.mapsUrl) })
                        }
                    }
                }
                is RestaurantLookupResult.Error -> {
                    item {
                        Text(lr.userMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
                is RestaurantLookupResult.Unavailable -> {
                    item {
                        Text(lr.userMessage, style = MaterialTheme.typography.bodySmall)
                    }
                }
                null -> Unit
            }

            item {
                HorizontalDivider()
                Spacer(Modifier.height(4.dp))
                Text("Or cook at home instead", style = MaterialTheme.typography.titleMedium)
            }
        }

        if (result.picks.isEmpty()) {
            item {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            if (result.poolExhausted) "All matching recipes shown" else "No recipes match right now",
                            style = MaterialTheme.typography.titleMedium
                        )
                        result.explanation?.let {
                            Text(it, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (result.adjustments.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                result.adjustments.forEach { adj ->
                                    Button(onClick = { vm.applyAdjustment(adj) }) {
                                        Text(adj.label)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            items(result.picks, key = { it.recipe.id }) { scored ->
                RecipePickCard(
                    scored = scored,
                    isFavorite = scored.recipe.id in favoriteRecipeIds,
                    inShopList = scored.recipe.id in shopPlanIds,
                    onClick = { onOpenRecipe(scored.recipe.id) },
                    onToggleFavorite = { scope.launch { vm.toggleFavorite(scored.recipe) } },
                    onToggleShop = { vm.toggleRecipeInShoppingPlan(scored.recipe.id) }
                )
            }

            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(onClick = { vm.reroll() }) {
                        Text("Reroll Picks")
                    }
                    if (excludedIds.isNotEmpty()) {
                        OutlinedButton(onClick = { vm.resetShownPicks() }) {
                            Text("Reset Shown")
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecipePickCard(
    scored: ScoredRecipe,
    isFavorite: Boolean,
    inShopList: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleShop: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(scored.recipe.title, style = MaterialTheme.typography.titleMedium)
            Text(
                "${scored.recipe.cuisine} · ${scored.recipe.cookTimeMinutes} min · Serves ${scored.recipe.servings} · ${scored.recipe.ketoSuitability.label} · Score ${scored.score}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(scored.recipe.summary, style = MaterialTheme.typography.bodyMedium)
            Text(
                scored.reasonSummary,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )

            if (scored.matchedPantryIngredients.isNotEmpty()) {
                Text(
                    "Matched in pantry — confirm qty (${scored.matchedPantryIngredients.size}): ${scored.matchedPantryIngredients.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (scored.missingIngredients.isNotEmpty()) {
                val preview = scored.missingIngredients.take(4).joinToString(", ")
                val more = if (scored.missingIngredients.size > 4) " +${scored.missingIngredients.size - 4} more" else ""
                Text(
                    "Missing (${scored.missingIngredients.size}): $preview$more",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    "All required ingredients matched in pantry (confirm quantities on hand).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = onClick) { Text("View Recipe") }
                OutlinedButton(onClick = onToggleShop) {
                    Text(if (inShopList) "In Shop List" else "Add to Shop")
                }
                OutlinedButton(onClick = onToggleFavorite) {
                    Text(if (isFavorite) "Saved Favorite" else "Save Favorite")
                }
            }
        }
    }
}

@Composable
private fun RestaurantOptionCard(
    option: RestaurantOption,
    onOpenMaps: () -> Unit
) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(option.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "${option.source.label}${if (option.address.isNotBlank()) " · " + option.address else ""}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            option.note?.let {
                Text(it, style = MaterialTheme.typography.bodySmall)
            }
            Row {
                OutlinedButton(onClick = onOpenMaps) {
                    Text("Open in Maps")
                }
            }
        }
    }
}
