// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.image

/**
 * Identifies an image by its magic bytes.
 *
 * The cover pickers used to derive the MIME type from the *file extension*, which
 * silently labelled every GIF, BMP and unrecognised image as `image/jpeg`. Tag writers
 * then embedded the real bytes under a false MIME, so anything trusting that MIME
 * decoded the frame with the wrong codec. Sniffing the content instead means the
 * reported type always matches the bytes that are actually written.
 *
 * Only formats this app can both decode and re-encode are recognised. TIFF and AVIF are
 * deliberately absent: Skia (the encoder) cannot read either in this build, so offering
 * them would let the user pick a file that must then fail.
 */
object ImageDecoder {

    private val PNG_SIGNATURE = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    )

    /**
     * `BITMAPINFOHEADER` and its successors. A real BMP declares one of these at offset
     * 14; the two-letter `BM` prefix alone is far too weak a signal to identify a file.
     */
    private val VALID_BMP_DIB_HEADER_SIZES = setOf(12, 40, 52, 56, 64, 108, 124)

    /**
     * The formats [sniff] can recognise, each with the extension its cache file gets.
     *
     * Both [peek] and [cacheExtension] derive from this single list, so a format cannot be
     * added to the sniffing chain with a MIME type but forgotten in the cache naming (or
     * vice versa). That drift is exactly how `cacheExtension` ended up without the length
     * guard `peek` had, letting a truncated "RIFF" header throw out of the cache writers.
     */
    private enum class SniffedFormat(val cacheExtension: String) {
        PNG("png"),
        JPEG("jpg"),
        GIF("gif"),
        BMP("bmp"),
        WEBP("webp")
    }

    internal fun peek(bytes: ByteArray): DecodedImageInfo? {
        // Nothing this short can be a complete image. Every check in [sniff] is itself
        // bounds-checked, so this early exit is about plausibility, not memory safety.
        if (bytes.size < 12) return null

        return when (sniff(bytes)) {
            SniffedFormat.PNG ->
                DecodedImageInfo(isLossless = true, embeddableMimeType = "image/png")

            SniffedFormat.JPEG ->
                DecodedImageInfo(isLossless = false, embeddableMimeType = "image/jpeg")

            // An animated GIF cannot survive a single-frame tag, so it is transcoded
            // rather than embedded: only frame one is kept.
            SniffedFormat.GIF ->
                DecodedImageInfo(isLossless = true, embeddableMimeType = null)

            // BMP is lossless but stored uncompressed, so passing it through would embed
            // a payload roughly ten times larger than needed. It is transcoded to PNG.
            SniffedFormat.BMP ->
                DecodedImageInfo(isLossless = true, embeddableMimeType = null)

            SniffedFormat.WEBP ->
                DecodedImageInfo(isLossless = isLosslessWebp(bytes), embeddableMimeType = null)

            null -> null
        }
    }

    /**
     * Extension matching the sniffed payload, for artwork cache filenames.
     *
     * Kept here so every cache writer names files the same way. Previously the scanner
     * and the metadata editor both hardcoded `.jpg`, so a PNG sat in the cache under a
     * `.jpg` name: the bytes were right but the name lied about them, which is what makes
     * any extension-based lookup or tooling infer the wrong format.
     *
     * Unknown content falls back to "jpg" so callers always get a usable filename. That
     * includes input too short to sniff: callers pass whatever the source file held, and
     * a truncated artwork is not a reason to fail the scan that is caching it.
     */
    internal fun cacheExtension(bytes: ByteArray): String =
        sniff(bytes)?.cacheExtension ?: "jpg"

    /**
     * The single sniffing chain both public entry points share.
     *
     * Bounds safety lives here and only here: every branch must tolerate arrays of any
     * length, down to empty, because [cacheExtension] passes through unvetted bytes.
     */
    private fun sniff(bytes: ByteArray): SniffedFormat? = when {
        bytes.matchesPrefix(PNG_SIGNATURE) -> SniffedFormat.PNG
        bytes.matchesPrefix(0xFF, 0xD8, 0xFF) -> SniffedFormat.JPEG
        bytes.startsWithAscii("GIF87a") || bytes.startsWithAscii("GIF89a") -> SniffedFormat.GIF
        isBmp(bytes) -> SniffedFormat.BMP
        isWebp(bytes) -> SniffedFormat.WEBP
        else -> null
    }

    /**
     * A real BMP has zero in its four reserved bytes and a known DIB header size at
     * offset 14. Checking those stops, say, a text file beginning with "BM" from being
     * accepted as an image.
     */
    private fun isBmp(bytes: ByteArray): Boolean {
        if (bytes.size < 18) return false
        if (bytes[0] != 'B'.code.toByte() || bytes[1] != 'M'.code.toByte()) return false
        for (index in 6..9) {
            if (bytes[index] != 0.toByte()) return false
        }
        val dibHeaderSize = (bytes[14].toInt() and 0xFF) or
            ((bytes[15].toInt() and 0xFF) shl 8) or
            ((bytes[16].toInt() and 0xFF) shl 16) or
            ((bytes[17].toInt() and 0xFF) shl 24)
        return dibHeaderSize in VALID_BMP_DIB_HEADER_SIZES
    }

    /**
     * RIFF container with a WEBP form type at offset 8.
     *
     * The length check is load-bearing: the "RIFF" prefix only spans the first four bytes,
     * so without it a truncated header (4..11 bytes) indexes past the end of the array.
     */
    private fun isWebp(bytes: ByteArray): Boolean =
        bytes.size >= 12 &&
            bytes.startsWithAscii("RIFF") &&
            bytes[8] == 'W'.code.toByte() &&
            bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() &&
            bytes[11] == 'P'.code.toByte()

    /**
     * WebP stores its first chunk at offset 12. `VP8L` is the lossless bitstream, while
     * `VP8 ` is lossy and `VP8X` is the extended container, which is treated as lossy
     * because it is most often used for alpha or animation over a lossy payload.
     */
    private fun isLosslessWebp(bytes: ByteArray): Boolean =
        bytes.size >= 16 &&
            bytes[12] == 'V'.code.toByte() &&
            bytes[13] == 'P'.code.toByte() &&
            bytes[14] == '8'.code.toByte() &&
            bytes[15] == 'L'.code.toByte()

    private fun ByteArray.matchesPrefix(prefix: ByteArray): Boolean {
        if (size < prefix.size) return false
        for (index in prefix.indices) {
            if (this[index] != prefix[index]) return false
        }
        return true
    }

    private fun ByteArray.matchesPrefix(vararg prefix: Int): Boolean {
        if (size < prefix.size) return false
        for (index in prefix.indices) {
            if (this[index] != prefix[index].toByte()) return false
        }
        return true
    }

    private fun ByteArray.startsWithAscii(text: String): Boolean {
        if (size < text.length) return false
        for (index in text.indices) {
            if (this[index] != text[index].code.toByte()) return false
        }
        return true
    }
}

/**
 * What the decoded source turned out to be. `embeddableMimeType` is non-null when the
 * source is already a format the tag writers accept without re-encoding.
 */
internal class DecodedImageInfo(
    val isLossless: Boolean,
    val embeddableMimeType: String?
)
