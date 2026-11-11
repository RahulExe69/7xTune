/*
 * 7xTune shared player transition policy.
 */

package com.metrolist.music.ui.player

/**
 * Complementary visual values for the collapsed player, expanded player,
 * player background, and application chrome.
 */
internal data class BottomSheetTransitionAlphas(
    val collapsedContent: Float,
    val expandedContent: Float,
    val background: Float,
    val appChrome: Float,
)

/**
 * Maps bottom-sheet progress onto a single, clamped crossfade.
 *
 * Progress can be outside [0, 1] while the sheet is dismissed or dragged
 * beyond an anchor. Clamping keeps every visual layer predictable.
 */
internal fun bottomSheetTransitionAlphas(progress: Float): BottomSheetTransitionAlphas {
    val expansion = progress.coerceIn(0f, 1f)
    val collapse = 1f - expansion

    return BottomSheetTransitionAlphas(
        collapsedContent = collapse,
        expandedContent = expansion,
        background = expansion,
        appChrome = collapse,
    )
}

/**
 * Keeps the player mounted during its collapse when navigating to an
 * immersive route, but suppresses it once it reaches the collapsed anchor.
 */
internal fun shouldShowPlayerSheet(
    isPlayerReady: Boolean,
    alwaysHidden: Boolean,
    hideCollapsedOnRoute: Boolean,
    isExpandedOrTransitioning: Boolean,
): Boolean =
    isPlayerReady &&
        !alwaysHidden &&
        (!hideCollapsedOnRoute || isExpandedOrTransitioning)
