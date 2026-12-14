package com.example.myapplication.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PhotoFilterTest {

    @Test
    fun originalFilterIsIdentityMatrix() {
        val m = PhotoFilter.ORIGINAL.matrixValues
        assertEquals(20, m.size)
        val expected = floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
        expected.indices.forEach { index ->
            assertEquals("Mismatch at index $index", expected[index], m[index], 0.0001f)
        }
    }

    @Test
    fun blackAndWhiteFilterProducesEqualRgbWeightsForPureColorsAndWhite() {
        val m = PhotoFilter.BLACK_AND_WHITE.matrixValues
        val white = applyRgb(m, 255f, 255f, 255f)
        assertTrue("White R and G should match", abs(white[0] - white[1]) < 0.5f)
        assertTrue("White G and B should match", abs(white[1] - white[2]) < 0.5f)
        assertEquals(255f, white[0], 1.5f)

        val pureRed = applyRgb(m, 200f, 0f, 0f)
        assertEquals(pureRed[0], pureRed[1], 0.01f)
        assertEquals(pureRed[1], pureRed[2], 0.01f)
    }

    @Test
    fun allFiltersHave20ElementsAndPreserveFullAlphaChannel() {
        assertEquals(6, PhotoFilter.entries.size)
        for (filter in PhotoFilter.entries) {
            val m = filter.matrixValues
            assertEquals("${filter.name} must have 20 matrix elements", 20, m.size)
            assertEquals("${filter.name} alpha row[0]", 0f, m[15], 0.0001f)
            assertEquals("${filter.name} alpha row[1]", 0f, m[16], 0.0001f)
            assertEquals("${filter.name} alpha row[2]", 0f, m[17], 0.0001f)
            assertEquals("${filter.name} alpha row[3]", 1f, m[18], 0.0001f)
            assertEquals("${filter.name} alpha row[4]", 0f, m[19], 0.0001f)
        }
    }

    @Test
    fun eachFilterHasDistinctMatrixValues() {
        val distinctMatrices = PhotoFilter.entries.map { it.matrixValues.toList() }.toSet()
        assertEquals(PhotoFilter.entries.size, distinctMatrices.size)
    }

    private fun applyRgb(m: FloatArray, r: Float, g: Float, b: Float): FloatArray {
        val outR = m[0] * r + m[1] * g + m[2] * b + m[4]
        val outG = m[5] * r + m[6] * g + m[7] * b + m[9]
        val outB = m[10] * r + m[11] * g + m[12] * b + m[14]
        return floatArrayOf(outR, outG, outB)
    }
}
