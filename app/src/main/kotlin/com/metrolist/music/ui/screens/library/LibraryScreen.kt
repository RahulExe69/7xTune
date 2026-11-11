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
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.first
import com.metrolist.music.LocalNavController
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.constants.AlbumViewTypeKey
import com.metrolist.music.constants.ChipSortTypeKey
import com.metrolist.music.constants.LibraryFilter
import com.metrolist.music.constants.LibraryMixViewTypeKey
import com.metrolist.music.constants.LibraryViewType
import com.metrolist.music.constants.PlaylistViewTypeKey
import com.metrolist.music.ui.component.MidnightFilterChip
import com.metrolist.music.ui.theme.SevenXTunePalette
import com.metrolist.music.utils.dataStore
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.utils.safeDataStoreEdit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun LibraryScreen() {
    val context = LocalContext.current
    val navController = LocalNavController.current
    var filterType by rememberEnumPreference(ChipSortTypeKey, LibraryFilter.LIBRARY)

    val libraryViewTypePreference =
        rememberEnumPreference(LibraryMixViewTypeKey, LibraryViewType.LIST)
    val playlistViewTypePreference =
        rememberEnumPreference(PlaylistViewTypeKey, LibraryViewType.GRID)
    var libraryViewType by rememberSaveable {
        mutableStateOf(libraryViewTypePreference.value)
    }
    var playlistViewType by rememberSaveable {
        mutableStateOf(playlistViewTypePreference.value)
    }

    // Migrate the old mixed-Library setting once. AlbumViewTypeKey now belongs
    // only to the dedicated Albums category, so the two screens cannot fight
    // over the same DataStore value.
    LaunchedEffect(context) {
        val preferences =
            withContext(Dispatchers.IO) {
                context.dataStore.data.first()
            }
        if (preferences[LibraryMixViewTypeKey] == null) {
            val legacyViewType = preferences[AlbumViewTypeKey]
            if (legacyViewType != null) {
                context.safeDataStoreEdit { current ->
                    if (current[LibraryMixViewTypeKey] == null) {
                        current[LibraryMixViewTypeKey] = legacyViewType
                    }
                }
            }
        }
    }

    // Reflect persisted changes while keeping taps immediately responsive.
    LaunchedEffect(libraryViewTypePreference.value) {
        libraryViewType = libraryViewTypePreference.value
    }
    LaunchedEffect(playlistViewTypePreference.value) {
        playlistViewType = playlistViewTypePreference.value
    }

    // The app-bar/status-bar inset belongs to this fixed category row. Child
    // lists receive only bottom + horizontal insets, preventing a second top gap.
    val fullInsets = LocalPlayerAwareWindowInsets.current
    val categoryInsets =
        fullInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    val childInsets =
        fullInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(SevenXTunePalette.Midnight)
                .windowInsetsPadding(categoryInsets),
    ) {
        CompositionLocalProvider(LocalPlayerAwareWindowInsets provides childInsets) {
            LibraryFilterBar(
                currentValue = filterType,
                onValueUpdate = { filterType = it },
            )

            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
            ) {
                // Keep each category's lazy layout nodes and scroll state isolated,
                // while retaining its scroll position when switching categories.
                key(filterType) {
                    when (filterType) {
                        LibraryFilter.LIBRARY ->
                            LibraryMixScreen(
                                navController = navController,
                                viewType = libraryViewType,
                                onViewTypeChange = {
                                    libraryViewType = it
                                    libraryViewTypePreference.value = it
                                },
                            )

                        LibraryFilter.PLAYLISTS ->
                            LibraryPlaylistsScreen(
                                navController = navController,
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
}

@Composable
private fun LibraryFilterBar(
    currentValue: LibraryFilter,
    onValueUpdate: (LibraryFilter) -> Unit,
) {
    val categories =
        listOf(
            LibraryFilter.LIBRARY to R.string.filter_library,
            LibraryFilter.PLAYLISTS to R.string.filter_playlists,
            LibraryFilter.SONGS to R.string.filter_songs,
            LibraryFilter.ALBUMS to R.string.filter_albums,
            LibraryFilter.ARTISTS to R.string.filter_artists,
            LibraryFilter.PODCASTS to R.string.filter_podcasts,
        )
    val selectedIndex = categories.indexOfFirst { it.first == currentValue }.coerceAtLeast(0)
    val listState = rememberLazyListState()

    LaunchedEffect(currentValue) {
        listState.animateScrollToItem(selectedIndex)
    }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(SevenXTunePalette.Midnight),
    ) {
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(categories, key = { it.first.name }) { (filter, titleRes) ->
                MidnightFilterChip(
                    label = stringResource(titleRes),
                    selected = currentValue == filter,
                    onClick = { onValueUpdate(filter) },
                )
            }
        }

        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(1.dp)
                    .background(SevenXTunePalette.Hairline),
        )
    }
}
