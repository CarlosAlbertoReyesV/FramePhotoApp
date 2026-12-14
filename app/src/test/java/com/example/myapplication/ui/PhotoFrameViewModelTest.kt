package com.example.myapplication.ui

import android.content.Intent
import com.example.myapplication.data.auth.AuthDataSource
import com.example.myapplication.data.music.MediaCommand
import com.example.myapplication.data.music.MusicCompanionState
import com.example.myapplication.data.music.MusicController
import com.example.myapplication.data.photos.PhotoDataSource
import com.example.myapplication.data.settings.SettingsDataSource
import com.example.myapplication.model.FramePhoto
import com.example.myapplication.model.FrameSettings
import com.example.myapplication.model.PhotoFilter
import com.example.myapplication.model.SlideInterval
import com.example.myapplication.model.TransitionEffect
import com.example.myapplication.model.UserSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class PhotoFrameViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun signingInRoutesFromSignInToStudioAndSigningOutReturnsToSignIn() = runTest(testDispatcher) {
        val env = TestEnv(initialPhotos = sampleList(2))
        val vm = env.createViewModel()
        advanceUntilIdle()

        assertEquals(AppDestination.SIGN_IN, vm.uiState.value.destination)

        vm.onGoogleAccountPicked("tablet.owner@gmail.com")
        advanceUntilIdle()

        assertEquals(AppDestination.STUDIO, vm.uiState.value.destination)
        val session = vm.uiState.value.session as UserSession.SignedIn
        assertEquals("tablet.owner@gmail.com", session.email)

        vm.openSlideshow(startIndex = 1)
        assertEquals(AppDestination.SLIDESHOW, vm.uiState.value.destination)
        assertEquals(1, vm.uiState.value.currentPhotoIndex)

        vm.onSignOut()
        advanceUntilIdle()
        assertEquals(AppDestination.SIGN_IN, vm.uiState.value.destination)
    }

    @Test
    fun advancingWithEmptyPhotoListDoesNotThrowAndStopsPlayback() = runTest(testDispatcher) {
        val env = TestEnv(initialPhotos = emptyList(), signedIn = true)
        val vm = env.createViewModel()
        advanceUntilIdle()

        vm.openSlideshow(startIndex = 0)
        vm.nextPhoto()
        vm.previousPhoto()

        assertEquals(0, vm.uiState.value.currentPhotoIndex)
        assertFalse(vm.uiState.value.isPlaying)
        assertNull(vm.uiState.value.currentPhoto)
        assertEquals(AppDestination.STUDIO, vm.uiState.value.destination)
    }

    @Test
    fun deletingLastPhotoClampsCurrentIndexToRemainingBounds() = runTest(testDispatcher) {
        val photos = sampleList(3)
        val env = TestEnv(initialPhotos = photos, signedIn = true)
        val vm = env.createViewModel()
        advanceUntilIdle()

        vm.openSlideshow(startIndex = 2)
        assertEquals(2, vm.uiState.value.currentPhotoIndex)

        vm.deletePhoto(photos[2].id)
        advanceUntilIdle()

        assertEquals(2, vm.uiState.value.photos.size)
        assertEquals(1, vm.uiState.value.currentPhotoIndex)
        assertEquals(photos[1].id, vm.uiState.value.currentPhoto?.id)
    }

    @Test
    fun shuffleWithMultiplePhotosAlwaysChangesCurrentIndex() = runTest(testDispatcher) {
        val env = TestEnv(initialPhotos = sampleList(3), signedIn = true)
        val vm = env.createViewModel(random = Random(42))
        advanceUntilIdle()

        vm.setShuffle(true)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.settings.shuffleEnabled)

        repeat(20) {
            val before = vm.uiState.value.currentPhotoIndex
            vm.nextPhoto()
            val after = vm.uiState.value.currentPhotoIndex
            assertNotEquals("Shuffle must advance to a different photo when size >= 2", before, after)
        }
    }

    @Test
    fun sequentialNextAndPreviousWrapAroundCircularly() = runTest(testDispatcher) {
        val env = TestEnv(initialPhotos = sampleList(3), signedIn = true)
        val vm = env.createViewModel()
        advanceUntilIdle()

        assertEquals(0, vm.uiState.value.currentPhotoIndex)
        vm.previousPhoto()
        assertEquals(2, vm.uiState.value.currentPhotoIndex)
        vm.nextPhoto()
        assertEquals(0, vm.uiState.value.currentPhotoIndex)
        vm.nextPhoto()
        assertEquals(1, vm.uiState.value.currentPhotoIndex)
    }

    @Test
    fun selectingFilterAndTransitionUpdatesUiStateImmediately() = runTest(testDispatcher) {
        val env = TestEnv(initialPhotos = sampleList(2), signedIn = true)
        val vm = env.createViewModel()
        advanceUntilIdle()

        vm.selectFilter(PhotoFilter.BLACK_AND_WHITE)
        vm.selectTransition(TransitionEffect.SLIDE)
        vm.selectInterval(SlideInterval.FIVE_SEC)
        advanceUntilIdle()

        assertEquals(PhotoFilter.BLACK_AND_WHITE, vm.uiState.value.settings.filter)
        assertEquals(TransitionEffect.SLIDE, vm.uiState.value.settings.transition)
        assertEquals(SlideInterval.FIVE_SEC, vm.uiState.value.settings.interval)
    }

    @Test
    fun selectPhotoUpdatesPreviewIndexWithoutLeavingStudio() = runTest(testDispatcher) {
        val env = TestEnv(initialPhotos = sampleList(3), signedIn = true)
        val vm = env.createViewModel()
        advanceUntilIdle()

        vm.selectPhoto(2)
        assertEquals(2, vm.uiState.value.currentPhotoIndex)
        assertEquals(AppDestination.STUDIO, vm.uiState.value.destination)
    }

    @Test
    fun blankEmailDoesNotEmitStatusAndOpeningSlideshowClearsPendingStatus() = runTest(testDispatcher) {
        val env = TestEnv(initialPhotos = sampleList(2), signedIn = false)
        val vm = env.createViewModel()
        advanceUntilIdle()

        vm.onGoogleAccountPicked("   ")
        advanceUntilIdle()
        assertEquals(AppDestination.SIGN_IN, vm.uiState.value.destination)
        assertNull(vm.uiState.value.statusMessage)

        vm.onGoogleAccountPicked("valid@gmail.com")
        advanceUntilIdle()
        assertEquals("Signed in as valid@gmail.com", vm.uiState.value.statusMessage)

        vm.openSlideshow(0)
        assertNull("Entering slideshow must clear stale Studio snackbar message", vm.uiState.value.statusMessage)
    }

    @Test
    fun setMusicVolumeDeduplicatesUnchangedLevelAndMusicCommandPollsLateAudioChange() = runTest(testDispatcher) {
        val env = TestEnv(initialPhotos = sampleList(2), signedIn = true)
        val vm = env.createViewModel()
        advanceUntilIdle()

        // Initial volume in FakeMusicController is 8
        vm.setMusicVolume(8)
        assertEquals(0, env.music.setVolumeCalls)

        vm.setMusicVolume(11)
        vm.setMusicVolume(11)
        assertEquals(1, env.music.setVolumeCalls)
        assertEquals(11, vm.uiState.value.musicState.currentVolume)

        // Simulate YouTube Music taking >250ms to start background audio after PLAY_PAUSE
        env.music.activateAfterReads = 2
        vm.sendMusicCommand(MediaCommand.PLAY_PAUSE)
        advanceUntilIdle()
        assertTrue("Second delayed poll should pick up active background audio", vm.uiState.value.musicState.isSystemMusicActive)
    }

    private fun sampleList(count: Int): List<FramePhoto> =
        (1..count).map { idx ->
            FramePhoto(
                id = "p_$idx",
                filePath = "/tmp/p_$idx.jpg",
                title = "Photo $idx",
                addedAtEpochMillis = idx.toLong(),
                isSample = true,
            )
        }

    private class TestEnv(
        initialPhotos: List<FramePhoto>,
        signedIn: Boolean = false,
    ) {
        val auth = FakeAuthDataSource(
            initial = if (signedIn) UserSession.SignedIn("user@gmail.com", "user") else UserSession.SignedOut,
        )
        val settings = FakeSettingsDataSource()
        val photos = FakePhotoDataSource(initialPhotos)
        val music = FakeMusicController()

        fun createViewModel(random: Random = Random(7)): PhotoFrameViewModel =
            PhotoFrameViewModel(
                authRepository = auth,
                settingsRepository = settings,
                photoRepository = photos,
                musicController = music,
                random = random,
            )
    }

    private class FakeAuthDataSource(initial: UserSession) : AuthDataSource {
        private val state = MutableStateFlow(initial)
        override val sessionFlow: Flow<UserSession> = state
        override suspend fun signInWithGoogle(email: String) {
            state.value = UserSession.SignedIn(email, email.substringBefore('@'), isDemo = false)
        }
        override suspend fun signInDemo() {
            state.value = UserSession.SignedIn("demo@local", "Demo Mode", isDemo = true)
        }
        override suspend fun signOut() {
            state.value = UserSession.SignedOut
        }
    }

    private class FakeSettingsDataSource : SettingsDataSource {
        private val state = MutableStateFlow(FrameSettings())
        override val settingsFlow: Flow<FrameSettings> = state
        override suspend fun updateFilter(filter: PhotoFilter) {
            state.value = state.value.copy(filter = filter)
        }
        override suspend fun updateTransition(effect: TransitionEffect) {
            state.value = state.value.copy(transition = effect)
        }
        override suspend fun updateInterval(interval: SlideInterval) {
            state.value = state.value.copy(interval = interval)
        }
        override suspend fun setKenBurns(enabled: Boolean) {
            state.value = state.value.copy(kenBurnsEnabled = enabled)
        }
        override suspend fun setShuffle(enabled: Boolean) {
            state.value = state.value.copy(shuffleEnabled = enabled)
        }
        override suspend fun setShowClock(enabled: Boolean) {
            state.value = state.value.copy(showClockOverlay = enabled)
        }
    }

    private class FakePhotoDataSource(initial: List<FramePhoto>) : PhotoDataSource {
        private val state = MutableStateFlow(initial)
        override val photosFlow: StateFlow<List<FramePhoto>> = state
        override suspend fun ensureInitialized() = Unit
        override suspend fun importUriStrings(uriStrings: List<String>): Int = uriStrings.size
        override suspend fun deletePhoto(photoId: String) {
            state.value = state.value.filterNot { it.id == photoId }
        }
        override suspend fun restoreSamplePhotos() = Unit
    }

    private class FakeMusicController : MusicController {
        var current = MusicCompanionState(isYouTubeMusicInstalled = true, isSystemMusicActive = false, currentVolume = 8, maxVolume = 15)
        var setVolumeCalls = 0
        var activateAfterReads = -1
        private var readsAfterTrigger = 0

        override fun readState(refreshInstallState: Boolean): MusicCompanionState {
            if (activateAfterReads > 0) {
                readsAfterTrigger++
                if (readsAfterTrigger >= activateAfterReads) {
                    current = current.copy(isSystemMusicActive = true)
                }
            }
            return current
        }

        override fun dispatchCommand(command: MediaCommand) {
            readsAfterTrigger = 0
        }

        override fun setVolume(volume: Int) {
            setVolumeCalls++
            current = current.copy(currentVolume = volume)
        }

        override fun buildOpenYouTubeMusicIntent(): Intent = Intent()
    }
}
