package com.karthik.see.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.karthik.see.domain.model.VisionError
import com.karthik.see.domain.service.ServiceOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class ProcessedImage(
    val bytes: ByteArray,
    val mimeType: String = "image/jpeg",
    val width: Int,
    val height: Int
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ProcessedImage) return false
        return bytes.contentEquals(other.bytes) &&
            mimeType == other.mimeType &&
            width == other.width &&
            height == other.height
    }

    override fun hashCode(): Int {
        var result = bytes.contentHashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + width
        result = 31 * result + height
        return result
    }
}

object ImageProcessor {

    private const val MAX_DIMENSION = 1280
    private const val MAX_RAW_BYTES = 25 * 1024 * 1024 // 25 MB raw input guard
    private const val MAX_UPLOAD_BYTES = 4 * 1024 * 1024 // 4 MB optimized output guard

    fun createPrivateImageFile(context: Context, prefix: String = "see_"): File {
        val dir = File(context.filesDir, "images").apply { mkdirs() }
        return File(dir, "$prefix${UUID.randomUUID()}.jpg")
    }

    suspend fun copyToPrivateStorage(context: Context, sourceUri: Uri): Uri? =
        withContext(Dispatchers.IO) {
            runCatching {
                val dest = createPrivateImageFile(context, "see_img_")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(dest).use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext null
                if (dest.length() == 0L) {
                    dest.delete()
                    return@withContext null
                }
                Uri.fromFile(dest)
            }.getOrNull()
        }

    suspend fun prepareForAnalysis(context: Context, uri: Uri): ServiceOutcome<ProcessedImage> =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val mimeType = resolver.getType(uri)
                if (mimeType != null && !mimeType.startsWith("image/")) {
                    return@withContext ServiceOutcome.Failure(VisionError.UnsupportedImage)
                }

                // 1. Decode bounds first to avoid OOM on low-end devices
                val boundsOptions = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                val opened = resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOptions)
                    true
                } ?: false
                if (!opened) {
                    return@withContext ServiceOutcome.Failure(VisionError.EmptyImage)
                }

                if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
                    return@withContext ServiceOutcome.Failure(VisionError.UnsupportedImage)
                }

                val sampleSize = calculateInSampleSize(
                    boundsOptions.outWidth,
                    boundsOptions.outHeight,
                    MAX_DIMENSION,
                    MAX_DIMENSION
                )

                val decodeOptions = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }

                val decodedBitmap = resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOptions)
                } ?: return@withContext ServiceOutcome.Failure(VisionError.UnsupportedImage)

                val rotationDegrees = readExifRotation(context, uri)
                val orientedBitmap = rotateIfNeeded(decodedBitmap, rotationDegrees)
                if (orientedBitmap !== decodedBitmap) {
                    decodedBitmap.recycle()
                }

                val scaledBitmap = scaleDownIfNeeded(orientedBitmap, MAX_DIMENSION)
                if (scaledBitmap !== orientedBitmap) {
                    orientedBitmap.recycle()
                }

                val outputStream = ByteArrayOutputStream()
                var quality = 85
                scaledBitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
                while (outputStream.size() > MAX_UPLOAD_BYTES && quality > 45) {
                    outputStream.reset()
                    quality -= 15
                    scaledBitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
                }

                val width = scaledBitmap.width
                val height = scaledBitmap.height
                scaledBitmap.recycle()

                val bytes = outputStream.toByteArray()
                if (bytes.isEmpty()) {
                    return@withContext ServiceOutcome.Failure(VisionError.EmptyImage)
                }
                if (bytes.size > MAX_UPLOAD_BYTES) {
                    return@withContext ServiceOutcome.Failure(VisionError.ImageTooLarge)
                }

                ServiceOutcome.Success(
                    ProcessedImage(
                        bytes = bytes,
                        mimeType = "image/jpeg",
                        width = width,
                        height = height
                    )
                )
            } catch (_: OutOfMemoryError) {
                ServiceOutcome.Failure(VisionError.ImageTooLarge)
            } catch (_: java.io.FileNotFoundException) {
                ServiceOutcome.Failure(VisionError.EmptyImage)
            } catch (_: SecurityException) {
                ServiceOutcome.Failure(VisionError.UnsupportedImage)
            } catch (e: Exception) {
                ServiceOutcome.Failure(
                    VisionError.AnalysisFailed(e.message ?: "Image decoding failed")
                )
            }
        }

    fun calculateInSampleSize(
        rawWidth: Int,
        rawHeight: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        var inSampleSize = 1
        if (rawHeight > reqHeight || rawWidth > reqWidth) {
            val halfHeight = rawHeight / 2
            val halfWidth = rawWidth / 2
            while (
                (halfHeight / inSampleSize) >= reqHeight &&
                (halfWidth / inSampleSize) >= reqWidth
            ) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val longest = maxOf(width, height)
        if (longest <= maxDimension) return bitmap

        val ratio = maxDimension.toFloat() / longest.toFloat()
        val targetW = (width * ratio).toInt().coerceAtLeast(1)
        val targetH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun readExifRotation(context: Context, uri: Uri): Int {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (
                    exif.getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                ) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        }.getOrDefault(0)
    }

    private fun rotateIfNeeded(bitmap: Bitmap, degrees: Int): Bitmap {
        if (degrees == 0) return bitmap
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
