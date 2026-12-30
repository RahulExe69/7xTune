package com.metrolist.music.ui.screens

import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.YTItem
import com.metrolist.innertube.pages.HomePage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickPicksSectionSelectionTest {
    @Test
    fun `dedicated quick picks stay authoritative and suppress homepage quick picks`() {
        val homeSections =
            listOf(
                section("Quick picks", listOf(songItem("s1"))),
                section("Trending", listOf(songItem("s2"))),
            )

        val result =
            selectQuickPicksSection(
                dedicatedQuickPicks = listOf(songItem("local1")),
                homePageSections = homeSections,
                localizedQuickPicksTitle = "Quick picks",
            )

        assertTrue(result.hasDedicatedQuickPicks)
        assertEquals(HomeSection.QuickPicks, result.authoritativeSection)
        assertEquals(setOf(0), result.suppressedHomePageSectionIndexes)
    }

    @Test
    fun `homepage quick picks are promoted when dedicated quick picks are empty`() {
        val homeSections =
            listOf(
                section("Quick picks", listOf(songItem("s1"))),
                section("Quick picks", listOf(songItem("s2"))),
                section("Trending", listOf(songItem("s3"))),
            )

        val result =
            selectQuickPicksSection(
                dedicatedQuickPicks = emptyList(),
                homePageSections = homeSections,
                localizedQuickPicksTitle = "Quick picks",
            )

        assertFalse(result.hasDedicatedQuickPicks)
        assertEquals(HomeSection.HomePageSection(0), result.authoritativeSection)
        assertEquals(setOf(0, 1), result.suppressedHomePageSectionIndexes)
    }

    @Test
    fun `english quick picks title is detected when localized title differs`() {
        val homeSections = listOf(section("Quick picks", listOf(songItem("s1"))))

        val result =
            selectQuickPicksSection(
                dedicatedQuickPicks = null,
                homePageSections = homeSections,
                localizedQuickPicksTitle = "Sélection rapide",
            )

        assertEquals(HomeSection.HomePageSection(0), result.authoritativeSection)
    }

    @Test
    fun `non song sections are not treated as quick picks`() {
        val homeSections =
            listOf(
                section("Quick picks", listOf(albumItem("a1"))),
                section("Trending", listOf(songItem("s1"))),
            )

        val result =
            selectQuickPicksSection(
                dedicatedQuickPicks = null,
                homePageSections = homeSections,
                localizedQuickPicksTitle = "Quick picks",
            )

        assertEquals(null, result.authoritativeSection)
        assertTrue(result.suppressedHomePageSectionIndexes.isEmpty())
    }

    @Test
    fun `song mixes section duplicating dedicated quick picks is suppressed`() {
        val fallbackSongs = (1..4).map { songItem("mix$it") }
        val homeSections =
            listOf(
                section("Song mixes", fallbackSongs),
                section("Trending", (1..4).map { songItem("trend$it") }),
            )

        val result =
            selectQuickPicksSection(
                dedicatedQuickPicks = fallbackSongs,
                homePageSections = homeSections,
                localizedQuickPicksTitle = "Quick picks",
            )

        assertEquals(HomeSection.QuickPicks, result.authoritativeSection)
        assertEquals(setOf(0), result.suppressedHomePageSectionIndexes)
    }

    @Test
    fun `large song mixes section whose leading songs seeded quick picks is suppressed`() {
        val allMixSongs = (1..28).map { songItem("mix$it") }
        val fallbackSongs = allMixSongs.take(20)
        val homeSections =
            listOf(
                section("Song mixes", allMixSongs),
                section("New releases", listOf(albumItem("a1"))),
            )

        val result =
            selectQuickPicksSection(
                dedicatedQuickPicks = fallbackSongs,
                homePageSections = homeSections,
                localizedQuickPicksTitle = "Quick picks",
            )

        assertEquals(setOf(0), result.suppressedHomePageSectionIndexes)
    }

    @Test
    fun `unrelated song section with minor overlap is kept`() {
        val dedicatedSongs = (1..6).map { songItem("qp$it") }
        val trendingSongs = listOf(songItem("qp1")) + (1..5).map { songItem("tr$it") }
        val homeSections = listOf(section("Trending", trendingSongs))

        val result =
            selectQuickPicksSection(
                dedicatedQuickPicks = dedicatedSongs,
                homePageSections = homeSections,
                localizedQuickPicksTitle = "Quick picks",
            )

        assertTrue(result.suppressedHomePageSectionIndexes.isEmpty())
    }

    private fun section(title: String, items: List<YTItem>) =
        HomePage.Section(
            title = title,
            label = null,
            thumbnail = null,
            endpoint = null,
            items = items,
        )

    private fun songItem(id: String) =
        SongItem(
            id = id,
            title = id,
            artists = emptyList(),
            thumbnail = "",
        )

    private fun albumItem(id: String) =
        AlbumItem(
            browseId = id,
            playlistId = id,
            title = id,
            artists = emptyList(),
            year = null,
            thumbnail = "",
        )

}
