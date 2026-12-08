package dev.hew7.launcher.ui

import dev.hew7.launcher.data.Sky
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FallForTest {
    private val all = listOf(null) + FallKind.entries

    @Test fun rainAndStormDropNothing() {
        for (sky in listOf(Sky.RAIN, Sky.STORM)) for (k in all) for (drawn in listOf(true, false))
            assertNull("$k in $sky", fallFor(k, sky, drawn))
    }

    @Test fun snowOnlyWhenSnowing() {
        for (sky in listOf(null, Sky.CLEAR, Sky.PARTLY, Sky.CLOUDY, Sky.FOG))
            assertNull("snow in $sky", fallFor(FallKind.SNOW, sky, false))
        for (k in all) assertEquals(FallKind.SNOW, fallFor(k, Sky.SNOW, weatherDrawn = false))
        for (k in all) assertNull("$k over drawn snow", fallFor(k, Sky.SNOW, weatherDrawn = true))
    }

    @Test fun dryWeatherKeepsLeavesPetalsPowder() {
        for (k in listOf(FallKind.LEAF, FallKind.PETAL, FallKind.POWDER))
            assertEquals(k, fallFor(k, Sky.CLOUDY, weatherDrawn = true))
    }
}
