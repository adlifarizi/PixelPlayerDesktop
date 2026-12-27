// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.presentation.components.dialogs

import java.io.File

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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.skia.Image as SkiaImage

import com.kayoi.pixelplayerdesktop.data.metadata.BatchSongMetadataUpdate
import com.kayoi.pixelplayerdesktop.data.metadata.CoverArtUpdate
import com.kayoi.pixelplayerdesktop.data.metadata.DesktopMetadataEditor
import com.kayoi.pixelplayerdesktop.data.model.Song
import com.kayoi.pixelplayerdesktop.generated.resources.*
import com.kayoi.pixelplayerdesktop.presentation.components.AsyncArtworkImage
import com.kayoi.pixelplayerdesktop.presentation.components.ExpressiveCircularProgressIndicator
import com.kayoi.pixelplayerdesktop.presentation.components.ExpressiveSwitch
import com.kayoi.pixelplayerdesktop.presentation.components.TrackDialogInput
import com.kayoi.pixelplayerdesktop.presentation.viewmodel.PlayerViewModel
import com.kayoi.pixelplayerdesktop.utils.image.ArtworkFormatNormalizer
import com.kayoi.pixelplayerdesktop.utils.image.ArtworkPreviewBitmap
import com.kayoi.pixelplayerdesktop.utils.image.SkiaArtworkEncoder
import com.kayoi.pixelplayerdesktop.utils.system.DirectoryPicker

enum class RenumberSortOrder(val label: String) {
    ORIGINAL_TRACK("Track #"),
    FILENAME("File Name"),
    TITLE("Title")
}

/**
 * The two outcomes of picking a cover, kept together because both are produced by the
 * same background step. [preview] is null when the bytes normalised but could not be
 * decoded, which the dialog reports differently from an unreadable source file.
 */
