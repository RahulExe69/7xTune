package com.metrolist.music.ui.screens

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ActiveRootDestinationTest {
    @Test
    fun `only the current back stack entry renders its root content`() {
        assertTrue(isActiveRootDestination("entry-home-1", "entry-home-1"))
        assertFalse(isActiveRootDestination("entry-settings-1", "entry-home-1"))
    }

    @Test
    fun `a stale entry with the same route identity cannot render after restore`() {
        // Navigation can save and restore entries with the same route. Entry IDs,
        // not route strings, determine which root content is allowed to draw.
        val previousSettingsEntry = "entry-settings-old"
        val restoredSettingsEntry = "entry-settings-restored"

        assertFalse(isActiveRootDestination(previousSettingsEntry, restoredSettingsEntry))
        assertTrue(isActiveRootDestination(restoredSettingsEntry, restoredSettingsEntry))
    }

    @Test
    fun `no root destination renders when the controller has no active entry`() {
        assertFalse(isActiveRootDestination("entry-settings-1", null))
    }
}
