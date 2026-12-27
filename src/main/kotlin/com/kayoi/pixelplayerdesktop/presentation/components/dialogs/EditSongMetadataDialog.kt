// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.components.dialogs

import java.io.File
import java.util.Locale

import androidx.compose.foundation.Image
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.defaultScrollbarStyle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.skia.Image as SkiaImage

import com.kayoi.pixelplayerdesktop.data.metadata.AudioMetadataDetails
import com.kayoi.pixelplayerdesktop.data.metadata.CoverArtUpdate
import com.kayoi.pixelplayerdesktop.data.metadata.EditableSongMetadata
import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.generated.resources.*
import com.kayoi.pixelplayerdesktop.presentation.components.AsyncArtworkImage
import com.kayoi.pixelplayerdesktop.presentation.components.ExpressiveCircularProgressIndicator
import com.kayoi.pixelplayerdesktop.presentation.components.TrackDialogInput
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import com.kayoi.pixelplayerdesktop.utils.audio.AudioMetaUtils
import com.kayoi.pixelplayerdesktop.utils.image.ArtworkFormatNormalizer
import com.kayoi.pixelplayerdesktop.utils.image.ArtworkPreviewBitmap
import com.kayoi.pixelplayerdesktop.utils.image.SkiaArtworkEncoder
import com.kayoi.pixelplayerdesktop.utils.system.DirectoryPicker

