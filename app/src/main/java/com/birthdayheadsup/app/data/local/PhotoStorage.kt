package com.birthdayheadsup.app.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Copies picked images from the Android Photo Picker into app-private internal storage
 * so photos persist offline without requiring broad storage permissions.
 */
object PhotoStorage {
    private const val PHOTOS_DIR = "profile_photos"
    private const val MAX_DIM_PX = 640

    private fun dir(context: Context): File {
        return File(context.filesDir, PHOTOS_DIR).apply { if (!exists()) mkdirs() }
    }

    suspend fun savePhotoFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIM_PX)
            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@withContext null

            val scaled = scaleDownIfNeeded(bitmap, MAX_DIM_PX)
            val file = File(dir(context), "avatar_${UUID.randomUUID()}.jpg")
            FileOutputStream(file).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }
            if (scaled !== bitmap) scaled.recycle()
            bitmap.recycle()
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    suspend fun savePhotoFromBase64(context: Context, base64: String): String? = withContext(Dispatchers.IO) {
        try {
            val bytes = Base64.decode(base64, Base64.NO_WRAP)
            val file = File(dir(context), "avatar_${UUID.randomUUID()}.jpg")
            file.writeBytes(bytes)
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    suspend fun readPhotoAsBase64(path: String?): String? = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext null
        try {
            val file = File(path)
            if (!file.exists()) return@withContext null
            val bytes = file.readBytes()
            if (bytes.size > 1_500_000) return@withContext null
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    fun deletePhoto(path: String?) {
        if (path.isNullOrBlank()) return
        try {
            File(path).delete()
        } catch (_: Exception) {
            // ignore
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        if (width > maxDim || height > maxDim) {
            val halfW = width / 2
            val halfH = height / 2
            while ((halfW / inSampleSize) >= maxDim || (halfH / inSampleSize) >= maxDim) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
        return Bitmap.createScaledBitmap(bitmap, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
    }

    @Suppress("unused")
    private fun bitmapToBytes(bitmap: Bitmap): ByteArray {
        return ByteArrayOutputStream().use { bos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, bos)
            bos.toByteArray()
        }
    }
}
