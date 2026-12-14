package com.example.myapplication.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.music.MediaCommand
import com.example.myapplication.data.music.MusicCompanionState
import kotlin.math.roundToInt

@Composable
fun MusicCompanionCard(
    musicState: MusicCompanionState,
    onOpenYouTubeMusic: () -> Unit,
    onCommand: (MediaCommand) -> Unit,
    onVolumeChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 14.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "YouTube Music Companion",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (musicState.isSystemMusicActive) {
                                            Color(0xFF4ADE80)
                                        } else {
                                            MaterialTheme.colorScheme.outline
                                        },
                                    ),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when {
                                    musicState.isSystemMusicActive -> "Background audio active"
                                    musicState.isYouTubeMusicInstalled -> "App installed • Ready"
                                    else -> "Web fallback ready"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Button(
                    onClick = onOpenYouTubeMusic,
                    modifier = Modifier.testTag("btn_open_yt_music"),
                ) {
                    Text(text = if (compact) "YT Music" else "Open YouTube Music")
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Open YouTube Music",
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledTonalIconButton(
                    onClick = { onCommand(MediaCommand.PREVIOUS) },
                    modifier = Modifier.testTag("btn_music_prev"),
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous track",
                    )
                }
                FilledTonalIconButton(
                    onClick = { onCommand(MediaCommand.PLAY_PAUSE) },
                    modifier = Modifier.testTag("btn_music_play_pause"),
                ) {
                    Icon(
                        imageVector = if (musicState.isSystemMusicActive) {
                            Icons.Default.Pause
                        } else {
                            Icons.Default.PlayArrow
                        },
                        contentDescription = "Play or pause music",
                    )
                }
                FilledTonalIconButton(
                    onClick = { onCommand(MediaCommand.NEXT) },
                    modifier = Modifier.testTag("btn_music_next"),
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next track",
                    )
                }

                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Media volume",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                var sliderPosition by remember(musicState.currentVolume) {
                    mutableFloatStateOf(musicState.currentVolume.toFloat())
                }
                Slider(
                    value = sliderPosition,
                    onValueChange = { raw ->
                        sliderPosition = raw
                        onVolumeChange(raw.roundToInt())
                    },
                    valueRange = 0f..musicState.maxVolume.coerceAtLeast(1).toFloat(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("slider_music_volume"),
                )
            }

            if (!compact) {
                Text(
                    text = "Start a playlist in YouTube Music and return here — Aura Frame never takes audio focus so your music keeps playing.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
