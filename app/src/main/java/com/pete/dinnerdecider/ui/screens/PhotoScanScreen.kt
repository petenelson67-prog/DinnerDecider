package com.pete.dinnerdecider.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.pete.dinnerdecider.ml.ImageAnalysisResult
import com.pete.dinnerdecider.ml.PhotoCaptureHelper
import com.pete.dinnerdecider.ml.PhotoDecodeResult
import com.pete.dinnerdecider.viewmodel.DinnerViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.File

private sealed class PhotoScanStatus {
    object Idle : PhotoScanStatus()
    object Analyzing : PhotoScanStatus()
    data class PermissionDenied(val message: String) : PhotoScanStatus()
    data class Cancelled(val message: String) : PhotoScanStatus()
    data class DecodeError(val message: String) : PhotoScanStatus()
    data class AnalysisError(val message: String) : PhotoScanStatus()
    data class NoSpecificIngredients(val rawLabelCount: Int) : PhotoScanStatus()
    data class CandidatesReady(val count: Int) : PhotoScanStatus()
    data class Saved(val message: String) : PhotoScanStatus()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhotoScanScreen(vm: DinnerViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var status by remember { mutableStateOf<PhotoScanStatus>(PhotoScanStatus.Idle) }
    var pendingCaptureFile by remember { mutableStateOf<File?>(null) }
    var manualEntry by remember { mutableStateOf("") }
    var manualSavedMessage by remember { mutableStateOf<String?>(null) }

    val candidateNames = remember { mutableStateListOf<String>() }
    val candidateChecked = remember { mutableStateMapOf<String, Boolean>() }

    DisposableEffect(Unit) {
        onDispose {
            PhotoCaptureHelper.cleanupTempFile(pendingCaptureFile)
            pendingCaptureFile = null
        }
    }

    fun clearCandidates() {
        candidateNames.clear()
        candidateChecked.clear()
    }

    fun runAnalysis(bitmap: Bitmap) {
        previewBitmap = bitmap
        clearCandidates()
        status = PhotoScanStatus.Analyzing
        scope.launch {
            try {
                when (val analysis = vm.analyzePhoto(bitmap)) {
                    is ImageAnalysisResult.Failure -> {
                        status = PhotoScanStatus.AnalysisError(analysis.message)
                    }
                    is ImageAnalysisResult.Success -> {
                        if (analysis.candidateIngredients.isEmpty()) {
                            status = PhotoScanStatus.NoSpecificIngredients(analysis.rawLabels.size)
                        } else {
                            analysis.candidateIngredients.forEach { name ->
                                candidateNames.add(name)
                                candidateChecked[name] = true
                            }
                            status = PhotoScanStatus.CandidatesReady(analysis.candidateIngredients.size)
                        }
                    }
                }
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                status = PhotoScanStatus.AnalysisError(
                    "Photo analysis failed: ${t.message ?: t.javaClass.simpleName}"
                )
            }
        }
    }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val file = pendingCaptureFile
        pendingCaptureFile = null
        if (!saved) {
            PhotoCaptureHelper.cleanupTempFile(file)
            status = PhotoScanStatus.Cancelled("Camera capture was cancelled. No photo was taken.")
            return@rememberLauncherForActivityResult
        }
        if (file == null) {
            status = PhotoScanStatus.DecodeError("Camera finished, but the temporary photo file was missing.")
            return@rememberLauncherForActivityResult
        }
        status = PhotoScanStatus.Analyzing
        scope.launch {
            try {
                when (val decoded = vm.decodeCameraFile(file)) {
                    is PhotoDecodeResult.Error -> {
                        previewBitmap = null
                        clearCandidates()
                        status = PhotoScanStatus.DecodeError(decoded.message)
                    }
                    is PhotoDecodeResult.Success -> {
                        runAnalysis(decoded.bitmap)
                    }
                }
            } finally {
                PhotoCaptureHelper.cleanupTempFile(file)
            }
        }
    }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) {
            status = PhotoScanStatus.Cancelled("Photo selection was cancelled.")
            return@rememberLauncherForActivityResult
        }
        status = PhotoScanStatus.Analyzing
        scope.launch {
            when (val decoded = vm.decodePickedUri(uri)) {
                is PhotoDecodeResult.Error -> {
                    previewBitmap = null
                    clearCandidates()
                    status = PhotoScanStatus.DecodeError(decoded.message)
                }
                is PhotoDecodeResult.Success -> {
                    runAnalysis(decoded.bitmap)
                }
            }
        }
    }

    fun launchCamera() {
        try {
            PhotoCaptureHelper.cleanupTempFile(pendingCaptureFile)
            val target = PhotoCaptureHelper.createCameraCaptureTarget(context)
            pendingCaptureFile = target.file
            takePicture.launch(target.uri)
        } catch (e: ActivityNotFoundException) {
            PhotoCaptureHelper.cleanupTempFile(pendingCaptureFile)
            pendingCaptureFile = null
            status = PhotoScanStatus.DecodeError("No camera app was found on this device. Use Pick Photo or manual entry below.")
        } catch (t: Throwable) {
            PhotoCaptureHelper.cleanupTempFile(pendingCaptureFile)
            pendingCaptureFile = null
            status = PhotoScanStatus.DecodeError("Could not start camera: ${t.message ?: t.javaClass.simpleName}")
        }
    }

    val requestCameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            launchCamera()
        } else {
            status = PhotoScanStatus.PermissionDenied(
                "Camera permission was denied. Grant camera access to take a photo, or use Pick Photo or manual entry below."
            )
        }
    }

    fun onTakePhotoClick() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchCamera()
        } else {
            requestCameraPermission.launch(Manifest.permission.CAMERA)
        }
    }

    fun addManualIngredients() {
        val parts = manualEntry.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isNotEmpty()) {
            scope.launch {
                vm.addPantryMany(parts)
                manualSavedMessage = "Added ${parts.size} item(s) to your pantry."
                manualEntry = ""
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
        Text("Scan fridge or pantry photo (offline ML)", style = MaterialTheme.typography.titleMedium)
        Text(
            "Offline labeling works best on clear close-ups of individual foods. Broad labels like 'Food' or 'Shelf' are automatically filtered out, and nothing is added until you confirm.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(onClick = { onTakePhotoClick() }) { Text("Take Photo") }
            OutlinedButton(onClick = {
                try {
                    pickImage.launch("image/*")
                } catch (t: Throwable) {
                    status = PhotoScanStatus.DecodeError("Could not open photo picker: ${t.message ?: t.javaClass.simpleName}")
                }
            }) { Text("Pick Photo") }
            OutlinedButton(onClick = onBack) { Text("Back") }
        }

        when (val s = status) {
            PhotoScanStatus.Idle -> Unit
            PhotoScanStatus.Analyzing -> {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text("Photo captured — running offline label check (capture does not guarantee ingredient recognition)...", style = MaterialTheme.typography.bodySmall)
            }
            is PhotoScanStatus.PermissionDenied -> {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Text(s.message, Modifier.padding(12.dp), color = MaterialTheme.colorScheme.error)
                }
            }
            is PhotoScanStatus.Cancelled -> {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Text(s.message, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }
            is PhotoScanStatus.DecodeError -> {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Text(s.message, Modifier.padding(12.dp), color = MaterialTheme.colorScheme.error)
                }
            }
            is PhotoScanStatus.AnalysisError -> {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Text(s.message, Modifier.padding(12.dp), color = MaterialTheme.colorScheme.error)
                }
            }
            is PhotoScanStatus.NoSpecificIngredients -> {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Photo captured — no specific ingredients confirmed", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Offline ML found ${s.rawLabelCount} general visual label(s) (such as shelves, packaging, or broad categories), not specific pantry ingredients. Add items manually below instead.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            is PhotoScanStatus.CandidatesReady -> {
                Text(
                    "Candidate ingredients (${s.count}) — review and confirm before adding:",
                    style = MaterialTheme.typography.titleSmall
                )
            }
            is PhotoScanStatus.Saved -> {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Text(s.message, Modifier.padding(12.dp), color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        previewBitmap?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Selected pantry photo",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            )
        }

        if (candidateNames.isNotEmpty()) {
            candidateNames.forEachIndexed { idx, name ->
                val checked = candidateChecked[name] ?: true
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { updated ->
                                val wasChecked = candidateChecked.remove(name) ?: true
                                candidateNames[idx] = updated
                                candidateChecked[updated] = wasChecked
                            },
                            singleLine = true,
                            label = { Text("Ingredient") },
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = checked,
                            onCheckedChange = { candidateChecked[name] = it }
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = {
                    val toAdd = candidateNames
                        .filter { candidateChecked[it] == true }
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                    if (toAdd.isNotEmpty()) {
                        scope.launch {
                            vm.addPantryMany(toAdd)
                            clearCandidates()
                            status = PhotoScanStatus.Saved("Confirmed and added ${toAdd.size} item(s) to Pantry.")
                        }
                    }
                }) { Text("Confirm & Add Selected") }
                OutlinedButton(onClick = {
                    previewBitmap = null
                    clearCandidates()
                    status = PhotoScanStatus.Idle
                }) { Text("Clear Photo") }
            }
        }

        HorizontalDivider()
        Text("Quick manual pantry entry", style = MaterialTheme.typography.titleMedium)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = manualEntry,
                onValueChange = { manualEntry = it },
                label = { Text("Type ingredients (comma-separated)") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { addManualIngredients() })
            )
            Button(onClick = { addManualIngredients() }) { Text("Add") }
        }
        manualSavedMessage?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }

        Spacer(Modifier.height(24.dp))
    }
}
