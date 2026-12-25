package com.pete.dinnerdecider.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pete.dinnerdecider.viewmodel.DinnerViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FavoritesScreen(
    vm: DinnerViewModel,
    onOpenRecipe: (String) -> Unit
) {
    val favorites by vm.favorites.collectAsState()
    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Saved favorites (${favorites.size})", style = MaterialTheme.typography.titleMedium)
        }

        if (favorites.isEmpty()) {
            item {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("No favorites saved yet.", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Tap 'Save Favorite' on any pick or recipe detail screen to keep meals here.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        } else {
            items(favorites, key = { it.id }) { fav ->
                val recipe = vm.findRecipeById(fav.recipeId)
                ElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .let { mod ->
                            if (recipe != null) mod.clickable { onOpenRecipe(recipe.id) } else mod
                        }
                ) {
                    Column(
                        Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(fav.title, style = MaterialTheme.typography.titleMedium)
                        val detailLine = if (recipe != null) {
                            "${recipe.cuisine} · ${recipe.cookTimeMinutes} min · ${recipe.ketoSuitability.label}"
                        } else {
                            "${fav.cuisine} · Saved title (no offline recipe details linked)"
                        }
                        Text(
                            detailLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (recipe != null) {
                                Button(onClick = { onOpenRecipe(recipe.id) }) { Text("Open Recipe") }
                            }
                            OutlinedButton(onClick = { scope.launch { vm.removeFavorite(fav) } }) {
                                Text("Remove")
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}
