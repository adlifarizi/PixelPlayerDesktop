package com.kayoi.pixelplayerdesktop.presentation.components.library

import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import com.kayoi.pixelplayerdesktop.generated.resources.*
import com.kayoi.pixelplayerdesktop.presentation.components.AppTooltip
import org.jetbrains.compose.resources.painterResource
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kayoi.pixelplayerdesktop.data.model.SortOption
import com.kayoi.pixelplayerdesktop.data.model.StorageFilter

private val genHeight = 42.dp
private val outerCorner = 26.dp
private val innerCorner = 8.dp


internal enum class SortCategory(val labelRes: StringResource, val icon: DrawableResource) {
    TITLE(Res.string.library_sort_title, Res.drawable.ic_rounded_sort_by_alpha),
    NAME(Res.string.library_sort_name, Res.drawable.ic_rounded_sort_by_alpha),
    ARTIST(Res.string.library_sort_artist, Res.drawable.ic_rounded_person),
    ALBUM(Res.string.library_sort_album, Res.drawable.ic_rounded_album),
    DATE_ADDED(Res.string.library_sort_date_added, Res.drawable.ic_rounded_calendar_today),
    DATE_CREATED(Res.string.library_sort_date_created, Res.drawable.ic_rounded_calendar_today),
    DURATION(Res.string.library_sort_duration, Res.drawable.ic_rounded_schedule),
    RELEASE_YEAR(Res.string.library_sort_release_year, Res.drawable.ic_rounded_date_range),
    SONG_COUNT(Res.string.library_sort_song_count, Res.drawable.ic_rounded_numbers),
    SUBFOLDER_COUNT(Res.string.library_sort_subfolder_count, Res.drawable.ic_rounded_folder)
}

internal fun SortOption.category(): SortCategory = when (this) {
    SortOption.SongDefaultOrder,
    SortOption.SongTitleAZ,
    SortOption.SongTitleZA -> SortCategory.TITLE
    SortOption.AlbumTitleAZ, SortOption.AlbumTitleZA -> SortCategory.TITLE
    SortOption.ArtistNameAZ, SortOption.ArtistNameZA -> SortCategory.NAME
    SortOption.PlaylistNameAZ, SortOption.PlaylistNameZA -> SortCategory.NAME
    SortOption.FolderNameAZ, SortOption.FolderNameZA -> SortCategory.NAME
    SortOption.SongArtist, SortOption.SongArtistDesc -> SortCategory.ARTIST
    SortOption.AlbumArtist, SortOption.AlbumArtistDesc -> SortCategory.ARTIST
    SortOption.SongAlbum, SortOption.SongAlbumDesc -> SortCategory.ALBUM
    SortOption.SongDateAdded, SortOption.SongDateAddedAsc -> SortCategory.DATE_ADDED
    SortOption.AlbumDateAdded -> SortCategory.DATE_ADDED
    SortOption.PlaylistDateCreated, SortOption.PlaylistDateCreatedAsc -> SortCategory.DATE_CREATED
    SortOption.SongDuration, SortOption.SongDurationAsc -> SortCategory.DURATION
    SortOption.AlbumReleaseYear, SortOption.AlbumReleaseYearAsc -> SortCategory.RELEASE_YEAR
    SortOption.AlbumSizeAsc, SortOption.AlbumSizeDesc,
    SortOption.ArtistNumSongsAsc, SortOption.ArtistNumSongsDesc,
    SortOption.FolderSongCountAsc, SortOption.FolderSongCountDesc -> SortCategory.SONG_COUNT
    SortOption.FolderSubdirCountAsc, SortOption.FolderSubdirCountDesc -> SortCategory.SUBFOLDER_COUNT
}

