// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.data.model

import androidx.compose.runtime.Immutable
import com.kayoi.pixelplayerdesktop.generated.resources.*
import org.jetbrains.compose.resources.StringResource

@Immutable
sealed class SortOption(
    val storageKey: String,
    val displayNameRes: StringResource
) {
    data object SongDefaultOrder : SortOption("song_default_order", Res.string.library_sort_default_order)
    data object SongTitleAZ : SortOption("song_title_az", Res.string.library_sort_title_az)
    data object SongTitleZA : SortOption("song_title_za", Res.string.library_sort_title_za)
    data object SongArtist : SortOption("song_artist", Res.string.library_sort_artist)
    data object SongArtistDesc : SortOption("song_artist_desc", Res.string.library_sort_artist_za)
    data object SongAlbum : SortOption("song_album", Res.string.library_sort_album)
    data object SongAlbumDesc : SortOption("song_album_desc", Res.string.library_sort_album_za)
    data object SongDateAdded : SortOption("song_date_added", Res.string.library_sort_date_added)
    data object SongDateAddedAsc : SortOption("song_date_added_asc", Res.string.library_sort_date_added_oldest)
    data object SongDuration : SortOption("song_duration", Res.string.library_sort_duration)
    data object SongDurationAsc : SortOption("song_duration_asc", Res.string.library_sort_duration_shortest)

    data object AlbumTitleAZ : SortOption("album_title_az", Res.string.library_sort_title_az)
    data object AlbumTitleZA : SortOption("album_title_za", Res.string.library_sort_title_za)
    data object AlbumArtist : SortOption("album_artist", Res.string.library_sort_artist)
    data object AlbumArtistDesc : SortOption("album_artist_desc", Res.string.library_sort_artist_za)
    data object AlbumReleaseYear : SortOption("album_release_year", Res.string.library_sort_release_year)
    data object AlbumReleaseYearAsc : SortOption("album_release_year_asc", Res.string.library_sort_release_year_oldest)
    data object AlbumDateAdded : SortOption("album_date_added", Res.string.library_sort_date_added)
    data object AlbumSizeAsc : SortOption("album_size_asc", Res.string.library_sort_fewest_songs)
    data object AlbumSizeDesc : SortOption("album_size_desc", Res.string.library_sort_most_songs)

    data object ArtistNameAZ : SortOption("artist_name_az", Res.string.library_sort_name_az)
    data object ArtistNameZA : SortOption("artist_name_za", Res.string.library_sort_name_za)
    data object ArtistNumSongsDesc : SortOption("artist_num_songs_desc", Res.string.library_sort_num_songs_most)
    data object ArtistNumSongsAsc : SortOption("artist_num_songs_asc", Res.string.library_sort_num_songs_fewest)

    data object PlaylistNameAZ : SortOption("playlist_name_az", Res.string.library_sort_name_az)
    data object PlaylistNameZA : SortOption("playlist_name_za", Res.string.library_sort_name_za)
    data object PlaylistDateCreated : SortOption("playlist_date_created", Res.string.library_sort_date_created)
    data object PlaylistDateCreatedAsc : SortOption("playlist_date_created_asc", Res.string.library_sort_date_created_oldest)

    data object FolderNameAZ : SortOption("folder_name_az", Res.string.library_sort_name_az)
    data object FolderNameZA : SortOption("folder_name_za", Res.string.library_sort_name_za)
    data object FolderSongCountAsc : SortOption("folder_song_count_asc", Res.string.library_sort_fewest_songs)
    data object FolderSongCountDesc : SortOption("folder_song_count_desc", Res.string.library_sort_most_songs)
    data object FolderSubdirCountAsc : SortOption("folder_subdir_count_asc", Res.string.library_sort_subfolders_fewest)
    data object FolderSubdirCountDesc : SortOption("folder_subdir_count_desc", Res.string.library_sort_subfolders_most)

    companion object {
        val SONGS: List<SortOption> by lazy {
            listOf(
                SongTitleAZ,
                SongTitleZA,
                SongArtist,
                SongArtistDesc,
                SongAlbum,
                SongAlbumDesc,
                SongDateAdded,
                SongDateAddedAsc,
                SongDuration,
                SongDurationAsc
            )
        }

        val ALBUMS: List<SortOption> by lazy {
            listOf(
                AlbumTitleAZ,
                AlbumTitleZA,
                AlbumArtist,
                AlbumArtistDesc,
                AlbumReleaseYear,
                AlbumReleaseYearAsc,
                AlbumDateAdded,
                AlbumSizeAsc,
                AlbumSizeDesc
            )
        }

        val ARTISTS: List<SortOption> by lazy {
            listOf(
                ArtistNameAZ,
                ArtistNameZA,
                ArtistNumSongsDesc,
                ArtistNumSongsAsc
            )
        }

        val PLAYLISTS: List<SortOption> by lazy {
            listOf(
                PlaylistNameAZ,
                PlaylistNameZA,
                PlaylistDateCreated,
                PlaylistDateCreatedAsc
            )
        }

        val FOLDERS: List<SortOption> by lazy {
            listOf(
                FolderNameAZ,
                FolderNameZA,
                FolderSongCountAsc,
                FolderSongCountDesc,
                FolderSubdirCountAsc,
                FolderSubdirCountDesc
            )
        }
    }
}
