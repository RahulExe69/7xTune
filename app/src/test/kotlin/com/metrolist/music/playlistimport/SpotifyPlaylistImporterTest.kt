package com.metrolist.music.playlistimport

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotifyPlaylistImporterTest {
    @Test
    fun parsesStandardPlaylistShareLink() {
        assertEquals(
            "37i9dQZF1DXcBWIGoYBM5M",
            SpotifyPlaylistImporter.parsePlaylistId(
                "https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M?si=share-token",
            ),
        )
    }

    @Test
    fun parsesLocalizedPlaylistShareLink() {
        assertEquals(
            "37i9dQZF1DXcBWIGoYBM5M",
            SpotifyPlaylistImporter.parsePlaylistId(
                "https://open.spotify.com/intl-us/playlist/37i9dQZF1DXcBWIGoYBM5M",
            ),
        )
    }

    @Test
    fun parsesSpotifyUriAndBareId() {
        val id = "37i9dQZF1DXcBWIGoYBM5M"
        assertEquals(id, SpotifyPlaylistImporter.parsePlaylistId("spotify:playlist:$id"))
        assertEquals(id, SpotifyPlaylistImporter.parsePlaylistId(id))
    }

    @Test
    fun rejectsNonSpotifyAndNonHttpsLinks() {
        assertNull(
            SpotifyPlaylistImporter.parsePlaylistId(
                "https://example.com/playlist/37i9dQZF1DXcBWIGoYBM5M",
            ),
        )
        assertNull(
            SpotifyPlaylistImporter.parsePlaylistId(
                "http://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M",
            ),
        )
        assertNull(
            SpotifyPlaylistImporter.parsePlaylistId(
                "https://open.spotify.com.evil.example/playlist/37i9dQZF1DXcBWIGoYBM5M",
            ),
        )
    }

    @Test
    fun parsesEmbedMetadataAndPreservesArtists() {
        val html = """
            <html>
              <script id="__NEXT_DATA__" type="application/json">
                {
                  "props": {
                    "pageProps": {
                      "state": {
                        "data": {
                          "entity": {
                            "name": "Late Night Drive",
                            "coverArt": {
                              "sources": [
                                {"url": "https://i.scdn.co/image/test-cover"}
                              ]
                            },
                            "trackList": [
                              {
                                "title": "Warm Nights",
                                "subtitle": "Artist One, Artist Two"
                              }
                            ]
                          }
                        },
                        "settings": {
                          "session": {"accessToken": "test-access-token"}
                        }
                      }
                    }
                  }
                }
              </script>
            </html>
        """.trimIndent()

        val parsed = SpotifyPlaylistImporter.parseEmbedHtml(html)

        assertEquals("Late Night Drive", parsed.title)
        assertEquals("https://i.scdn.co/image/test-cover", parsed.coverUrl)
        assertEquals("test-access-token", parsed.accessToken)
        assertEquals(1, parsed.rawTrackCount)
        assertEquals(1, parsed.tracks.size)
        assertEquals("Warm Nights", parsed.tracks.single().title)
        assertEquals(listOf("Artist One", "Artist Two"), parsed.tracks.single().artists)
    }

    @Test
    fun rejectsEmbedPagesWithoutTrackData() {
        val error = runCatching {
            SpotifyPlaylistImporter.parseEmbedHtml("<html><body>No embed data</body></html>")
        }.exceptionOrNull()

        assertTrue(error is SpotifyImportException)
    }
}
