package com.example.myapplication.model

data class FramePhoto(
    val id: String,
    val filePath: String,
    val title: String,
    val addedAtEpochMillis: Long,
    val isSample: Boolean = false,
)
