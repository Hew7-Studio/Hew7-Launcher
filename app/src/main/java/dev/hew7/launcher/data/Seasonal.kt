package dev.hew7.launcher.data

import org.json.JSONObject
import java.time.LocalDate
import java.time.Month
import java.util.Locale

/** Seasonal touches: Auto (seasons and festive days), Seasons only, or Off. */
enum class SeasonalMode(val label: String) { AUTO("Auto"), SEASONS("Seasons only"), OFF("Off") }

/** Where the season comes from: the weather location, or chosen. */
enum class Hemisphere(val label: String) { AUTO("Auto"), NORTH("Northern"), SOUTH("Southern") }

enum class Season(val label: String) { SPRING("Spring"), SUMMER("Summer"), AUTUMN("Autumn"), WINTER("Winter") }

/**
 * A festive day Hew7 can mark. [days] gives the days its effects show, in a year; dates that move
 * each year come from a table (2026–2030), so a year outside it simply has no such festival.
 * [greeting] is shown on [greetingDays].
 */
enum class Festival(val label: String, val greeting: String) {
    CHRISTMAS("Christmas", "Merry Christmas. The lights are on, the TV too."),
    NEW_YEAR("New Year", "Happy New Year. Here's to a year of good shows."),
    DIWALI("Diwali", "Happy Diwali. May your home be full of light."),
    HALLOWEEN("Halloween", "Happy Halloween. Lights off, something spooky on."),
    LUNAR_NEW_YEAR("Lunar New Year", "Happy Lunar New Year. Wishing you luck and good shows."),
    EID("Eid al-Fitr", "Eid Mubarak. Wishing you and yours a joyful Eid."),
    HOLI("Holi", "Happy Holi. A colourful day deserves a colourful screen."),
    HANUKKAH("Hanukkah", "Happy Hanukkah. One more light tonight."),
    ;

    /** The festival's main day in [year], or null if Hew7 doesn't know it. */
    fun day(year: Int): LocalDate? = when (this) {
        CHRISTMAS -> LocalDate.of(year, 12, 25)
        NEW_YEAR -> LocalDate.of(year, 1, 1)
        HALLOWEEN -> LocalDate.of(year, 10, 31)
        DIWALI -> table(year, "2026-11-08", "2027-10-29", "2028-10-17", "2029-11-05", "2030-10-26")
        LUNAR_NEW_YEAR -> table(year, "2026-02-17", "2027-02-06", "2028-01-26", "2029-02-13", "2030-02-03")
        // Eid follows the new moon, so the day can be one off locally.
        EID -> table(year, "2026-03-20", "2027-03-10", "2028-02-27", "2029-02-15", "2030-02-05")
        HOLI -> table(year, "2026-03-04", "2027-03-22", "2028-03-11", "2029-03-01", "2030-03-20")
        // The first night (it begins at sunset the evening before this date's daytime).
        HANUKKAH -> table(year, "2026-12-05", "2027-12-25", "2028-12-13", "2029-12-02", "2030-12-21")
    }

    /** Days before and after the main day that the effects show. */
    private val window: IntRange
        get() = when (this) {
            CHRISTMAS -> -5..6 // 20-31 December
            NEW_YEAR -> 0..6 // the first week of January
            HALLOWEEN -> -6..0
            DIWALI -> -2..1
            LUNAR_NEW_YEAR -> 0..2
            EID -> 0..2
            HOLI -> 0..0
            HANUKKAH -> -1..7
        }

    fun isOn(date: LocalDate): Boolean {
        // A window can cross the new year (Hanukkah in late December), so check this year and last.
        for (year in listOf(date.year, date.year - 1)) {
            val main = day(year) ?: continue
            if (!date.isBefore(main.plusDays(window.first.toLong())) && !date.isAfter(main.plusDays(window.last.toLong()))) return true
        }
        return false
    }

    /** True on the day (or two) the festival's greeting leads. */
    fun greetsOn(date: LocalDate): Boolean {
        val main = day(date.year) ?: return false
        return date == main || (this == CHRISTMAS && date == main.minusDays(1))
    }

    /** The next main day on or after [from], for Settings ("Diwali · 8 Nov"). */
    fun next(from: LocalDate): LocalDate? =
        listOf(from.year, from.year + 1).mapNotNull { day(it) }.firstOrNull { !it.isBefore(from) }

    private fun table(year: Int, vararg dates: String): LocalDate? =
        dates.map(LocalDate::parse).firstOrNull { it.year == year }
}

/**
 * Which festivals are on by default where someone lives. Hew7 picks the list from the country the
 * weather lookup already finds (from the internet address); anyone can pick another list, or switch
 * single festivals on and off.
 */
