// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.image

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Exercises the real Skia encoder rather than a stubbed one.
 *
 * The other tests inject a fake encoder so the format-selection logic can be checked
 * deterministically. This one covers the part that only a real encode can prove: that a
 * WebP actually decodes, re-encodes and comes back out as a valid PNG or JPEG, and that
 * a transparent image does not fail JPEG encoding. Skia is headless-capable, so this needs
 * no window.
 */
class SkiaArtworkEncoderTest {

    @Test
    fun `a decoded image re-encodes to png`() {
        val surface = org.jetbrains.skia.Surface.makeRasterN32Premul(8, 8)
        surface.canvas.clear(0xFF336699.toInt())
        val pngSource = surface.makeImageSnapshot()
            .encodeToData(org.jetbrains.skia.EncodedImageFormat.PNG)
            ?.bytes
        assertNotNull(pngSource)

        val encoded = SkiaArtworkEncoder.encode(pngSource, ArtworkImageFormat.PNG)
        assertNotNull(encoded)
        val info = assertNotNull(ImageDecoder.peek(encoded))
        assertEquals("image/png", info.embeddableMimeType)
    }

    @Test
    fun `a transparent image still encodes to jpeg by compositing over black`() {
        val surface = org.jetbrains.skia.Surface.makeRasterN32Premul(8, 8)
        surface.canvas.clear(0x00000000)
        val pngSource = surface.makeImageSnapshot()
            .encodeToData(org.jetbrains.skia.EncodedImageFormat.PNG)
            ?.bytes
        assertNotNull(pngSource)

        val encoded = SkiaArtworkEncoder.encode(pngSource, ArtworkImageFormat.JPEG)
        assertNotNull(encoded)
        assertTrue(encoded.isNotEmpty())
        val info = assertNotNull(ImageDecoder.peek(encoded))
        assertEquals("image/jpeg", info.embeddableMimeType)
    }

    @Test
    fun `webp bytes are accepted by the real encoder path`() {
        val surface = org.jetbrains.skia.Surface.makeRasterN32Premul(8, 8)
        surface.canvas.clear(0xFFAA3355.toInt())
        val webpSource = surface.makeImageSnapshot()
            .encodeToData(org.jetbrains.skia.EncodedImageFormat.WEBP)
            ?.bytes
        assertNotNull(webpSource, "this runtime must be able to produce webp to test the path")

        val normalized = assertNotNull(
            ArtworkFormatNormalizer.normalize(webpSource, SkiaArtworkEncoder::encode)
        )
        val info = assertNotNull(ImageDecoder.peek(normalized.bytes))
        assertTrue(info.embeddableMimeType in setOf("image/png", "image/jpeg"))
    }

    @Test
    fun `a real bmp is transcoded to a valid png`() {
        // Build a genuine BMP through ImageIO so this exercises the real decoder path,
        // not a hand-written header.
        val image = java.awt.image.BufferedImage(16, 16, java.awt.image.BufferedImage.TYPE_INT_RGB)
        image.createGraphics().apply {
            color = java.awt.Color(10, 120, 200)
            fillRect(0, 0, 16, 16)
            dispose()
        }
        val bmpBytes = java.io.ByteArrayOutputStream().use { out ->
            javax.imageio.ImageIO.write(image, "bmp", out)
            out.toByteArray()
        }

        val normalized = assertNotNull(
            ArtworkFormatNormalizer.normalize(bmpBytes, SkiaArtworkEncoder::encode)
        )
        assertEquals("image/png", normalized.mimeType)
        assertTrue(
            normalized.bytes.size < bmpBytes.size,
            "png transcode should be smaller than the uncompressed bmp (${normalized.bytes.size} vs ${bmpBytes.size})"
        )
    }

    @Test
    fun `garbage input returns null instead of throwing`() {
        assertEquals(null, SkiaArtworkEncoder.encode(ByteArray(32), ArtworkImageFormat.PNG))
    }
}
