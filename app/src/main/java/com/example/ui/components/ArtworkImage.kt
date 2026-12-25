package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.theme.BgCard

@Composable
fun ArtworkImage(
    artworkUri: String?,
    contentDescription: String = stringResource(R.string.cd_album_art),
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    targetSizePx: Int? = null,
    showInnerRim: Boolean = false
) {
    val context = LocalContext.current
    val fallbackPainter = painterResource(id = R.drawable.img_default_artwork)

    Box(
        modifier = modifier
            .clip(shape)
            .background(BgCard)
    ) {
        if (artworkUri.isNullOrBlank()) {
            Image(
                painter = fallbackPainter,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val request = ImageRequest.Builder(context)
                .data(artworkUri)
                .crossfade(220)
                .apply {
                    if (targetSizePx != null && targetSizePx > 0) {
                        size(targetSizePx)
                    }
                }
                .build()

            AsyncImage(
                model = request,
                placeholder = fallbackPainter,
                error = fallbackPainter,
                fallback = fallbackPainter,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (showInnerRim) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(
                        width = 0.9.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.18f),
                                Color.White.copy(alpha = 0.04f),
                                Color.Black.copy(alpha = 0.14f)
                            )
                        ),
                        shape = shape
                    )
            )
        }
    }
}
