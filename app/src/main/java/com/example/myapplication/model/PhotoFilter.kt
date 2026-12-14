package com.example.myapplication.model

import androidx.compose.ui.graphics.ColorMatrix

enum class PhotoFilter(
    val label: String,
    val subtitle: String,
    private val rawMatrix: FloatArray,
) {
    ORIGINAL(
        label = "Original",
        subtitle = "Natural color",
        rawMatrix = floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
    BLACK_AND_WHITE(
        label = "Black & White",
        subtitle = "Classic monochrome",
        rawMatrix = floatArrayOf(
            0.2126f, 0.7152f, 0.0722f, 0f, 0f,
            0.2126f, 0.7152f, 0.0722f, 0f, 0f,
            0.2126f, 0.7152f, 0.0722f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
    SEPIA(
        label = "Sepia",
        subtitle = "Warm archival print",
        rawMatrix = floatArrayOf(
            0.393f, 0.769f, 0.189f, 0f, 0f,
            0.349f, 0.686f, 0.168f, 0f, 0f,
            0.272f, 0.534f, 0.131f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
    VINTAGE_WARM(
        label = "Vintage Warm",
        subtitle = "Golden film glow",
        rawMatrix = floatArrayOf(
            1.08f, 0.06f, 0.00f, 0f, 10f,
            0.02f, 0.98f, 0.02f, 0f, 4f,
            0.00f, 0.04f, 0.84f, 0f, -6f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
    HIGH_CONTRAST_NOIR(
        label = "Noir",
        subtitle = "Deep silver contrast",
        rawMatrix = floatArrayOf(
            0.2870f, 0.9655f, 0.0975f, 0f, -38f,
            0.2870f, 0.9655f, 0.0975f, 0f, -38f,
            0.2870f, 0.9655f, 0.0975f, 0f, -38f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
    COOL_MIST(
        label = "Cool Mist",
        subtitle = "Crisp cyan tone",
        rawMatrix = floatArrayOf(
            0.88f, 0.04f, 0.04f, 0f, -4f,
            0.02f, 0.98f, 0.04f, 0f, 2f,
            0.04f, 0.08f, 1.10f, 0f, 10f,
            0f, 0f, 0f, 1f, 0f,
        ),
    );

    val matrixValues: FloatArray
        get() = rawMatrix.copyOf()

    fun toComposeColorMatrix(): ColorMatrix = ColorMatrix(rawMatrix.copyOf())

    companion object {
        fun fromNameOrDefault(name: String?): PhotoFilter =
            entries.firstOrNull { it.name == name } ?: ORIGINAL
    }
}
