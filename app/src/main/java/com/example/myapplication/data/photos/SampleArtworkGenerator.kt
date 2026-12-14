package com.example.myapplication.data.photos

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import com.example.myapplication.model.FramePhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object SampleArtworkGenerator {

    private const val WIDTH = 1600
    private const val HEIGHT = 1000

    private data class ScenicSpec(
        val id: String,
        val fileName: String,
        val title: String,
        val skyColors: IntArray,
        val sunColor: Int,
        val sunXRatio: Float,
        val sunYRatio: Float,
        val ridgeBackColor: Int,
        val ridgeMidColor: Int,
        val ridgeFrontColor: Int,
        val waterTintColor: Int?,
    )

    private val specs = listOf(
        ScenicSpec(
            id = "sample_andes_sunset",
            fileName = "sample_andes_sunset.jpg",
            title = "Andes Golden Hour",
            skyColors = intArrayOf(0xFF1A1438.toInt(), 0xFF7B2D52.toInt(), 0xFFE86F3A.toInt(), 0xFFFFCA6B.toInt()),
            sunColor = 0xFFFFF1C1.toInt(),
            sunXRatio = 0.68f,
            sunYRatio = 0.44f,
            ridgeBackColor = 0xFF4D2448.toInt(),
            ridgeMidColor = 0xFF2D1634.toInt(),
            ridgeFrontColor = 0xFF140B1C.toInt(),
            waterTintColor = null,
        ),
        ScenicSpec(
            id = "sample_nordic_aurora",
            fileName = "sample_nordic_aurora.jpg",
            title = "Nordic Fjord Aurora",
            skyColors = intArrayOf(0xFF040B1A.toInt(), 0xFF0A243B.toInt(), 0xFF136F63.toInt(), 0xFF4CE0B3.toInt()),
            sunColor = 0xFFD9FFF5.toInt(),
            sunXRatio = 0.28f,
            sunYRatio = 0.26f,
            ridgeBackColor = 0xFF0D2F45.toInt(),
            ridgeMidColor = 0xFF091E2E.toInt(),
            ridgeFrontColor = 0xFF040E17.toInt(),
            waterTintColor = 0xFF0C3B47.toInt(),
        ),
        ScenicSpec(
            id = "sample_pacific_twilight",
            fileName = "sample_pacific_twilight.jpg",
            title = "Pacific Coast Twilight",
            skyColors = intArrayOf(0xFF0F2027.toInt(), 0xFF203A43.toInt(), 0xFF2C5364.toInt(), 0xFFE9967A.toInt()),
            sunColor = 0xFFFFD6BA.toInt(),
            sunXRatio = 0.50f,
            sunYRatio = 0.54f,
            ridgeBackColor = 0xFF264052.toInt(),
            ridgeMidColor = 0xFF192B38.toInt(),
            ridgeFrontColor = 0xFF0B151E.toInt(),
            waterTintColor = 0xFF1A3A4A.toInt(),
        ),
        ScenicSpec(
            id = "sample_terracotta_dunes",
            fileName = "sample_terracotta_dunes.jpg",
            title = "Atacama Terracotta Dunes",
            skyColors = intArrayOf(0xFF1F2A44.toInt(), 0xFF5D4E6D.toInt(), 0xFFD17A4A.toInt(), 0xFFF4C08E.toInt()),
            sunColor = 0xFFFFE7B8.toInt(),
            sunXRatio = 0.76f,
            sunYRatio = 0.36f,
            ridgeBackColor = 0xFFB85D3B.toInt(),
            ridgeMidColor = 0xFF8C3F27.toInt(),
            ridgeFrontColor = 0xFF4A1F14.toInt(),
            waterTintColor = null,
        ),
    )

    suspend fun generateStarterGallery(storageDir: File): List<FramePhoto> = withContext(Dispatchers.IO) {
        storageDir.mkdirs()
        val now = System.currentTimeMillis()
        specs.mapIndexedNotNull { index, spec ->
            val outFile = File(storageDir, spec.fileName)
            val created = renderArtwork(spec, outFile)
            if (created) {
                FramePhoto(
                    id = spec.id,
                    filePath = outFile.absolutePath,
                    title = spec.title,
                    addedAtEpochMillis = now + index,
                    isSample = true,
                )
            } else {
                null
            }
        }
    }

    private fun renderArtwork(spec: ScenicSpec, targetFile: File): Boolean {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        return try {
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)

            // Sky gradient
            paint.shader = LinearGradient(
                0f,
                0f,
                0f,
                HEIGHT * 0.78f,
                spec.skyColors,
                null,
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), paint)

            // Celestial glow
            val cx = WIDTH * spec.sunXRatio
            val cy = HEIGHT * spec.sunYRatio
            paint.shader = RadialGradient(
                cx,
                cy,
                WIDTH * 0.24f,
                intArrayOf(
                    spec.sunColor,
                    (spec.sunColor and 0x00FFFFFF) or 0x66000000,
                    0x00FFFFFF,
                ),
                floatArrayOf(0f, 0.35f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(cx, cy, WIDTH * 0.24f, paint)
            paint.shader = null
            paint.color = spec.sunColor
            canvas.drawCircle(cx, cy, WIDTH * 0.048f, paint)

            // Layered ridges
            drawRidge(
                canvas = canvas,
                color = spec.ridgeBackColor,
                baseY = HEIGHT * 0.64f,
                peaks = floatArrayOf(0.58f, 0.46f, 0.54f, 0.42f, 0.52f, 0.49f, 0.60f),
            )
            drawRidge(
                canvas = canvas,
                color = spec.ridgeMidColor,
                baseY = HEIGHT * 0.75f,
                peaks = floatArrayOf(0.70f, 0.56f, 0.66f, 0.53f, 0.64f, 0.58f, 0.72f),
            )

            if (spec.waterTintColor != null) {
                val waterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f,
                        HEIGHT * 0.72f,
                        0f,
                        HEIGHT.toFloat(),
                        intArrayOf(spec.waterTintColor, spec.ridgeFrontColor),
                        null,
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, HEIGHT * 0.73f, WIDTH.toFloat(), HEIGHT.toFloat(), waterPaint)

                // Shimmer lines on water
                val shimmerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = (spec.sunColor and 0x00FFFFFF) or 0x44000000
                    strokeWidth = 3f
                }
                for (row in 0..8) {
                    val y = HEIGHT * (0.75f + row * 0.025f)
                    val halfSpan = WIDTH * (0.09f - row * 0.007f).coerceAtLeast(0.02f)
                    canvas.drawLine(cx - halfSpan, y, cx + halfSpan, y, shimmerPaint)
                }
            } else {
                drawRidge(
                    canvas = canvas,
                    color = spec.ridgeFrontColor,
                    baseY = HEIGHT.toFloat(),
                    peaks = floatArrayOf(0.82f, 0.74f, 0.79f, 0.70f, 0.78f, 0.73f, 0.84f),
                )
            }

            FileOutputStream(targetFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            true
        } catch (_: Exception) {
            false
        } finally {
            bitmap.recycle()
        }
    }

    private fun drawRidge(
        canvas: Canvas,
        color: Int,
        baseY: Float,
        peaks: FloatArray,
    ) {
        val path = Path().apply {
            moveTo(0f, HEIGHT.toFloat())
            lineTo(0f, HEIGHT * peaks.first())
            val stepX = WIDTH.toFloat() / (peaks.size - 1)
            for (i in 1 until peaks.size) {
                val prevX = (i - 1) * stepX
                val prevY = HEIGHT * peaks[i - 1]
                val currX = i * stepX
                val currY = HEIGHT * peaks[i]
                val midX = (prevX + currX) / 2f
                quadTo(prevX + stepX * 0.25f, prevY, midX, (prevY + currY) / 2f)
                quadTo(currX - stepX * 0.25f, currY, currX, currY)
            }
            lineTo(WIDTH.toFloat(), baseY.coerceAtLeast(HEIGHT.toFloat()))
            close()
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        canvas.drawPath(path, paint)
    }
}