private fun formatDuration(millis: Long): String {
    val totalSeconds = (millis / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format("%d:%02d", minutes, seconds)
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return if (mb >= 1.0) {
        String.format(Locale.US, "%.1f MB", mb)
    } else {
        String.format(Locale.US, "%.0f KB", kb)
    }
}

/**
 * The two outcomes of picking a cover, kept together because both are produced by the
 * same background step. [preview] is null when the bytes normalised but could not be
 * decoded, which the dialog reports differently from an unreadable source file.
 */
private class PreparedEditCoverArt(
    val normalized: ArtworkFormatNormalizer.NormalizedArtwork?,
    val preview: ImageBitmap?
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun EditSongMetadataDialog(
    song: Song,
    viewModel: PlayerViewModel,
    onDismiss: () -> Unit
) {
    TrackDialogInput()
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf(song.title) }
    var artist by remember { mutableStateOf(song.displayArtist) }
    var album by remember { mutableStateOf(song.album) }
    var albumArtist by remember { mutableStateOf(song.albumArtist ?: "") }
    var composer by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf(song.genre ?: "") }
    var year by remember { mutableStateOf(if (song.year > 0) song.year.toString() else "") }
    var trackNumber by remember { mutableStateOf(if (song.trackNumber > 0) song.trackNumber.toString() else "") }
    var discNumber by remember { mutableStateOf(song.discNumber?.toString() ?: "") }
    var existingTrackTotal by remember { mutableStateOf<Int?>(null) }
    var existingDiscTotal by remember { mutableStateOf<Int?>(null) }
    var lyrics by remember { mutableStateOf(song.lyrics ?: "") }

    var audioDetails by remember { mutableStateOf<AudioMetadataDetails?>(null) }
    var isCoverArtDeleted by remember { mutableStateOf(false) }
    var newCoverArtUpdate by remember { mutableStateOf<CoverArtUpdate?>(null) }
    var previewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var isLoadingDetails by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showOnlineSearchDialog by remember { mutableStateOf(false) }

    LaunchedEffect(song) {
        isLoadingDetails = true
        val audioFile = File(song.path)
        val readResult = viewModel.readSongMetadataDetails(audioFile)
        if (readResult.isSuccess) {
            val details = readResult.getOrNull()
            if (details != null) {
                audioDetails = details
                title = details.title
                artist = details.artist
                album = details.album
                albumArtist = details.albumArtist ?: ""
                composer = details.composer ?: ""
                genre = details.genre ?: ""
                year = details.year?.toString() ?: ""
                trackNumber = details.trackNumber?.toString() ?: ""
                existingTrackTotal = details.trackTotal
                discNumber = details.discNumber?.toString() ?: ""
                existingDiscTotal = details.discTotal
                lyrics = details.lyrics ?: ""

                if (details.artworkBytes != null && details.artworkBytes.isNotEmpty()) {
                    previewBitmap = runCatching {
                        SkiaImage.makeFromEncoded(details.artworkBytes).toComposeImageBitmap()
                    }.getOrNull()
                }
            }
        }
        isLoadingDetails = false
    }

    val windowSize = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val maxDialogWidth = with(density) { windowSize.width.toDp() }.minus(32.dp).coerceAtLeast(0.dp)
    val maxDialogHeight = with(density) { windowSize.height.toDp() }.minus(32.dp).coerceAtLeast(0.dp)

    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier
                .width(minOf(880.dp, maxDialogWidth))
                .heightIn(max = minOf(740.dp, maxDialogHeight))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val compactHeader = maxWidth < 500.dp
                    val searchButton: @Composable () -> Unit = {
                        OutlinedButton(
                            onClick = { showOnlineSearchDialog = true },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.padding(end = if (compactHeader) 0.dp else 8.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_rounded_cloud_download),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(Res.string.metadata_search_online), fontSize = 13.sp)
                        }
                    }
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_rounded_edit),
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(Res.string.metadata_edit_song_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = File(song.path).name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!compactHeader) {
                                Spacer(modifier = Modifier.width(16.dp))
                                searchButton()
                            }
                            IconButton(onClick = onDismiss, enabled = !isSaving) {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_rounded_close),
                                    contentDescription = stringResource(Res.string.action_close),
                                    tint = colors.onSurfaceVariant
                                )
                            }
                        }
                        if (compactHeader) {
                            Spacer(modifier = Modifier.height(8.dp))
                            searchButton()
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                MetadataDialogLayout(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    sidebar = {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(190.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(colors.surfaceContainerHighest)
                                    .border(
                                        1.dp,
                                        colors.outlineVariant.copy(alpha = 0.4f),
                                        RoundedCornerShape(18.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    previewBitmap != null -> {
                                        Image(
                                            bitmap = previewBitmap!!,
                                            contentDescription = stringResource(Res.string.metadata_artwork_preview_cd),
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                    !isCoverArtDeleted && song.albumArtUriString != null -> {
                                        AsyncArtworkImage(
                                            artworkUri = song.albumArtUriString,
                                            modifier = Modifier.fillMaxSize(),
                                            shape = RoundedCornerShape(18.dp),
                                            placeholderIcon = Res.drawable.ic_rounded_music_note,
                                            placeholderIconSize = 48.dp
                                        )
                                    }
                                    else -> {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_rounded_music_note),
                                            contentDescription = null,
                                            modifier = Modifier.size(56.dp),
                                            tint = colors.onSurfaceVariant.copy(alpha = 0.4f)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        DirectoryPicker.chooseImageFile { selectedFile ->
                                            scope.launch {
                                                // Normalising, decoding and rasterising a large
                                                // cover is far too slow for the main thread; the
                                                // picker callback runs on Dispatchers.Main. The
                                                // preview bitmap is built here as well, at a
                                                // sampled size, so Compose never has to decode
                                                // the full-resolution image while drawing.
                                                val prepared = withContext(Dispatchers.Default) {
                                                    runCatching {
                                                        val normalized = ArtworkFormatNormalizer.normalize(
                                                            bytes = selectedFile.readBytes(),
                                                            encode = SkiaArtworkEncoder::encode
                                                        )
                                                        PreparedEditCoverArt(
                                                            normalized = normalized,
                                                            preview = normalized?.let {
                                                                ArtworkPreviewBitmap.decode(it.bytes)
                                                            }
                                                        )
                                                    }.getOrNull()
                                                }
                                                val normalized = prepared?.normalized
                                                if (normalized == null) {
                                                    errorMessage = "Unsupported or unreadable image: ${selectedFile.name}"
                                                    return@launch
                                                }
                                                // A decode failure here means the bytes are not a valid
                                                // image, which catches truncated files that passed the
                                                // magic-byte check unchanged.
                                                val bmp = prepared.preview
                                                if (bmp == null) {
                                                    errorMessage = "Could not decode image: ${selectedFile.name}"
                                                    return@launch
                                                }

                                                previewBitmap = bmp
                                                newCoverArtUpdate = CoverArtUpdate(
                                                    bytes = normalized.bytes,
                                                    mimeType = normalized.mimeType,
                                                    isDeletion = false
                                                )
                                                isCoverArtDeleted = false
                                                errorMessage = null
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                                ) {
                                    Text(stringResource(Res.string.metadata_change), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }

                                OutlinedButton(
                                    onClick = {
                                        isCoverArtDeleted = true
                                        newCoverArtUpdate = CoverArtUpdate(isDeletion = true)
                                        previewBitmap = null
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                                ) {
                                    Text(stringResource(Res.string.action_remove), fontSize = 12.sp, color = colors.error)
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Audio specs summary card
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    val details = audioDetails
                                    val ext = File(song.path).extension.uppercase()
                                    val formatLabel = details?.format?.ifBlank { null }
                                        ?: AudioMetaUtils.mimeTypeToFormat(song.mimeType).takeIf { it != "-" }?.uppercase(Locale.getDefault())
                                        ?: ext.ifBlank { "AUDIO" }
                                    Text(
                                        text = stringResource(Res.string.metadata_format, formatLabel),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant
                                    )
                                    val bitrateText = AudioMetaUtils.formatBitrate(details?.bitrate ?: song.bitrate)
                                    if (bitrateText != null) {
                                        Text(
                                            text = stringResource(Res.string.metadata_bitrate, bitrateText),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                    val sampleRateText = AudioMetaUtils.formatSampleRate(details?.sampleRate ?: song.sampleRate)
                                    if (sampleRateText != null) {
                                        Text(
                                            text = stringResource(Res.string.metadata_sample_rate, sampleRateText),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                    val durationText = formatDuration(details?.durationMs ?: song.duration)
                                    Text(
                                        text = stringResource(Res.string.metadata_duration, durationText),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant
                                    )
                                    val sizeText = formatFileSize(details?.fileSize ?: File(song.path).length())
                                    Text(
                                        text = stringResource(Res.string.metadata_size, sizeText),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }

                    },
                    form = {
                        val scrollState = rememberScrollState()
                        Box(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(scrollState)
                                    .padding(end = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = title,
                                    onValueChange = { title = it },
                                    label = { Text(stringResource(Res.string.metadata_field_title)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = colors.surfaceContainer,
                                        unfocusedContainerColor = colors.surfaceContainer
                                    )
                                )

                                OutlinedTextField(
                                    value = artist,
                                    onValueChange = { artist = it },
                                    label = { Text(stringResource(Res.string.metadata_field_artist)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = colors.surfaceContainer,
                                        unfocusedContainerColor = colors.surfaceContainer
                                    )
                                )

                                OutlinedTextField(
                                    value = album,
                                    onValueChange = { album = it },
                                    label = { Text(stringResource(Res.string.metadata_field_album)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = colors.surfaceContainer,
                                        unfocusedContainerColor = colors.surfaceContainer
                                    )
                                )

                                OutlinedTextField(
                                    value = albumArtist,
                                    onValueChange = { albumArtist = it },
                                    label = { Text(stringResource(Res.string.metadata_field_album_artist)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = colors.surfaceContainer,
                                        unfocusedContainerColor = colors.surfaceContainer
                                    )
                                )

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = genre,
                                        onValueChange = { genre = it },
                                        label = { Text(stringResource(Res.string.metadata_field_genre)) },
                                        modifier = Modifier.widthIn(min = 140.dp).weight(1f),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = colors.surfaceContainer,
                                            unfocusedContainerColor = colors.surfaceContainer
                                        )
                                    )

                                    OutlinedTextField(
                                        value = year,
                                        onValueChange = { input ->
                                            if (input.all { it.isDigit() } && input.length <= 4) {
                                                year = input
                                            }
                                        },
                                        label = { Text(stringResource(Res.string.metadata_field_year)) },
                                        modifier = Modifier.widthIn(min = 140.dp).weight(1f),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = colors.surfaceContainer,
                                            unfocusedContainerColor = colors.surfaceContainer
                                        )
                                    )
                                }

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = trackNumber,
                                        onValueChange = { input -> if (input.all { it.isDigit() }) trackNumber = input },
                                        label = { Text(stringResource(Res.string.metadata_field_track_number)) },
                                        modifier = Modifier.widthIn(min = 140.dp).weight(1f),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = colors.surfaceContainer,
                                            unfocusedContainerColor = colors.surfaceContainer
                                        )
                                    )

                                    OutlinedTextField(
                                        value = discNumber,
                                        onValueChange = { input -> if (input.all { it.isDigit() }) discNumber = input },
                                        label = { Text(stringResource(Res.string.metadata_field_disc_number)) },
                                        modifier = Modifier.widthIn(min = 140.dp).weight(1f),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = colors.surfaceContainer,
                                            unfocusedContainerColor = colors.surfaceContainer
                                        )
                                    )
                                }

                                OutlinedTextField(
                                    value = composer,
                                    onValueChange = { composer = it },
                                    label = { Text(stringResource(Res.string.metadata_field_composer)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = colors.surfaceContainer,
                                        unfocusedContainerColor = colors.surfaceContainer
                                    )
                                )

                                OutlinedTextField(
                                    value = lyrics,
                                    onValueChange = { lyrics = it },
                                    label = { Text(stringResource(Res.string.metadata_field_embedded_lyrics)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    minLines = 3,
                                    maxLines = 6,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = colors.surfaceContainer,
                                        unfocusedContainerColor = colors.surfaceContainer
                                    )
                                )
                            }

                            VerticalScrollbar(
                                adapter = rememberScrollbarAdapter(scrollState),
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .fillMaxHeight()
                                    .padding(vertical = 4.dp),
                                style = defaultScrollbarStyle().copy(
                                    unhoverColor = colors.onSurfaceVariant.copy(alpha = 0.35f),
                                    hoverColor = colors.primary.copy(alpha = 0.85f)
                                )
                            )

                            if (scrollState.canScrollForward) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .height(28.dp)
                                        .padding(end = 14.dp)
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    colors.surfaceContainerHigh.copy(alpha = 0.85f)
                                                )
                                            )
                                        )
                                )
                            }
                        }

                    }
                )

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = errorMessage!!,
                        color = colors.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Footer Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, enabled = !isSaving) {
                        Text(stringResource(Res.string.action_cancel))
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = {
                            if (title.isBlank()) {
                                errorMessage = "Title cannot be empty"
                                return@Button
                            }

                            val parsedYear = year.trim().toIntOrNull()
                            val parsedTrack = trackNumber.trim().toIntOrNull()
                            val parsedDisc = discNumber.trim().toIntOrNull()

                            val metadata = EditableSongMetadata(
                                title = title.trim(),
                                artist = artist.trim(),
                                album = album.trim(),
                                albumArtist = albumArtist.trim().ifBlank { null },
                                composer = composer.trim().ifBlank { null },
                                genre = genre.trim().ifBlank { null },
                                year = parsedYear,
                                trackNumber = parsedTrack,
                                trackTotal = existingTrackTotal,
                                discNumber = parsedDisc,
                                discTotal = existingDiscTotal,
                                lyrics = lyrics.trim().ifBlank { null },
                                coverArtUpdate = newCoverArtUpdate
                            )

                            isSaving = true
                            errorMessage = null
                            scope.launch {
                                val result = viewModel.updateSongMetadata(song, metadata)
                                isSaving = false
                                if (result.success) {
                                    onDismiss()
                                } else {
                                    errorMessage = result.error ?: "Failed to save metadata"
                                }
                            }
                        },
                        enabled = !isSaving && !isLoadingDetails,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isSaving) {
                            ExpressiveCircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = colors.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(Res.string.metadata_saving))
                        } else {
                            Icon(
                                painter = painterResource(Res.drawable.ic_rounded_save),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(Res.string.metadata_save_metadata), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showOnlineSearchDialog) {
        SearchOnlineMetadataDialog(
            initialTitle = title.ifBlank { song.title },
            initialArtist = artist.ifBlank { song.displayArtist },
            viewModel = viewModel,
            onDismiss = { showOnlineSearchDialog = false },
            onMetadataSelected = { onlineMeta, coverArtBytes ->
                showOnlineSearchDialog = false
                title = onlineMeta.title
                artist = onlineMeta.artist
                onlineMeta.album?.let { album = it }
                onlineMeta.albumArtist?.let { albumArtist = it }
                onlineMeta.genre?.let { genre = it }
                onlineMeta.year?.let { year = it.toString() }
                onlineMeta.trackNumber?.let { trackNumber = it.toString() }
                onlineMeta.discNumber?.let { discNumber = it.toString() }

                if (coverArtBytes != null && coverArtBytes.isNotEmpty()) {
                    val bmp = runCatching {
                        SkiaImage.makeFromEncoded(coverArtBytes).toComposeImageBitmap()
                    }.getOrNull()
                    if (bmp != null) {
                        previewBitmap = bmp
                        newCoverArtUpdate = CoverArtUpdate(
                            bytes = coverArtBytes,
                            mimeType = "image/jpeg",
                            isDeletion = false
                        )
                        isCoverArtDeleted = false
                    }
                }
            }
        )
    }
}
