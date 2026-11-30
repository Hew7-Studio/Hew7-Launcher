package dev.hew7.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SeasonalTest {
    private fun d(s: String) = LocalDate.parse(s)

    @Test
    fun seasonsFlipInTheSouth() {
        assertEquals(Season.AUTUMN, Seasonal.seasonOf(d("2026-10-24"), south = false))
        assertEquals(Season.SPRING, Seasonal.seasonOf(d("2026-10-24"), south = true))
        assertEquals(Season.WINTER, Seasonal.seasonOf(d("2026-12-19"), south = false))
        assertEquals(Season.SUMMER, Seasonal.seasonOf(d("2026-12-19"), south = true))
    }

    @Test
    fun festivalWindows() {
        assertFalse(Festival.CHRISTMAS.isOn(d("2026-12-19")))
        assertTrue(Festival.CHRISTMAS.isOn(d("2026-12-20")))
        assertTrue(Festival.CHRISTMAS.isOn(d("2026-12-31")))
        assertFalse(Festival.CHRISTMAS.isOn(d("2027-01-01")))
        assertFalse(Festival.NEW_YEAR.isOn(d("2026-12-31")))
        assertTrue(Festival.NEW_YEAR.isOn(d("2027-01-01")))
        assertTrue(Festival.NEW_YEAR.isOn(d("2027-01-07")))
        assertFalse(Festival.NEW_YEAR.isOn(d("2027-01-08")))
        assertTrue(Festival.DIWALI.isOn(d("2026-11-08")))
        assertFalse(Festival.DIWALI.isOn(d("2026-11-12")))
        assertTrue(Festival.HALLOWEEN.isOn(d("2026-10-25")))
    }

    @Test
    fun movingDatesComeFromTheTable() {
        assertEquals(d("2027-10-29"), Festival.DIWALI.day(2027))
        assertNull(Festival.DIWALI.day(2031))
        assertEquals(d("2027-02-06"), Festival.LUNAR_NEW_YEAR.next(d("2026-12-01")))
    }

    @Test
    fun hanukkahWindowCrossesTheNewYear() {
        // 2027: first full day 25 December, eight nights into the new year.
        assertTrue(Festival.HANUKKAH.isOn(d("2028-01-01")))
        assertFalse(Festival.HANUKKAH.isOn(d("2028-01-02")))
    }

    @Test
    fun regionsFollowTheCountry() {
        assertEquals(FestivalRegion.INDIA, FestivalRegion.forCountry("in"))
        assertEquals(FestivalRegion.UK_IRELAND, FestivalRegion.forCountry("GB"))
        assertEquals(FestivalRegion.WORLDWIDE, FestivalRegion.forCountry("FR"))
        assertEquals(FestivalRegion.WORLDWIDE, FestivalRegion.forCountry(null))
        assertTrue(Festival.DIWALI in FestivalRegion.INDIA.festivals)
        assertFalse(Festival.HALLOWEEN in FestivalRegion.INDIA.festivals)
    }
}
