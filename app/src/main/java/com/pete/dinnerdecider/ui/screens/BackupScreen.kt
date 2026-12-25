package com.pete.dinnerdecider.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.pete.dinnerdecider.BuildConfig
import com.pete.dinnerdecider.data.BackupData
import com.pete.dinnerdecider.data.BackupParseResult
import com.pete.dinnerdecider.viewmodel.DinnerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackupScreen(
    vm: DinnerViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pantry by vm.pantry.collectAsState()
    val favorites by vm.favorites.collectAsState()

    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var pasteJson by remember { mutableStateOf("") }
    var pendingPreview by remember { mutableStateOf<BackupData?>(null) }
    var pendingSourceLabel by remember { mutableStateOf("") }

    fun stagePreview(rawJson: String, sourceLabel: String) {
        when (val parsed = vm.validateBackupJson(rawJson)) {
            is BackupParseResult.Error -> {
                pendingPreview = null
                pendingSourceLabel = ""
                statusMessage = "Invalid backup (${parsed.message}) — your existing Pantry, Favorites, and Preferences were NOT changed."
                isError = true
            }
            is BackupParseResult.Success -> {
                pendingPreview = parsed.data
                pendingSourceLabel = sourceLabel
                statusMessage = "Backup validated. Choose Merge or Replace below to apply."
                isError = false
            }
        }
    }

    val exportFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) {
            statusMessage = "Export cancelled."
            isError = false
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            try {
                val json = vm.exportBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Could not open destination file.")
                }
                statusMessage = "Backup saved (${pantry.size} pantry items, ${favorites.size} favorites, saved preferences)."
                isError = false
            } catch (t: Throwable) {
                statusMessage = "Export failed: ${t.message ?: t.javaClass.simpleName}"
                isError = true
            }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) {
            statusMessage = "Import cancelled."
            isError = false
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            try {
                val raw = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Could not open selected file.")
                }
                stagePreview(raw, "Selected backup file")
            } catch (t: Throwable) {
                pendingPreview = null
                statusMessage = "Could not read backup file: ${t.message ?: t.javaClass.simpleName}. Existing data was NOT changed."
                isError = true
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Backup & Restore", style = MaterialTheme.typography.headlineSmall)
        Text(
            "App version: ${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("What Backup Includes", style = MaterialTheme.typography.titleSmall)
                Text(
                    "• Confirmed Pantry items (${pantry.size} currently saved)\n• Saved Favorites (${favorites.size} currently saved)\n• Saved Preferences (mode, keto, cuisine, cook time, travel limit, preferred store)",
                    style = MaterialTheme.typography.bodySmall
                )
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Text("What Backup Excludes", style = MaterialTheme.typography.titleSmall)
                Text(
                    "• Cached Publix weekly ads (re-fetched fresh from Publix)\n• Temporary camera/scan photos\n• Android system permissions",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("1. Export Backup", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(onClick = {
                        exportFileLauncher.launch("dinner-decider-backup.json")
                    }) {
                        Text("Save Backup File")
                    }
                    OutlinedButton(onClick = {
                        scope.launch {
                            val json = vm.exportBackupJson()
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("DinnerDecider Backup", json))
                            statusMessage = "Backup JSON copied to clipboard (${pantry.size} pantry, ${favorites.size} favorites)."
                            isError = false
                        }
                    }) {
                        Text("Copy Backup JSON")
                    }
                }
            }
        }

        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("2. Validate & Restore Backup", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Backups are validated and previewed first before changing any saved records. Invalid backups never modify your data.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = {
                    importFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                }) {
                    Text("Pick Backup File to Preview")
                }

                HorizontalDivider()
                Text("Or paste backup JSON below:", style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(
                    value = pasteJson,
                    onValueChange = { pasteJson = it },
                    label = { Text("Backup JSON") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { stagePreview(pasteJson, "Pasted JSON") },
                    enabled = pasteJson.isNotBlank()
                ) {
                    Text("Validate & Preview Pasted JSON")
                }
            }
        }

        pendingPreview?.let { preview ->
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Restore Preview ($pendingSourceLabel)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Found: ${preview.pantry.size} pantry item(s), ${preview.favorites.size} favorite(s)" +
                            if (preview.preferences != null) ", and saved preferences." else ".",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "• Merge: keeps all current Pantry & Favorites and adds items from backup without duplicates.\n" +
                            "• Replace: clears current Pantry & Favorites first, then restores only what is in the backup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(onClick = {
                            scope.launch {
                                val summary = vm.applyValidatedBackup(preview, replaceExisting = false)
                                pendingPreview = null
                                statusMessage = "Merged backup: ${summary.importedPantryCount} pantry item(s), ${summary.importedFavoritesCount} favorite(s)."
                                isError = false
                            }
                        }) {
                            Text("Merge with Existing")
                        }
                        OutlinedButton(onClick = {
                            scope.launch {
                                val summary = vm.applyValidatedBackup(preview, replaceExisting = true)
                                pendingPreview = null
                                statusMessage = "Replaced existing data with backup: ${summary.importedPantryCount} pantry item(s), ${summary.importedFavoritesCount} favorite(s)."
                                isError = false
                            }
                        }) {
                            Text("Replace Existing")
                        }
                        OutlinedButton(onClick = {
                            pendingPreview = null
                            statusMessage = "Restore cancelled — existing data unchanged."
                            isError = false
                        }) {
                            Text("Cancel")
                        }
                    }
                }
            }
        }

        statusMessage?.let { msg ->
            ElevatedCard(Modifier.fillMaxWidth()) {
                Text(
                    text = msg,
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
        }

        OutlinedButton(onClick = onBack) {
            Text("Back")
        }
        Spacer(Modifier.height(24.dp))
    }
}
