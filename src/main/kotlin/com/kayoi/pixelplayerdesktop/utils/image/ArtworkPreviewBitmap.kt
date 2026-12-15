// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.image

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Codec
import org.jetbrains.skia.Data
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.Rect
import org.jetbrains.skia.SamplingMode
import org.jetbrains.skia.Surface
import kotlin.math.roundToInt

/**
 * Turns encoded cover art into a small bitmap suitable for a dialog thumbnail.
 *
 * The obvious approach, `Image.makeFromEncoded(...).toComposeImageBitmap()`, hides two
 * problems that matter in a desktop app with a deliberately small heap:
 *
 *  1. `toComposeImageBitmap()` merely wraps the Skia image; the actual decode and any
 *     scaling happen lazily when Compose draws it, i.e. on the UI thread. A large cover
 *     therefore stalls the frame that first shows the preview.
 *  2. The wrapped image keeps the full-resolution pixels. A 48MP photo needs roughly
 *     192 MB for one ARGB buffer, which is half of this app's entire `-Xmx384m` heap.
 *
 * This mirrors the display path in `AsyncArtworkImage`: a [Codec] reports the dimensions
 * cheaply, the codec decodes directly at a reduced sample size when its format supports
 * that, and the result is scaled once to at most [MAX_PREVIEW_DIMENSION] on its longest
 * edge. A preview is a ~190 dp thumbnail, so 1024 px leaves comfortable headroom even at
 * 3x display density while capping the retained buffer at about 4 MB.
 *
 * JPEG is the case that motivated this and the common case for photos: Skia decodes it at
 * 1/2, 1/4 or 1/8 of its dimensions, so a 48MP photo peaks at roughly 3 MB instead of
 * 192 MB. Skia's PNG decoder has no equivalent, so a PNG that cannot be sampled is
 * decoded at full size only while it stays inside [MAX_FULL_DECODE_PIXELS]; anything
 * larger is refused. That trades an unusually large PNG for a bounded heap instead of a
 * multi-hundred-megabyte spike.
 *
 * Skia resources are reference-counted and none of [Data], [Codec], [Bitmap], [Surface]
 * or [Image] is garbage collected promptly, so each one is closed on every exit path.
 * The one exception is the final [Bitmap] or snapshot, whose ownership transfers to the
 * returned [ImageBitmap]; closing it would pull the pixels out from under Compose.
 *
 * Every failure maps to null rather than an exception, so callers can keep their existing
 * "could not decode" error handling.
 */
object ArtworkPreviewBitmap {

    /**
     * Longest edge of the returned preview. The dialogs render the preview at 170-190 dp,
     * so this is already above what a high-density display needs; larger only costs heap.
     */
    const val MAX_PREVIEW_DIMENSION = 1024

    /** Same ceiling as the artwork display path: refuse to even inspect absurd payloads. */
    private const val MAX_FILE_SIZE_BYTES = 30 * 1024 * 1024

    /**
     * Same dimension ceiling as the display path. A decoded preview is bounded by the
     * sample factor rather than by this cap, so this only rejects images whose dimensions
     * suggest a decompression bomb or a non-image that happens to open as one.
     */
    private const val MAX_DIMENSION_CAP = 8192

    /**
     * Ceiling for the full-resolution fallback used when a codec cannot subsample.
     *
     * 16 MP expands to a 64 MB ARGB buffer, which is the largest transient allocation this
     * preview path is willing to make; beyond that a cover is refused rather than risking
     * an OutOfMemoryError on the app's 384 MB heap.
     */
    private const val MAX_FULL_DECODE_PIXELS = 16_000_000L

