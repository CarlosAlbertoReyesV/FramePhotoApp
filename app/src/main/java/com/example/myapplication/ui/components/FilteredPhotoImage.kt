package com.example.myapplication.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.myapplication.model.FramePhoto
import com.example.myapplication.model.PhotoFilter
import java.io.File

@Composable
fun FilteredPhotoImage(
    photo: FramePhoto,
    filter: PhotoFilter,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val context = LocalContext.current
    val colorFilter = remember(filter) {
        if (filter == PhotoFilter.ORIGINAL) {
            null
        } else {
            ColorFilter.colorMatrix(filter.toComposeColorMatrix())
        }
    }
    val imageRequest = remember(photo.filePath) {
        ImageRequest.Builder(context)
            .data(File(photo.filePath))
            .crossfade(false)
            .build()
    }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = photo.title,
            contentScale = contentScale,
            colorFilter = colorFilter,
            modifier = Modifier.matchParentSize(),
        )
    }
}
