package com.example.myapplication.ui.slideshow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SlideshowBehaviorTest {

    @Test
    fun slideshowTickerPausesWhenAppIsBackgroundedOrSinglePhoto() {
        assertFalse(
            "Slideshow must pause auto-advance while YouTube Music is in foreground",
            shouldRunSlideshowTicker(isForeground = false, isPlaying = true, photoCount = 4),
        )
        assertFalse(
            shouldRunSlideshowTicker(isForeground = true, isPlaying = false, photoCount = 4),
        )
        assertFalse(
            shouldRunSlideshowTicker(isForeground = true, isPlaying = true, photoCount = 1),
        )
        assertTrue(
            shouldRunSlideshowTicker(isForeground = true, isPlaying = true, photoCount = 4),
        )
    }

    @Test
    fun hudContainerTapKeepsHudOpenAndIncrementsInteractionTick() {
        val (stillVisible, nextTick) = onHudContainerTap(currentVisible = true, currentTick = 5)
        assertTrue("Tapping HUD container background must not dismiss HUD", stillVisible)
        assertEquals(6, nextTick)
    }
}
