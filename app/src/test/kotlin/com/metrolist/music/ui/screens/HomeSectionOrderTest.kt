package com.metrolist.music.ui.screens

import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.YTItem
import com.metrolist.innertube.pages.HomePage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeSectionOrderTest {
    private val otherSections =
        listOf(
            HomeSection.FromTheCommunity,
            HomeSection.DailyDiscover,
            HomeSection.KeepListening,
            HomeSection.AccountPlaylists,
            HomeSection.ForgottenFavorites,
            HomeSection.SimilarRecommendation(0),
            HomeSection.SimilarRecommendation(1),
            HomeSection.MoodAndGenres,
        )

    /** Mirrors the runtime rule: only show Continue Listening when it has actual items. */
    private fun buildSections(
        dedicatedQuickPicks: List<YTItem>?,
        speedDialItems: List<YTItem>,
        homePageSections: List<HomePage.Section>,
        randomize: Boolean,
        seed: Long,
    ): List<HomeSection> {
        val selection =
            selectQuickPicksSection(
                dedicatedQuickPicks = dedicatedQuickPicks,
                homePageSections = homePageSections,
                localizedQuickPicksTitle = "Quick picks",
            )
        val quickPicksSection = selection.authoritativeSection
        val list = mutableListOf<HomeSection>()
        if (quickPicksSection != null) list.add(quickPicksSection)
        if (speedDialItems.isNotEmpty()) list.add(HomeSection.SpeedDial)
        list.addAll(otherSections)
        homePageSections.indices
            .filterNot { it in selection.suppressedHomePageSectionIndexes }
            .forEach { list.add(HomeSection.HomePageSection(it)) }
        return orderHomeSections(list, quickPicksSection, randomize, seed)
    }

    private val homePageWithQuickPicks =
        listOf(
            section("Trending", "t1"),
            section("Quick picks", "q1"),
            section("New releases", "n1"),
        )

    @Test
    fun `dedicated quick picks stays directly below Continue Listening when it has content`() {
        for (randomize in listOf(true, false)) {
            for (seed in 0L until 50L) {
                val ordered =
                    buildSections(
                        dedicatedQuickPicks = listOf(songItem("personal")),
                        speedDialItems = listOf(songItem("recent")),
                        homePageSections = homePageWithQuickPicks,
                        randomize = randomize,
                        seed = seed,
                    )
                assertEquals(listOf(HomeSection.SpeedDial, HomeSection.QuickPicks), ordered.take(2))
            }
        }
    }

    @Test
    fun `official quick picks is promoted when personal picks are empty`() {
        for (randomize in listOf(true, false)) {
            for (seed in 0L until 50L) {
                val ordered =
                    buildSections(
                        dedicatedQuickPicks = emptyList(),
                        speedDialItems = listOf(songItem("recent")),
                        homePageSections = homePageWithQuickPicks,
                        randomize = randomize,
                        seed = seed,
                    )
                assertEquals(
                    listOf(HomeSection.SpeedDial, HomeSection.HomePageSection(1)),
                    ordered.take(2),
                )
            }
        }
    }

    @Test
    fun `fresh install hides empty Continue Listening and leads with official Quick Picks`() {
        val ordered =
            buildSections(
                dedicatedQuickPicks = emptyList(),
                speedDialItems = emptyList(),
                homePageSections = homePageWithQuickPicks,
                randomize = true,
                seed = 7L,
            )

        assertEquals(HomeSection.HomePageSection(1), ordered.first())
        assertFalse(HomeSection.SpeedDial in ordered)
        assertEquals(1, ordered.count { it == HomeSection.HomePageSection(1) })
    }

    @Test
    fun `official Quick Picks never duplicates the dedicated section`() {
        val ordered =
            buildSections(
                dedicatedQuickPicks = listOf(songItem("personal")),
                speedDialItems = listOf(songItem("recent")),
                homePageSections = homePageWithQuickPicks,
                randomize = true,
                seed = 7L,
            )

        assertEquals(1, ordered.count { it == HomeSection.QuickPicks })
        assertFalse(HomeSection.HomePageSection(1) in ordered)
        assertEquals(ordered.size, ordered.distinct().size)
        assertTrue(HomeSection.HomePageSection(0) in ordered)
        assertTrue(HomeSection.HomePageSection(2) in ordered)
    }

    @Test
    fun `discovery shelves still lead when neither personal nor official Quick Picks exists`() {
        val ordered =
            buildSections(
                dedicatedQuickPicks = emptyList(),
                speedDialItems = emptyList(),
                homePageSections = listOf(section("Trending", "t1")),
                randomize = false,
                seed = 0L,
            )

        assertFalse(HomeSection.SpeedDial in ordered)
        assertTrue(HomeSection.HomePageSection(0) in ordered)
    }

    private fun section(title: String, songId: String) =
        HomePage.Section(
            title = title,
            label = null,
            thumbnail = null,
            endpoint = null,
            items = listOf(songItem(songId)),
        )

    private fun songItem(id: String) =
        SongItem(
            id = id,
            title = id,
            artists = emptyList(),
            thumbnail = "",
        )
}
