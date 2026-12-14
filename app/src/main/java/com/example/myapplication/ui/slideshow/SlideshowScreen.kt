package com.example.myapplication.ui.slideshow

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.myapplication.data.music.MediaCommand
import com.example.myapplication.model.FramePhoto
import com.example.myapplication.model.PhotoFilter
import com.example.myapplication.model.TransitionEffect
import com.example.myapplication.ui.PhotoFrameUiState
import com.example.myapplication.ui.components.FilteredPhotoImage
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SlideshowScreen(
    uiState: PhotoFrameUiState,
    onExitSlideshow: () -> Unit,
    onPreviousPhoto: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextPhoto: () -> Unit,
    onSelectFilter: (PhotoFilter) -> Unit,
    onSelectTransition: (TransitionEffect) -> Unit,
    onToggleShuffle: (Boolean) -> Unit,
    onToggleClock: (Boolean) -> Unit,
    onOpenYouTubeMusic: () -> Unit,
    onMusicCommand: (MediaCommand) -> Unit,
    onVolumeChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    var isForeground by remember { mutableStateOf(true) }

    val hideSystemBarsAndWakeLock: () -> Unit = remember(context, view) {
        {
            val activity = context.findActivity()
            val window = activity?.window
            val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            insetsController?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController?.hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        isForeground = true
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        isForeground = true
        hideSystemBarsAndWakeLock()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        isForeground = false
    }

    // Keep screen awake & hide system bars only during immersive slideshow
    DisposableEffect(context, view) {
        val activity = context.findActivity()
        val window = activity?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }

        hideSystemBarsAndWakeLock()

        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Automatic slide progression timer (paused automatically when app is backgrounded)
    LaunchedEffect(
        isForeground,
        uiState.isPlaying,
        uiState.settings.interval,
        uiState.currentPhotoIndex,
        uiState.photos.size,
    ) {
        if (shouldRunSlideshowTicker(isForeground, uiState.isPlaying, uiState.photos.size)) {
            delay(uiState.settings.interval.seconds * 1000L)
            onNextPhoto()
        }
    }

    var hudVisible by remember { mutableStateOf(false) }
    var musicPanelExpanded by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableIntStateOf(0) }

    // Auto-hide HUD after 4 seconds of inactivity unless music drawer is expanded
    LaunchedEffect(hudVisible, interactionTick, musicPanelExpanded) {
        if (hudVisible && !musicPanelExpanded) {
            delay(4_000L)
            hudVisible = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("slideshow_canvas")
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        hudVisible = !hudVisible
                        if (!hudVisible) {
                            musicPanelExpanded = false
                        } else {
                            interactionTick++
                        }
                    },
                )
            },
    ) {
        val activePhoto = uiState.currentPhoto
        if (activePhoto != null) {
            AnimatedContent(
                targetState = activePhoto,
                transitionSpec = { buildPhotoTransition(uiState.settings.transition) },
                contentKey = { it.id },
                label = "PhotoFrameTransition",
                modifier = Modifier.fillMaxSize(),
            ) { photo ->
                KenBurnsPhotoStage(
                    photo = photo,
                    filter = uiState.settings.filter,
                    kenBurnsEnabled = uiState.settings.kenBurnsEnabled,
                    durationMillis = (uiState.settings.interval.seconds * 1000).coerceAtLeast(5000),
                )
            }
        }

        // Ambient clock & date overlay when HUD is hidden
        AnimatedVisibility(
            visible = uiState.settings.showClockOverlay && !hudVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(32.dp),
        ) {
            AmbientClockWidget(isForeground = isForeground)
        }

        SlideshowHudOverlay(
            visible = hudVisible,
            musicPanelExpanded = musicPanelExpanded,
            uiState = uiState,
            onUserInteraction = {
                val (nextVisible, nextTick) = onHudContainerTap(hudVisible, interactionTick)
                hudVisible = nextVisible
                interactionTick = nextTick
            },
            onToggleMusicPanel = { musicPanelExpanded = !musicPanelExpanded },
            onExitSlideshow = onExitSlideshow,
            onPreviousPhoto = onPreviousPhoto,
            onTogglePlayPause = onTogglePlayPause,
            onNextPhoto = onNextPhoto,
            onSelectFilter = onSelectFilter,
            onSelectTransition = onSelectTransition,
            onToggleShuffle = onToggleShuffle,
            onToggleClock = onToggleClock,
            onOpenYouTubeMusic = onOpenYouTubeMusic,
            onMusicCommand = onMusicCommand,
            onVolumeChange = onVolumeChange,
        )
    }
}

