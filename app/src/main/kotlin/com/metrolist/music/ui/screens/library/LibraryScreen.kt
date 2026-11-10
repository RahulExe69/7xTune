/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.metrolist.music.LocalNavController
import com.metrolist.music.R
import com.metrolist.music.constants.AlbumViewTypeKey
import com.metrolist.music.constants.ChipSortTypeKey
import com.metrolist.music.constants.LibraryFilter
import com.metrolist.music.constants.LibraryViewType
import com.metrolist.music.constants.PlaylistViewTypeKey
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.ui.theme.SevenXTunePalette

@Composable
fun LibraryScreen() {
    val navController = LocalNavController.current
    var filterType by rememberEnumPreference(ChipSortTypeKey, LibraryFilter.LIBRARY)
    var libraryViewType by rememberEnumPreference(AlbumViewTypeKey, LibraryViewType.GRID)
    var playlistViewType by rememberEnumPreference(PlaylistViewTypeKey, LibraryViewType.GRID)

    val filterContent = @Composable {
        LibraryQuickLinks(
            onHistoryClick = { navController.navigate("history") },
            onStatsClick = { navController.navigate("stats") },
        )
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
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(SevenXTunePalette.Midnight),
    ) {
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
                        onViewTypeChange = { libraryViewType = it },
                    )

                LibraryFilter.PLAYLISTS ->
                    LibraryPlaylistsScreen(
                        navController = navController,
                        filterContent = filterContent,
                        viewType = playlistViewType,
                        onViewTypeChange = { playlistViewType = it },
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
            val selected = currentValue == filter
            val tabShape = RoundedCornerShape(50)

            Box(
                modifier =
                    Modifier
                        .clip(tabShape)
                        .clickable { onValueUpdate(filter) }
                        .then(
                            if (selected) {
                                Modifier.background(
                                    brush = com.metrolist.music.ui.theme.SevenXTuneGradients.Brand,
                                    shape = tabShape,
                                )
                            } else {
                                Modifier.background(
                                    color = SevenXTunePalette.Surface.copy(alpha = 0.58f),
                                    shape = tabShape,
                                )
                            },
                        )
                        .then(
                            if (selected) {
                                Modifier.border(
                                    1.dp,
                                    Color.White.copy(alpha = 0.10f),
                                    tabShape,
                                )
                            } else {
                                Modifier
                            },
                        )
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color =
                        if (selected) {
                            Color.White
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                )
            }
        }
    }
}

@Composable
private fun LibraryQuickLinks(
    onHistoryClick: () -> Unit,
    onStatsClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LibraryQuickLink(
            iconRes = R.drawable.history,
            labelRes = R.string.history,
            onClick = onHistoryClick,
        )
        LibraryQuickLink(
            iconRes = R.drawable.stats,
            labelRes = R.string.stats,
            onClick = onStatsClick,
        )
    }
}

@Composable
private fun LibraryQuickLink(
    iconRes: Int,
    labelRes: Int,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .clip(RoundedCornerShape(50))
                .background(SevenXTunePalette.SurfaceRaised)
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 48.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = SevenXTunePalette.TextSecondary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = SevenXTunePalette.TextPrimary,
        )
    }
}
