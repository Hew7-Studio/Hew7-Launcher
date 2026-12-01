package dev.hew7.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class SpotlightTest {
    @Test fun timeLeftRoundsUp() {
        assertEquals("1 min left", left(20_000))
        assertEquals("1 min left", left(60_000))
        assertEquals("2 min left", left(60_001))
        assertEquals("1 h left", left(60 * 60_000L))
        assertEquals("1 h 5 min left", left(65 * 60_000L - 30_000))
    }
}
