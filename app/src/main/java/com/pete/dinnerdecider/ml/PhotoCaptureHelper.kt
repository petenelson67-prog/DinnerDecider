package com.pete.dinnerdecider.ml

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.util.UUID

sealed class PhotoDecodeResult {
    data class Success(val bitmap: Bitmap) : PhotoDecodeResult()
    data class Error(val message: String) : PhotoDecodeResult()
}

data class TempCameraCapture(val file: File, val uri: Uri)

object PhotoCaptureHelper {
    private const val CAMERA_SUBDIR = "camera"
    private const val MAX_DIMENSION = 1600

    fun createCameraCaptureTarget(context: Context): TempCameraCapture {
        val dir = File(context.cacheDir, CAMERA_SUBDIR)
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "scan_${UUID.randomUUID()}.jpg")
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        return TempCameraCapture(file = file, uri = uri)
    }

    fun cleanupTempFile(file: File?) {
        if (file == null) return
        try {
            if (file.exists()) file.delete()
        } catch (_: Throwable) {
        }
    }

    fun cleanupStaleCameraFiles(cacheDir: File, maxAgeMillis: Long = 30 * 60 * 1000L) {
        try {
            val dir = File(cacheDir, CAMERA_SUBDIR)
            if (!dir.isDirectory) return
            val cutoff = System.currentTimeMillis() - maxAgeMillis
            dir.listFiles()?.forEach { f ->
                if (f.isFile && f.lastModified() < cutoff) {
                    f.delete()
                }
            }
        } catch (_: Throwable) {
        }
    }

    fun decodeFromFile(file: File): PhotoDecodeResult {
        if (!file.exists() || file.length() == 0L) {
            return PhotoDecodeResult.Error("The camera did not write a photo file.")
        }
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return PhotoDecodeResult.Error("The captured photo could not be decoded as an image.")
            }
            val sample = computeSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION)
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = BitmapFactory.decodeFile(file.absolutePath, opts)
                ?: return PhotoDecodeResult.Error("The captured photo could not be read.")
            val orientation = try {
                ExifInterface(file.absolutePath).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } catch (_: Throwable) {
                ExifInterface.ORIENTATION_NORMAL
            }
            PhotoDecodeResult.Success(applyExifOrientation(decoded, orientation))
        } catch (t: Throwable) {
            PhotoDecodeResult.Error("Could not decode photo: ${t.message ?: t.javaClass.simpleName}")
        }
    }

    fun decodeFromUri(context: Context, uri: Uri): PhotoDecodeResult {
        return try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val openedBounds = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
                true
            } ?: false
            if (!openedBounds || bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return PhotoDecodeResult.Error("The selected file could not be read as an image.")
            }
            val sample = computeSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION)
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return PhotoDecodeResult.Error("The selected photo could not be decoded.")

            val orientation = try {
                resolver.openInputStream(uri)?.use {
                    ExifInterface(it).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            } catch (_: Throwable) {
                ExifInterface.ORIENTATION_NORMAL
            }
            PhotoDecodeResult.Success(applyExifOrientation(decoded, orientation))
        } catch (t: Throwable) {
            PhotoDecodeResult.Error("Could not read selected photo: ${t.message ?: t.javaClass.simpleName}")
        }
    }

    internal fun computeSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        while (width / sample > maxDim || height / sample > maxDim) {
            sample *= 2
        }
        return sample
    }

    internal fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return try {
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated !== bitmap) bitmap.recycle()
            rotated
        } catch (_: Throwable) {
            bitmap
        }
    }
}