private class PreparedBatchCoverArt(
    val normalized: ArtworkFormatNormalizer.NormalizedArtwork?,
    val preview: ImageBitmap?
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BatchEditMetadataDialog(
    songs: List<Song>,
    viewModel: PlayerViewModel,
    onDismiss: () -> Unit
) {
    if (songs.isEmpty()) {
        onDismiss()
        return
    }

    TrackDialogInput()
    val colors = MaterialTheme.colorScheme
    val coroutineScope = rememberCoroutineScope()

    val commonAlbum = remember(songs) {
        val albums = songs.map { it.album.trim() }.distinct()
        if (albums.size == 1) albums.first() else ""
    }
    val commonArtist = remember(songs) {
        val artists = songs.map { it.artist.trim() }.distinct()
        if (artists.size == 1) artists.first() else ""
    }
    val commonAlbumArtist = remember(songs) {
        val albumArtists = songs.mapNotNull { it.albumArtist?.trim()?.ifBlank { null } }.distinct()
        if (albumArtists.size == 1) albumArtists.first() else ""
    }
    val commonGenre = remember(songs) {
        val genres = songs.mapNotNull { it.genre?.trim()?.ifBlank { null } }.distinct()
        if (genres.size == 1) genres.first() else ""
    }
    val commonYear = remember(songs) {
        val years = songs.map { it.year }.filter { it > 0 }.distinct()
        if (years.size == 1) years.first().toString() else ""
    }
    val commonDisc = remember(songs) {
        val discs = songs.mapNotNull { it.discNumber }.distinct()
        if (discs.size == 1) discs.first().toString() else ""
    }

    var applyAlbum by remember { mutableStateOf(false) }
    var album by remember { mutableStateOf(commonAlbum) }

    var applyArtist by remember { mutableStateOf(false) }
    var artist by remember { mutableStateOf(commonArtist) }

    var applyAlbumArtist by remember { mutableStateOf(false) }
    var albumArtist by remember { mutableStateOf(commonAlbumArtist) }

    var applyGenre by remember { mutableStateOf(false) }
    var genre by remember { mutableStateOf(commonGenre) }

    var applyYear by remember { mutableStateOf(false) }
    var year by remember { mutableStateOf(commonYear) }

    var applyDiscNumber by remember { mutableStateOf(false) }
    var discNumber by remember { mutableStateOf(commonDisc) }

    var autoRenumberTracks by remember { mutableStateOf(false) }
    var renumberSortOrder by remember { mutableStateOf(RenumberSortOrder.ORIGINAL_TRACK) }

    val sortedSongs = remember(songs, renumberSortOrder) {
        when (renumberSortOrder) {
            RenumberSortOrder.ORIGINAL_TRACK -> songs.sortedWith(
                compareBy<Song> { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
                    .thenBy { File(it.path).name.lowercase() }
            )
            RenumberSortOrder.FILENAME -> songs.sortedBy { File(it.path).name.lowercase() }
            RenumberSortOrder.TITLE -> songs.sortedBy { it.title.lowercase() }
        }
    }

    var enableFileRename by remember { mutableStateOf(false) }
    var filenamePattern by remember { mutableStateOf("{track} - {title}") }

    var newCoverArtUpdate by remember { mutableStateOf<CoverArtUpdate?>(null) }
    var previewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    var isSaving by remember { mutableStateOf(false) }
    var savedProgress by remember { mutableIntStateOf(0) }
    var progressRatio by remember { mutableFloatStateOf(0f) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showOnlineReleaseDialog by remember { mutableStateOf(false) }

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
                            onClick = { showOnlineReleaseDialog = true },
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
                            Text(stringResource(Res.string.metadata_search_album_online), fontSize = 13.sp)
                        }
                    }
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_rounded_auto_fix_high),
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(Res.string.metadata_batch_edit_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = pluralStringResource(Res.plurals.metadata_songs_selected, songs.size, songs.size),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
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
                                    .border(1.dp, colors.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(18.dp)),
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
                                    newCoverArtUpdate?.isDeletion == true -> {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                painter = painterResource(Res.drawable.ic_rounded_close),
                                                contentDescription = null,
                                                tint = colors.error,
                                                modifier = Modifier.size(36.dp)
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = stringResource(Res.string.metadata_artwork_will_be_removed),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.error,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(horizontal = 8.dp)
                                            )
                                        }
                                    }
                                    else -> {
                                        val commonArt = songs.firstOrNull()?.albumArtUriString
                                        if (!commonArt.isNullOrBlank()) {
                                            AsyncArtworkImage(
                                                artworkUri = commonArt,
                                                modifier = Modifier.fillMaxSize(),
                                                contentDescription = stringResource(Res.string.metadata_existing_artwork_cd),
                                                placeholderIcon = Res.drawable.ic_rounded_album,
                                                placeholderIconSize = 64.dp
                                            )
                                        } else {
                                            Icon(
                                                painter = painterResource(Res.drawable.ic_rounded_album),
                                                contentDescription = null,
                                                tint = colors.onSurfaceVariant.copy(alpha = 0.5f),
                                                modifier = Modifier.size(64.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            val artStatusText = when {
                                newCoverArtUpdate?.isDeletion == true -> "Artwork: Remove from all"
                                newCoverArtUpdate?.bytes != null -> "Artwork: New image selected"
                                else -> "Artwork: Keep existing"
                            }
                            Text(
                                text = artStatusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        DirectoryPicker.chooseImageFile { selectedFile ->
                                            coroutineScope.launch {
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
                                                        PreparedBatchCoverArt(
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

                            if (newCoverArtUpdate != null) {
                                Spacer(modifier = Modifier.height(6.dp))
                                TextButton(
                                    onClick = {
                                        newCoverArtUpdate = null
                                        previewBitmap = null
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(stringResource(Res.string.metadata_reset_artwork), fontSize = 11.sp)
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Stats Card
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = stringResource(Res.string.metadata_selection_summary),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.primary
                                    )
                                    Text(
                                        text = pluralStringResource(Res.plurals.metadata_total_tracks, songs.size, songs.size),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant
                                    )
                                    Text(
                                        text = stringResource(Res.string.metadata_artists_count, songs.map { it.artist }.distinct().size),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant
                                    )
                                    Text(
                                        text = stringResource(Res.string.metadata_albums_count, songs.map { it.album }.distinct().size),
                                        style = MaterialTheme.typography.bodySmall,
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
                                Text(
                                    text = stringResource(Res.string.metadata_select_fields_hint),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSurfaceVariant
                                )

                                // Album Field with Checkbox
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = applyAlbum,
                                        onCheckedChange = { applyAlbum = it },
                                        colors = CheckboxDefaults.colors(checkedColor = colors.primary)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    OutlinedTextField(
                                        value = album,
                                        onValueChange = { album = it },
                                        label = { Text(stringResource(Res.string.metadata_field_album)) },
                                        enabled = applyAlbum,
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = colors.surfaceContainer,
                                            unfocusedContainerColor = colors.surfaceContainer,
                                            disabledContainerColor = colors.surfaceContainerLow
                                        )
                                    )
                                }

                                // Artist Field with Checkbox
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = applyArtist,
                                        onCheckedChange = { applyArtist = it },
                                        colors = CheckboxDefaults.colors(checkedColor = colors.primary)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    OutlinedTextField(
                                        value = artist,
                                        onValueChange = { artist = it },
                                        label = { Text(stringResource(Res.string.metadata_field_artist)) },
                                        enabled = applyArtist,
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = colors.surfaceContainer,
                                            unfocusedContainerColor = colors.surfaceContainer,
                                            disabledContainerColor = colors.surfaceContainerLow
                                        )
                                    )
                                }

                                // Album Artist Field with Checkbox
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = applyAlbumArtist,
                                        onCheckedChange = { applyAlbumArtist = it },
                                        colors = CheckboxDefaults.colors(checkedColor = colors.primary)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    OutlinedTextField(
                                        value = albumArtist,
                                        onValueChange = { albumArtist = it },
                                        label = { Text(stringResource(Res.string.metadata_field_album_artist)) },
                                        enabled = applyAlbumArtist,
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = colors.surfaceContainer,
                                            unfocusedContainerColor = colors.surfaceContainer,
                                            disabledContainerColor = colors.surfaceContainerLow
                                        )
                                    )
                                }

                                // Genre Field with Checkbox
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = applyGenre,
                                        onCheckedChange = { applyGenre = it },
                                        colors = CheckboxDefaults.colors(checkedColor = colors.primary)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    OutlinedTextField(
                                        value = genre,
                                        onValueChange = { genre = it },
                                        label = { Text(stringResource(Res.string.metadata_field_genre)) },
                                        enabled = applyGenre,
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = colors.surfaceContainer,
                                            unfocusedContainerColor = colors.surfaceContainer,
                                            disabledContainerColor = colors.surfaceContainerLow
                                        )
                                    )
                                }

                                // Year & Disc Number Row
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.widthIn(min = 180.dp).weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = applyYear,
                                            onCheckedChange = { applyYear = it },
                                            colors = CheckboxDefaults.colors(checkedColor = colors.primary)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        OutlinedTextField(
                                            value = year,
                                            onValueChange = { if (it.all { ch -> ch.isDigit() }) year = it },
                                            label = { Text(stringResource(Res.string.metadata_field_year)) },
                                            enabled = applyYear,
                                            modifier = Modifier.fillMaxWidth(),
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = colors.surfaceContainer,
                                                unfocusedContainerColor = colors.surfaceContainer,
                                                disabledContainerColor = colors.surfaceContainerLow
                                            )
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.widthIn(min = 180.dp).weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = applyDiscNumber,
                                            onCheckedChange = { applyDiscNumber = it },
                                            colors = CheckboxDefaults.colors(checkedColor = colors.primary)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        OutlinedTextField(
                                            value = discNumber,
                                            onValueChange = { if (it.all { ch -> ch.isDigit() }) discNumber = it },
                                            label = { Text(stringResource(Res.string.metadata_field_disc)) },
                                            enabled = applyDiscNumber,
                                            modifier = Modifier.fillMaxWidth(),
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = colors.surfaceContainer,
                                                unfocusedContainerColor = colors.surfaceContainer,
                                                disabledContainerColor = colors.surfaceContainerLow
                                            )
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                // Auto-renumber tracks section with intuitive Order Selector and Live Tracklist Preview
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                painter = painterResource(Res.drawable.ic_rounded_format_list_numbered),
                                                contentDescription = null,
                                                tint = if (autoRenumberTracks) colors.primary else colors.onSurfaceVariant,
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = stringResource(Res.string.metadata_auto_renumber_title),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.onSurface
                                                )
                                                Text(
                                                    text = stringResource(Res.string.metadata_auto_renumber_subtitle, songs.size),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurfaceVariant
                                                )
                                            }
                                            ExpressiveSwitch(
                                                checked = autoRenumberTracks,
                                                onCheckedChange = { autoRenumberTracks = it }
                                            )
                                        }

                                        if (autoRenumberTracks) {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.3f))
                                            Spacer(modifier = Modifier.height(10.dp))

                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = stringResource(Res.string.metadata_order_by),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.onSurfaceVariant
                                                )
                                                FlowRow(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    RenumberSortOrder.entries.forEach { order ->
                                                        FilterChip(
                                                            selected = renumberSortOrder == order,
                                                            onClick = { renumberSortOrder = order },
                                                            label = { Text(order.label, fontSize = 12.sp) }
                                                        )
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(10.dp))

                                            Text(
                                                text = stringResource(Res.string.metadata_numbered_tracklist_preview),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.primary
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))

                                            val previewScrollState = rememberScrollState()
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(max = 140.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(colors.surfaceContainerHighest)
                                                    .padding(vertical = 6.dp, horizontal = 8.dp)
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .verticalScroll(previewScrollState)
                                                        .padding(end = 10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    sortedSongs.forEachIndexed { index, s ->
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .background(colors.surfaceContainer, RoundedCornerShape(6.dp))
                                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Surface(
                                                                shape = RoundedCornerShape(4.dp),
                                                                color = colors.primaryContainer,
                                                                modifier = Modifier.size(width = 28.dp, height = 20.dp)
                                                            ) {
                                                                Box(contentAlignment = Alignment.Center) {
                                                                    Text(
                                                                        text = String.format("%02d", index + 1),
                                                                        fontSize = 11.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = colors.onPrimaryContainer,
                                                                        fontFamily = FontFamily.Monospace
                                                                    )
                                                                }
                                                            }
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Text(
                                                                text = s.title,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                fontWeight = FontWeight.Medium,
                                                                color = colors.onSurface,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Text(
                                                                text = File(s.path).name,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = colors.onSurfaceVariant.copy(alpha = 0.7f),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(0.9f)
                                                            )
                                                        }
                                                    }
                                                }

                                                VerticalScrollbar(
                                                    adapter = rememberScrollbarAdapter(previewScrollState),
                                                    modifier = Modifier
                                                        .align(Alignment.CenterEnd)
                                                        .fillMaxHeight(),
                                                    style = defaultScrollbarStyle().copy(
                                                        unhoverColor = colors.onSurfaceVariant.copy(alpha = 0.3f),
                                                        hoverColor = colors.primary.copy(alpha = 0.8f)
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }

                                // Filename Renamer section
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                painter = painterResource(Res.drawable.ic_rounded_drive_file_rename_outline),
                                                contentDescription = null,
                                                tint = if (enableFileRename) colors.primary else colors.onSurfaceVariant,
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = stringResource(Res.string.metadata_rename_files_title),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.onSurface
                                                )
                                                Text(
                                                    text = stringResource(Res.string.metadata_rename_files_subtitle),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurfaceVariant
                                                )
                                            }
                                            ExpressiveSwitch(
                                                checked = enableFileRename,
                                                onCheckedChange = { enableFileRename = it }
                                            )
                                        }

                                        if (enableFileRename) {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            OutlinedTextField(
                                                value = filenamePattern,
                                                onValueChange = { filenamePattern = it },
                                                label = { Text(stringResource(Res.string.metadata_filename_pattern_label)) },
                                                modifier = Modifier.fillMaxWidth(),
                                                singleLine = true,
                                                shape = RoundedCornerShape(12.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = colors.surfaceContainerHigh,
                                                    unfocusedContainerColor = colors.surfaceContainerHigh
                                                )
                                            )

                                            Spacer(modifier = Modifier.height(8.dp))

                                            // Placeholder chips using FlowRow
                                            FlowRow(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                val placeholders = listOf("{track}", "{title}", "{artist}", "{album}")
                                                for (placeholder in placeholders) {
                                                    FilterChip(
                                                        selected = false,
                                                        onClick = {
                                                            filenamePattern = if (filenamePattern.isBlank()) placeholder else "$filenamePattern $placeholder"
                                                        },
                                                        label = {
                                                            Text("+ $placeholder", fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                                        }
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(10.dp))

                                            // Clean, non-cramped Live Preview
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = colors.surfaceContainerHighest,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = stringResource(Res.string.metadata_filename_preview_title),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = colors.primary
                                                    )

                                                    val previewList = (if (autoRenumberTracks) sortedSongs else songs).take(2)
                                                    previewList.forEachIndexed { idx, sampleSong ->
                                                        val sampleExt = File(sampleSong.path).extension
                                                        val sampleTrack = if (autoRenumberTracks) (idx + 1) else (if (sampleSong.trackNumber > 0) sampleSong.trackNumber else (idx + 1))
                                                        val modifiedSong = sampleSong.copy(
                                                            artist = if (applyArtist && artist.isNotBlank()) artist else sampleSong.artist,
                                                            album = if (applyAlbum && album.isNotBlank()) album else sampleSong.album
                                                        )
                                                        val previewName = DesktopMetadataEditor.generateNewFilename(
                                                            pattern = filenamePattern,
                                                            song = modifiedSong,
                                                            trackNumber = sampleTrack,
                                                            extension = sampleExt
                                                        )

                                                        Column(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .background(colors.surfaceContainer, RoundedCornerShape(8.dp))
                                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                                        ) {
                                                            Text(
                                                                text = stringResource(Res.string.metadata_filename_original),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = colors.onSurfaceVariant,
                                                                fontWeight = FontWeight.SemiBold
                                                            )
                                                            Text(
                                                                text = File(sampleSong.path).name,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = colors.onSurfaceVariant,
                                                                fontFamily = FontFamily.Monospace,
                                                                softWrap = true
                                                            )
                                                            Spacer(modifier = Modifier.height(6.dp))
                                                            Text(
                                                                text = stringResource(Res.string.metadata_filename_renamed),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = colors.primary,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                            Text(
                                                                text = previewName,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = colors.onSurface,
                                                                fontFamily = FontFamily.Monospace,
                                                                softWrap = true
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Scrollbar
                            VerticalScrollbar(
                                adapter = rememberScrollbarAdapter(scrollState),
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .fillMaxHeight(),
                                style = defaultScrollbarStyle().copy(
                                    unhoverColor = colors.onSurfaceVariant.copy(alpha = 0.35f),
                                    hoverColor = colors.primary.copy(alpha = 0.85f)
                                )
                            )

                            // Scroll indicator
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

                if (isSaving) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { progressRatio },
                            modifier = Modifier.fillMaxWidth(),
                            strokeCap = StrokeCap.Round,
                            gapSize = 4.dp,
                            trackColor = colors.surfaceContainerHighest
                        )
                        Text(
                            text = stringResource(Res.string.metadata_saving_progress, savedProgress, songs.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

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
                            isSaving = true
                            errorMessage = null
                            coroutineScope.launch {
                                val update = BatchSongMetadataUpdate(
                                    album = if (applyAlbum) album.trim() else null,
                                    applyAlbum = applyAlbum,
                                    artist = if (applyArtist) artist.trim() else null,
                                    applyArtist = applyArtist,
                                    albumArtist = if (applyAlbumArtist) albumArtist.trim() else null,
                                    applyAlbumArtist = applyAlbumArtist,
                                    genre = if (applyGenre) genre.trim() else null,
                                    applyGenre = applyGenre,
                                    year = if (applyYear) year.toIntOrNull() else null,
                                    applyYear = applyYear,
                                    discNumber = if (applyDiscNumber) discNumber.toIntOrNull() else null,
                                    applyDiscNumber = applyDiscNumber,
                                    autoRenumberTracks = autoRenumberTracks,
                                    coverArtUpdate = newCoverArtUpdate,
                                    filenamePattern = if (enableFileRename && filenamePattern.isNotBlank()) filenamePattern.trim() else null
                                )

                                val targetSongs = if (autoRenumberTracks) sortedSongs else songs
                                val result = viewModel.batchUpdateMetadata(
                                    songs = targetSongs,
                                    update = update,
                                    onProgress = { completed, total ->
                                        savedProgress = completed
                                        progressRatio = if (total > 0) completed.toFloat() / total.toFloat() else 0f
                                    }
                                )

                                isSaving = false
                                if (result.failureCount == 0) {
                                    onDismiss()
                                } else {
                                    errorMessage = "Saved ${result.successCount} of ${result.total}. ${result.failureCount} failed: ${result.errors.take(2).joinToString("; ")}"
                                }
                            }
                        },
                        enabled = !isSaving && (applyAlbum || applyArtist || applyAlbumArtist || applyGenre || applyYear || applyDiscNumber || autoRenumberTracks || enableFileRename || newCoverArtUpdate != null),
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
                            Text(stringResource(Res.string.metadata_save_changes))
                        }
                    }
                }
            }
        }
    }

    if (showOnlineReleaseDialog) {
        SearchOnlineReleaseDialog(
            initialAlbum = if (applyAlbum && album.isNotBlank()) album else commonAlbum,
            initialArtist = if (applyArtist && artist.isNotBlank()) artist else (if (applyAlbumArtist && albumArtist.isNotBlank()) albumArtist else commonArtist),
            viewModel = viewModel,
            onDismiss = { showOnlineReleaseDialog = false },
            onReleaseSelected = { release, coverArtBytes ->
                showOnlineReleaseDialog = false
                applyAlbum = true
                album = release.title

                if (release.artist.isNotBlank()) {
                    applyArtist = true
                    artist = release.artist
                    applyAlbumArtist = true
                    albumArtist = release.artist
                }

                if (release.year != null && release.year > 0) {
                    applyYear = true
                    year = release.year.toString()
                }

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
                    }
                }
            }
        )
    }
}
