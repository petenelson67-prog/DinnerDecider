package com.pete.dinnerdecider.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pete.dinnerdecider.logic.DiningMode
import com.pete.dinnerdecider.logic.RecipeCatalog
import com.pete.dinnerdecider.viewmodel.DinnerViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WizardScreen(
    vm: DinnerViewModel,
    goPantry: () -> Unit,
    goPhoto: () -> Unit,
    goBackup: () -> Unit,
    onDone: () -> Unit
) {
    val prefs by vm.preferences.collectAsState()
    val pantry by vm.pantry.collectAsState()
    var editing by rememberSaveable(prefs.hasConfigured) { mutableStateOf(!prefs.hasConfigured) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (prefs.hasConfigured && !editing) {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Saved dinner preferences", style = MaterialTheme.typography.titleMedium)
                    Text("Mode: ${prefs.mode.label}", style = MaterialTheme.typography.bodyMedium)
                    val ketoLabel = when {
                        !prefs.ketoStrict -> "Open to break keto"
                        prefs.includeAdaptableKeto -> "Strict keto (+ adaptable)"
                        else -> "Strict keto only"
                    }
                    Text("Diet: $ketoLabel", style = MaterialTheme.typography.bodyMedium)
                    Text("Cuisine: ${prefs.cuisine.ifBlank { "Any" }}", style = MaterialTheme.typography.bodyMedium)
                    if (prefs.mode == DiningMode.COOKING) {
                        Text("Max cook time: ${prefs.maxCookMinutes} min", style = MaterialTheme.typography.bodyMedium)
                        Text("Pantry items saved: ${pantry.size}", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Text("Area: ${prefs.locationArea.ifBlank { "Not set" }}", style = MaterialTheme.typography.bodyMedium)
                        Text("Travel limit: up to ${prefs.travelLimitMiles} mi", style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(onClick = onDone) { Text("See Dinner Picks") }
                        OutlinedButton(onClick = { editing = true }) { Text("Change Preferences") }
                    }
                }
            }
        } else {
            Text("How do you want to eat tonight?", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DiningMode.values().forEach { mode ->
                    FilterChip(
                        selected = prefs.mode == mode,
                        onClick = { vm.setMode(mode) },
                        label = { Text(mode.label) }
                    )
                }
            }

            Text("Diet preference", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = prefs.ketoStrict,
                    onClick = { vm.setKetoStrict(true) },
                    label = { Text("Strict keto") }
                )
                FilterChip(
                    selected = !prefs.ketoStrict,
                    onClick = { vm.setKetoStrict(false) },
                    label = { Text("Open to break") }
                )
            }

            if (prefs.ketoStrict && prefs.mode == DiningMode.COOKING) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = prefs.includeAdaptableKeto,
                        onCheckedChange = { vm.setIncludeAdaptableKeto(it) }
                    )
                    Text(
                        "Include adaptable recipes (with simple keto swap notes)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Text("Cuisine preference", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RecipeCatalog.availableCuisines.forEach { option ->
                    FilterChip(
                        selected = prefs.cuisine.equals(option, ignoreCase = true),
                        onClick = { vm.setCuisine(option) },
                        label = { Text(option) }
                    )
                }
            }
            OutlinedTextField(
                value = prefs.cuisine,
                onValueChange = { vm.setCuisine(it) },
                label = { Text("Or type a cuisine (e.g., Mexican, Any)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (prefs.mode == DiningMode.COOKING) {
                Text(
                    "Max cook time: ${prefs.maxCookMinutes} min",
                    style = MaterialTheme.typography.titleMedium
                )
                Slider(
                    value = prefs.maxCookMinutes.toFloat(),
                    onValueChange = { vm.setMaxCookMinutes(it.toInt()) },
                    valueRange = 10f..90f
                )
            } else {
                Text("Location & travel limit", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = prefs.locationArea,
                    onValueChange = { vm.setLocationArea(it) },
                    label = { Text("City, neighborhood, or ZIP") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Travel limit: up to ${prefs.travelLimitMiles} miles",
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = prefs.travelLimitMiles.toFloat(),
                    onValueChange = { vm.setTravelLimitMiles(it.toInt()) },
                    valueRange = 1f..25f
                )
            }

            Button(
                onClick = {
                    editing = false
                    onDone()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("See Dinner Picks")
            }
        }

        Text("Quick tools", style = MaterialTheme.typography.titleMedium)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = goPantry) { Text("Edit Pantry (${pantry.size})") }
            OutlinedButton(onClick = goPhoto) { Text("Scan Photo") }
            OutlinedButton(onClick = goBackup) { Text("Backup / Restore") }
        }

        Spacer(Modifier.height(16.dp))
    }
}
