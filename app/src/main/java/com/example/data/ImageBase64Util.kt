package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

object ImageBase64Util {
    private const val MAX_DIMENSION = 640
    private const val MAX_BASE64_CHARS = 360_000

    /**
     * Compresses a picked image URI into a compact JPEG Base64 string safe for Firestore (< 360KB).
     * Returns null if encoding fails or the input cannot be decoded.
     */
    suspend fun encodeUriToBase64(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@runCatching null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            var sampleSize = 1
            while (max(bounds.outWidth, bounds.outHeight) / sampleSize > MAX_DIMENSION * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: return@runCatching null
            val scaled = scaleDown(decoded, MAX_DIMENSION)
            if (scaled != decoded) decoded.recycle()

            var quality = 70
            var result: String? = null
            while (quality >= 35) {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                if (encoded.length <= MAX_BASE64_CHARS) {
                    result = encoded
                    break
                }
                quality -= 10
            }
            scaled.recycle()
            result
        }.getOrNull()
    }

    /**
     * Materializes a Base64 JPEG string into the app cache directory so existing Coil path loaders work seamlessly.
     */
    fun materializeToCacheFile(context: Context, key: String, base64: String?): String? {
        if (base64.isNullOrBlank()) return null
        return runCatching {
            val dir = File(context.cacheDir, "cloud_media").apply { if (!exists()) mkdirs() }
            val safeKey = key.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            val file = File(dir, "$safeKey.jpg")
            if (file.exists() && file.length() > 0L) return@runCatching file.absolutePath
            val bytes = Base64.decode(base64, Base64.NO_WRAP)
            file.writeBytes(bytes)
            file.absolutePath
        }.getOrNull()
    }

    private fun scaleDown(src: Bitmap, maxDim: Int): Bitmap {
        val largest = max(src.width, src.height)
        if (largest <= maxDim) return src
        val ratio = maxDim.toFloat() / largest.toFloat()
        val w = (src.width * ratio).roundToInt().coerceAtLeast(1)
        val h = (src.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, w, h, true)
    }

    fun newId(prefix: String): String = "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"
}
