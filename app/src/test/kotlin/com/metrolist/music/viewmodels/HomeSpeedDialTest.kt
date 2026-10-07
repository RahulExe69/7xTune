package com.metrolist.music.viewmodels

import com.metrolist.innertube.models.SongItem
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeSpeedDialTest {
    @Test
    fun `quick picks are not copied into speed dial and home recommendations are ignored`() {
        val pinned = song("pinned")
        val familiar = song("familiar")
        val quick = song("quick")
        val home = song("home")

        val result =
            buildSpeedDialItems(
                pinned = listOf(pinned),
                keepListening = listOf(quick, familiar),
                quickPicks = listOf(quick),
            )

        assertEquals(listOf(pinned, familiar), result)
        assertEquals(false, result.any { it.id == home.id })
    }

    @Test
    fun `explicitly pinned item stays in speed dial even when also in quick picks`() {
        val pinned = song("same-song")
        val quickPickCopy = pinned.copy(title = "quick-pick-copy")

        val result =
            buildSpeedDialItems(
                pinned = listOf(pinned),
                keepListening = emptyList(),
                quickPicks = listOf(quickPickCopy),
            )

        assertEquals(listOf(pinned), result)
    }

    private fun song(id: String) =
        SongItem(
            id = id,
            title = id,
            artists = emptyList(),
            thumbnail = "",
        )
}
