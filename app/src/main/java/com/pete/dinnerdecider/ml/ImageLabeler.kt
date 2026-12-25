package com.pete.dinnerdecider.ml

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

class ImageLabeler {
    private val labeler by lazy { ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS) }

    suspend fun labels(bitmap: Bitmap): List<String> =
        suspendCancellableCoroutine { cont ->
            try {
                val image = InputImage.fromBitmap(bitmap, 0)
                labeler.process(image)
                    .addOnSuccessListener { labels ->
                        cont.resume(labels.map { it.text })
                    }
                    .addOnFailureListener { _ -> cont.resume(emptyList()) }
            } catch (_: Throwable) {
                cont.resume(emptyList())
            }
        }
}
