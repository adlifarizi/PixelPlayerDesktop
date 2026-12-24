// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.data.network.deezer

import com.kayoi.pixelplayerdesktop.BuildConfig
import com.kayoi.pixelplayerdesktop.utils.system.DesktopPathProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Collections
import java.util.LinkedHashMap
import kotlin.coroutines.coroutineContext

object DeezerClient {

    private const val MAX_MEMORY_CACHE_ENTRIES = 256
    private const val MAX_FAILED_ARTISTS = 512
    private const val NEGATIVE_CACHE_TTL_MS = 7L * 24 * 60 * 60 * 1000

    private val json = Json { ignoreUnknownKeys = true }
    private val memoryCache = Collections.synchronizedMap(
        object : LinkedHashMap<String, String?>(MAX_MEMORY_CACHE_ENTRIES, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String?>?): Boolean {
                return size > MAX_MEMORY_CACHE_ENTRIES
            }
        }
    )

    private val cacheDir: File by lazy {
        val dir = File(DesktopPathProvider.cacheDir, "artist_cache")
        if (!dir.exists()) dir.mkdirs()
        dir
    }

    private val failedArtists = Collections.synchronizedMap(
        object : LinkedHashMap<String, Boolean>(MAX_FAILED_ARTISTS, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?): Boolean {
                return size > MAX_FAILED_ARTISTS
            }
        }
    )
    private val fetchSemaphore = Semaphore(3)

    suspend fun getArtistImageUrl(
        artistName: String,
        fetchEnabled: Boolean = true
    ): String? = withContext(Dispatchers.IO) {
        if (artistName.isBlank()) return@withContext null

        val normalized = artistName.trim().lowercase()

        if (memoryCache.containsKey(normalized)) {
            return@withContext memoryCache[normalized]
        }

        val hash = hashName(normalized)
        val diskFile = File(cacheDir, "artist_$hash.jpg")
        if (diskFile.exists() && diskFile.length() > 0) {
            val path = diskFile.absolutePath
            memoryCache[normalized] = path
            return@withContext path
        }

        val missingFile = File(cacheDir, "artist_$hash.missing")
        if (missingFile.exists()) {
            val ageMs = System.currentTimeMillis() - missingFile.lastModified()
            if (ageMs in 0 until NEGATIVE_CACHE_TTL_MS) {
                memoryCache[normalized] = null
                return@withContext null
            }
            runCatching { missingFile.delete() }
        }

        if (!fetchEnabled || failedArtists.containsKey(normalized)) {
            return@withContext null
        }

        fetchSemaphore.withPermit {
            coroutineContext.ensureActive()
            if (failedArtists.containsKey(normalized)) return@withPermit null
            if (memoryCache.containsKey(normalized)) return@withPermit memoryCache[normalized]

            try {
                val encodedName = URLEncoder.encode(artistName.trim(), "UTF-8")
                val urlString = "https://api.deezer.com/search/artist?q=$encodedName&limit=5"
                val uri = URI(urlString)
                val connection = uri.toURL().openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 5000
                connection.readTimeout = 5000
                connection.setRequestProperty("User-Agent", "PixelPlayerDesktop/${BuildConfig.APP_VERSION_NAME}")

                var knownMissing = false
                if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                    val responseText = connection.inputStream.bufferedReader().use { it.readText() }
                    coroutineContext.ensureActive()
                    val root = json.parseToJsonElement(responseText).jsonObject
                    val dataArray = root["data"]?.jsonArray

                    val hasNonAscii = artistName.any { it.code > 127 }
                    val matchedArtist = if (hasNonAscii) {
                        dataArray?.asSequence()
                            ?.mapNotNull { it.jsonObject }
                            ?.firstOrNull { artistObj ->
                                val returnedName = artistObj["name"]?.jsonPrimitive?.content?.trim()
                                returnedName?.equals(artistName.trim(), ignoreCase = true) == true
                            } ?: dataArray?.firstOrNull()?.jsonObject
                    } else {
                        dataArray?.asSequence()
                            ?.mapNotNull { it.jsonObject }
                            ?.firstOrNull { artistObj ->
                                val returnedName = artistObj["name"]?.jsonPrimitive?.content?.trim()
                                returnedName?.equals(artistName.trim(), ignoreCase = true) == true
                            }
                    }

                    val pictureUrl = matchedArtist?.get("picture_big")?.jsonPrimitive?.content
                        ?: matchedArtist?.get("picture_medium")?.jsonPrimitive?.content
                        ?: matchedArtist?.get("picture")?.jsonPrimitive?.content

                    val isPlaceholder = pictureUrl?.contains("/artist//") == true ||
                        pictureUrl?.contains("2a96cbd8b46e442fc41c2b86b821562f") == true

                    if (!pictureUrl.isNullOrBlank() && !isPlaceholder) {
                        coroutineContext.ensureActive()
                        val imgUri = URI(pictureUrl)
                        val imgConnection = imgUri.toURL().openConnection() as HttpURLConnection
                        imgConnection.connectTimeout = 8000
                        imgConnection.readTimeout = 8000
                        imgConnection.setRequestProperty("User-Agent", "PixelPlayerDesktop/${BuildConfig.APP_VERSION_NAME}")

                        if (imgConnection.responseCode == HttpURLConnection.HTTP_OK) {
                            val bytes = imgConnection.inputStream.use { it.readBytes() }
                            coroutineContext.ensureActive()
                            diskFile.writeBytes(bytes)
                            val path = diskFile.absolutePath
                            memoryCache[normalized] = path
                            runCatching { missingFile.delete() }
                            return@withPermit path
                        }
                    } else {
                        knownMissing = true
                    }
                }
                if (knownMissing) {
                    runCatching { missingFile.writeBytes(ByteArray(0)) }
                }
                failedArtists[normalized] = true
                memoryCache[normalized] = null
                null
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failedArtists[normalized] = true
                null
            }
        }
    }

    private fun hashName(normalizedName: String): String {
        return MessageDigest.getInstance("MD5")
            .digest(normalizedName.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    fun clearCache() {
        memoryCache.clear()
        failedArtists.clear()
        runCatching {
            cacheDir.listFiles { file ->
                file.name.startsWith("artist_") && file.name.endsWith(".missing")
            }?.forEach { it.delete() }
        }
    }
}
