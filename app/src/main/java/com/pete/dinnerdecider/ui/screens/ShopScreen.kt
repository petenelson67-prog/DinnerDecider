package com.pete.dinnerdecider.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pete.dinnerdecider.grocery.KnownStores
import com.pete.dinnerdecider.grocery.ShopDate
import com.pete.dinnerdecider.grocery.ShoppingItem
import com.pete.dinnerdecider.grocery.StoreChain
import com.pete.dinnerdecider.grocery.StoreOffersLoadResult
import com.pete.dinnerdecider.viewmodel.DinnerViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShopScreen(
    vm: DinnerViewModel,
    onOpenPicks: () -> Unit,
    onOpenRecipe: (String) -> Unit
) {
    val context = LocalContext.current
    val store by vm.preferredStore.collectAsState()
    val shopDate by vm.selectedShopDate.collectAsState()
    val offersState by vm.storeOffersState.collectAsState()
    val isLoading by vm.isLoadingOffers.collectAsState()
    val shoppingList by vm.consolidatedShoppingList.collectAsState()
    val suggestions by vm.suggestionResult.collectAsState()

    var showStorePicker by remember { mutableStateOf(false) }
    var customStoreInput by remember { mutableStateOf("") }
    var customStoreError by remember { mutableStateOf<String?>(null) }
    var linkError by remember { mutableStateOf<String?>(null) }

    val today = remember { ShopDate.today() }
    val dateOptions = remember(today) {
        (0..6).map { offset -> today.plusDays(offset) }
    }

    LaunchedEffect(Unit) {
        if (offersState == null) {
            vm.refreshStoreOffers(forceRefresh = false)
        }
    }

    fun openExternalUrl(url: String) {
        linkError = null
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Throwable) {
            linkError = "Could not open browser on this device."
        }
    }

    fun formatTimestamp(epochMillis: Long): String {
        val fmt = SimpleDateFormat("MMM d, h:mm a", Locale.US)
        return fmt.format(Date(epochMillis))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Preferred Store Card
        item {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Preferred Store", style = MaterialTheme.typography.titleMedium)
                    Text(store.displayName, style = MaterialTheme.typography.titleSmall)
                    Text(
                        store.area,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = { showStorePicker = !showStorePicker }) {
                            Text(if (showStorePicker) "Hide Stores" else "Change Store")
                        }
                        if (store.chain == StoreChain.PUBLIX) {
                            Button(
                                onClick = { vm.refreshStoreOffers(forceRefresh = true) },
                                enabled = !isLoading
                            ) {
                                Text(if (isLoading) "Checking..." else "Refresh Weekly Ad")
                            }
                        }
                        TextButton(onClick = { openExternalUrl(store.officialUrl) }) {
                            Text("Official Site")
                        }
                    }

                    if (showStorePicker) {
                        HorizontalDivider()
                        Text("Parrish / Ellenton Publix Stores", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            KnownStores.allPresets.forEach { preset ->
                                val selected = preset.chain == store.chain && preset.storeNumber == store.storeNumber
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        vm.selectPreferredStore(preset)
                                        showStorePicker = false
                                    },
                                    label = { Text(preset.displayName) }
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Or enter any Publix store number", style = MaterialTheme.typography.labelMedium)
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customStoreInput,
                                onValueChange = {
                                    customStoreInput = it
                                    customStoreError = null
                                },
                                label = { Text("Store # (e.g. 1305)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = {
                                if (vm.selectCustomPublixStore(customStoreInput)) {
                                    customStoreInput = ""
                                    customStoreError = null
                                    showStorePicker = false
                                } else {
                                    customStoreError = "Enter a valid 1-5 digit Publix store number."
                                }
                            }) {
                                Text("Save")
                            }
                        }
                        customStoreError?.let {
                            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // 2. Shopping Date Selector (Tonight vs Future Date)
        item {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val modeHeading = if (shopDate == today) {
                        "Shopping Date: Shop for Tonight (${shopDate.toIso()})"
                    } else {
                        "Shopping Date: Future Trip (${shopDate.toIso()})"
                    }
                    Text(modeHeading, style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Only offers valid on the selected local date are matched. Future ads never appear under Tonight, and expired cached ads are excluded.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        dateOptions.forEachIndexed { idx, d ->
                            val label = when (idx) {
                                0 -> "Tonight (${d.month}/${d.day})"
                                1 -> "Tomorrow (${d.month}/${d.day})"
                                else -> "${d.month}/${d.day}"
                            }
                            FilterChip(
                                selected = shopDate == d,
                                onClick = { vm.selectShopDate(d) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        // 3. Offers Status & Freshness Card
        item {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isLoading) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                    when (val state = offersState) {
                        is StoreOffersLoadResult.Fresh -> {
                            Text(
                                "${state.validOffers.size} valid offers on ${shopDate.toIso()}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (state.upcomingOfferCount > 0) {
                                Text(
                                    "${state.upcomingOfferCount} upcoming future offers hidden (select a future shopping date to view).",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Text(
                                "Checked ${formatTimestamp(state.fetchedAtMillis)} · Advertised sale — live stock not verified.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(onClick = { openExternalUrl(state.sourceUrl) }) {
                                Text("Source: Publix Weekly Ad")
                            }
                        }
                        is StoreOffersLoadResult.CachedOffline -> {
                            Text(
                                "${state.validOffers.size} cached valid offers on ${shopDate.toIso()} (Offline)",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                "Cached from ${formatTimestamp(state.fetchedAtMillis)} — offline fallback. Expired offers are excluded. Advertised sale — live stock not verified.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                state.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        is StoreOffersLoadResult.Unavailable -> {
                            Text("Store Feed Status (Provisional)", style = MaterialTheme.typography.titleSmall)
                            Text(state.message, style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { openExternalUrl(state.officialUrl) }) {
                                Text("Open ${state.store.displayName} Official Website")
                            }
                        }
                        is StoreOffersLoadResult.Error -> {
                            Text("Weekly Ad Unavailable", style = MaterialTheme.typography.titleSmall)
                            Text(
                                state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                "Offline dinner suggestions and your confirmed pantry still work normally.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        null -> {
                            Text("Loading store offers...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    linkError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // 4. Consolidated Shopping List Header & Selected Dinners
        item {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Consolidated Shopping List", style = MaterialTheme.typography.titleMedium)
                    if (shoppingList.selectedRecipes.isEmpty()) {
                        Text(
                            "No dinners added yet. Pick one or more dinners from Picks (or add your top pick below) to build a pantry-aware shopping list with current store offers.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(onClick = onOpenPicks) {
                                Text("Browse Tonight's Picks")
                            }
                            val topPick = suggestions.picks.firstOrNull()
                            if (topPick != null) {
                                OutlinedButton(onClick = { vm.toggleRecipeInShoppingPlan(topPick.recipe.id) }) {
                                    Text("Add Top Pick: ${topPick.recipe.title}")
                                }
                            }
                        }
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            shoppingList.selectedRecipes.forEach { r ->
                                FilterChip(
                                    selected = true,
                                    onClick = { vm.toggleRecipeInShoppingPlan(r.id) },
                                    label = { Text("${r.title} (Serves ${r.servings}) ✕") }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = onOpenPicks) { Text("Add More Dinners") }
                            TextButton(onClick = { vm.clearShoppingPlan() }) { Text("Clear List") }
                        }

                        HorizontalDivider()

                        // Coverage & 3-concept Pricing Summary
                        val covText = when {
                            shoppingList.totalBuyCount == 0 ->
                                "All required ingredients matched in your confirmed pantry — confirm you have enough quantity on hand."
                            shoppingList.isPartialPricing ->
                                "Partial pricing: ${shoppingList.pricedBuyCount} of ${shoppingList.totalBuyCount} buy items matched to current ads"
                            else ->
                                "Full ad coverage: ${shoppingList.pricedBuyCount} of ${shoppingList.totalBuyCount} buy items matched"
                        }
                        Text(covText, style = MaterialTheme.typography.titleSmall)

                        shoppingList.estimatedCheckoutTotal?.let { checkout ->
                            val label = if (shoppingList.isPartialPricing) "Partial checkout estimate" else "Estimated checkout cost"
                            Text(
                                "$label: ~$" + String.format(Locale.US, "%.2f", checkout) +
                                    " (required purchases for full recipe servings across ${shoppingList.pricedBuyCount} matched item(s); unpriced items excluded)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        shoppingList.estimatedRecipeUseTotal?.let { recipeUse ->
                            Text(
                                "Estimated recipe-use cost (where units match): ~$" +
                                    String.format(Locale.US, "%.2f", recipeUse),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 5. Need to Buy section
        if (shoppingList.needToBuy.isNotEmpty()) {
            item {
                Text(
                    "Need to Buy (${shoppingList.needToBuy.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            items(shoppingList.needToBuy, key = { "buy_" + it.canonicalKey }) { line ->
                ShoppingBuyCard(
                    line = line,
                    storeName = store.displayName,
                    onOpenSource = { url -> openExternalUrl(url) }
                )
            }
        }

        // 6. Already in Confirmed Pantry section
        if (shoppingList.inConfirmedPantry.isNotEmpty()) {
            item {
                Text(
                    "Matched in Your Confirmed Pantry — Confirm Quantities (${shoppingList.inConfirmedPantry.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            items(shoppingList.inConfirmedPantry, key = { "pantry_" + it.canonicalKey }) { line ->
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            "${line.displayName} (${line.neededQuantities.joinToString(" + ")})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "For: ${line.fromRecipes.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun ShoppingBuyCard(
    line: ShoppingItem,
    storeName: String,
    onOpenSource: (String) -> Unit
) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                "${line.displayName} — ${line.neededQuantities.joinToString(" + ")}",
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                "For: ${line.fromRecipes.joinToString(", ")}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val m = line.matchedOffer
            if (m == null) {
                Text(
                    "Not in current weekly ad",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                val offer = m.offer
                val p = m.pricing
                Text(
                    "Ad Match: ${offer.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                val dateWindow = if (offer.validFrom != null && offer.validTo != null) {
                    "Valid ${offer.validFrom.toIso()} to ${offer.validTo.toIso()}"
                } else {
                    "Valid dates unstated"
                }
                Text(
                    "$storeName · $dateWindow",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "Advertised price: ${p.advertisedPriceText}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "Terms: ${offer.multiBuyNote}" +
                        (if (offer.isDigitalCoupon) " · Digital Coupon" else ""),
                    style = MaterialTheme.typography.bodySmall
                )
                val checkoutCost = p.checkoutCostDollars
                if (checkoutCost != null) {
                    val surplus = p.surplusNote?.let { note -> " ($note)" } ?: ""
                    Text(
                        "Checkout purchase cost: $" + String.format(Locale.US, "%.2f", checkoutCost) + surplus,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (p.recipeUseCostDollars != null) {
                    Text(
                        "Estimated recipe-use cost: ~$" + String.format(Locale.US, "%.2f", p.recipeUseCostDollars) +
                            (p.recipeUseNote?.let { " ($it)" } ?: ""),
                        style = MaterialTheme.typography.bodySmall
                    )
                } else if (p.recipeUseNote != null) {
                    Text(
                        p.recipeUseNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    "Advertised sale — live stock not verified",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = { onOpenSource(offer.sourceUrl) }) {
                    Text("View Weekly Ad Source")
                }
            }
        }
    }
}
