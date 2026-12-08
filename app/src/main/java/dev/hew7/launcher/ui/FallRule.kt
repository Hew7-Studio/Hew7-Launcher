package dev.hew7.launcher.ui

import dev.hew7.launcher.data.Sky

/**
 * What may fall for [sky], so weather scenes never mix: rain shows only rain, and snow appears only
 * when it's really snowing. [wanted] is what the season or festival would like to drop;
 * [weatherDrawn] is true where the weather animation already draws its own rain or snow (the
 * screensaver), so nothing is added on top. Null means nothing falls.
 */
internal fun fallFor(wanted: FallKind?, sky: Sky?, weatherDrawn: Boolean): FallKind? = when (sky) {
    Sky.RAIN, Sky.STORM -> null
    Sky.SNOW -> if (weatherDrawn) null else FallKind.SNOW
    else -> wanted.takeIf { it != FallKind.SNOW }
}