@Composable
private fun KenBurnsPhotoStage(
    photo: FramePhoto,
    filter: PhotoFilter,
    kenBurnsEnabled: Boolean,
    durationMillis: Int,
) {
    val progress = remember(photo.id) { Animatable(0f) }

    LaunchedEffect(photo.id, kenBurnsEnabled, durationMillis) {
        progress.snapTo(0f)
        if (kenBurnsEnabled) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMillis, easing = LinearEasing),
            )
        }
    }

    val directionSign = remember(photo.id) {
        if ((photo.id.hashCode() and 1) == 0) 1f else -1f
    }
    val scale = if (kenBurnsEnabled) 1.0f + (0.08f * progress.value) else 1.0f
    val translationX = if (kenBurnsEnabled) directionSign * 18f * progress.value else 0f
    val translationY = if (kenBurnsEnabled) -10f * progress.value else 0f

    FilteredPhotoImage(
        photo = photo,
        filter = filter,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.translationX = translationX
                this.translationY = translationY
            },
    )
}

@Composable
private fun AmbientClockWidget(isForeground: Boolean) {
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.US) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.US) }
    var now by remember { mutableStateOf(LocalDateTime.now()) }

    LaunchedEffect(isForeground) {
        while (isForeground) {
            now = LocalDateTime.now()
            delay(15_000L)
        }
    }

    Surface(
        color = Color.Black.copy(alpha = 0.42f),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
        ) {
            Text(
                text = now.format(timeFormatter),
                fontSize = 44.sp,
                lineHeight = 48.sp,
                fontWeight = FontWeight.Light,
                color = Color.White,
            )
            Text(
                text = now.format(dateFormatter),
                fontSize = 15.sp,
                color = Color.White.copy(alpha = 0.82f),
            )
        }
    }
}

private fun buildPhotoTransition(effect: TransitionEffect): ContentTransform =
    when (effect) {
        TransitionEffect.CROSSFADE -> {
            fadeIn(animationSpec = tween(900)) togetherWith
                fadeOut(animationSpec = tween(900))
        }
        TransitionEffect.SLIDE -> {
            (slideInHorizontally(animationSpec = tween(750)) { width -> width } +
                fadeIn(animationSpec = tween(750))) togetherWith
                (slideOutHorizontally(animationSpec = tween(750)) { width -> -width } +
                    fadeOut(animationSpec = tween(750)))
        }
        TransitionEffect.ZOOM_FADE -> {
            (scaleIn(animationSpec = tween(850), initialScale = 1.16f) +
                fadeIn(animationSpec = tween(850))) togetherWith
                (scaleOut(animationSpec = tween(850), targetScale = 0.90f) +
                    fadeOut(animationSpec = tween(850)))
        }
        TransitionEffect.DEPTH_SCALE -> {
            (scaleIn(animationSpec = tween(800), initialScale = 0.84f) +
                fadeIn(animationSpec = tween(800))) togetherWith
                (slideOutHorizontally(animationSpec = tween(800)) { width -> -width / 3 } +
                    fadeOut(animationSpec = tween(800)))
        }
    }

internal fun shouldRunSlideshowTicker(
    isForeground: Boolean,
    isPlaying: Boolean,
    photoCount: Int,
): Boolean = isForeground && isPlaying && photoCount > 1

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
