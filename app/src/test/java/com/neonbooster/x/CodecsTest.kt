package com.neonbooster.x

import com.neonbooster.x.data.Codecs
import com.neonbooster.x.domain.ActiveSession
import com.neonbooster.x.domain.GameCategory
import com.neonbooster.x.domain.GameEntry
import com.neonbooster.x.domain.GameProfile
import com.neonbooster.x.domain.GameSession
import com.neonbooster.x.domain.GraphicsPreset
import com.neonbooster.x.domain.Sample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CodecsTest {
    @Test fun gamesRoundTrip() {
        val list = listOf(
            GameEntry("1", "Alpha", "com.alpha", GameCategory.RPG, 10L, 20L, 3, GameProfile(45, true, GraphicsPreset.SMOOTH, "note")),
            GameEntry("2", "Bravo \"quoted\"", null, GameCategory.OTHER, 11L)
        )
        assertEquals(list, Codecs.decodeGames(Codecs.encodeGames(list)))
    }

    @Test fun sessionsAndActiveRoundTrip() {
        val sessions = listOf(GameSession("a", "Alpha", 1000L, 5000L))
        assertEquals(sessions, Codecs.decodeSessions(Codecs.encodeSessions(sessions)))
        val active = ActiveSession("Alpha", "1", 123L, 45)
        assertEquals(active, Codecs.decodeActive(Codecs.encodeActive(active)))
        assertNull(Codecs.decodeActive(Codecs.encodeActive(null)))
    }

    @Test fun samplesKeepNullsInsteadOfInventingValues() {
        val samples = listOf(Sample(1L, 12.5f, 80f, null, 33.3f, null))
        val back = Codecs.decodeSamples(Codecs.encodeSamples(samples))
        assertEquals(samples, back)
        assertNull(back.first().tempC)
    }

    @Test fun garbageInputGivesEmptyResults() {
        assertEquals(emptyList<GameEntry>(), Codecs.decodeGames("not json"))
        assertEquals(emptyList<Sample>(), Codecs.decodeSamples(null))
        assertNull(Codecs.decodeActive("{broken"))
    }
}
