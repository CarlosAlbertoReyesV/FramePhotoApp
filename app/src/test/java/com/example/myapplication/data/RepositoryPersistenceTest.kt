package com.example.myapplication.data

import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.PreferencesSerializer
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import com.example.myapplication.data.auth.DataStoreAuthRepository
import com.example.myapplication.data.photos.LocalPhotoRepository
import com.example.myapplication.data.settings.DataStoreSettingsRepository
import com.example.myapplication.model.FramePhoto
import com.example.myapplication.model.PhotoFilter
import com.example.myapplication.model.SlideInterval
import com.example.myapplication.model.TransitionEffect
import com.example.myapplication.model.UserSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class RepositoryPersistenceTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun authRepositoryPersistsGoogleSignInDemoAndSignOut() = runBlocking {
        val dsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val dsFile = File(tempFolder.newFolder("auth_ds"), "auth_test.preferences_pb")
        try {
            val dataStore = PreferenceDataStoreFactory.create(
                storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) { dsFile.toOkioPath() },
                scope = dsScope,
            )
            val repo = DataStoreAuthRepository(dataStore)

            assertEquals(UserSession.SignedOut, repo.sessionFlow.first())

            repo.signInWithGoogle("alex.tablet@gmail.com")
            val googleSession = repo.sessionFlow.first() as UserSession.SignedIn
            assertEquals("alex.tablet@gmail.com", googleSession.email)
            assertEquals("alex.tablet", googleSession.displayName)
            assertFalse(googleSession.isDemo)

            repo.signOut()
            assertEquals(UserSession.SignedOut, repo.sessionFlow.first())

            repo.signInDemo()
            val demoSession = repo.sessionFlow.first() as UserSession.SignedIn
            assertTrue(demoSession.isDemo)
        } finally {
            dsScope.cancel()
        }
    }

    @Test
    fun settingsRepositoryPersistsAllFramePreferences() = runBlocking {
        val dsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val dsFile = File(tempFolder.newFolder("settings_ds"), "settings_test.preferences_pb")
        try {
            val dataStore = PreferenceDataStoreFactory.create(
                storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) { dsFile.toOkioPath() },
                scope = dsScope,
            )
            val repo = DataStoreSettingsRepository(dataStore)

            repo.updateFilter(PhotoFilter.BLACK_AND_WHITE)
            repo.updateTransition(TransitionEffect.ZOOM_FADE)
            repo.updateInterval(SlideInterval.THIRTY_SEC)
            repo.setKenBurns(false)
            repo.setShuffle(true)
            repo.setShowClock(false)

            val saved = repo.settingsFlow.first()
            assertEquals(PhotoFilter.BLACK_AND_WHITE, saved.filter)
            assertEquals(TransitionEffect.ZOOM_FADE, saved.transition)
            assertEquals(SlideInterval.THIRTY_SEC, saved.interval)
            assertFalse(saved.kenBurnsEnabled)
            assertTrue(saved.shuffleEnabled)
            assertFalse(saved.showClockOverlay)
        } finally {
            dsScope.cancel()
        }
    }

    @Test
    fun photoRepositorySeedsSamplesOnFirstInitAndDeletesFileOnRemove() = runBlocking {
        val storageDir = tempFolder.newFolder("frame_photos_1")
        var seedCalls = 0
        val repo = LocalPhotoRepository(
            storageDir = storageDir,
            uriImporter = { _, target ->
                target.writeText("fake-jpeg")
                true
            },
            sampleSeeder = { dir ->
                seedCalls++
                val sampleFile = File(dir, "sample_1.jpg").apply { writeText("sample-bytes") }
                listOf(
                    FramePhoto(
                        id = "sample-1",
                        filePath = sampleFile.absolutePath,
                        title = "Golden Horizon",
                        addedAtEpochMillis = 1000L,
                        isSample = true,
                    ),
                )
            },
        )

        repo.ensureInitialized()
        repo.ensureInitialized()
        assertEquals(1, seedCalls)
        assertEquals(1, repo.photosFlow.value.size)

        val seededFile = File(repo.photosFlow.value.first().filePath)
        assertTrue(seededFile.exists())

        repo.deletePhoto("sample-1")
        assertTrue(repo.photosFlow.value.isEmpty())
        assertFalse(seededFile.exists())

        // Re-creating repository after user deleted all photos must NOT re-seed unwanted samples automatically
        val reloadedRepo = LocalPhotoRepository(
            storageDir = storageDir,
            uriImporter = { _, _ -> true },
            sampleSeeder = {
                seedCalls++
                emptyList()
            },
        )
        reloadedRepo.ensureInitialized()
        assertEquals(1, seedCalls)
        assertTrue(reloadedRepo.photosFlow.value.isEmpty())
    }

    @Test
    fun photoRepositorySkipsUnreadableUriAndPersistsValidOnes() = runBlocking {
        val storageDir = tempFolder.newFolder("frame_photos_2")
        val repo = LocalPhotoRepository(
            storageDir = storageDir,
            uriImporter = { source, target ->
                if (source.contains("corrupt")) {
                    false
                } else {
                    target.writeText("valid-jpeg-$source")
                    true
                }
            },
            sampleSeeder = { emptyList() },
        )
        repo.ensureInitialized()

        val importedCount = repo.importUriStrings(
            listOf(
                "content://com.google.android.apps.photos/item/1",
                "content://com.google.android.apps.photos/item/corrupt",
                "content://com.google.android.apps.photos/item/3",
            ),
        )

        assertEquals(2, importedCount)
        assertEquals(2, repo.photosFlow.value.size)
        assertTrue(repo.photosFlow.value.all { File(it.filePath).exists() })
    }
}
