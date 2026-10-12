package com.metrolist.music.viewmodels

import com.metrolist.innertube.models.SongItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeSpeedDialTest {
    @Test
    fun `pinned items lead the shelf and duplicate ids are removed across sources`() {
        val result =
            buildPersonalSpeedDialItems(
                pinned = listOf(song("pinned"), song("also-pinned")),
                mostPlayed = listOf(song("pinned"), song("frequent")),
                liked = listOf(song("frequent"), song("liked")),
                savedPlaylists = listOf(song("playlist")),
                recent = listOf(song("recent"), song("liked")),
                resume = listOf(song("resume"), song("recent")),
            )

        assertEquals(
            listOf("pinned", "also-pinned", "frequent", "liked", "playlist", "recent", "resume"),
            result.map { it.id },
        )
    }

    @Test
    fun `shelf is capped at 27 unique items`() {
        val result =
            buildPersonalSpeedDialItems(
                pinned = listOf(song("pinned")),
                mostPlayed = (1..12).map { song("frequent-$it") },
                liked = (1..12).map { song("liked-$it") },
                savedPlaylists = (1..12).map { song("playlist-$it") },
                recent = (1..12).map { song("recent-$it") },
                resume = (1..12).map { song("resume-$it") },
            )

        assertEquals(27, result.size)
        assertEquals(result.size, result.map { it.id }.distinct().size)
        assertEquals("pinned", result.first().id)
    }

    @Test
    fun `fresh install with no listening history produces no invented shelf items`() {
        val result =
            buildPersonalSpeedDialItems(
                pinned = emptyList(),
                mostPlayed = emptyList(),
                liked = emptyList(),
                savedPlaylists = emptyList(),
                recent = emptyList(),
                resume = emptyList(),
            )

        assertTrue(result.isEmpty())
    }

    private fun song(id: String) =
        SongItem(
            id = id,
            title = id,
            artists = emptyList(),
            thumbnail = "",
        )
}
