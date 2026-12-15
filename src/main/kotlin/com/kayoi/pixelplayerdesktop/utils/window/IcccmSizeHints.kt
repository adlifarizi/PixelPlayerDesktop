// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.window

/**
 * The ICCCM `XSizeHints` struct carried by `WM_NORMAL_HINTS` on X11.
 *
 * JNA's X11 binding does not expose `XSetWMNormalHints`, so the struct is built by hand.
 * Field values are modelled as one Int each, and the platform's C `long` width is applied
 * only when serialising, because that is the sole place ILP32 and LP64 differ.
 *
 * C layout (LP64):
 *     long flags;                       // 8 bytes
 *     int  x, y, width, height;         // 4 obsolete fields
 *     int  min_width, min_height;
 *     int  max_width, max_height;
 *     int  width_inc, height_inc;
 *     struct { int x, y; } min_aspect, max_aspect;   // 4 ints
 *     int  base_width, base_height;
 *     int  win_gravity;
 *
 * That is `flags` plus 17 Int fields, with min_width at Int offset 4.
 */
object IcccmSizeHints {
    const val PMIN_SIZE = 1 shl 4
    const val PMAX_SIZE = 1 shl 5

    /** Int fields following `flags`. */
    const val INT_FIELD_COUNT = 17

    /** Offset of min_width within the Int fields (after x, y, width, height). */
    const val MIN_WIDTH_FIELD = 4

    /** Offset of max_width within the Int fields. */
    const val MAX_WIDTH_FIELD = 6

    /**
     * Builds the hints as `flags` plus 17 Int fields. Unflagged fields stay zero, which
     * X11 reads as "no constraint".
     */
    fun layout(minWidth: Int, minHeight: Int, maxWidth: Int, maxHeight: Int): IntArray {
        val fields = IntArray(1 + INT_FIELD_COUNT)
        fields[0] = PMIN_SIZE or PMAX_SIZE
        val base = 1
        fields[base + MIN_WIDTH_FIELD] = minWidth
        fields[base + MIN_WIDTH_FIELD + 1] = minHeight
        fields[base + MAX_WIDTH_FIELD] = maxWidth
        fields[base + MAX_WIDTH_FIELD + 1] = maxHeight
        return fields
    }

    /**
     * Serialises [layout] for `XChangeProperty` with format 32.
     *
     * Xlib reads the property as C `long`s, but only `flags` is actually a C `long`; the
     * remaining fields are 32-bit `int`s that Xlib expects widened into long slots. So
     * `flags` occupies one native slot and every Int field occupies one native slot,
     * giving `(1 + 17) * longSize` bytes.
     */
    fun toPropertyBytes(fields: IntArray, longSize: Int): ByteArray {
        require(longSize == 4 || longSize == 8) { "long size must be 4 or 8" }
        require(fields.size == 1 + INT_FIELD_COUNT) {
            "expected ${1 + INT_FIELD_COUNT} fields, got ${fields.size}"
        }

        val out = ByteArray(fields.size * longSize)
        for (index in fields.indices) {
            val value = fields[index].toLong() and 0xFFFF_FFFFL
            val base = index * longSize
            for (byteIndex in 0 until longSize) {
                out[base + byteIndex] = ((value ushr (8 * byteIndex)) and 0xFF).toByte()
            }
        }
        return out
    }
}
