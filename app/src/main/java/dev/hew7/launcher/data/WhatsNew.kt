package dev.hew7.launcher.data

/**
 * Settings › About: What's new (only this version's features) and All features (everything else).
 * For 14 days after an update, this version's [items] are in What's new and a dot on the weather
 * pill and the Settings button points there until it's been seen. After that, What's new goes away
 * and the items join All features. Bump [VERSION] (to the release's versionCode) only for changes
 * worth telling people about, and move the previous [items] into [features] at the same time.
 */
object WhatsNew {
    const val VERSION = 7
    const val TITLE = "What's new in 2.1"

    /** What's new shows for this long after the update. */
    const val SHOW_FOR_MS = 14L * 24 * 60 * 60 * 1000

    /** One feature: a short name, what it does, and how to switch it on or off ([how]). */
    data class Item(val name: String, val text: String, val how: String? = null)

    /** Is What's new still showing? Starts the 14 days the first time it's asked after an update. */
    fun recent(prefs: Prefs, now: Long = System.currentTimeMillis()): Boolean {
        if (prefs.whatsNewSinceVersion != VERSION) {
            prefs.whatsNewSinceVersion = VERSION
            prefs.whatsNewSince = now
        }
        return inWindow(prefs.whatsNewSince, now)
    }

    fun inWindow(since: Long, now: Long) = now - since in 0 until SHOW_FOR_MS

    /** Should the "new" dot show? */
    fun unseen(prefs: Prefs, now: Long = System.currentTimeMillis()) = prefs.whatsNewSeen < VERSION && recent(prefs, now)

    /** All features: everything Hew7 does, plus this version's once What's new has gone. */
    fun allFeatures(recent: Boolean) = features + if (recent) emptyList() else items

    /** This version's new features. */
    val items = listOf(
        Item(
            "Seasons on the home screen",
            "The home screen takes on the season: petals in spring, fireflies on summer evenings, falling leaves in autumn, snow in winter. " +
                "It stays subtle, so your picture is still the star.",
            "To keep the home screen still, go to Settings › Look › Seasonal touches and set On the home screen to Tint only. " +
                "To turn seasons off, set Seasonal touches to Off.",
        ),
        Item(
            "Festive days",
            "On Halloween, Diwali, Hanukkah, Christmas, New Year, Lunar New Year and Eid, simple decorations peek in along the top of the " +
                "screensaver, with a greeting. Christmas runs from 20 to 31 December, New Year through the first week of January.",
            "To switch a festival on or off, go to Settings › Look › Seasonal touches and choose it in the list.",
        ),
        Item(
            "Festive visitors",
            "On a festive day a little visitor may sit by the weather pill, and a small scene plays on the screensaver. They only come on the day.",
            "Visitors come with their festival: switch the festival off in Settings › Look › Seasonal touches to skip them.",
        ),
        Item(
            "Snow and leaves that settle",
            "Leave the TV alone for a couple of minutes and falling snow, leaves and petals come to rest on the apps, the weather pill and " +
                "the screensaver's clock. Press any button and they tumble off; a strong gust sweeps them away.",
            "To stop them, set Seasonal touches to Off in Settings › Look › Seasonal touches.",
        ),
        Item(
            "Festivals for where you live",
            "Hew7 picks the main festivals for your country. Celebrating something different? Choose another region, or switch single festivals on and off.",
            "Go to Settings › Look › Seasonal touches and change Festivals from.",
        ),
        Item(
            "A smoother dock",
            "Hold ◀ or ▶ to glide through your apps. The click plays on every app, and the dock stops cleanly at each end.",
        ),
        Item(
            "Settings on purpose",
            "Moving around Settings never changes anything. Press OK to change a setting, ◀ ▶ to pick, then OK to keep it or Back to put it back.",
        ),
    )

    /** Everything from earlier versions, by what it does rather than when it came. */
    val features = listOf(
        Item("Spotlight", "The home screen follows the app you select in the dock: a glow in its colour, its artwork, and what it's playing or last played."),
        Item("The dock", "Seven apps at a time with page dots. The selected app lifts out; choose round tiles, posters or names in Settings › Home."),
        Item("Weather", "The weather pill shows the temperature and sky. Select it to see the next five hours and tomorrow."),
        Item("Follows the day", "The wallpaper warms around sunrise and sunset and dims at night. Pictures come from Bing or Picsum."),
        Item("Screensaver", "A clock, the weather and what's playing, over the day's picture. It can go calm, then let the TV sleep, after the times you choose."),
        Item("Machine Room", "Live CPU, memory, storage and network, and the apps running now. OK on an app closes it; Close all apps closes them all."),
        Item("Remote buttons", "Give the Settings, Input, Menu and other buttons a new job, such as opening Hew7 or an app. Settings › Quick Settings › Remote buttons."),
        Item("Quick Settings", "The TV's own Display & sound, Network, Bluetooth, Apps and Accounts, and Sleep, Restart and Shut down, in one place."),
    )
}