    /**
     * Decodes [bytes] (PNG or JPEG) into a preview bounded by [maxDimension].
     *
     * Returns null when the input is empty, oversized, not decodable, or whose dimensions
     * exceed the sanity cap.
     */
    fun decode(bytes: ByteArray, maxDimension: Int = MAX_PREVIEW_DIMENSION): ImageBitmap? {
        if (bytes.isEmpty() || bytes.size > MAX_FILE_SIZE_BYTES) return null
        val target = maxDimension.coerceAtLeast(1)

        val data = try {
            Data.makeFromBytes(bytes)
        } catch (_: Throwable) {
            return null
        }

        val codec = try {
            Codec.makeFromData(data)
        } catch (_: Throwable) {
            data.close()
            return null
        }

        try {
            val origW = codec.width
            val origH = codec.height
            if (origW <= 0 || origH <= 0 || origW > MAX_DIMENSION_CAP || origH > MAX_DIMENSION_CAP) {
                return null
            }

            // Codec-level sampling is what keeps peak memory low: the decoder produces
            // roughly target-sized pixels instead of a full-resolution buffer that would
            // then have to be scaled down and held alongside its own copy.
            val longestEdge = maxOf(origW, origH)
            val sample = when {
                longestEdge.toLong() >= target.toLong() * 8 -> 8
                longestEdge.toLong() >= target.toLong() * 4 -> 4
                longestEdge.toLong() >= target.toLong() * 2 -> 2
                else -> 1
            }

            // Skia accepts only the dimensions it derives itself, which for JPEG are the
            // rounded-up quotients; the floor of 3001/2 is rejected while 1501 is fine.
            val sampledW = ((origW + sample - 1) / sample).coerceAtLeast(1)
            val sampledH = ((origH + sample - 1) / sample).coerceAtLeast(1)

            var source = decodeToBitmap(codec, sampledW, sampledH)
            if (source == null && sample > 1) {
                // Formats such as PNG reject any scaled request. Fall back to a full decode
                // only when its buffer is affordable; the size check above already rejected
                // obviously oversized dimensions, this bounds the expanded pixels too.
                val pixelCount = origW.toLong() * origH.toLong()
                if (pixelCount <= MAX_FULL_DECODE_PIXELS) {
                    source = decodeToBitmap(codec, origW, origH)
                }
            }
            if (source == null) return null

            if (source.width <= target && source.height <= target) {
                return try {
                    source.asComposeImageBitmap()
                } catch (_: Throwable) {
                    source.close()
                    null
                }
            }

            var surface: Surface? = null
            var sourceImage: Image? = null
            return try {
                val scale = target.toFloat() / maxOf(source.width, source.height)
                val targetW = (source.width * scale).roundToInt().coerceAtLeast(1)
                val targetH = (source.height * scale).roundToInt().coerceAtLeast(1)

                val rasterSurface = Surface.makeRasterN32Premul(targetW, targetH)
                surface = rasterSurface
                val image = Image.makeFromBitmap(source)
                sourceImage = image

                rasterSurface.canvas.drawImageRect(
                    image,
                    Rect.makeWH(source.width.toFloat(), source.height.toFloat()),
                    Rect.makeWH(targetW.toFloat(), targetH.toFloat()),
                    SamplingMode.MITCHELL,
                    null,
                    true
                )

                val snapshot = rasterSurface.makeImageSnapshot()
                try {
                    snapshot.toComposeImageBitmap()
                } catch (_: Throwable) {
                    snapshot.close()
                    null
                }
            } catch (_: Throwable) {
                null
            } finally {
                // The returned bitmap owns its own surface pixels, so every intermediate
                // Skia object can be released here on success and failure alike.
                sourceImage?.close()
                surface?.close()
                source.close()
            }
        } catch (_: Throwable) {
            // Belt and braces: the body already handles its own failures, but a caller
            // relying on "null means unavailable" must never see an exception escape.
            return null
        } finally {
            codec.close()
            data.close()
        }
    }

    /**
     * Decodes [codec] into a bitmap of exactly [width] by [height].
     *
     * The bitmap is closed here unless it is returned; ownership of a successful decode
     * passes to the caller, which either hands it to Compose or closes it after scaling.
     */
    private fun decodeToBitmap(codec: Codec, width: Int, height: Int): Bitmap? {
        val bm = Bitmap()
        var handedOff = false
        return try {
            if (!bm.allocPixels(ImageInfo.makeN32Premul(width, height))) {
                null
            } else {
                codec.readPixels(bm)
                handedOff = true
                bm
            }
        } catch (_: Throwable) {
            null
        } finally {
            if (!handedOff) bm.close()
        }
    }
}
