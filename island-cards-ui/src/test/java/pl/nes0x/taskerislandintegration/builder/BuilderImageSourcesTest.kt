package pl.nes0x.taskerislandintegration.builder

import android.graphics.Bitmap
import android.graphics.Color
import java.io.ByteArrayOutputStream
import java.io.IOException
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pl.nes0x.islandkit.cards.configuration.exceedsEmbeddedImageLimit
import pl.nes0x.islandkit.cards.ui.decodeEmbeddedImage
import pl.nes0x.islandkit.cards.ui.renderEntryIcon

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BuilderImageSourcesTest {
    @Test fun nativeIconDecodeIsBoundedAndTheOriginalOverloadKeepsItsSize() {
        val bitmap = Bitmap.createBitmap(512, 256, Bitmap.Config.ARGB_8888)
        val encoded = ByteArrayOutputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            android.util.Base64.encodeToString(it.toByteArray(), android.util.Base64.NO_WRAP)
        }
        bitmap.recycle()
        assertNull(decodeEmbeddedImage(encoded, 0))
        assertNull(decodeEmbeddedImage(encoded, -1))
        assertEquals(64, renderEntryIcon("", encoded)?.width)
        val large = requireNotNull(renderEntryIcon("", encoded, 114))
        assertEquals(114, large.width)
        assertEquals(57, large.height)
        assertEquals(256, renderEntryIcon("", encoded, Int.MAX_VALUE)?.width)
    }

    @Test fun remoteImageRequiresDirectHttpsWithoutCredentialsOrCustomPort() {
        val url = "https://example.com/image.jpg?size=800"
        assertEquals(url, imageHttpsUrl("  $url  ")?.toExternalForm())
        listOf(
            "http://example.com/photo", "file:///test.png", "content://picker/test",
            "https://name:password@example.com/photo", "https://example.com:8080/photo",
            "//example.com/photo", "https://", "https://example.com/" + "a".repeat(MAX_IMAGE_URL_LENGTH),
        ).forEach { assertNull(it, imageHttpsUrl(it)) }
    }

    @Test fun imageInputIsBoundedEvenWhenTheServerOrProviderDoesNotReportSize() {
        val bytes = byteArrayOf(1, 2, 3)
        assertArrayEquals(bytes, bytes.inputStream().readImageBytes(3))
        assertThrows(IOException::class.java) { bytes.inputStream().readImageBytes(2) }
        assertThrows(IOException::class.java) { bytes.inputStream().readImageBytes(3) { false } }
    }

    @Test fun imageEncodingScalesAndKeepsTransparencyWithinTheExistingPayloadLimit() {
        val bitmap = Bitmap.createBitmap(640, 320, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.TRANSPARENT)
        bitmap.setPixel(320, 160, Color.RED)
        val raw = ByteArrayOutputStream().use {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            it.toByteArray()
        }
        try {
            val encoded = encodeImportedImage(raw, 96)
            assertFalse(encoded.exceedsEmbeddedImageLimit())
            val decoded = requireNotNull(decodeEmbeddedImage(encoded, 96))
            assertEquals(96, decoded.width)
            assertEquals(48, decoded.height)
            assertEquals(Color.TRANSPARENT, decoded.getPixel(0, 0))
            decoded.recycle()
        } finally {
            bitmap.recycle()
        }
    }
}