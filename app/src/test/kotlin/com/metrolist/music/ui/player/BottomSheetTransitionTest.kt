/*
 * 7xTune transition regression tests.
 */

package com.metrolist.music.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BottomSheetTransitionTest {
    @Test
    fun `transition alpha clamps values outside the sheet range`() {
        val belowRange = bottomSheetTransitionAlphas(-0.5f)
        assertEquals(1f, belowRange.collapsedContent, 0f)
        assertEquals(0f, belowRange.expandedContent, 0f)
        assertEquals(0f, belowRange.background, 0f)
        assertEquals(1f, belowRange.appChrome, 0f)

        val aboveRange = bottomSheetTransitionAlphas(1.5f)
        assertEquals(0f, aboveRange.collapsedContent, 0f)
        assertEquals(1f, aboveRange.expandedContent, 0f)
        assertEquals(1f, aboveRange.background, 0f)
        assertEquals(0f, aboveRange.appChrome, 0f)
    }

    @Test
    fun `transition alpha keeps collapsed and expanded layers complementary`() {
        listOf(0.2f, 0.5f, 0.8f).forEach { progress ->
            val alphas = bottomSheetTransitionAlphas(progress)
            assertEquals(1f, alphas.collapsedContent + alphas.expandedContent, 0.0001f)
            assertEquals(alphas.expandedContent, alphas.background, 0f)
            assertEquals(alphas.collapsedContent, alphas.appChrome, 0f)
        }
    }

    @Test
    fun `player sheet requires a ready player connection`() {
        assertFalse(
            shouldShowPlayerSheet(
                isPlayerReady = false,
                alwaysHidden = false,
                hideCollapsedOnRoute = false,
                isExpandedOrTransitioning = true,
            ),
        )
    }

    @Test
    fun `always hidden routes suppress the player even during expansion`() {
        assertFalse(
            shouldShowPlayerSheet(
                isPlayerReady = true,
                alwaysHidden = true,
                hideCollapsedOnRoute = false,
                isExpandedOrTransitioning = true,
            ),
        )
    }

    @Test
    fun `pulse and settings retain the sheet until it finishes collapsing`() {
        assertTrue(
            shouldShowPlayerSheet(
                isPlayerReady = true,
                alwaysHidden = false,
                hideCollapsedOnRoute = true,
                isExpandedOrTransitioning = true,
            ),
        )
        assertFalse(
            shouldShowPlayerSheet(
                isPlayerReady = true,
                alwaysHidden = false,
                hideCollapsedOnRoute = true,
                isExpandedOrTransitioning = false,
            ),
        )
    }

    @Test
    fun `ordinary routes keep current sheet visibility while player is ready`() {
        assertTrue(
            shouldShowPlayerSheet(
                isPlayerReady = true,
                alwaysHidden = false,
                hideCollapsedOnRoute = false,
                isExpandedOrTransitioning = false,
            ),
        )
    }
}
