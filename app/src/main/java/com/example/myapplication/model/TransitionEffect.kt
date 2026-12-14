package com.example.myapplication.model

enum class TransitionEffect(
    val label: String,
    val description: String,
) {
    CROSSFADE(
        label = "Crossfade",
        description = "Smooth dissolve between photos",
    ),
    SLIDE(
        label = "Slide",
        description = "Editorial horizontal gallery pan",
    ),
    ZOOM_FADE(
        label = "Zoom & Fade",
        description = "Cinematic optical zoom transition",
    ),
    DEPTH_SCALE(
        label = "Depth Scale",
        description = "Layered parallax depth reveal",
    );

    companion object {
        fun fromNameOrDefault(name: String?): TransitionEffect =
            entries.firstOrNull { it.name == name } ?: CROSSFADE
    }
}
