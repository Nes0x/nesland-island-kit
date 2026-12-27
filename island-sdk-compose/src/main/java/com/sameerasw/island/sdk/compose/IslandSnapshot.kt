package com.sameerasw.island.sdk.compose

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

private const val INITIAL_SNAPSHOT_DELAY_MS = 200L

@Composable
fun Modifier.islandSnapshot(intervalMs: Long = 500L, onSnapshot: (Bitmap) -> Unit): Modifier {
    val layer = rememberGraphicsLayer()
    val latest = rememberUpdatedState(onSnapshot)
    LaunchedEffect(layer, intervalMs) {
        delay(INITIAL_SNAPSHOT_DELAY_MS)
        while (true) {
            try {
                val bitmap = layer.toImageBitmap().asAndroidBitmap()
                latest.value(bitmap.copy(Bitmap.Config.ARGB_8888, false))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
            }
            delay(intervalMs.coerceAtLeast(1L))
        }
    }
    return drawWithContent {
        layer.record { this@drawWithContent.drawContent() }
        drawLayer(layer)
    }
}
