package com.example.myapplication.ui

import com.example.myapplication.data.music.MusicCompanionState
import com.example.myapplication.model.FramePhoto
import com.example.myapplication.model.FrameSettings
import com.example.myapplication.model.UserSession

enum class AppDestination {
    SIGN_IN,
    STUDIO,
    SLIDESHOW,
}

data class PhotoFrameUiState(
    val isInitialized: Boolean = false,
    val session: UserSession = UserSession.SignedOut,
    val destination: AppDestination = AppDestination.SIGN_IN,
    val photos: List<FramePhoto> = emptyList(),
    val currentPhotoIndex: Int = 0,
    val isPlaying: Boolean = true,
    val isImporting: Boolean = false,
    val settings: FrameSettings = FrameSettings(),
    val musicState: MusicCompanionState = MusicCompanionState(),
    val statusMessage: String? = null,
) {
    val currentPhoto: FramePhoto?
        get() = photos.getOrNull(currentPhotoIndex)
}
