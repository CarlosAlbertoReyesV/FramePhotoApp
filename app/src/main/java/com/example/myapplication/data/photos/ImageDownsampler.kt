package com.example.myapplication.data.photos

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object ImageDownsampler {

    private const val MAX_DIMENSION_PX = 1920
    private const val JPEG_QUALITY = 88

    suspend fun importAndDownsample(
        contentResolver: ContentResolver,
        uriString: String,
        targetFile: File,
    ): Boolean = withContext(Dispatchers.IO) {
        val scratchFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
        try {
            val uri = Uri.parse(uriString)
            val copied = contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(scratchFile).use { output ->
                    input.copyTo(output)
                }
                true
            } ?: false

            if (!copied || !scratchFile.exists() || scratchFile.length() == 0L) {
                return@withContext false
            }

            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(scratchFile.absolutePath, boundsOptions)
            val rawWidth = boundsOptions.outWidth
            val rawHeight = boundsOptions.outHeight
            if (rawWidth <= 0 || rawHeight <= 0) {
                return@withContext false
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(rawWidth, rawHeight, MAX_DIMENSION_PX)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeFile(scratchFile.absolutePath, decodeOptions)
                ?: return@withContext false

            val exifOrientation = runCatching {
                ExifInterface(scratchFile).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            val transformed = transformBitmap(decoded, exifOrientation, MAX_DIMENSION_PX)
            if (transformed !== decoded) {
                decoded.recycle()
            }

            targetFile.parentFile?.mkdirs()
            val saved = FileOutputStream(targetFile).use { out ->
                transformed.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            transformed.recycle()
            saved && targetFile.exists() && targetFile.length() > 0L
        } catch (_: Exception) {
            targetFile.delete()
            false
        } finally {
            scratchFile.delete()
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var sampleSize = 1
        val largestSide = max(width, height)
        while ((largestSide / sampleSize) > maxDimension * 2) {
            sampleSize *= 2
        }
        return sampleSize
    }

    private fun transformBitmap(
        source: Bitmap,
        exifOrientation: Int,
        maxDimension: Int,
    ): Bitmap {
        val matrix = Matrix()
        when (exifOrientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
        }

        val rotatedWidth = if (
            exifOrientation == ExifInterface.ORIENTATION_ROTATE_90 ||
            exifOrientation == ExifInterface.ORIENTATION_ROTATE_270 ||
            exifOrientation == ExifInterface.ORIENTATION_TRANSPOSE ||
            exifOrientation == ExifInterface.ORIENTATION_TRANSVERSE
        ) {
            source.height
        } else {
            source.width
        }
        val rotatedHeight = if (rotatedWidth == source.height) source.width else source.height

        val largest = max(rotatedWidth, rotatedHeight)
        if (largest > maxDimension) {
            val scale = maxDimension.toFloat() / largest.toFloat()
            matrix.postScale(scale, scale)
        }

        if (matrix.isIdentity) {
            return source
        }
        return runCatching {
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        }.getOrElse {
            if (largest > maxDimension) {
                val ratio = maxDimension.toFloat() / max(source.width, source.height).toFloat()
                Bitmap.createScaledBitmap(
                    source,
                    (source.width * ratio).roundToInt().coerceAtLeast(1),
                    (source.height * ratio).roundToInt().coerceAtLeast(1),
                    true,
                )
            } else {
                source
            }
        }
    }
}