internal fun SortOption.isAscending(): Boolean = when (this) {
    SortOption.SongDefaultOrder,
    SortOption.SongTitleAZ,
    SortOption.AlbumTitleAZ,
    SortOption.ArtistNameAZ,
    SortOption.PlaylistNameAZ,
    SortOption.FolderNameAZ,
    SortOption.SongArtist,
    SortOption.AlbumArtist,
    SortOption.SongAlbum,
    SortOption.SongDateAddedAsc,
    SortOption.PlaylistDateCreatedAsc,
    SortOption.SongDurationAsc,
    SortOption.AlbumReleaseYearAsc,
    SortOption.AlbumSizeAsc,
    SortOption.ArtistNumSongsAsc,
    SortOption.FolderSongCountAsc,
    SortOption.FolderSubdirCountAsc -> true

    SortOption.SongTitleZA,
    SortOption.AlbumTitleZA,
    SortOption.ArtistNameZA,
    SortOption.PlaylistNameZA,
    SortOption.FolderNameZA,
    SortOption.SongArtistDesc,
    SortOption.AlbumArtistDesc,
    SortOption.SongAlbumDesc,
    SortOption.SongDateAdded,
    SortOption.AlbumDateAdded,
    SortOption.PlaylistDateCreated,
    SortOption.SongDuration,
    SortOption.AlbumReleaseYear,
    SortOption.AlbumSizeDesc,
    SortOption.ArtistNumSongsDesc,
    SortOption.FolderSongCountDesc,
    SortOption.FolderSubdirCountDesc -> false
}

internal fun SortOption.toggleOrder(): SortOption = when (this) {
    SortOption.SongDefaultOrder -> SortOption.SongTitleZA
    SortOption.SongTitleAZ -> SortOption.SongTitleZA
    SortOption.SongTitleZA -> SortOption.SongTitleAZ
    SortOption.AlbumTitleAZ -> SortOption.AlbumTitleZA
    SortOption.AlbumTitleZA -> SortOption.AlbumTitleAZ
    SortOption.ArtistNameAZ -> SortOption.ArtistNameZA
    SortOption.ArtistNameZA -> SortOption.ArtistNameAZ
    SortOption.PlaylistNameAZ -> SortOption.PlaylistNameZA
    SortOption.PlaylistNameZA -> SortOption.PlaylistNameAZ
    SortOption.FolderNameAZ -> SortOption.FolderNameZA
    SortOption.FolderNameZA -> SortOption.FolderNameAZ

    SortOption.SongArtist -> SortOption.SongArtistDesc
    SortOption.SongArtistDesc -> SortOption.SongArtist
    SortOption.AlbumArtist -> SortOption.AlbumArtistDesc
    SortOption.AlbumArtistDesc -> SortOption.AlbumArtist

    SortOption.SongAlbum -> SortOption.SongAlbumDesc
    SortOption.SongAlbumDesc -> SortOption.SongAlbum

    SortOption.SongDateAdded -> SortOption.SongDateAddedAsc
    SortOption.SongDateAddedAsc -> SortOption.SongDateAdded
    SortOption.AlbumDateAdded -> SortOption.AlbumDateAdded

    SortOption.PlaylistDateCreated -> SortOption.PlaylistDateCreatedAsc
    SortOption.PlaylistDateCreatedAsc -> SortOption.PlaylistDateCreated

    SortOption.SongDuration -> SortOption.SongDurationAsc
    SortOption.SongDurationAsc -> SortOption.SongDuration

    SortOption.AlbumReleaseYear -> SortOption.AlbumReleaseYearAsc
    SortOption.AlbumReleaseYearAsc -> SortOption.AlbumReleaseYear

    SortOption.AlbumSizeAsc -> SortOption.AlbumSizeDesc
    SortOption.AlbumSizeDesc -> SortOption.AlbumSizeAsc
    SortOption.ArtistNumSongsAsc -> SortOption.ArtistNumSongsDesc
    SortOption.ArtistNumSongsDesc -> SortOption.ArtistNumSongsAsc
    SortOption.FolderSongCountAsc -> SortOption.FolderSongCountDesc
    SortOption.FolderSongCountDesc -> SortOption.FolderSongCountAsc

    SortOption.FolderSubdirCountAsc -> SortOption.FolderSubdirCountDesc
    SortOption.FolderSubdirCountDesc -> SortOption.FolderSubdirCountAsc
}

