package com.example.myapplication.ui.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.music.MediaCommand
import com.example.myapplication.model.FramePhoto
import com.example.myapplication.model.PhotoFilter
import com.example.myapplication.model.SlideInterval
import com.example.myapplication.model.TransitionEffect
import com.example.myapplication.model.UserSession
import com.example.myapplication.ui.PhotoFrameUiState
import com.example.myapplication.ui.components.FilteredPhotoImage
import com.example.myapplication.ui.components.MusicCompanionCard

@Composable
fun StudioScreen(
    uiState: PhotoFrameUiState,
    onImportFromGooglePhotos: () -> Unit,
    onImportFromSystemPicker: () -> Unit,
    onRestoreSamples: () -> Unit,
    onDeletePhoto: (String) -> Unit,
    onSelectPreviewPhoto: (Int) -> Unit,
    onStartSlideshow: () -> Unit,
    onSelectFilter: (PhotoFilter) -> Unit,
    onSelectTransition: (TransitionEffect) -> Unit,
    onSelectInterval: (SlideInterval) -> Unit,
    onToggleKenBurns: (Boolean) -> Unit,
    onToggleShuffle: (Boolean) -> Unit,
    onToggleClock: (Boolean) -> Unit,
    onOpenYouTubeMusic: () -> Unit,
    onMusicCommand: (MediaCommand) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onSignOut: () -> Unit,
    onClearStatusMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage
        if (!message.isNullOrBlank()) {
            try {
                snackbarHostState.showSnackbar(message)
            } finally {
                onClearStatusMessage()
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .systemBarsPadding(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            StudioTopBar(
                session = uiState.session,
                photoCount = uiState.photos.size,
                isImporting = uiState.isImporting,
                onStartSlideshow = onStartSlideshow,
                onSignOut = onSignOut,
            )
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            val isExpandedLandscape = maxWidth >= 840.dp
            if (isExpandedLandscape) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    GalleryManagementPane(
                        photos = uiState.photos,
                        selectedIndex = uiState.currentPhotoIndex,
                        selectedFilter = uiState.settings.filter,
                        onImportFromGooglePhotos = onImportFromGooglePhotos,
                        onImportFromSystemPicker = onImportFromSystemPicker,
                        onRestoreSamples = onRestoreSamples,
                        onSelectPhoto = onSelectPreviewPhoto,
                        onDeletePhoto = onDeletePhoto,
                        modifier = Modifier
                            .weight(0.56f)
                            .fillMaxHeight(),
                    )
                    InspectorPane(
                        uiState = uiState,
                        onStartSlideshow = onStartSlideshow,
                        onSelectFilter = onSelectFilter,
                        onSelectTransition = onSelectTransition,
                        onSelectInterval = onSelectInterval,
                        onToggleKenBurns = onToggleKenBurns,
                        onToggleShuffle = onToggleShuffle,
                        onToggleClock = onToggleClock,
                        onOpenYouTubeMusic = onOpenYouTubeMusic,
                        onMusicCommand = onMusicCommand,
                        onVolumeChange = onVolumeChange,
                        modifier = Modifier
                            .weight(0.44f)
                            .fillMaxHeight(),
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    InspectorPane(
                        uiState = uiState,
                        onStartSlideshow = onStartSlideshow,
                        onSelectFilter = onSelectFilter,
                        onSelectTransition = onSelectTransition,
                        onSelectInterval = onSelectInterval,
                        onToggleKenBurns = onToggleKenBurns,
                        onToggleShuffle = onToggleShuffle,
                        onToggleClock = onToggleClock,
                        onOpenYouTubeMusic = onOpenYouTubeMusic,
                        onMusicCommand = onMusicCommand,
                        onVolumeChange = onVolumeChange,
                        scrollable = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    GalleryManagementPane(
                        photos = uiState.photos,
                        selectedIndex = uiState.currentPhotoIndex,
                        selectedFilter = uiState.settings.filter,
                        onImportFromGooglePhotos = onImportFromGooglePhotos,
                        onImportFromSystemPicker = onImportFromSystemPicker,
                        onRestoreSamples = onRestoreSamples,
                        onSelectPhoto = onSelectPreviewPhoto,
                        onDeletePhoto = onDeletePhoto,
                        fixedGridHeight = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioTopBar(
    session: UserSession,
    photoCount: Int,
    isImporting: Boolean,
    onStartSlideshow: () -> Unit,
    onSignOut: () -> Unit,
) {
    val accountSubtitle = when (session) {
        is UserSession.SignedIn -> if (session.isDemo) {
            "Demo Mode • $photoCount photos ready"
        } else {
            "${session.email} • $photoCount photos ready"
        }
        UserSession.SignedOut -> "$photoCount photos"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Aura Frame Studio",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = accountSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (isImporting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.5.dp,
                )
            }
            Button(
                onClick = onStartSlideshow,
                enabled = photoCount > 0,
                modifier = Modifier.testTag("btn_start_slideshow"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Start Photo Frame")
            }
            IconButton(
                onClick = onSignOut,
                modifier = Modifier.testTag("btn_sign_out"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Sign out",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun GalleryManagementPane(
    photos: List<FramePhoto>,
    selectedIndex: Int,
    selectedFilter: PhotoFilter,
    onImportFromGooglePhotos: () -> Unit,
    onImportFromSystemPicker: () -> Unit,
    onRestoreSamples: () -> Unit,
    onSelectPhoto: (Int) -> Unit,
    onDeletePhoto: (String) -> Unit,
    modifier: Modifier = Modifier,
    fixedGridHeight: Boolean = false,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onImportFromGooglePhotos,
                    modifier = Modifier.testTag("btn_import_google_photos"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(imageVector = Icons.Default.CloudDownload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Google Photos")
                }
                OutlinedButton(
                    onClick = onImportFromSystemPicker,
                    modifier = Modifier.testTag("btn_import_system_picker"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(imageVector = Icons.Default.AddPhotoAlternate, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Photo Picker")
                }
                TextButton(
                    onClick = onRestoreSamples,
                    modifier = Modifier.testTag("btn_restore_samples"),
                ) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Starter Art")
                }
            }

            if (photos.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Your frame gallery is empty",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Tap Google Photos or Photo Picker above to add photos, or restore the starter art.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                val gridModifier = if (fixedGridHeight) {
                    Modifier
                        .fillMaxWidth()
                        .height(360.dp)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 156.dp),
                    modifier = gridModifier,
                    contentPadding = PaddingValues(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(photos, key = { _, item -> item.id }) { index, photo ->
                        val isSelected = index == selectedIndex
                        PhotoGridTile(
                            photo = photo,
                            filter = selectedFilter,
                            isSelected = isSelected,
                            onClick = { onSelectPhoto(index) },
                            onDelete = { onDeletePhoto(photo.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoGridTile(
    photo: FramePhoto,
    filter: PhotoFilter,
    isSelected: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        Color.Transparent
    }

    Box(
        modifier = Modifier
            .aspectRatio(1.45f)
            .clip(RoundedCornerShape(16.dp))
            .border(width = 2.5.dp, color = borderColor, shape = RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        FilteredPhotoImage(
            photo = photo,
            filter = filter,
            modifier = Modifier.fillMaxSize(),
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(32.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.58f))
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = "Remove ${photo.title}",
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
        }

        Surface(
            color = Color.Black.copy(alpha = 0.56f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(),
        ) {
            Text(
                text = photo.title,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InspectorPane(
    uiState: PhotoFrameUiState,
    onStartSlideshow: () -> Unit,
    onSelectFilter: (PhotoFilter) -> Unit,
    onSelectTransition: (TransitionEffect) -> Unit,
    onSelectInterval: (SlideInterval) -> Unit,
    onToggleKenBurns: (Boolean) -> Unit,
    onToggleShuffle: (Boolean) -> Unit,
    onToggleClock: (Boolean) -> Unit,
    onOpenYouTubeMusic: () -> Unit,
    onMusicCommand: (MediaCommand) -> Unit,
    onVolumeChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = true,
) {
    val containerModifier = if (scrollable) {
        modifier.verticalScroll(rememberScrollState())
    } else {
        modifier
    }

    Column(
        modifier = containerModifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Live Filter Preview Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val previewPhoto = uiState.currentPhoto
                if (previewPhoto != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.75f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onStartSlideshow),
                    ) {
                        FilteredPhotoImage(
                            photo = previewPhoto,
                            filter = uiState.settings.filter,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Surface(
                            color = Color.Black.copy(alpha = 0.62f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp),
                        ) {
                            Text(
                                text = "${uiState.settings.filter.label} • ${uiState.settings.transition.label}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                Text(
                    text = "Photo Filters",
                    style = MaterialTheme.typography.titleMedium,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PhotoFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = uiState.settings.filter == filter,
                            onClick = { onSelectFilter(filter) },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("filter_chip_${filter.name}"),
                        )
                    }
                }

                Text(
                    text = "Transition Effect",
                    style = MaterialTheme.typography.titleMedium,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TransitionEffect.entries.forEach { effect ->
                        FilterChip(
                            selected = uiState.settings.transition == effect,
                            onClick = { onSelectTransition(effect) },
                            label = { Text(effect.label) },
                            modifier = Modifier.testTag("transition_chip_${effect.name}"),
                        )
                    }
                }

                Text(
                    text = "Slide Duration",
                    style = MaterialTheme.typography.titleMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SlideInterval.entries.forEach { interval ->
                        FilterChip(
                            selected = uiState.settings.interval == interval,
                            onClick = { onSelectInterval(interval) },
                            label = { Text(interval.label) },
                            modifier = Modifier.testTag("interval_chip_${interval.name}"),
                        )
                    }
                }

                SettingSwitchRow(
                    title = "Ken Burns Ambient Motion",
                    checked = uiState.settings.kenBurnsEnabled,
                    onCheckedChange = onToggleKenBurns,
                )
                SettingSwitchRow(
                    title = "Shuffle Playback Order",
                    checked = uiState.settings.shuffleEnabled,
                    onCheckedChange = onToggleShuffle,
                )
                SettingSwitchRow(
                    title = "Ambient Clock & Date Overlay",
                    checked = uiState.settings.showClockOverlay,
                    onCheckedChange = onToggleClock,
                )
            }
        }

        MusicCompanionCard(
            musicState = uiState.musicState,
            onOpenYouTubeMusic = onOpenYouTubeMusic,
            onCommand = onMusicCommand,
            onVolumeChange = onVolumeChange,
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
