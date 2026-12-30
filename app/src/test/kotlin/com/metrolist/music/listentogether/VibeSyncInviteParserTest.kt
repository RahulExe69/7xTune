package com.metrolist.music.listentogether

import com.metrolist.music.ui.screens.parseVibeSyncRoomCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VibeSyncInviteParserTest {
    @Test
    fun parsesExactEightCharacterRoomCode() {
        assertEquals("JALZ9CVP", parseVibeSyncRoomCode("jalz9cvp"))
        assertEquals("JALZ9CVP", parseVibeSyncRoomCode("  JALZ9CVP  "))
    }

    @Test
    fun parsesInviteUrlQueryParameters() {
        assertEquals("JALZ9CVP", parseVibeSyncRoomCode("https://7xtune.vercel.app/listen?code=jalz9cvp"))
        assertEquals("ABCD1234", parseVibeSyncRoomCode("https://metrolist.cc/listen?room=abcd1234&ref=share"))
    }

    @Test
    fun parsesInvitePathSegment() {
        assertEquals("ABCD1234", parseVibeSyncRoomCode("https://7xtune.vercel.app/listen/abcd1234"))
    }

    @Test
    fun rejectsUnrelatedUrlsAndStringsContainingEightCharacters() {
        assertNull(parseVibeSyncRoomCode(""))
        assertNull(parseVibeSyncRoomCode("https://example.com/settings/account123"))
        assertNull(parseVibeSyncRoomCode("not a room code 12345678"))
        assertNull(parseVibeSyncRoomCode("SHORT"))
        assertNull(parseVibeSyncRoomCode("TOOLONG123"))
    }
}
