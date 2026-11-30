package dev.hew7.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsNewTest {
    private val day = 24L * 60 * 60 * 1000

    @Test
    fun whatsNewShowsForFourteenDays() {
        assertTrue(WhatsNew.inWindow(0, 0))
        assertTrue(WhatsNew.inWindow(0, 14 * day - 1))
        assertFalse(WhatsNew.inWindow(0, 14 * day))
        // A clock set backwards doesn't keep it forever.
        assertFalse(WhatsNew.inWindow(10 * day, 0))
    }

    @Test
    fun itemsJoinAllFeaturesAfterwards() {
        assertEquals(WhatsNew.features, WhatsNew.allFeatures(recent = true))
        assertEquals(WhatsNew.features + WhatsNew.items, WhatsNew.allFeatures(recent = false))
    }
}
