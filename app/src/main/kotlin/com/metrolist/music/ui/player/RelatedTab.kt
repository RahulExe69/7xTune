package com.metrolist.music.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.metrolist.innertube.pages.RelatedPage
import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.innertube.models.PlaylistItem
import com.metrolist.innertube.models.SongItem
import androidx.compose.ui.res.stringResource
import com.metrolist.music.R

@Composable
internal fun RelatedTab(
    related: RelatedPage,
    onSongClick: (SongItem) -> Unit,
    onAlbumClick: (AlbumItem) -> Unit,
    onArtistClick: (ArtistItem) -> Unit,
    onPlaylistClick: (PlaylistItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        RelatedSection(
            title = stringResource(R.string.related_you_might_also_like),
            items = related.songs,
            onClick = onSongClick,
            modifier = Modifier.fillMaxWidth(),
        ) { song ->
            RelatedCard(
                title = song.title,
                subtitle = song.artists.joinToString { it.name },
                thumbnail = song.thumbnail,
            )
        }

        RelatedSection(
            title = stringResource(R.string.related_recommended_playlists),
            items = related.playlists,
            onClick = onPlaylistClick,
            modifier = Modifier.fillMaxWidth(),
        ) { playlist ->
            RelatedCard(
                title = playlist.title,
                subtitle = playlist.author?.name.orEmpty(),
                thumbnail = playlist.thumbnail,
            )
        }

        RelatedSection(
            title = stringResource(R.string.related_similar_artists),
            items = related.artists,
            onClick = onArtistClick,
            modifier = Modifier.fillMaxWidth(),
        ) { artist ->
            RelatedCard(
                title = artist.title,
                thumbnail = artist.thumbnail,
            )
        }

        RelatedSection(
            title = stringResource(R.string.related_more_albums),
            items = related.albums,
            onClick = onAlbumClick,
            modifier = Modifier.fillMaxWidth(),
        ) { album ->
            RelatedCard(
                title = album.title,
                subtitle = album.artists?.joinToString { it.name }.orEmpty(),
                thumbnail = album.thumbnail,
            )
        }
    }
}

@Composable
private fun <T> RelatedSection(
    title: String,
    items: List<T>,
    onClick: (T) -> Unit,
    modifier: Modifier = Modifier,
    card: @Composable (T) -> Unit,
) {
    if (items.isEmpty()) return

    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(items) { item ->
                Column(
                    modifier =
                        Modifier
                            .width(156.dp)
                            .clickable { onClick(item) },
                ) {
                    card(item)
                }
            }
        }
    }
}

@Composable
private fun RelatedCard(
    title: String,
    thumbnail: String?,
    subtitle: String = "",
) {
    AsyncImage(
        model = thumbnail,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier =
            Modifier
                .fillMaxWidth()
                .height(156.dp)
                .clip(RoundedCornerShape(18.dp)),
    )
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        maxLines = 2,
        modifier = Modifier.padding(top = 8.dp),
    )
    if (subtitle.isNotBlank()) {
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}
