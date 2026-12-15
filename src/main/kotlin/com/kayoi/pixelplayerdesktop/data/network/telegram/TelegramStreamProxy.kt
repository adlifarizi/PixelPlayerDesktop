// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.data.network.telegram

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.io.File
import java.io.RandomAccessFile
import java.net.InetSocketAddress
import java.util.concurrent.Executors
import kotlinx.coroutines.runBlocking

class TelegramStreamProxy(
    private val resolveFile: suspend (fileId: Int) -> File?
) {
    private var server: HttpServer? = null
    val port: Int
        get() = server?.address?.port ?: 0

    fun start() {
        if (server != null) return
        val httpServer = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        httpServer.executor = Executors.newCachedThreadPool()
        httpServer.createContext("/telegram/") { exchange -> handleRequest(exchange) }
        httpServer.start()
        server = httpServer
    }

    fun stop() {
        server?.stop(0)
        server = null
    }

    fun streamUrlFor(fileId: Int): String? {
        val activePort = port
        if (activePort == 0) return null
        return "http://127.0.0.1:$activePort/telegram/$fileId"
    }

    private fun handleRequest(exchange: HttpExchange) {
        try {
            val fileId = exchange.requestURI.path.removePrefix("/telegram/").toIntOrNull()
            if (fileId == null) {
                exchange.sendResponseHeaders(400, -1)
                return
            }

            val file = runBlocking { resolveFile(fileId) }
            if (file == null || !file.exists()) {
                exchange.sendResponseHeaders(404, -1)
                return
            }

            val totalLength = file.length()
            val rangeHeader = exchange.requestHeaders.getFirst("Range")
            val (start, end, isPartial) = parseRange(rangeHeader, totalLength)

            val contentLength = (end - start + 1).coerceAtLeast(0)
            exchange.responseHeaders.add("Accept-Ranges", "bytes")
            exchange.responseHeaders.add("Content-Type", "audio/mpeg")
            if (isPartial) {
                exchange.responseHeaders.add("Content-Range", "bytes $start-$end/$totalLength")
                exchange.sendResponseHeaders(206, contentLength)
            } else {
                exchange.sendResponseHeaders(200, contentLength)
            }

            RandomAccessFile(file, "r").use { raf ->
                raf.seek(start)
                val buffer = ByteArray(16 * 1024)
                var remaining = contentLength
                exchange.responseBody.use { out ->
                    while (remaining > 0) {
                        val toRead = minOf(buffer.size.toLong(), remaining).toInt()
                        val read = raf.read(buffer, 0, toRead)
                        if (read <= 0) break
                        out.write(buffer, 0, read)
                        remaining -= read
                    }
                }
            }
        } catch (_: Exception) {
            runCatching { exchange.sendResponseHeaders(500, -1) }
        } finally {
            exchange.close()
        }
    }

    private fun parseRange(header: String?, totalLength: Long): Triple<Long, Long, Boolean> {
        if (header == null || !header.startsWith("bytes=") || totalLength <= 0) {
            return Triple(0L, (totalLength - 1).coerceAtLeast(0), false)
        }
        val spec = header.removePrefix("bytes=").substringBefore(",")
        val parts = spec.split("-", limit = 2)
        val start = parts.getOrNull(0)?.toLongOrNull() ?: 0L
        val end = parts.getOrNull(1)?.toLongOrNull()?.coerceAtMost(totalLength - 1) ?: (totalLength - 1)
        return Triple(start.coerceIn(0, (totalLength - 1).coerceAtLeast(0)), end.coerceAtLeast(start), true)
    }
}
