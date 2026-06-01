package ru.mephi.schweppes.feature.redactor.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.skia.Image as SkiaImage

private const val MinGraphZoom = 0.5f
private const val MaxGraphZoom = 6f
private const val GraphZoomStep = 1.25f

@Composable
fun GraphPreviewPanel(
    pngBytes: ByteArray?,
    message: String?,
    diagnostics: List<String>,
    isLoading: Boolean,
    modifier: Modifier = Modifier,
) {
    val visibleDiagnostics = diagnostics.filter { diagnostic ->
        diagnostic.startsWith("ERROR:", ignoreCase = true)
    }
    val bitmap = remember(pngBytes) {
        pngBytes?.let { bytes ->
            runCatching {
                SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
            }.getOrNull()
        }
    }
    var zoom by remember(pngBytes) { mutableFloatStateOf(1f) }
    var offset by remember(pngBytes) { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(8.dp)
            .pointerInput(bitmap, zoom) {
                if (bitmap == null) return@pointerInput

                detectDragGestures { _, dragAmount ->
                    offset += dragAmount
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        when {
            isLoading -> CircularProgressIndicator()
            bitmap != null -> {
                Image(
                    bitmap = bitmap,
                    contentDescription = "SNePS graph preview",
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = offset.x
                            translationY = offset.y
                        },
                    contentScale = ContentScale.Fit,
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp),
                ) {
                    GraphZoomButton(
                        text = "-",
                        enabled = zoom > MinGraphZoom,
                        onClick = {
                            zoom = (zoom / GraphZoomStep).coerceAtLeast(MinGraphZoom)
                        },
                    )
                    GraphZoomButton(
                        text = "+",
                        enabled = zoom < MaxGraphZoom,
                        onClick = {
                            zoom = (zoom * GraphZoomStep).coerceAtMost(MaxGraphZoom)
                        },
                    )
                }

                if (visibleDiagnostics.isNotEmpty()) {
                    DiagnosticsBlock(
                        diagnostics = visibleDiagnostics,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(4.dp),
                    )
                }
            }
            !message.isNullOrBlank() -> Text(
                text = (listOf(message) + visibleDiagnostics).joinToString("\n"),
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun DiagnosticsBlock(
    diagnostics: List<String>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
            .padding(8.dp),
    ) {
        diagnostics.take(4).forEach { diagnostic ->
            Text(
                text = diagnostic,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun GraphZoomButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        enabled = enabled,
        modifier = Modifier
            .padding(horizontal = 2.dp)
            .size(28.dp),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.9f),
            contentColor = MaterialTheme.colorScheme.onSecondary,
            disabledContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
            disabledContentColor = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.45f),
        ),
        shape = RoundedCornerShape(8.dp),
        onClick = onClick,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
        )
    }
}
