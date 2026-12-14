package com.example.myapplication.ui.slideshow

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.music.MediaCommand
import com.example.myapplication.model.PhotoFilter
import com.example.myapplication.model.TransitionEffect
import com.example.myapplication.ui.PhotoFrameUiState
import com.example.myapplication.ui.components.MusicCompanionCard

@Composable
fun SlideshowHudOverlay(
    visible: Boolean,
    musicPanelExpanded: Boolean,
    uiState: PhotoFrameUiState,
    onUserInteraction: () -> Unit,
    onToggleMusicPanel: () -> Unit,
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
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier.fillMaxSize(),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
        ) {
            // Top gradient bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent),
                        ),
                    )
                    .consumeHudContainerTaps(onUserInteraction)
                    .systemBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    FilledTonalIconButton(
                        onClick = onExitSlideshow,
                        modifier = Modifier.testTag("btn_exit_slideshow"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Studio",
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = uiState.currentPhoto?.title ?: "Aura Frame",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${uiState.currentPhotoIndex + 1} of ${uiState.photos.size} • ${uiState.settings.filter.label} • ${uiState.settings.transition.label}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.75f),
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            onUserInteraction()
                            onToggleShuffle(!uiState.settings.shuffleEnabled)
                        },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = if (uiState.settings.shuffleEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                            },
                            contentColor = if (uiState.settings.shuffleEnabled) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = "Toggle shuffle",
                        )
                    }

                    FilledTonalIconButton(
                        onClick = {
                            onUserInteraction()
                            onToggleClock(!uiState.settings.showClockOverlay)
                        },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = if (uiState.settings.showClockOverlay) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                            },
                            contentColor = if (uiState.settings.showClockOverlay) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = "Toggle clock overlay",
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            onUserInteraction()
                            onToggleMusicPanel()
                        },
                        modifier = Modifier.testTag("btn_toggle_music_hud"),
                    ) {
                        Icon(imageVector = Icons.Default.MusicNote, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (uiState.musicState.isSystemMusicActive) "Music Playing" else "Music")
                    }
                }
            }

            // Expandable top-right YouTube Music Companion popover
            AnimatedVisibility(
                visible = musicPanelExpanded,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .systemBarsPadding()
                    .padding(top = 76.dp, end = 24.dp)
                    .widthIn(max = 460.dp),
            ) {
                MusicCompanionCard(
                    musicState = uiState.musicState,
                    onOpenYouTubeMusic = {
                        onUserInteraction()
                        onOpenYouTubeMusic()
                    },
                    onCommand = { cmd ->
                        onUserInteraction()
                        onMusicCommand(cmd)
                    },
                    onVolumeChange = { vol ->
                        onUserInteraction()
                        onVolumeChange(vol)
                    },
                    modifier = Modifier.consumeHudContainerTaps(onUserInteraction),
                    compact = true,
                )
            }

            // Bottom control deck
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .systemBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 18.dp)
                    .widthIn(max = 980.dp)
                    .fillMaxWidth()
                    .consumeHudContainerTaps(onUserInteraction),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        // Playback transport
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            FilledTonalIconButton(
                                onClick = {
                                    onUserInteraction()
                                    onPreviousPhoto()
                                },
                                modifier = Modifier.testTag("btn_slideshow_prev"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipPrevious,
                                    contentDescription = "Previous photo",
                                )
                            }
                            FilledIconButton(
                                onClick = {
                                    onUserInteraction()
                                    onTogglePlayPause()
                                },
                                modifier = Modifier.testTag("btn_slideshow_play_pause"),
                            ) {
                                Icon(
                                    imageVector = if (uiState.isPlaying) {
                                        Icons.Default.Pause
                                    } else {
                                        Icons.Default.PlayArrow
                                    },
                                    contentDescription = if (uiState.isPlaying) "Pause slideshow" else "Play slideshow",
                                )
                            }
                            FilledTonalIconButton(
                                onClick = {
                                    onUserInteraction()
                                    onNextPhoto()
                                },
                                modifier = Modifier.testTag("btn_slideshow_next"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = "Next photo",
                                )
                            }
                        }

                        // Quick Transition chips
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TransitionEffect.entries.forEach { effect ->
                                FilterChip(
                                    selected = uiState.settings.transition == effect,
                                    onClick = {
                                        onUserInteraction()
                                        onSelectTransition(effect)
                                    },
                                    label = { Text(effect.label) },
                                    modifier = Modifier.testTag("hud_transition_${effect.name}"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        labelColor = Color.White,
                                    ),
                                )
                            }
                        }
                    }

                    // Live Filter strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PhotoFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = uiState.settings.filter == filter,
                                onClick = {
                                    onUserInteraction()
                                    onSelectFilter(filter)
                                },
                                label = { Text(filter.label) },
                                modifier = Modifier.testTag("hud_filter_${filter.name}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    labelColor = Color.White,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun onHudContainerTap(currentVisible: Boolean, currentTick: Int): Pair<Boolean, Int> =
    currentVisible to (currentTick + 1)

private fun Modifier.consumeHudContainerTaps(onUserInteraction: () -> Unit): Modifier =
    pointerInput(Unit) {
        detectTapGestures(
            onTap = { onUserInteraction() },
        )
    }
