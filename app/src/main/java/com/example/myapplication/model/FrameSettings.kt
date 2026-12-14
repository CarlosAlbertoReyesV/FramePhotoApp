package com.example.myapplication.model

enum class SlideInterval(
    val seconds: Int,
    val label: String,
) {
    FIVE_SEC(5, "5s"),
    TEN_SEC(10, "10s"),
    THIRTY_SEC(30, "30s"),
    SIXTY_SEC(60, "1m");

    companion object {
        fun fromSecondsOrDefault(seconds: Int?): SlideInterval =
            entries.firstOrNull { it.seconds == seconds } ?: TEN_SEC
    }
}

data class FrameSettings(
    val filter: PhotoFilter = PhotoFilter.ORIGINAL,
    val transition: TransitionEffect = TransitionEffect.CROSSFADE,
    val interval: SlideInterval = SlideInterval.TEN_SEC,
    val kenBurnsEnabled: Boolean = true,
    val shuffleEnabled: Boolean = false,
    val showClockOverlay: Boolean = true,
)
