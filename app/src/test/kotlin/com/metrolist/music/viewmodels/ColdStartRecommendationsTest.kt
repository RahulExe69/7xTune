package com.metrolist.music.viewmodels

import com.metrolist.innertube.models.SongItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColdStartRecommendationsTest {
    private fun song(id: String) =
        SongItem(
            id = id,
            title = id,
            artists = emptyList(),
            thumbnail = "",
        )

    @Test
    fun freshBootstrapPartitionsHomeRecommendationsBetweenQuickPicksAndSpeedDial() {
        val candidates = (1..50).map { song("song-$it") }

        val result = selectColdStartRecommendations(
            quickCandidates = candidates.take(25),
            speedCandidates = candidates,
            persistedQuickPicksIds = emptyList(),
            persistedSpeedDialIds = emptyList(),
            shuffle = { it.reversed() },
        )

        assertEquals(20, result.quickPicks.size)
        assertEquals(27, result.speedDial.size)
        assertTrue(result.quickPicks.map { it.id }.intersect(result.speedDial.map { it.id }.toSet()).isEmpty())
        assertEquals(20, result.quickPicks.distinctBy { it.id }.size)
        assertEquals(27, result.speedDial.distinctBy { it.id }.size)
    }

    @Test
    fun persistedBootstrapIdsAreRestoredBeforeFillingMissingEntries() {
        val quick = (1..5).map { song("quick-$it") }
        val speed = (1..10).map { song("speed-$it") }

        val result = selectColdStartRecommendations(
            quickCandidates = quick,
            speedCandidates = speed,
            persistedQuickPicksIds = listOf("quick-3", "missing", "quick-1"),
            persistedSpeedDialIds = listOf("speed-4", "missing", "speed-2"),
            quickLimit = 5,
            speedLimit = 10,
            shuffle = { it },
        )

        assertEquals(
            listOf("quick-3", "quick-1", "quick-2", "quick-4", "quick-5"),
            result.quickPicks.map { it.id },
        )
        assertEquals(
            listOf("speed-4", "speed-2", "speed-1", "speed-3", "speed-5", "speed-6", "speed-7", "speed-8", "speed-9", "speed-10"),
            result.speedDial.map { it.id },
        )
    }

    @Test
    fun speedDialNeverReusesQuickPicksBootstrapIds() {
        val candidates = (1..8).map { song("song-$it") }

        val result = selectColdStartRecommendations(
            quickCandidates = candidates.take(4),
            speedCandidates = candidates,
            persistedQuickPicksIds = listOf("song-1", "song-2", "song-3", "song-4"),
            persistedSpeedDialIds = listOf("song-3", "song-4", "song-5"),
            quickLimit = 4,
            speedLimit = 4,
            shuffle = { it },
        )

        assertEquals(listOf("song-1", "song-2", "song-3", "song-4"), result.quickPicks.map { it.id })
        assertEquals(listOf("song-5", "song-6", "song-7", "song-8"), result.speedDial.map { it.id })
        assertTrue(result.quickPicks.map { it.id }.intersect(result.speedDial.map { it.id }.toSet()).isEmpty())
    }
}