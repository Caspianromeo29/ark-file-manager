package com.ark.filemanager.ui.screens.imageviewer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ark.filemanager.data.model.FileItem
import com.ark.filemanager.ui.theme.*
import com.ark.filemanager.utils.FileUtils

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ImageViewerScreen(
    images: List<FileItem>,
    startIndex: Int = 0,
    onNavigateUp: () -> Unit
) {
    val context      = LocalContext.current
    val pagerState   = rememberPagerState(initialPage = startIndex) { images.size }
    var showBars     by remember { mutableStateOf(true) }
    val currentImage = images.getOrNull(pagerState.currentPage)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // ── Image pager — swipe left/right between images ─────────────────────
        HorizontalPager(
            state    = pagerState,
            modifier = Modifier.fillMaxSize(),
            key      = { images[it].path }
        ) { page ->
            ZoomableImage(
                file    = images[page],
                onClick = { showBars = !showBars }
            )
        }

        // ── Top bar ───────────────────────────────────────────────────────────
        AnimatedVisibility(
            visible  = showBars,
            enter    = fadeIn(),
            exit     = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.6f))
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.Rounded.Close, null, tint = Color.White)
                    }
                    Text(
                        text       = currentImage?.name ?: "",
                        color      = Color.White,
                        style      = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines   = 1,
                        overflow   = TextOverflow.Ellipsis,
                        modifier   = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        currentImage?.let { FileUtils.shareFile(context, it) }
                    }) {
                        Icon(Icons.Rounded.Share, null, tint = Color.White)
                    }
                    IconButton(onClick = {
                        currentImage?.let { FileUtils.editFile(context, it) }
                    }) {
                        Icon(Icons.Rounded.Edit, null, tint = Color.White)
                    }
                }
            }
        }

        // ── Bottom bar — page counter ─────────────────────────────────────────
        AnimatedVisibility(
            visible  = showBars && images.size > 1,
            enter    = fadeIn(),
            exit     = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.6f))
                    .navigationBarsPadding()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text  = "${pagerState.currentPage + 1} / ${images.size}",
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

// ─── Zoomable Image ───────────────────────────────────────────────────────────
// Key fix: only consume touch events when zoomed in (scale > 1)
// When scale == 1, let HorizontalPager handle the swipe gesture
@Composable
private fun ZoomableImage(file: FileItem, onClick: () -> Unit) {
    var scale  by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val zoom  = event.calculateZoom()
                        val pan   = event.calculatePan()

                        if (zoom != 1f) {
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            // Only consume zoom events — not pan when at scale 1
                            event.changes.forEach { it.consume() }
                        }

                        if (scale > 1f) {
                            offsetX += pan.x
                            offsetY += pan.y
                            event.changes.forEach { it.consume() }
                        }

                        // Reset offset when back to normal scale
                        if (scale <= 1f) {
                            scale   = 1f
                            offsetX = 0f
                            offsetY = 0f
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(file.file)
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX       = scale,
                    scaleY       = scale,
                    translationX = offsetX,
                    translationY = offsetY
                )
        )
    }
}