package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

data class CompressedImageResult(
    val dataUri: String,
    val sizeKb: Int,
    val width: Int,
    val height: Int
)

object ImageCompressor {
    private const val TAG = "ImageCompressor"
    // Safely under Firestore rules cap (350,000 chars) including data URI prefix.
    const val MAX_DATA_URI_CHARS = 240_000
    private const val DATA_URI_PREFIX = "data:image/jpeg;base64,"
    private const val MAX_INPUT_BYTES = 25 * 1024 * 1024

    /**
     * Reliably reads, decodes (via ImageDecoder on API 28+ with single-read ByteArray fallback),
     * auto-rotates, downscales, and compresses a screenshot Uri to a JPEG data URI guaranteed to
     * fit within [maxDataUriChars] for Firestore storage.
     */
    suspend fun compressUriToDataUri(
        context: Context,
        uri: Uri,
        maxDimension: Int = 960,
        targetBytes: Int = 150_000,
        maxDataUriChars: Int = MAX_DATA_URI_CHARS
    ): Result<CompressedImageResult> = withContext(Dispatchers.IO) {
        var decoded: Bitmap? = null
        try {
            val safeTargetBytes = targetBytes.coerceAtMost(((maxDataUriChars - DATA_URI_PREFIX.length) * 3) / 4)
            decoded = decodeBitmapSafely(context, uri, maxDimension)
                ?: return@withContext Result.failure(
                    IllegalArgumentException("Unsupported or unreadable image format.")
                )

            val result = compressBitmapToBudget(
                source = decoded,
                initialMaxDimension = maxDimension,
                targetBytes = safeTargetBytes,
                maxDataUriChars = maxDataUriChars
            )
            Result.success(result)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: SecurityException) {
            Log.e(TAG, "Permission denied reading screenshot uri=$uri", e)
            Result.failure(IllegalStateException("Permission denied reading selected image. Please pick it again.", e))
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to process screenshot uri=$uri", e)
            val msg = if (e is OutOfMemoryError) {
                "Image is too large for memory. Please pick a smaller screenshot."
            } else {
                e.localizedMessage ?: "Unable to process selected image."
            }
            Result.failure(IllegalStateException(msg, e))
        } finally {
            try {
                if (decoded != null && !decoded.isRecycled) decoded.recycle()
            } catch (_: Throwable) {
            }
        }
    }

