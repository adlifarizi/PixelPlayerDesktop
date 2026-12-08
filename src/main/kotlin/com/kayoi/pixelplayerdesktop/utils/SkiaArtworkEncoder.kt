package com.kayoi.pixelplayerdesktop.utils

import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.Color
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.Surface

/**
 * Encodes cover bytes into PNG or JPEG using Skia.
 *
 * Skia is already the decode path for artwork in this app, so this adds no dependency and
 * keeps behaviour identical across platforms rather than depending on which `ImageIO` SPI
 * plugins happen to be installed in the runtime JRE.
 *
 * JPEG has no alpha channel. Rather than letting the encoder silently drop transparency,
 * the image is composited over black first, which matches how a transparent cover already
 * looks against the app's dark surfaces.
 */
object SkiaArtworkEncoder {

    fun encode(bytes: ByteArray, format: ArtworkImageFormat): ByteArray? = runCatching {
        val source = Image.makeFromEncoded(bytes)

        val flattened = when (format) {
            ArtworkImageFormat.JPEG -> flattenOnBlack(source)
            ArtworkImageFormat.PNG -> source
        }

        flattened.encodeToData(format.toSkiaFormat(), ArtworkFormatNormalizer.JPEG_QUALITY)
            ?.bytes
    }.getOrNull()

    private fun flattenOnBlack(source: Image): Image {
        val width = source.width
        val height = source.height
        val surface = Surface.makeRasterN32Premul(width, height)
        val canvas = surface.canvas
        canvas.clear(Color.BLACK)
        canvas.drawImage(source, 0f, 0f)
        return surface.makeImageSnapshot()
    }

    private fun ArtworkImageFormat.toSkiaFormat(): EncodedImageFormat = when (this) {
        ArtworkImageFormat.PNG -> EncodedImageFormat.PNG
        ArtworkImageFormat.JPEG -> EncodedImageFormat.JPEG
    }
}
