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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pete.dinnerdecider.BuildConfig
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
    var replaceExisting by remember { mutableStateOf(false) }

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
                statusMessage = "Backup saved (${pantry.size} pantry items, ${favorites.size} favorites)."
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
                        input.readBytes().toString(Charsets.UTF_8)
                    } ?: error("Could not read selected file.")
                }
                val result = vm.importBackupJson(raw, replaceExisting)
                result.onSuccess { summary ->
                    statusMessage = "Restored ${summary.importedPantryCount} pantry item(s) and ${summary.importedFavoritesCount} favorite(s)."
                    isError = false
                }.onFailure { err ->
                    statusMessage = err.message ?: "Restore failed."
                    isError = true
                }
            } catch (t: Throwable) {
                statusMessage = "Import failed: ${t.message ?: t.javaClass.simpleName}"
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
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Saved data summary", style = MaterialTheme.typography.titleMedium)
                Text("Pantry items: ${pantry.size}", style = MaterialTheme.typography.bodyMedium)
                Text("Favorites: ${favorites.size}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Build: ${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text("Export backup (JSON)", style = MaterialTheme.typography.titleMedium)
        Text(
            "Save a JSON backup of your pantry, favorites, and preferences before uninstalling or switching devices.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(onClick = { exportFileLauncher.launch("dinner-decider-backup.json") }) {
                Text("Export to File")
            }
            OutlinedButton(onClick = {
                scope.launch {
                    try {
                        val json = vm.exportBackupJson()
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Dinner Decider backup", json))
                        statusMessage = "Backup JSON copied to clipboard."
                        isError = false
                    } catch (t: Throwable) {
                        statusMessage = "Copy failed: ${t.message ?: t.javaClass.simpleName}"
                        isError = true
                    }
                }
            }) { Text("Copy Backup JSON") }
        }

        HorizontalDivider()
        Text("Restore backup (JSON)", style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = replaceExisting, onCheckedChange = { replaceExisting = it })
            Text("Replace existing pantry & favorites (unchecked merges)", style = MaterialTheme.typography.bodySmall)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(onClick = { importFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }) {
                Text("Import from File")
            }
        }

        OutlinedTextField(
            value = pasteJson,
            onValueChange = { pasteJson = it },
            label = { Text("Or paste backup JSON here") },
            minLines = 3,
            maxLines = 8,
            modifier = Modifier.fillMaxWidth()
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                enabled = pasteJson.isNotBlank(),
                onClick = {
                    scope.launch {
                        val res = vm.importBackupJson(pasteJson, replaceExisting)
                        res.onSuccess { summary ->
                            statusMessage = "Restored ${summary.importedPantryCount} pantry item(s) and ${summary.importedFavoritesCount} favorite(s)."
                            isError = false
                            pasteJson = ""
                        }.onFailure { err ->
                            statusMessage = err.message ?: "Restore failed."
                            isError = true
                        }
                    }
                }
            ) { Text("Restore Pasted JSON") }
            OutlinedButton(onClick = onBack) { Text("Back") }
        }

        statusMessage?.let { msg ->
            ElevatedCard(Modifier.fillMaxWidth()) {
                Text(
                    msg,
                    Modifier.padding(12.dp),
                    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}
