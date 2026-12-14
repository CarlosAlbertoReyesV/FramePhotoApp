package com.example.myapplication.data.photos

import android.content.Context
import android.net.Uri
import com.example.myapplication.model.FramePhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.UUID

interface PhotoDataSource {
    val photosFlow: StateFlow<List<FramePhoto>>
    suspend fun ensureInitialized()
    suspend fun importUriStrings(uriStrings: List<String>): Int
    suspend fun importUris(uris: List<Uri>): Int = importUriStrings(uris.map { it.toString() })
    suspend fun deletePhoto(photoId: String)
    suspend fun restoreSamplePhotos()
}

class LocalPhotoRepository(
    private val storageDir: File,
    private val uriImporter: suspend (String, File) -> Boolean,
    private val sampleSeeder: suspend (File) -> List<FramePhoto>,
) : PhotoDataSource {

    private val mutex = Mutex()
    private val manifestFile = File(storageDir, "manifest.tsv")
    private val seededMarkerFile = File(storageDir, ".seeded_once")

    private val _photosFlow = MutableStateFlow<List<FramePhoto>>(emptyList())
    override val photosFlow: StateFlow<List<FramePhoto>> = _photosFlow.asStateFlow()

    private var initialized = false

    override suspend fun ensureInitialized() {
        mutex.withLock {
            if (initialized) return
            withContext(Dispatchers.IO) {
                storageDir.mkdirs()
                if (manifestFile.exists()) {
                    val loaded = readManifest().filter { File(it.filePath).exists() }
                    _photosFlow.value = loaded
                    writeManifest(loaded)
                } else if (!seededMarkerFile.exists()) {
                    val samples = sampleSeeder(storageDir)
                    seededMarkerFile.writeText("1")
                    _photosFlow.value = samples
                    writeManifest(samples)
                } else {
                    _photosFlow.value = emptyList()
                    writeManifest(emptyList())
                }
            }
            initialized = true
        }
    }

    override suspend fun importUriStrings(uriStrings: List<String>): Int {
        if (uriStrings.isEmpty()) return 0
        ensureInitialized()
        return mutex.withLock {
            withContext(Dispatchers.IO) {
                storageDir.mkdirs()
                val added = mutableListOf<FramePhoto>()
                val baseTimestamp = System.currentTimeMillis()

                uriStrings.forEachIndexed { index, uriString ->
                    val id = "photo_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                    val destFile = File(storageDir, "$id.jpg")
                    val ok = runCatching { uriImporter(uriString, destFile) }.getOrDefault(false)
                    if (ok && destFile.exists()) {
                        added += FramePhoto(
                            id = id,
                            filePath = destFile.absolutePath,
                            title = "Google Photos #${_photosFlow.value.size + added.size + 1}",
                            addedAtEpochMillis = baseTimestamp + index,
                            isSample = false,
                        )
                    } else {
                        destFile.delete()
                    }
                }

                if (added.isNotEmpty()) {
                    val updated = added + _photosFlow.value
                    _photosFlow.value = updated
                    writeManifest(updated)
                }
                added.size
            }
        }
    }

    override suspend fun deletePhoto(photoId: String) {
        ensureInitialized()
        mutex.withLock {
            withContext(Dispatchers.IO) {
                val current = _photosFlow.value
                val target = current.firstOrNull { it.id == photoId } ?: return@withContext
                try {
                    File(target.filePath).delete()
                } catch (_: Exception) {
                }
                val updated = current.filterNot { it.id == photoId }
                _photosFlow.value = updated
                writeManifest(updated)
            }
        }
    }

    override suspend fun restoreSamplePhotos() {
        ensureInitialized()
        mutex.withLock {
            withContext(Dispatchers.IO) {
                val currentNonSamples = _photosFlow.value.filterNot { it.isSample }
                val freshSamples = sampleSeeder(storageDir)
                seededMarkerFile.writeText("1")
                val updated = currentNonSamples + freshSamples
                _photosFlow.value = updated
                writeManifest(updated)
            }
        }
    }

    private fun readManifest(): List<FramePhoto> {
        if (!manifestFile.exists()) return emptyList()
        return manifestFile.readLines()
            .mapNotNull { line ->
                if (line.isBlank()) return@mapNotNull null
                val parts = line.split('\t')
                if (parts.size < 5) return@mapNotNull null
                runCatching {
                    FramePhoto(
                        id = decode(parts[0]),
                        filePath = decode(parts[1]),
                        title = decode(parts[2]),
                        addedAtEpochMillis = parts[3].toLong(),
                        isSample = parts[4].toBooleanStrictOrNull() ?: false,
                    )
                }.getOrNull()
            }
    }

    private fun writeManifest(photos: List<FramePhoto>) {
        storageDir.mkdirs()
        val content = photos.joinToString(separator = "\n") { photo ->
            listOf(
                encode(photo.id),
                encode(photo.filePath),
                encode(photo.title),
                photo.addedAtEpochMillis.toString(),
                photo.isSample.toString(),
            ).joinToString(separator = "\t")
        }
        manifestFile.writeText(content)
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8.name())

    private fun decode(value: String): String =
        URLDecoder.decode(value, Charsets.UTF_8.name())

    companion object {
        fun create(context: Context): LocalPhotoRepository {
            val appContext = context.applicationContext
            val dir = File(appContext.filesDir, "frame_photos")
            return LocalPhotoRepository(
                storageDir = dir,
                uriImporter = { uriString, targetFile ->
                    ImageDownsampler.importAndDownsample(
                        contentResolver = appContext.contentResolver,
                        uriString = uriString,
                        targetFile = targetFile,
                    )
                },
                sampleSeeder = { targetDir ->
                    SampleArtworkGenerator.generateStarterGallery(targetDir)
                },
            )
        }
    }
}
