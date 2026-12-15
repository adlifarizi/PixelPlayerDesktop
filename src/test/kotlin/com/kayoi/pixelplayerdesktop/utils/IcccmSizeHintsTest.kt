// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.window

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IcccmSizeHintsTest {

    @Test
    fun `layout is flags plus seventeen int fields`() {
        val fields = IcccmSizeHints.layout(240, 120, 800, 320)
        assertEquals(1 + IcccmSizeHints.INT_FIELD_COUNT, fields.size)
    }

    @Test
    fun `flags request min and max tracking sizes`() {
        val fields = IcccmSizeHints.layout(240, 120, 800, 320)
        assertEquals(IcccmSizeHints.PMIN_SIZE or IcccmSizeHints.PMAX_SIZE, fields[0])
    }

    @Test
    fun `min and max sizes land at the ICCCM offsets`() {
        val fields = IcccmSizeHints.layout(240, 120, 800, 320)
        // fields[0] is flags, so min_width is 1 + 4.
        assertEquals(240, fields[5])
        assertEquals(120, fields[6])
        assertEquals(800, fields[7])
        assertEquals(320, fields[8])
    }

    @Test
    fun `only the flags and min max fields are written`() {
        val fields = IcccmSizeHints.layout(240, 120, 800, 320)
        val written = fields.indices.filter { fields[it] != 0 }
        assertTrue(written.all { it == 0 || it in 5..8 }, "unexpected non-zero fields: $written")
    }

    @Test
    fun `property bytes use one native slot per field on LP64`() {
        val fields = IcccmSizeHints.layout(240, 120, 800, 320)
        val bytes = IcccmSizeHints.toPropertyBytes(fields, longSize = 8)
        assertEquals(fields.size * 8, bytes.size)
        assertEquals(144, bytes.size)
    }

    @Test
    fun `property bytes are half the size on ILP32`() {
        val fields = IcccmSizeHints.layout(240, 120, 800, 320)
        assertEquals(fields.size * 4, IcccmSizeHints.toPropertyBytes(fields, longSize = 4).size)
    }

    @Test
    fun `property bytes encode little endian native slots`() {
        val fields = IcccmSizeHints.layout(240, 120, 800, 320)
        val bytes = IcccmSizeHints.toPropertyBytes(fields, longSize = 8)
        // flags, then x/y/width/height are zero, so min_width is the sixth slot.
        val slot = 5 * 8
        // 240 = 0x00F0, little endian: low byte first, so a 64-bit slot leaves the high
        // six bytes zero.
        assertEquals(240, bytes[slot].toInt() and 0xFF)
        assertEquals(0, bytes[slot + 1].toInt())
        for (i in 2 until 8) assertEquals(0, bytes[slot + i].toInt())
    }

    @Test
    fun `negative-looking values are serialised unsigned`() {
        val fields = IcccmSizeHints.layout(minWidth = -1, 120, 800, 320)
        val bytes = IcccmSizeHints.toPropertyBytes(fields, longSize = 8)
        val slot = 5 * 8
        assertEquals(0xFF, bytes[slot].toInt() and 0xFF)
        assertEquals(0, bytes[slot + 4].toInt())
        assertEquals(0, bytes[slot + 7].toInt())
    }

    @Test
    fun `mismatched field count is rejected`() {
        val failure = runCatching { IcccmSizeHints.toPropertyBytes(intArrayOf(0x30, 240), longSize = 8) }
        assertTrue(failure.isFailure, "expected a wrong field count to be rejected")
    }
}