    private fun decodeBitmapSafely(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        val resolver = context.contentResolver

        // Prefer ImageDecoder on API 28+: handles HEIC, WEBP, PNG color spaces, and EXIF rotation cleanly.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val source = ImageDecoder.createSource(resolver, uri)
                return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = false
                    val w = info.size.width
                    val h = info.size.height
                    val longest = max(w, h)
                    if (longest > maxDimension && w > 0 && h > 0) {
                        val scale = maxDimension.toFloat() / longest.toFloat()
                        decoder.setTargetSize(
                            (w * scale).toInt().coerceAtLeast(1),
                            (h * scale).toInt().coerceAtLeast(1)
                        )
                    }
                }
            } catch (t: Throwable) {
                Log.w(TAG, "ImageDecoder failed, falling back to single-read BitmapFactory: ${t.message}")
            }
        }

        // Single-read fallback so transient Photo Picker URIs are never reopened twice.
        val rawBytes = readUriBytesOnce(context, uri) ?: return null
        return decodeByteArraySafely(rawBytes, maxDimension)
    }

    private fun readUriBytesOnce(context: Context, uri: Uri): ByteArray? {
        val resolver = context.contentResolver
        val fromStream = try {
            resolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArray(16 * 1024)
                val out = ByteArrayOutputStream()
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_INPUT_BYTES) {
                        throw IllegalArgumentException("Selected image is too large (over 25 MB).")
                    }
                    out.write(buffer, 0, read)
                }
                if (out.size() > 0) out.toByteArray() else null
            }
        } catch (e: SecurityException) {
            throw e
        } catch (e: IllegalArgumentException) {
            throw e
        } catch (t: Throwable) {
            Log.w(TAG, "openInputStream failed for $uri: ${t.message}")
            null
        }
        if (fromStream != null) return fromStream

        // Last-resort fallback via AssetFileDescriptor for certain document providers.
        return try {
            resolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                afd.createInputStream().use { input ->
                    val buffer = ByteArray(16 * 1024)
                    val out = ByteArrayOutputStream()
                    var total = 0
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_INPUT_BYTES) {
                            throw IllegalArgumentException("Selected image is too large (over 25 MB).")
                        }
                        out.write(buffer, 0, read)
                    }
                    if (out.size() > 0) out.toByteArray() else null
                }
            }
        } catch (e: SecurityException) {
            throw e
        } catch (t: Throwable) {
            Log.w(TAG, "openAssetFileDescriptor failed for $uri: ${t.message}")
            null
        }
    }

    private fun decodeByteArraySafely(rawBytes: ByteArray, maxDimension: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)

        val longest = max(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        if (longest > 0) {
            while (longest / sampleSize > maxDimension * 2) sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return try {
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
        } catch (_: OutOfMemoryError) {
            val lowMemOpts = BitmapFactory.Options().apply {
                inSampleSize = (sampleSize * 2).coerceAtLeast(2)
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, lowMemOpts)
        }
    }

    private fun compressBitmapToBudget(
        source: Bitmap,
        initialMaxDimension: Int,
        targetBytes: Int,
        maxDataUriChars: Int
    ): CompressedImageResult {
        val dimensionSteps = listOf(initialMaxDimension, 760, 600, 480, 360, 280)
            .distinct()
            .sortedDescending()
        val qualitySteps = listOf(80, 68, 56, 44, 34, 25)

        val out = ByteArrayOutputStream()
        var bestBytes = ByteArray(0)
        var bestW = source.width
        var bestH = source.height

        for (dim in dimensionSteps) {
            val longest = max(source.width, source.height)
            val candidate = if (longest > dim && source.width > 0 && source.height > 0) {
                val scale = dim.toFloat() / longest.toFloat()
                Bitmap.createScaledBitmap(
                    source,
                    (source.width * scale).toInt().coerceAtLeast(1),
                    (source.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                source
            }

            try {
                for (quality in qualitySteps) {
                    out.reset()
                    candidate.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    val bytes = out.toByteArray()
                    bestBytes = bytes
                    bestW = candidate.width
                    bestH = candidate.height

                    val estimatedBase64Len = DATA_URI_PREFIX.length + ((bytes.size + 2) / 3) * 4
                    if (bytes.size <= targetBytes && estimatedBase64Len <= maxDataUriChars) {
                        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                        val dataUri = DATA_URI_PREFIX + encoded
                        if (dataUri.length <= maxDataUriChars) {
                            return CompressedImageResult(
                                dataUri = dataUri,
                                sizeKb = (bytes.size / 1024).coerceAtLeast(1),
                                width = bestW,
                                height = bestH
                            )
                        }
                    }
                }
            } finally {
                if (candidate !== source && !candidate.isRecycled) {
                    candidate.recycle()
                }
            }
        }

        val finalEncoded = Base64.encodeToString(bestBytes, Base64.NO_WRAP)
        val finalUri = DATA_URI_PREFIX + finalEncoded
        if (finalUri.length > maxDataUriChars) {
            throw IllegalStateException("Screenshot is too detailed to compress safely. Please crop and retry.")
        }
        return CompressedImageResult(
            dataUri = finalUri,
            sizeKb = (bestBytes.size / 1024).coerceAtLeast(1),
            width = bestW,
            height = bestH
        )
    }

    fun decodeDataUri(dataUri: String): Bitmap? {
        if (dataUri.isBlank()) return null
        return try {
            val raw = dataUri.substringAfter("base64,", dataUri).trim()
            val bytes = Base64.decode(raw, Base64.DEFAULT)
            if (bytes.isEmpty()) null else BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Throwable) {
            null
        }
    }
}
