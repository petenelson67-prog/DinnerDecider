package com.pete.dinnerdecider.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.core.content.ContextCompat
import com.pete.dinnerdecider.viewmodel.DinnerViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun PhotoScanScreen(vm: DinnerViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var labels by remember { mutableStateOf<List<String>>(emptyList()) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun analyze(bmp: Bitmap?) {
        bitmap = bmp
        labels = emptyList()
        if (bmp == null) {
            busy = false
            message = "Could not read that photo."
            return
        }
        scope.launch {
            busy = true
            try {
                labels = vm.labelBitmap(bmp)
                message = if (labels.isEmpty()) "No items detected. Try another photo." else null
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                labels = emptyList()
                message = "Could not analyze the photo: " + (t.message ?: t.javaClass.simpleName)
            } finally {
                busy = false
            }
        }
    }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                busy = true
                val bmp = try { vm.loadBitmap(uri) } catch (c: CancellationException) { throw c } catch (t: Throwable) { null }
                analyze(bmp)
            }
        }
    }

    val takePreview = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp: Bitmap? ->
        // Null means the user cancelled the camera.
        if (bmp != null) analyze(bmp)
    }

    fun launchCamera() {
        try {
            takePreview.launch(null)
        } catch (e: ActivityNotFoundException) {
            message = "No camera app found. Use Pick Photo instead."
        } catch (t: Throwable) {
            message = "Could not open the camera: " + (t.message ?: t.javaClass.simpleName)
        }
    }

    // The manifest declares CAMERA, so Android requires it to be granted before the camera intent can be launched.
    val requestCamera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchCamera()
        else message = "Camera permission denied. Allow it, or use Pick Photo instead."
    }

    fun onTakePhoto() {
        message = null
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) launchCamera() else {
            try {
                requestCamera.launch(Manifest.permission.CAMERA)
            } catch (t: Throwable) {
                message = "Could not request camera permission: " + (t.message ?: t.javaClass.simpleName)
            }
        }
    }

    val selected = remember { mutableStateMapOf<String, Boolean>() }
    // Update selection outside composition (writing snapshot state during composition is unsafe).
    LaunchedEffect(labels) {
        selected.keys.filter { it !in labels }.forEach { selected.remove(it) }
        labels.forEach { if (!selected.containsKey(it)) selected[it] = true }
    }

    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Scan fridge/pantry photo (offline ML)", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = {
                message = null
                try {
                    pickImage.launch("image/*")
                } catch (t: Throwable) {
                    message = "Could not open the photo picker: " + (t.message ?: t.javaClass.simpleName)
                }
            }) { Text("Pick Photo") }
            Button(onClick = { onTakePhoto() }) { Text("Take Photo") }
        }
        message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        bitmap?.let { Image(it.asImageBitmap(), contentDescription = null, modifier = Modifier.height(200.dp)) }
        if (labels.isNotEmpty()) {
            Text("Detected items (toggle to include):")
            LazyColumn(Modifier.heightIn(max = 200.dp)) {
                items(labels) { l ->
                    val checked = selected[l] ?: false
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(l)
                        Switch(checked = checked, onCheckedChange = { selected[l] = it })
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = {
                    scope.launch {
                        try {
                            vm.addPantryMany(selected.filterValues { it }.keys.toList())
                            message = "Added to pantry."
                        } catch (c: CancellationException) {
                            throw c
                        } catch (t: Throwable) {
                            message = "Could not save to pantry: " + (t.message ?: t.javaClass.simpleName)
                        }
                    }
                }) { Text("Add to Pantry") }
                Button(onClick = { bitmap = null; labels = emptyList(); selected.clear(); message = null }) { Text("Reset") }
            }
        }
        Spacer(Modifier.weight(1f))
        Button(onClick = onBack) { Text("Back") }
    }
}
