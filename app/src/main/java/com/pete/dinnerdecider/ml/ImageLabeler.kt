package com.pete.dinnerdecider.ml

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

sealed class ImageAnalysisResult {
    data class Success(
        val rawLabels: List<String>,
        val candidateIngredients: List<String>
    ) : ImageAnalysisResult()

    data class Failure(
        val message: String,
        val cause: Throwable? = null
    ) : ImageAnalysisResult()
}

interface IngredientAnalyzer {
    suspend fun analyze(bitmap: Bitmap): ImageAnalysisResult
}

class ImageLabeler : IngredientAnalyzer {
    private val labeler by lazy { ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS) }

    override suspend fun analyze(bitmap: Bitmap): ImageAnalysisResult =
        suspendCancellableCoroutine { cont ->
            try {
                val image = InputImage.fromBitmap(bitmap, 0)
                labeler.process(image)
                    .addOnSuccessListener { labels ->
                        if (!cont.isActive) return@addOnSuccessListener
                        val raw = labels.map { it.text }
                        val filtered = IngredientLabelFilter.filterToSpecificIngredients(raw)
                        cont.resume(ImageAnalysisResult.Success(rawLabels = raw, candidateIngredients = filtered))
                    }
                    .addOnFailureListener { ex ->
                        if (!cont.isActive) return@addOnFailureListener
                        cont.resume(
                            ImageAnalysisResult.Failure(
                                message = "Offline image analysis failed: ${ex.message ?: ex.javaClass.simpleName}",
                                cause = ex
                            )
                        )
                    }
            } catch (t: Throwable) {
                if (cont.isActive) {
                    cont.resume(
                        ImageAnalysisResult.Failure(
                            message = "Offline image analysis could not run: ${t.message ?: t.javaClass.simpleName}",
                            cause = t
                        )
                    )
                }
            }
        }
}
