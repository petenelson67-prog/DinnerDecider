package com.pete.dinnerdecider.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pete.dinnerdecider.viewmodel.DinnerViewModel

@Composable
fun WizardScreen(
    vm: DinnerViewModel,
    goPantry: () -> Unit,
    goPhoto: () -> Unit,
    onDone: () -> Unit
) {
    val ketoStrict by vm.ketoStrictFlow.collectAsState()
    val cuisine by vm.cuisineFlow.collectAsState()
    val maxCookMinutes by vm.maxCookMinutesFlow.collectAsState()
    val travelWillingness by vm.travelWillingnessFlow.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Tonight: Stay strict keto?", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilterChip(
                selected = ketoStrict,
                onClick = { vm.setKetoStrict(true) },
                label = { Text("Strict") }
            )
            FilterChip(
                selected = !ketoStrict,
                onClick = { vm.setKetoStrict(false) },
                label = { Text("Open to break") }
            )
        }

        Text("Cuisine preference", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = cuisine,
            onValueChange = vm::setCuisine,
            label = { Text("Cuisine (e.g., Mexican)") }
        )

        Text("Max cook time: $maxCookMinutes min")
        Slider(
            value = maxCookMinutes.toFloat(),
            onValueChange = { vm.setMaxCookMinutes(it.toInt()) },
            valueRange = 10f..90f
        )

        Text("Travel willingness: $travelWillingness/10")
        Slider(
            value = travelWillingness.toFloat(),
            onValueChange = { vm.setTravelWillingness(it.toInt()) },
            valueRange = 1f..10f
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(onClick = goPantry) { Text("Edit Pantry") }
            Button(onClick = goPhoto) { Text("Scan Photo") }
            Spacer(Modifier.weight(1f))
            Button(onClick = onDone) { Text("See suggestions") }
        }
    }
}
