package com.metrolist.music.viewmodels

import com.metrolist.innertube.models.YTItem

internal fun buildSpeedDialItems(
    pinned: List<YTItem>,
    recent: List<YTItem>,
    frequent: List<YTItem>,
    resume: List<YTItem>,
    favorites: List<YTItem>,
): List<YTItem> =
    (pinned + recent.take(9) + frequent.take(9) + resume.take(6) + favorites.take(9))
        .distinctBy { it.id }
        .take(27)

/** Pins are live user edits; recommendations retain their last successful snapshot independently. */
internal fun speedDialState(
    pinned: List<YTItem>,
    recommendations: ShelfState<YTItem>,
): ShelfState<YTItem> {
    val items = (pinned + recommendations.items).distinctBy { it.id }.take(27)
    return ShelfState(items, hasLoadedOnce = items.isNotEmpty(), isRefreshing = recommendations.isRefreshing)
}
