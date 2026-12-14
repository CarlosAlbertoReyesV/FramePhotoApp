package com.example.myapplication.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.auth.AuthDataSource
import com.example.myapplication.data.auth.DataStoreAuthRepository
import com.example.myapplication.data.auth.authDataStore
import com.example.myapplication.data.music.AndroidMusicCompanionController
import com.example.myapplication.data.music.MediaCommand
import com.example.myapplication.data.music.MusicController
import com.example.myapplication.data.photos.LocalPhotoRepository
import com.example.myapplication.data.photos.PhotoDataSource
import com.example.myapplication.data.settings.DataStoreSettingsRepository
import com.example.myapplication.data.settings.SettingsDataSource
import com.example.myapplication.data.settings.settingsDataStore
import com.example.myapplication.model.PhotoFilter
import com.example.myapplication.model.SlideInterval
import com.example.myapplication.model.TransitionEffect
import com.example.myapplication.model.UserSession
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

class PhotoFrameViewModel(
    private val authRepository: AuthDataSource,
    private val settingsRepository: SettingsDataSource,
    private val photoRepository: PhotoDataSource,
    private val musicController: MusicController,
    private val random: Random = Random.Default,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        PhotoFrameUiState(
            musicState = musicController.readState(),
        ),
    )
    val uiState: StateFlow<PhotoFrameUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            photoRepository.ensureInitialized()
        }

        viewModelScope.launch {
            authRepository.sessionFlow.collect { session ->
                _uiState.update { current ->
                    val nextDestination = when (session) {
                        is UserSession.SignedOut -> AppDestination.SIGN_IN
                        is UserSession.SignedIn -> {
                            if (current.destination == AppDestination.SIGN_IN) {
                                AppDestination.STUDIO
                            } else {
                                current.destination
                            }
                        }
                    }
                    current.copy(
                        isInitialized = true,
                        session = session,
                        destination = nextDestination,
                    )
                }
            }
        }

        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }

        viewModelScope.launch {
            photoRepository.photosFlow.collect { photos ->
                _uiState.update { current ->
                    val clampedIndex = if (photos.isEmpty()) {
                        0
                    } else {
                        current.currentPhotoIndex.coerceIn(0, photos.lastIndex)
                    }
                    val safeDestination = if (photos.isEmpty() && current.destination == AppDestination.SLIDESHOW) {
                        AppDestination.STUDIO
                    } else {
                        current.destination
                    }
                    current.copy(
                        photos = photos,
                        currentPhotoIndex = clampedIndex,
                        isPlaying = if (photos.isEmpty()) false else current.isPlaying,
                        destination = safeDestination,
                    )
                }
            }
        }
    }

    fun onGoogleAccountPicked(email: String) {
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty()) return
        viewModelScope.launch {
            authRepository.signInWithGoogle(cleanEmail)
            _uiState.update {
                it.copy(statusMessage = "Signed in as $cleanEmail")
            }
        }
    }

    fun onContinueAsDemo() {
        viewModelScope.launch {
            authRepository.signInDemo()
        }
    }

    fun onSignOut() {
        viewModelScope.launch {
            authRepository.signOut()
            _uiState.update {
                it.copy(
                    destination = AppDestination.SIGN_IN,
                    isPlaying = false,
                    statusMessage = null,
                )
            }
        }
    }

    fun openSlideshow(startIndex: Int = 0) {
        _uiState.update { current ->
            if (current.photos.isEmpty()) {
                current.copy(
                    currentPhotoIndex = 0,
                    isPlaying = false,
                    destination = AppDestination.STUDIO,
                    statusMessage = "Add or restore photos before starting the frame.",
                )
            } else {
                current.copy(
                    currentPhotoIndex = startIndex.coerceIn(0, current.photos.lastIndex),
                    isPlaying = true,
                    destination = AppDestination.SLIDESHOW,
                    statusMessage = null,
                )
            }
        }
    }

    fun selectPhoto(index: Int) {
        _uiState.update { current ->
            if (current.photos.isEmpty()) {
                current.copy(currentPhotoIndex = 0)
            } else {
                current.copy(currentPhotoIndex = index.coerceIn(0, current.photos.lastIndex))
            }
        }
    }

    fun exitSlideshow() {
        _uiState.update { current ->
            val target = if (current.session is UserSession.SignedIn) {
                AppDestination.STUDIO
            } else {
                AppDestination.SIGN_IN
            }
            current.copy(destination = target)
        }
    }

    fun togglePlayPause() {
        _uiState.update { current ->
            if (current.photos.isEmpty()) {
                current.copy(isPlaying = false)
            } else {
                current.copy(isPlaying = !current.isPlaying)
            }
        }
    }

    fun nextPhoto() {
        _uiState.update { current ->
            val count = current.photos.size
            if (count == 0) {
                return@update current.copy(currentPhotoIndex = 0, isPlaying = false)
            }
            if (count == 1) {
                return@update current.copy(currentPhotoIndex = 0)
            }
            val nextIndex = if (current.settings.shuffleEnabled) {
                val offset = random.nextInt(1, count)
                (current.currentPhotoIndex + offset) % count
            } else {
                (current.currentPhotoIndex + 1) % count
            }
            current.copy(currentPhotoIndex = nextIndex)
        }
    }

    fun previousPhoto() {
        _uiState.update { current ->
            val count = current.photos.size
            if (count == 0) {
                return@update current.copy(currentPhotoIndex = 0, isPlaying = false)
            }
            val prevIndex = (current.currentPhotoIndex - 1 + count) % count
            current.copy(currentPhotoIndex = prevIndex)
        }
    }

    fun selectFilter(filter: PhotoFilter) {
        _uiState.update { it.copy(settings = it.settings.copy(filter = filter)) }
        viewModelScope.launch {
            settingsRepository.updateFilter(filter)
        }
    }

    fun selectTransition(effect: TransitionEffect) {
        _uiState.update { it.copy(settings = it.settings.copy(transition = effect)) }
        viewModelScope.launch {
            settingsRepository.updateTransition(effect)
        }
    }

    fun selectInterval(interval: SlideInterval) {
        _uiState.update { it.copy(settings = it.settings.copy(interval = interval)) }
        viewModelScope.launch {
            settingsRepository.updateInterval(interval)
        }
    }

    fun setKenBurns(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(kenBurnsEnabled = enabled)) }
        viewModelScope.launch {
            settingsRepository.setKenBurns(enabled)
        }
    }

    fun setShuffle(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(shuffleEnabled = enabled)) }
        viewModelScope.launch {
            settingsRepository.setShuffle(enabled)
        }
    }

    fun setShowClock(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(showClockOverlay = enabled)) }
        viewModelScope.launch {
            settingsRepository.setShowClock(enabled)
        }
    }

    fun importPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true) }
            val imported = photoRepository.importUris(uris)
            _uiState.update {
                it.copy(
                    isImporting = false,
                    currentPhotoIndex = if (imported > 0) 0 else it.currentPhotoIndex,
                    statusMessage = if (imported > 0) {
                        "Imported $imported photo${if (imported == 1) "" else "s"} to your frame."
                    } else {
                        "Could not import selected media."
                    },
                )
            }
        }
    }

    fun deletePhoto(photoId: String) {
        viewModelScope.launch {
            photoRepository.deletePhoto(photoId)
        }
    }

    fun restoreSamplePhotos() {
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true) }
            photoRepository.restoreSamplePhotos()
            _uiState.update {
                it.copy(
                    isImporting = false,
                    statusMessage = "Starter gallery restored.",
                )
            }
        }
    }

    fun refreshMusicState(refreshInstallState: Boolean = false) {
        _uiState.update {
            it.copy(musicState = musicController.readState(refreshInstallState = refreshInstallState))
        }
    }

    fun sendMusicCommand(command: MediaCommand) {
        musicController.dispatchCommand(command)
        viewModelScope.launch {
            delay(250L)
            refreshMusicState()
            delay(500L)
            refreshMusicState()
        }
    }

    fun setMusicVolume(volume: Int) {
        val maxVol = _uiState.value.musicState.maxVolume.coerceAtLeast(1)
        val clamped = volume.coerceIn(0, maxVol)
        if (clamped == _uiState.value.musicState.currentVolume) return
        musicController.setVolume(clamped)
        _uiState.update {
            it.copy(musicState = it.musicState.copy(currentVolume = clamped))
        }
    }

    fun buildYouTubeMusicIntent(): Intent = musicController.buildOpenYouTubeMusicIntent()

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val appContext = context.applicationContext
                    return PhotoFrameViewModel(
                        authRepository = DataStoreAuthRepository(appContext.authDataStore),
                        settingsRepository = DataStoreSettingsRepository(appContext.settingsDataStore),
                        photoRepository = LocalPhotoRepository.create(appContext),
                        musicController = AndroidMusicCompanionController(appContext),
                    ) as T
                }
            }
    }
}
