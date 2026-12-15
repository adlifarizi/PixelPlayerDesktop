// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.data.network.telegram

import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class TelegramStreamProxyTest {
    private var proxy: TelegramStreamProxy? = null
    private var tempFile: File? = null

    @AfterTest
    fun tearDown() {
        proxy?.stop()
        tempFile?.delete()
    }

    @Test
    fun `serves full file and byte range requests`() {
        val file = File.createTempFile("tg_proxy_test", ".mp3").apply {
            writeBytes("0123456789ABCDEF".toByteArray())
        }
        tempFile = file

        val activeProxy = TelegramStreamProxy(resolveFile = { file }).also {
            it.start()
            proxy = it
        }

        val url = activeProxy.streamUrlFor(42)
        assertNotNull(url)

        val fullConn = URI(url).toURL().openConnection() as HttpURLConnection
        assertEquals(200, fullConn.responseCode)
        assertEquals("0123456789ABCDEF", fullConn.inputStream.bufferedReader().readText())
        fullConn.disconnect()

        val rangeConn = (URI(url).toURL().openConnection() as HttpURLConnection).apply {
            setRequestProperty("Range", "bytes=4-9")
        }
        assertEquals(206, rangeConn.responseCode)
        assertEquals("456789", rangeConn.inputStream.bufferedReader().readText())
        rangeConn.disconnect()
    }
}
