// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.system

import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.getString

import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitDialogSettings
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.openDirectoryPicker
import io.github.vinceglb.filekit.dialogs.openFilePicker
import io.github.vinceglb.filekit.dialogs.openFileSaver
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object DirectoryPicker {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    fun chooseDirectory(
        initialDir: File? = null,
        title: String? = null,
        onSelected: (File) -> Unit
    ) {
        scope.launch {
            val directory = FileKit.openDirectoryPicker(
                directory = initialDir?.let { PlatformFile(it) },
                dialogSettings = FileKitDialogSettings(title = title ?: getString(Res.string.setup_folders_picker_title))
            )
            if (directory != null) {
                onSelected(directory.file)
            }
        }
    }

    fun chooseLrcFile(
        title: String? = null,
        onSelected: (File) -> Unit
    ) {
        scope.launch {
            val file = FileKit.openFilePicker(
                type = FileKitType.File(listOf("lrc", "ttml")),
                dialogSettings = FileKitDialogSettings(title = title ?: getString(Res.string.picker_select_lyric_file))
            )
            if (file != null) {
                onSelected(file.file)
            }
        }
    }

    fun saveLrcFile(
        defaultFileName: String = "lyrics.lrc",
        initialDir: File? = null,
        title: String? = null,
        onSelected: (File) -> Unit
    ) {
        scope.launch {
            val baseName = if (defaultFileName.endsWith(".lrc", ignoreCase = true)) {
                defaultFileName.substringBeforeLast(".lrc")
            } else {
                defaultFileName
            }

            val file = FileKit.openFileSaver(
                suggestedName = baseName,
                defaultExtension = "lrc",
                directory = initialDir?.let { PlatformFile(it) },
                dialogSettings = FileKitDialogSettings(title = title ?: getString(Res.string.picker_save_lrc_file))
            )
            if (file != null) {
                val finalFile = if (file.file.name.endsWith(".lrc", ignoreCase = true)) {
                    file.file
                } else {
                    File(file.file.parentFile, "${file.file.name}.lrc")
                }
                onSelected(finalFile)
            }
        }
    }

    /**
     * Image formats accepted for cover art.
     *
     * `FileKitType.Image` is a fixed enum that only offers png/jpg/jpeg/gif/bmp, so it
     * cannot be widened. Listing the extensions explicitly is what lets WebP through;
     * the picker's result is normalised before it is embedded, so everything listed here
     * is something the app can actually decode and re-encode.
     *
     * TIFF and AVIF are deliberately excluded: Skia cannot decode either in this build,
     * so listing them would only produce a file the user can select and then watch fail.
     */
    private val coverArtExtensions = listOf(
        "png", "jpg", "jpeg", "webp", "gif", "bmp"
    )

    fun chooseImageFile(
        title: String? = null,
        onSelected: (File) -> Unit
    ) {
        scope.launch {
            val file = FileKit.openFilePicker(
                type = FileKitType.File(coverArtExtensions),
                dialogSettings = FileKitDialogSettings(title = title ?: getString(Res.string.picker_select_album_artwork))
            )
            if (file != null) {
                onSelected(file.file)
            }
        }
    }

    fun chooseBackupFile(
        title: String? = null,
        onSelected: (File) -> Unit
    ) {
        scope.launch {
            val file = FileKit.openFilePicker(
                type = FileKitType.File("pxpl"),
                dialogSettings = FileKitDialogSettings(title = title ?: getString(Res.string.picker_select_pxpl_backup))
            )
            if (file != null) {
                onSelected(file.file)
            }
        }
    }

    fun saveBackupFile(
        defaultFileName: String = "PixelPlayer_Backup.pxpl",
        initialDir: File? = null,
        title: String? = null,
        onSelected: (File) -> Unit
    ) {
        scope.launch {
            val baseName = defaultFileName.removeSuffix(".pxpl")
            val file = FileKit.openFileSaver(
                suggestedName = baseName,
                defaultExtension = "pxpl",
                directory = initialDir?.let { PlatformFile(it) },
                dialogSettings = FileKitDialogSettings(title = title ?: getString(Res.string.picker_export_backup))
            )
            if (file != null) {
                val finalFile = if (file.file.name.endsWith(".pxpl", ignoreCase = true)) {
                    file.file
                } else {
                    File(file.file.parentFile, "${file.file.name}.pxpl")
                }
                onSelected(finalFile)
            }
        }
    }

    fun chooseM3uFile(
        title: String? = null,
        onSelected: (File) -> Unit
    ) {
        scope.launch {
            val file = FileKit.openFilePicker(
                type = FileKitType.File(listOf("m3u", "m3u8")),
                dialogSettings = FileKitDialogSettings(title = title ?: getString(Res.string.picker_select_m3u_playlist))
            )
            if (file != null) {
                onSelected(file.file)
            }
        }
    }

    fun saveM3uFile(
        defaultFileName: String = "playlist.m3u",
        initialDir: File? = null,
        title: String? = null,
        onSelected: (File) -> Unit
    ) {
        scope.launch {
            val rawBaseName = defaultFileName.removeSuffix(".m3u").removeSuffix(".m3u8")
            val sanitizedBaseName = rawBaseName.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "playlist" }
            val file = FileKit.openFileSaver(
                suggestedName = sanitizedBaseName,
                defaultExtension = "m3u",
                directory = initialDir?.let { PlatformFile(it) },
                dialogSettings = FileKitDialogSettings(title = title ?: getString(Res.string.picker_export_m3u_playlist))
            )
            if (file != null) {
                val finalFile = if (file.file.name.endsWith(".m3u", ignoreCase = true) || file.file.name.endsWith(".m3u8", ignoreCase = true)) {
                    file.file
                } else {
                    val parent = file.file.parentFile
                    if (parent != null) File(parent, "${file.file.name}.m3u") else File("${file.file.name}.m3u")
                }
                onSelected(finalFile)
            }
        }
    }
}

