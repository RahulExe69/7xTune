/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.metrolist.music.LocalNavController
import com.metrolist.music.R
import com.metrolist.music.constants.AlbumViewTypeKey
import com.metrolist.music.constants.ChipSortTypeKey
import com.metrolist.music.constants.LibraryFilter
import com.metrolist.music.constants.LibraryViewType
import com.metrolist.music.constants.PlaylistViewTypeKey
import com.metrolist.music.ui.component.MidnightFilterChip
import com.metrolist.music.ui.theme.SevenXTunePalette
import com.metrolist.music.utils.rememberEnumPreference

@Composable
fun LibraryScreen() {
    val navController = LocalNavController.current
    var filterType by rememberEnumPreference(ChipSortTypeKey, LibraryFilter.LIBRARY)
    val libraryViewTypePreference = rememberEnumPreference(AlbumViewTypeKey, LibraryViewType.LIST)
    val playlistViewTypePreference = rememberEnumPreference(PlaylistViewTypeKey, LibraryViewType.GRID)
    var libraryViewType by rememberSaveable { mutableStateOf(libraryViewTypePreference.value) }
    var playlistViewType by rememberSaveable { mutableStateOf(playlistViewTypePreference.value) }

    // Update the visible toggle immediately; DataStore persistence is asynchronous.
    LaunchedEffect(libraryViewTypePreference.value) {
        libraryViewType = libraryViewTypePreference.value
    }
    LaunchedEffect(playlistViewTypePreference.value) {
        playlistViewType = playlistViewTypePreference.value
    }

    // The category selector belongs to the Library screen chrome, not to a
    // category's scrolling content. Keep it pinned below the screen toolbar.
    val filterContent: @Composable () -> Unit = {}

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(SevenXTunePalette.Midnight),
    ) {
        LibraryFilterBar(
            currentValue = filterType,
            onValueUpdate = { selected ->
                filterType =
                    if (selected == filterType && selected != LibraryFilter.LIBRARY) {
                        LibraryFilter.LIBRARY
                    } else {
                        selected
                    }
            },
        )

        Box(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
        ) {
            // Keep each category's lazy layout nodes and scroll state isolated.
            // This prevents stale headers/items from being reused across category changes.
            key(filterType) {
                when (filterType) {
                    LibraryFilter.LIBRARY ->
                        LibraryMixScreen(
                            navController = navController,
                            filterContent = filterContent,
                            viewType = libraryViewType,
                            onViewTypeChange = {
                                libraryViewType = it
                                libraryViewTypePreference.value = it
                            },
                        )

                    LibraryFilter.PLAYLISTS ->
                        LibraryPlaylistsScreen(
                            navController = navController,
                            filterContent = filterContent,
                            viewType = playlistViewType,
                            onViewTypeChange = {
                                playlistViewType = it
                                playlistViewTypePreference.value = it
                            },
                        )

                    LibraryFilter.SONGS ->
                        LibrarySongsScreen(
                            navController,
                            { filterType = LibraryFilter.LIBRARY },
                        )

                    LibraryFilter.ALBUMS ->
                        LibraryAlbumsScreen(
                            navController,
                            { filterType = LibraryFilter.LIBRARY },
                        )

                    LibraryFilter.ARTISTS ->
                        LibraryArtistsScreen(
                            navController,
                            { filterType = LibraryFilter.LIBRARY },
                        )

                    LibraryFilter.PODCASTS ->
                        LibraryPodcastsScreen(
                            navController,
                            { filterType = LibraryFilter.LIBRARY },
                        )
                }
            }
        }
    }
}

@Composable
private fun LibraryFilterBar(
    currentValue: LibraryFilter,
    onValueUpdate: (LibraryFilter) -> Unit,
) {
    val items =
        listOf(
            LibraryFilter.LIBRARY to R.string.filter_library,
            LibraryFilter.PLAYLISTS to R.string.filter_playlists,
            LibraryFilter.SONGS to R.string.filter_songs,
            LibraryFilter.ALBUMS to R.string.filter_albums,
            LibraryFilter.ARTISTS to R.string.filter_artists,
            LibraryFilter.PODCASTS to R.string.filter_podcasts,
        )
    val selectedIndex = items.indexOfFirst { it.first == currentValue }.coerceAtLeast(0)
    val listState = rememberLazyListState()

    LaunchedEffect(currentValue) {
        listState.animateScrollToItem(selectedIndex)
    }

    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        items(items, key = { it.first.name }) { (filter, titleRes) ->
            MidnightFilterChip(
                label = stringResource(titleRes),
                selected = currentValue == filter,
                onClick = { onValueUpdate(filter) },
            )
        }
    }
}
