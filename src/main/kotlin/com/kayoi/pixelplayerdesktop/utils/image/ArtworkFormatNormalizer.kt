// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.image

/**
 * Converts a user-picked cover image into a format the tag writers can actually embed.
 *
 * jaudiotagger's image table only knows jpeg, png, gif and bmp, so an arbitrary image has
 * to be normalised before it reaches `ArtworkFactory`. Only a source that is already PNG
 * or JPEG is embedded verbatim; everything else is transcoded, to PNG when the source is
 * lossless and to JPEG when it is lossy. That keeps a PNG from degrading through a JPEG
 * round trip, and avoids carrying a lossless encode of an already-lossy source, which only
 * wastes space. BMP is the exception that proves the rule: it is lossless, but it is also
 * stored uncompressed, so it is transcoded to PNG rather than embedded as a huge payload.
 *
 * Animation cannot survive either target format, so only the first frame is kept.
 */
object ArtworkFormatNormalizer {

    /** JPEG quality for re-encoded covers, high enough that it is not visibly lossy. */
    const val JPEG_QUALITY = 92

    /** Bytes ready to embed, with the MIME type that actually describes them. */
    class NormalizedArtwork(val bytes: ByteArray, val mimeType: String)

    /**
     * Normalises [bytes] into an embeddable format.
     *
     * A source that is already PNG or JPEG is returned untouched, since re-encoding would
     * only lose quality. GIF, WebP and BMP are transcoded: GIF because an animated file
     * cannot survive a single-frame tag, WebP because jaudiotagger cannot represent it,
     * and BMP because `ImageDecoder` reports no embeddable MIME type for it. BMP is
     * lossless but stored uncompressed, so it goes to PNG specifically, avoiding an
     * embedded payload roughly ten times larger than the image needs.
     *
     * [encode] performs the actual encode and is injected so this logic can be exercised
     * without a graphics surface. Returns null when the bytes are not a recognised image
     * or the encode fails.
     */
    fun normalize(
        bytes: ByteArray,
        encode: (bytes: ByteArray, format: ArtworkImageFormat) -> ByteArray?
    ): NormalizedArtwork? {
        val info = ImageDecoder.peek(bytes) ?: return null

        info.embeddableMimeType?.let { mimeType ->
            return NormalizedArtwork(bytes = bytes, mimeType = mimeType)
        }

        val target = if (info.isLossless) ArtworkImageFormat.PNG else ArtworkImageFormat.JPEG
        val encoded = encode(bytes, target)
        if (encoded == null || encoded.isEmpty()) return null

        return NormalizedArtwork(bytes = encoded, mimeType = target.mimeType)
    }
}

enum class ArtworkImageFormat(val mimeType: String) {
    PNG("image/png"),
    JPEG("image/jpeg")
}
