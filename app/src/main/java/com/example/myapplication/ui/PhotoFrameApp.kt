package com.example.myapplication.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapplication.ui.signin.SignInScreen
import com.example.myapplication.ui.slideshow.SlideshowScreen
import com.example.myapplication.ui.studio.StudioScreen

private const val GOOGLE_PHOTOS_PACKAGE = "com.google.android.apps.photos"

@Composable
fun PhotoFrameApp(
    viewModel: PhotoFrameViewModel = viewModel(
        factory = PhotoFrameViewModel.provideFactory(LocalContext.current),
    ),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshMusicState(refreshInstallState = true)
    }

    val systemPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 30),
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importPhotos(uris)
        }
    }

    val googlePhotosIntentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val extracted = extractUrisFromIntent(result.data)
            if (extracted.isNotEmpty()) {
                viewModel.importPhotos(extracted)
            }
        }
    }

    val launchSystemPicker: () -> Unit = {
        systemPhotoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    val launchGooglePhotosPicker: () -> Unit = {
        val targetedIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            addCategory(Intent.CATEGORY_OPENABLE)
            setPackage(GOOGLE_PHOTOS_PACKAGE)
        }
        val canResolveGooglePhotos =
            targetedIntent.resolveActivity(context.packageManager) != null
        if (canResolveGooglePhotos) {
            try {
                googlePhotosIntentLauncher.launch(targetedIntent)
            } catch (_: Exception) {
                launchSystemPicker()
            }
        } else {
            launchSystemPicker()
        }
    }

    val openYouTubeMusic: () -> Unit = {
        try {
            context.startActivity(viewModel.buildYouTubeMusicIntent())
        } catch (_: Exception) {
        }
    }

    BackHandler(enabled = uiState.destination == AppDestination.SLIDESHOW) {
        viewModel.exitSlideshow()
    }

    if (!uiState.isInitialized) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        return
    }

    Crossfade(
        targetState = uiState.destination,
        label = "DestinationCrossfade",
    ) { destination ->
        when (destination) {
            AppDestination.SIGN_IN -> {
                SignInScreen(
                    onGoogleSignInSuccess = viewModel::onGoogleAccountPicked,
                    onDemoSignIn = viewModel::onContinueAsDemo,
                )
            }
            AppDestination.STUDIO -> {
                StudioScreen(
                    uiState = uiState,
                    onImportFromGooglePhotos = launchGooglePhotosPicker,
                    onImportFromSystemPicker = launchSystemPicker,
                    onRestoreSamples = viewModel::restoreSamplePhotos,
                    onDeletePhoto = viewModel::deletePhoto,
                    onSelectPreviewPhoto = viewModel::selectPhoto,
                    onStartSlideshow = { viewModel.openSlideshow(startIndex = uiState.currentPhotoIndex) },
                    onSelectFilter = viewModel::selectFilter,
                    onSelectTransition = viewModel::selectTransition,
                    onSelectInterval = viewModel::selectInterval,
                    onToggleKenBurns = viewModel::setKenBurns,
                    onToggleShuffle = viewModel::setShuffle,
                    onToggleClock = viewModel::setShowClock,
                    onOpenYouTubeMusic = openYouTubeMusic,
                    onMusicCommand = viewModel::sendMusicCommand,
                    onVolumeChange = viewModel::setMusicVolume,
                    onSignOut = viewModel::onSignOut,
                    onClearStatusMessage = viewModel::clearStatusMessage,
                )
            }
            AppDestination.SLIDESHOW -> {
                SlideshowScreen(
                    uiState = uiState,
                    onExitSlideshow = viewModel::exitSlideshow,
                    onPreviousPhoto = viewModel::previousPhoto,
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onNextPhoto = viewModel::nextPhoto,
                    onSelectFilter = viewModel::selectFilter,
                    onSelectTransition = viewModel::selectTransition,
                    onToggleShuffle = viewModel::setShuffle,
                    onToggleClock = viewModel::setShowClock,
                    onOpenYouTubeMusic = openYouTubeMusic,
                    onMusicCommand = viewModel::sendMusicCommand,
                    onVolumeChange = viewModel::setMusicVolume,
                )
            }
        }
    }
}

private fun extractUrisFromIntent(data: Intent?): List<Uri> {
    if (data == null) return emptyList()
    val result = mutableListOf<Uri>()
    val clipData = data.clipData
    if (clipData != null) {
        for (i in 0 until clipData.itemCount) {
            clipData.getItemAt(i)?.uri?.let(result::add)
        }
    } else {
        data.data?.let(result::add)
    }
    return result.distinct()
}
