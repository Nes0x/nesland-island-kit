package pl.nes0x.islandkit.cards.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import android.util.Base64
import androidx.core.graphics.scale
import pl.nes0x.islandkit.cards.configuration.exceedsEmbeddedImageLimit

fun decodeEmbeddedImage(encoded: String, maxSide: Int): Bitmap? {
    if (maxSide <= 0 || encoded.exceedsEmbeddedImageLimit() || encoded.isBlank()) return null
    return try {
        val bytes = Base64.decode(encoded, Base64.DEFAULT)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val largest = maxOf(bounds.outWidth, bounds.outHeight)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (largest / sample / 2 >= maxSide) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
        val scale = maxSide.toFloat() / maxOf(bitmap.width, bitmap.height)
        if (scale >= 1) return bitmap
        val resized = bitmap.scale(
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true,
        )
        // Only the private intermediate can be recycled. Published bitmaps may still be drawn.
        if (resized !== bitmap) bitmap.recycle()
        resized
    } catch (_: IllegalArgumentException) {
        null
    }
}

private const val ICON_SIZE = 64

fun renderEntryIcon(emoji: String, base64Image: String): Bitmap? =
    renderEntryIcon(emoji, base64Image, ICON_SIZE)

/** Larger native card assets retain a bounded decode; compact callers keep the original size. */
fun renderEntryIcon(emoji: String, base64Image: String, requestedSize: Int): Bitmap? {
    val size = requestedSize.coerceIn(ICON_SIZE, 256)
    decodeEmbeddedImage(base64Image, size)?.let { return it }
    if (emoji.isBlank()) return null
    val bitmap = createBitmap(size, size)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 46f * size / ICON_SIZE
        textAlign = Paint.Align.CENTER
    }
    val label = emoji.take(64)
    val width = paint.measureText(label)
    if (width > size) paint.textSize *= size / width
    val center = size / 2f
    Canvas(bitmap).drawText(label, center, center - (paint.descent() + paint.ascent()) / 2, paint)
    return bitmap
}
