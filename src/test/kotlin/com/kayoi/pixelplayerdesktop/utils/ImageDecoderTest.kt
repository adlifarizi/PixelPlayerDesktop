// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.image

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ImageDecoderTest {

    private fun pngBytes(): ByteArray =
        byteArrayOf(0x89.toByte(), 0x50.toByte(), 0x4E.toByte(), 0x47.toByte(), 0x0D.toByte(), 0x0A.toByte(), 0x1A.toByte(), 0x0A.toByte()) +
            ByteArray(16)

    private fun jpegBytes(): ByteArray = jpegHeader() + ByteArray(16)

    private fun jpegHeader(): ByteArray =
        byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())

    private fun gifBytes(header: String): ByteArray = header.toByteArray(Charsets.US_ASCII) + ByteArray(16)

    private fun webpBytes(chunk: String): ByteArray =
        "RIFF".toByteArray(Charsets.US_ASCII) +
            ByteArray(4) +
            "WEBP".toByteArray(Charsets.US_ASCII) +
            chunk.toByteArray(Charsets.US_ASCII) +
            ByteArray(16)

    /**
     * A structurally valid BMP header: "BM", four zero reserved bytes, then a
     * BITMAPINFOHEADER size of 40 at offset 14.
     */
    private fun bmpBytes(dibHeaderSize: Int = 40): ByteArray {
        val bytes = ByteArray(64)
        bytes[0] = 'B'.code.toByte()
        bytes[1] = 'M'.code.toByte()
        bytes[14] = (dibHeaderSize and 0xFF).toByte()
        bytes[15] = ((dibHeaderSize shr 8) and 0xFF).toByte()
        return bytes
    }

    /**
     * A RIFF header cut off before the WEBP form type at offset 8 is complete. `formType`
     * is placed at offset 8, clipped to the requested [totalSize], so the result can be
     * any length from 4 bytes up — the point is what is missing, not what is present.
     */
    private fun truncatedRiffBytes(totalSize: Int, formType: String = ""): ByteArray {
        val bytes = ByteArray(totalSize)
        "RIFF".toByteArray(Charsets.US_ASCII).copyInto(bytes)
        if (formType.isNotEmpty() && totalSize > 8) {
            formType.toByteArray(Charsets.US_ASCII)
                .copyInto(bytes, destinationOffset = 8, endIndex = minOf(formType.length, totalSize - 8))
        }
        return bytes
    }

    @Test
    fun `png is recognised as lossless and embeddable`() {
        val info = assertNotNull(ImageDecoder.peek(pngBytes()))
        assertTrue(info.isLossless)
        assertEquals("image/png", info.embeddableMimeType)
    }

    @Test
    fun `jpeg is recognised as lossy and embeddable`() {
        val info = assertNotNull(ImageDecoder.peek(jpegBytes()))
        assertTrue(!info.isLossless)
        assertEquals("image/jpeg", info.embeddableMimeType)
    }

    @Test
    fun `bmp is lossless but transcoded rather than embedded raw`() {
        val info = assertNotNull(ImageDecoder.peek(bmpBytes()))
        assertTrue(info.isLossless)
        assertNull(info.embeddableMimeType, "bmp must be transcoded: it is uncompressed and bloats tags")
    }

    @Test
    fun `bmp is recognised across valid DIB header sizes`() {
        for (size in listOf(40, 108, 124)) {
            assertNotNull(ImageDecoder.peek(bmpBytes(size)), "DIB header size $size should be accepted")
        }
        assertNull(ImageDecoder.peek(bmpBytes(9999)), "an implausible DIB header size is not a BMP")
    }

    @Test
    fun `a text file starting with BM is not mistaken for a bitmap`() {
        val text = "BMW is a car brand, not an image file at all.".toByteArray(Charsets.US_ASCII)
        assertNull(ImageDecoder.peek(text))
    }

    @Test
    fun `cache extensions follow the payload`() {
        assertEquals("png", ImageDecoder.cacheExtension(pngBytes()))
        assertEquals("jpg", ImageDecoder.cacheExtension(jpegBytes()))
        assertEquals("gif", ImageDecoder.cacheExtension(gifBytes("GIF89a")))
        assertEquals("bmp", ImageDecoder.cacheExtension(bmpBytes()))
        assertEquals("webp", ImageDecoder.cacheExtension(webpBytes("VP8 ")))
        // Unknown content must still produce a usable name rather than throwing.
        assertEquals("jpg", ImageDecoder.cacheExtension("nonsense".toByteArray()))
    }

    @Test
    fun `cache extension of a four byte riff header falls back instead of throwing`() {
        // "RIFF" alone: isWebp used to index offsets 8..11 without checking the length,
        // and cacheExtension had no length guard of its own to catch it.
        assertEquals("jpg", ImageDecoder.cacheExtension(truncatedRiffBytes(totalSize = 4)))
    }

    @Test
    fun `cache extension of an eight byte riff header falls back instead of throwing`() {
        // Exactly the shape that threw ArrayIndexOutOfBoundsException: offset 8 is the
        // first byte past the end of the array.
        assertEquals("jpg", ImageDecoder.cacheExtension(truncatedRiffBytes(totalSize = 8)))
    }

    @Test
    fun `cache extension of an eleven byte riff header falls back instead of throwing`() {
        // "RIFF", four size bytes, then "WEB" — one byte short of the WEBP form type, so
        // it is not a webp and must take the unknown-content fallback.
        assertEquals("jpg", ImageDecoder.cacheExtension(truncatedRiffBytes(totalSize = 11, formType = "WEB")))
    }

    @Test
    fun `gif is recognised but never passed through`() {
        for (header in listOf("GIF87a", "GIF89a")) {
            val info = assertNotNull(ImageDecoder.peek(gifBytes(header)))
            assertTrue(info.isLossless)
            assertNull(info.embeddableMimeType, "gif must be transcoded, not embedded raw")
        }
    }

    @Test
    fun `lossless webp is detected from its VP8L chunk`() {
        val info = assertNotNull(ImageDecoder.peek(webpBytes("VP8L")))
        assertTrue(info.isLossless)
        assertNull(info.embeddableMimeType)
    }

    @Test
    fun `lossy webp is detected from its VP8 chunk`() {
        val info = assertNotNull(ImageDecoder.peek(webpBytes("VP8 ")))
        assertTrue(!info.isLossless)
        assertNull(info.embeddableMimeType)
    }

    @Test
    fun `unknown bytes are rejected`() {
        assertNull(ImageDecoder.peek("not an image at all".toByteArray()))
    }

    @Test
    fun `too short input is rejected rather than throwing`() {
        assertNull(ImageDecoder.peek(ByteArray(0)))
        assertNull(ImageDecoder.peek(byteArrayOf(0x89.toByte(), 0x50)))
    }

    @Test
    fun `tiff and avif are rejected because skia cannot decode them here`() {
        val tiffLittle = byteArrayOf(0x49.toByte(), 0x49.toByte(), 0x2A.toByte(), 0x00.toByte()) + ByteArray(20)
        val avif = ByteArray(4) +
            "ftyp".toByteArray(Charsets.US_ASCII) +
            "avif".toByteArray(Charsets.US_ASCII) +
            ByteArray(16)
        assertNull(ImageDecoder.peek(tiffLittle), "tiff must not be accepted as a cover source")
        assertNull(ImageDecoder.peek(avif), "avif must not be accepted as a cover source")
    }

    @Test
    fun `a file extension cannot lie about the content`() {
        // The reported type comes from the bytes, so a .jpg-named PNG still resolves to png.
        val info = assertNotNull(ImageDecoder.peek(pngBytes()))
        assertEquals("image/png", info.embeddableMimeType)
    }
}
