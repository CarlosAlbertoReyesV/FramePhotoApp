package com.example.myapplication.data.music

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.SystemClock
import android.view.KeyEvent

enum class MediaCommand {
    PLAY_PAUSE,
    NEXT,
    PREVIOUS,
}

data class MusicCompanionState(
    val isYouTubeMusicInstalled: Boolean = false,
    val isSystemMusicActive: Boolean = false,
    val currentVolume: Int = 0,
    val maxVolume: Int = 15,
)

interface MusicController {
    fun readState(refreshInstallState: Boolean = false): MusicCompanionState
    fun dispatchCommand(command: MediaCommand)
    fun setVolume(volume: Int)
    fun buildOpenYouTubeMusicIntent(): Intent
}

/**
 * Controls background YouTube Music playback via Android's system media transport without ever
 * requesting AudioFocus, preserving active background audio sessions when returning to Aura Frame.
 */
class AndroidMusicCompanionController(
    context: Context,
) : MusicController {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    @Volatile
    private var cachedYouTubeMusicInstalled: Boolean? = null

    override fun readState(refreshInstallState: Boolean): MusicCompanionState {
        val installed = if (refreshInstallState || cachedYouTubeMusicInstalled == null) {
            (findYouTubeMusicLaunchIntent() != null).also { cachedYouTubeMusicInstalled = it }
        } else {
            cachedYouTubeMusicInstalled ?: false
        }
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, maxVol)
        return MusicCompanionState(
            isYouTubeMusicInstalled = installed,
            isSystemMusicActive = audioManager.isMusicActive,
            currentVolume = curVol,
            maxVolume = maxVol,
        )
    }

    override fun dispatchCommand(command: MediaCommand) {
        val keyCode = when (command) {
            MediaCommand.PLAY_PAUSE -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
            MediaCommand.NEXT -> KeyEvent.KEYCODE_MEDIA_NEXT
            MediaCommand.PREVIOUS -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
        }
        val eventTime = SystemClock.uptimeMillis()
        val downEvent = KeyEvent(eventTime, eventTime, KeyEvent.ACTION_DOWN, keyCode, 0)
        val upEvent = KeyEvent(eventTime, eventTime, KeyEvent.ACTION_UP, keyCode, 0)
        audioManager.dispatchMediaKeyEvent(downEvent)
        audioManager.dispatchMediaKeyEvent(upEvent)
    }

    override fun setVolume(volume: Int) {
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val clamped = volume.coerceIn(0, maxVol)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, clamped, 0)
    }

    override fun buildOpenYouTubeMusicIntent(): Intent {
        return findYouTubeMusicLaunchIntent()?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: Intent(Intent.ACTION_VIEW, Uri.parse(YOUTUBE_MUSIC_WEB_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun findYouTubeMusicLaunchIntent(): Intent? =
        appContext.packageManager.getLaunchIntentForPackage(YOUTUBE_MUSIC_PACKAGE)

    companion object {
        const val YOUTUBE_MUSIC_PACKAGE = "com.google.android.apps.youtube.music"
        private const val YOUTUBE_MUSIC_WEB_URL = "https://music.youtube.com"
    }
}
