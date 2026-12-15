// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.image

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ArtworkFormatNormalizerTest {

    private fun pngBytes(): ByteArray =
        byteArrayOf(0x89.toByte(), 0x50.toByte(), 0x4E.toByte(), 0x47.toByte(), 0x0D.toByte(), 0x0A.toByte(), 0x1A.toByte(), 0x0A.toByte()) + ByteArray(16)

    private fun jpegBytes(): ByteArray = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte()) + ByteArray(16)

    private fun webpBytes(chunk: String): ByteArray =
        "RIFF".toByteArray(Charsets.US_ASCII) + ByteArray(4) +
            "WEBP".toByteArray(Charsets.US_ASCII) + chunk.toByteArray(Charsets.US_ASCII) + ByteArray(16)

    private fun gifBytes(): ByteArray = "GIF89a".toByteArray(Charsets.US_ASCII) + ByteArray(16)

    private fun bmpBytes(): ByteArray {
        val bytes = ByteArray(64)
        bytes[0] = 'B'.code.toByte()
        bytes[1] = 'M'.code.toByte()
        bytes[14] = 40
        return bytes
    }

    @Test
    fun `png is passed through untouched`() {
        val source = pngBytes()
        var encoderCalled = false
        val result = assertNotNull(
            ArtworkFormatNormalizer.normalize(source) { _, _ ->
                encoderCalled = true
                null
            }
        )
        assertEquals("image/png", result.mimeType)
        assertSame(source, result.bytes)
        assertTrue(!encoderCalled, "an already-embeddable format must not be re-encoded")
    }

    @Test
    fun `jpeg is passed through untouched`() {
        val source = jpegBytes()
        var encoderCalled = false
        val result = assertNotNull(
            ArtworkFormatNormalizer.normalize(source) { _, _ ->
                encoderCalled = true
                null
            }
        )
        assertEquals("image/jpeg", result.mimeType)
        assertSame(source, result.bytes)
        assertTrue(!encoderCalled)
    }

    @Test
    fun `lossless webp is transcoded to png`() {
        val encoded = ByteArray(8) { 7 }
        val result = assertNotNull(
            ArtworkFormatNormalizer.normalize(webpBytes("VP8L")) { _, format ->
                assertEquals(ArtworkImageFormat.PNG, format)
                encoded
            }
        )
        assertEquals("image/png", result.mimeType)
        assertSame(encoded, result.bytes)
    }

    @Test
    fun `lossy webp is transcoded to jpeg`() {
        val encoded = ByteArray(8) { 9 }
        val result = assertNotNull(
            ArtworkFormatNormalizer.normalize(webpBytes("VP8 ")) { _, format ->
                assertEquals(ArtworkImageFormat.JPEG, format)
                encoded
            }
        )
        assertEquals("image/jpeg", result.mimeType)
        assertSame(encoded, result.bytes)
    }

    @Test
    fun `gif is transcoded to png because it cannot be embedded as-is`() {
        val encoded = ByteArray(8) { 3 }
        val result = assertNotNull(
            ArtworkFormatNormalizer.normalize(gifBytes()) { _, format ->
                assertEquals(ArtworkImageFormat.PNG, format)
                encoded
            }
        )
        assertEquals("image/png", result.mimeType)
    }

    @Test
    fun `bmp is transcoded to png rather than embedded uncompressed`() {
        val encoded = ByteArray(8) { 5 }
        val result = assertNotNull(
            ArtworkFormatNormalizer.normalize(bmpBytes()) { _, format ->
                assertEquals(ArtworkImageFormat.PNG, format)
                encoded
            }
        )
        assertEquals("image/png", result.mimeType)
        assertSame(encoded, result.bytes)
    }

    @Test
    fun `undecodable bytes produce null`() {
        assertNull(ArtworkFormatNormalizer.normalize("nope".toByteArray()) { _, _ -> ByteArray(4) })
    }

    @Test
    fun `a failed encode produces null rather than empty art`() {
        assertNull(ArtworkFormatNormalizer.normalize(webpBytes("VP8 ")) { _, _ -> null })
    }

    @Test
    fun `an empty encode result is rejected`() {
        assertNull(ArtworkFormatNormalizer.normalize(webpBytes("VP8 ")) { _, _ -> ByteArray(0) })
    }
}
