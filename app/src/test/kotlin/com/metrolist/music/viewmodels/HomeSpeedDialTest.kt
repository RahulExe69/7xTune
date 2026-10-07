package com.metrolist.music.viewmodels

import com.metrolist.innertube.models.SongItem
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue

class HomeSpeedDialTest {
    @Test
    fun `recent items fill speed dial without replacing pinned items`() {
        val pinned = song("pinned")
        val home = song("home")

        val result =
            buildSpeedDialItems(
                pinned = listOf(pinned),
                recent = listOf(pinned.copy(title = "duplicate"), home),
                frequent = emptyList(),
                resume = emptyList(),
                favorites = emptyList(),
            )

        assertEquals(listOf(pinned, home), result)
    }

    @Test
    fun `ten refreshes with three empty or failed replacements retain pins and content`() = runBlocking {
        val loader = ShelfLoader<com.metrolist.innertube.models.YTItem> { it.id }
        val pinned = song("pinned")
        loader.load { listOf(song("initial")) }
        var expected = "initial"
        repeat(10) { index ->
            loader.load {
                val during = speedDialState(listOf(pinned), loader.state.value)
                assertTrue(during.hasLoadedOnce)
                assertTrue(during.isRefreshing)
                assertEquals(listOf("pinned", expected), during.items.map { it.id })
                when (index) {
                    2, 5 -> emptyList()
                    8 -> error("database unavailable")
                    else -> listOf(song("replacement-$index"))
                }
            }
            if (index !in listOf(2, 5, 8)) expected = "replacement-$index"
            val after = speedDialState(listOf(pinned), loader.state.value)
            assertEquals(listOf("pinned", expected), after.items.map { it.id })
            assertEquals(false, after.isRefreshing)
        }
    }

    private fun song(id: String) =
        SongItem(
            id = id,
            title = id,
            artists = emptyList(),
            thumbnail = "",
        )
}
