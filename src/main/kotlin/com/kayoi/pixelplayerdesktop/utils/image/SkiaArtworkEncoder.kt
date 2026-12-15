// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.image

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

        // Everything Skia hands back here (`Image`, `Surface`, `Data`) is a `Managed`
        // handle holding native memory, so every one of them has to be released on every
        // path, including the ones that throw. `Data.bytes` copies into a plain ByteArray,
        // which makes it safe to close the `Data` as soon as the copy has been taken.
        try {
            val flattened = when (format) {
                ArtworkImageFormat.JPEG -> flattenOnBlack(source)
                ArtworkImageFormat.PNG -> source
            }

            try {
                flattened.encodeToData(format.toSkiaFormat(), ArtworkFormatNormalizer.JPEG_QUALITY)
                    ?.let { data ->
                        try {
                            data.bytes
                        } finally {
                            data.close()
                        }
                    }
            } finally {
                // For PNG `flattened` is `source` itself, so it must not be closed twice;
                // for JPEG the outer finally releases `source` after the snapshot below.
                if (flattened !== source) flattened.close()
            }
        } finally {
            source.close()
        }
    }.getOrNull()

    private fun flattenOnBlack(source: Image): Image {
        val width = source.width
        val height = source.height
        val surface = Surface.makeRasterN32Premul(width, height)
        // The snapshot is a separate handle that outlives the surface, so it is returned
        // to the caller and closed there; closing the surface first only drops its own
        // reference to the pixels.
        try {
            val canvas = surface.canvas
            canvas.clear(Color.BLACK)
            canvas.drawImage(source, 0f, 0f)
            return surface.makeImageSnapshot()
        } finally {
            surface.close()
        }
    }

    private fun ArtworkImageFormat.toSkiaFormat(): EncodedImageFormat = when (this) {
        ArtworkImageFormat.PNG -> EncodedImageFormat.PNG
        ArtworkImageFormat.JPEG -> EncodedImageFormat.JPEG
    }
}