enum class FestivalRegion(val label: String, val festivals: Set<Festival>, val countries: Set<String>) {
    INDIA("India", setOf(Festival.DIWALI, Festival.HOLI, Festival.CHRISTMAS, Festival.NEW_YEAR, Festival.EID), setOf("IN", "NP")),
    UK_IRELAND("UK and Ireland", setOf(Festival.CHRISTMAS, Festival.NEW_YEAR, Festival.HALLOWEEN), setOf("GB", "IE")),
    NORTH_AMERICA("United States and Canada", setOf(Festival.CHRISTMAS, Festival.NEW_YEAR, Festival.HALLOWEEN), setOf("US", "CA")),
    OCEANIA("Australia and New Zealand", setOf(Festival.CHRISTMAS, Festival.NEW_YEAR), setOf("AU", "NZ")),
    EAST_ASIA("East Asia", setOf(Festival.LUNAR_NEW_YEAR, Festival.NEW_YEAR), setOf("CN", "HK", "TW", "MO", "KR", "VN")),
    SOUTHEAST_ASIA("Malaysia and Singapore", setOf(Festival.LUNAR_NEW_YEAR, Festival.EID, Festival.DIWALI, Festival.CHRISTMAS, Festival.NEW_YEAR), setOf("MY", "SG")),
    MIDDLE_EAST("Middle East and North Africa", setOf(Festival.EID, Festival.NEW_YEAR),
        setOf("AE", "SA", "QA", "KW", "BH", "OM", "JO", "EG", "MA", "DZ", "TN", "TR", "PK", "BD", "ID")),
    ISRAEL("Israel", setOf(Festival.HANUKKAH, Festival.NEW_YEAR), setOf("IL")),
    WORLDWIDE("Everywhere else", setOf(Festival.CHRISTMAS, Festival.NEW_YEAR), emptySet()),
    ;

    companion object {
        fun forCountry(code: String?): FestivalRegion =
            entries.firstOrNull { code != null && code.uppercase(Locale.ROOT) in it.countries } ?: WORLDWIDE
    }
}

/** Works out today's season and festival from the settings, the date and the weather location. */
object Seasonal {

    /** The country the weather lookup found (two letters), or null if not looked up yet. */
    fun country(prefs: Prefs): String? =
        runCatching { JSONObject(prefs.cachedPlace!!).optString("cc") }.getOrNull()?.takeIf { it.length == 2 }

    /** Latitude of the weather location, or null. */
    private fun latitude(prefs: Prefs): Double? =
        runCatching { JSONObject(prefs.cachedPlace!!).getDouble("lat") }.getOrNull()

    /** True if the weather location is south of the equator (north when unknown). */
    fun locatedSouth(prefs: Prefs): Boolean = (latitude(prefs) ?: 1.0) < 0

    fun southern(prefs: Prefs): Boolean = when (prefs.hemisphere) {
        Hemisphere.NORTH -> false
        Hemisphere.SOUTH -> true
        Hemisphere.AUTO -> locatedSouth(prefs)
    }

    /** Meteorological seasons (whole months), flipped in the southern hemisphere. */
    fun seasonOf(date: LocalDate, south: Boolean): Season {
        val north = when (date.month) {
            Month.MARCH, Month.APRIL, Month.MAY -> Season.SPRING
            Month.JUNE, Month.JULY, Month.AUGUST -> Season.SUMMER
            Month.SEPTEMBER, Month.OCTOBER, Month.NOVEMBER -> Season.AUTUMN
            else -> Season.WINTER
        }
        if (!south) return north
        return when (north) {
            Season.SPRING -> Season.AUTUMN
            Season.SUMMER -> Season.WINTER
            Season.AUTUMN -> Season.SPRING
            Season.WINTER -> Season.SUMMER
        }
    }

    /** Today's season, or null when Seasonal Touches are off. */
    fun season(prefs: Prefs, date: LocalDate = LocalDate.now()): Season? =
        if (prefs.seasonalMode == SeasonalMode.OFF) null else seasonOf(date, southern(prefs))

    /** The region whose festivals are used: the one chosen, else the one for the detected country. */
    fun region(prefs: Prefs): FestivalRegion =
        prefs.festivalRegion?.let { r -> FestivalRegion.entries.firstOrNull { it.name == r } } ?: FestivalRegion.forCountry(country(prefs))

    /** Festivals switched on: the ones picked one by one, else the region's. */
    fun enabled(prefs: Prefs): Set<Festival> = prefs.festivals ?: region(prefs).festivals

    /** The festival whose effects show today, or null (also null unless Seasonal Touches are Auto). */
    fun festival(prefs: Prefs, date: LocalDate = LocalDate.now()): Festival? {
        if (prefs.seasonalMode != SeasonalMode.AUTO) return null
        return enabled(prefs).firstOrNull { it.isOn(date) }
    }

    /** The greeting for a festival that's switched on and falls today, or null. */
    fun greeting(prefs: Prefs, date: LocalDate): String? {
        if (prefs.seasonalMode != SeasonalMode.AUTO) return null
        val f = enabled(prefs).firstOrNull { it.greetsOn(date) } ?: return null
        return if (f == Festival.CHRISTMAS && date.dayOfMonth == 24) "It's Christmas Eve. Cue the classics." else f.greeting
    }
}
