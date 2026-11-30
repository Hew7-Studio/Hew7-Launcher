package dev.hew7.launcher

import android.app.Application
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import dev.hew7.launcher.data.AppEntry
import dev.hew7.launcher.data.Festival
import dev.hew7.launcher.data.FestivalRegion
import dev.hew7.launcher.data.Hemisphere
import dev.hew7.launcher.data.Season
import dev.hew7.launcher.data.Seasonal
import dev.hew7.launcher.data.SeasonalMode
import dev.hew7.launcher.data.AppRepository
import dev.hew7.launcher.data.GreetingLine
import dev.hew7.launcher.data.GreetingScheduler
import dev.hew7.launcher.data.GreetingStyle
import dev.hew7.launcher.data.Greetings
import dev.hew7.launcher.data.Prefs
import dev.hew7.launcher.data.TempUnit
import dev.hew7.launcher.data.ThemeMode
import dev.hew7.launcher.data.TileStyle
import dev.hew7.launcher.ui.LauncherFont
import dev.hew7.launcher.data.Wallpaper
import dev.hew7.launcher.data.WallpaperRepository
import dev.hew7.launcher.data.WallpaperSource
import dev.hew7.launcher.data.WeatherRepository
import dev.hew7.launcher.data.WhatsNew
import dev.hew7.launcher.data.NowPlaying
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDateTime

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = Prefs(app)
    private val appRepo = AppRepository(app)
    private val weatherRepo = WeatherRepository(prefs)
    private val wallpaperRepo = WallpaperRepository()

    val apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val playStore = MutableStateFlow<AppEntry?>(null)

    val now = MutableStateFlow(LocalDateTime.now())
    val weather = MutableStateFlow(weatherRepo.cached())
    val wallpaper = MutableStateFlow(prefs.currentWallpaper?.let { Wallpaper(it, null) })

    val themeMode = MutableStateFlow(prefs.themeMode)
    val tempUnit = MutableStateFlow(prefs.tempUnit)
    val wallpaperSource = MutableStateFlow(prefs.wallpaperSource)
    val wallpaperMinutes = MutableStateFlow(prefs.wallpaperMinutes)
    val tileStyle = MutableStateFlow(prefs.tileStyle)
    val font = MutableStateFlow(LauncherFont.from(prefs.font))
    val greetingStyle = MutableStateFlow(prefs.greetingStyle)
    private val greetings = GreetingScheduler(app)
    val showAppNames = MutableStateFlow(prefs.showAppNames)

    /** True while the Hew7 intro plays (once per TV start-up). */
    val showIntro = MutableStateFlow(false)
    val panelAlpha = MutableStateFlow(prefs.panelAlpha)
    val dockAlpha = MutableStateFlow(prefs.dockAlpha)

    /** Bumped when Home is pressed while the launcher is already showing. */
    val homePresses = MutableStateFlow(0)

    /**
     * The app Hew7 last opened. When you come back by leaving that app (Back), the dock highlights
     * it; a Home press clears it so the home screen rests with nothing selected.
     */
    val returnTo: StateFlow<String?> get() = _returnTo
    private val _returnTo = MutableStateFlow(prefs.returnTo)

    fun clearReturnTo() = setReturnTo(null)

    private fun setReturnTo(pkg: String?) {
        prefs.returnTo = pkg
        _returnTo.value = pkg
    }

    /** Whether the home screen's window has input focus; focus set before then is lost on TCL TVs. */
    val windowFocused = MutableStateFlow(false)

    /**
     * Set when the Hew7 Helper finishes closing apps, to show Running Apps again; the home screen
     * clears it once handled, so coming back from an app later doesn't reopen the list.
     */
    val openRunningApps = MutableStateFlow(false)

    /** Apps the Hew7 Helper just closed; Running Apps plays their rows away, then clears this. */
    val justClosed = MutableStateFlow<Set<String>>(emptySet())

    /** The Running Apps list as it was before closing, so the closed rows can animate out. */
    var runningBeforeClose: List<dev.hew7.launcher.data.RunningApp>? = null

    /** What each app is playing or last played (Now playing; empty without Notification access). */
    val media = NowPlaying.media

    /** When each app was last used, for apps with nothing in [media]. */
    val lastUsed = MutableStateFlow<Map<String, Long>>(emptyMap())

    private fun refreshNowPlaying() {
        val ctx = getApplication<Application>()
        NowPlaying.start(ctx)
        viewModelScope.launch { lastUsed.value = withContext(Dispatchers.IO) { NowPlaying.lastUsed(ctx) } }
    }

    val weatherEffects = MutableStateFlow(prefs.weatherEffects)

    // ---------- Seasonal touches ----------

    /** Bumped whenever a seasonal setting changes, so the season and Settings recompute. */
    val seasonal = MutableStateFlow(0)
    val seasonalHomeEffects = MutableStateFlow(prefs.seasonalHomeEffects)

    /** True until What's new in Settings has been seen for this version: shows the dot. */
    val whatsNewUnseen = MutableStateFlow(WhatsNew.unseen(prefs))

    fun markWhatsNewSeen() {
        prefs.whatsNewSeen = WhatsNew.VERSION
        whatsNewUnseen.value = false
    }

    /** Preview hook: `adb shell setprop debug.hew7.season WINTER` (only someone with ADB can set debug.*). */
    private val debugSeason = MutableStateFlow<Season?>(null)

    private val debugFestival = MutableStateFlow<Festival?>(null)

    /** Today's festival, or null (none today, or Seasonal Touches set to seasons only or off). */
    val festival: StateFlow<Festival?> = combine(now, seasonal, debugFestival) { t, _, dbg ->
        if (prefs.seasonalMode == SeasonalMode.OFF) null else dbg ?: Seasonal.festival(prefs, t.toLocalDate())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Today's season, or null when Seasonal Touches are off. */
    val season: StateFlow<Season?> = combine(now, weather, seasonal, debugSeason) { t, _, _, dbg ->
        if (prefs.seasonalMode == SeasonalMode.OFF) null else dbg ?: Seasonal.season(prefs, t.toLocalDate())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setSeasonalMode(m: SeasonalMode) { prefs.seasonalMode = m; seasonal.value++ }

    fun setSeasonalHomeEffects(on: Boolean) { prefs.seasonalHomeEffects = on; seasonalHomeEffects.value = on }

    fun setHemisphere(h: Hemisphere) { prefs.hemisphere = h; seasonal.value++ }

    /** A region's festivals (null: the country found from the internet address); clears single picks. */
    fun setFestivalRegion(region: FestivalRegion?) {
        prefs.festivalRegion = region?.name
        prefs.festivals = null
        seasonal.value++
    }

    /** Switches one festival on or off; from then on the picks are kept one by one. */
    fun setFestival(f: Festival, on: Boolean) {
        val current = Seasonal.enabled(prefs)
        prefs.festivals = if (on) current + f else current - f
        seasonal.value++
    }

    /** The TV's screensaver delay in ms (Settings.System.SCREEN_OFF_TIMEOUT). */
    val screensaverDelay = MutableStateFlow(readScreensaverDelay())

    val isDark: StateFlow<Boolean> = combine(themeMode, weather, now) { mode, w, t ->
        when (mode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.AUTO -> w?.isNightAt(t.toLocalTime()) ?: (t.hour < 7 || t.hour >= 19)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    /** The greeting line; changes every 2 hours or when an event (weather, sunset, return) happens. */
    val greeting: StateFlow<GreetingLine> = combine(now, weather, tempUnit, greetingStyle) { t, w, unit, style ->
        greetings.line(t, w, unit, style)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, GreetingLine("", Greetings.simple(LocalDateTime.now())))

    private var wallpaperJob: Job? = null

    init {
        // Hew7 2.0: banner tiles floating over the wallpaper, once; both can be changed back in Settings.
        if (!prefs.v2Look) {
            setTileStyle(TileStyle.BANNERS)
            setDockAlpha(0f)
            prefs.v2Look = true
        }
        // Hew7 2.0's text font is Inter (the clock and headlines are always Outfit); once, changeable in Settings.
        if (!prefs.v2Font) {
            setFont(LauncherFont.INTER)
            prefs.v2Font = true
        }
        refreshApps()
        refreshNowPlaying()
        viewModelScope.launch {
            debugSeason.value = withContext(Dispatchers.IO) {
                dev.hew7.launcher.dream.debugProp("debug.hew7.season")?.let { v -> Season.entries.firstOrNull { it.name == v } }
            }
            debugFestival.value = withContext(Dispatchers.IO) {
                dev.hew7.launcher.dream.debugProp("debug.hew7.festival")?.let { v -> Festival.entries.firstOrNull { it.name == v } }
            }
        }
        viewModelScope.launch {
            while (true) {
                now.value = LocalDateTime.now()
                delay(5_000)
            }
        }
        viewModelScope.launch {
            while (true) {
                weatherRepo.refresh()?.let { weather.value = it }
                delay(30 * 60 * 1000L)
            }
        }
        restartWallpapers()
    }

    fun onPause() {
        prefs.lastSeen = System.currentTimeMillis()
    }

    fun onResume() {
        screensaverDelay.value = readScreensaverDelay()
        prefs.lastSeen.takeIf { it > 0 }?.let { greetings.onReturn(System.currentTimeMillis() - it, LocalDateTime.now()) }
        refreshApps()
        refreshNowPlaying()
        val w = weather.value
        if (w == null || System.currentTimeMillis() - w.fetchedAt > 30 * 60 * 1000L) {
            viewModelScope.launch { weatherRepo.refresh()?.let { weather.value = it } }
        }
    }

    fun onHomePressed() {
        clearReturnTo()
        homePresses.value++
    }

    fun onAppLaunched(pkg: String) = setReturnTo(pkg)

    fun setWeatherEffects(on: Boolean) {
        weatherEffects.value = on
        prefs.weatherEffects = on
    }

    private fun readScreensaverDelay(): Int = runCatching {
        Settings.System.getInt(getApplication<Application>().contentResolver, Settings.System.SCREEN_OFF_TIMEOUT)
    }.getOrDefault(600_000)

    /** Sets the TV's screensaver delay. False if Hew7 isn't allowed to change it. */
    fun setScreensaverDelay(ms: Int): Boolean {
        val ctx = getApplication<Application>()
        if (!Settings.System.canWrite(ctx)) return false
        val ok = runCatching { Settings.System.putInt(ctx.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, ms) }.getOrDefault(false)
        screensaverDelay.value = readScreensaverDelay()
        return ok
    }

    fun refreshApps() {
        viewModelScope.launch {
            val loaded = appRepo.load()
            // Hew7 TV goes to the front of the dock the first time it's seen (it can be moved after).
            if (!prefs.hew7TvPlaced && loaded.any { it.pkg == AppRepository.HEW7_TV }) {
                prefs.appOrder.takeIf { it.isNotEmpty() }?.let { order ->
                    prefs.appOrder = listOf(AppRepository.HEW7_TV) + order.filter { it != AppRepository.HEW7_TV }
                }
                prefs.hew7TvPlaced = true
            }
            playStore.value = loaded.firstOrNull { it.pkg == AppRepository.PLAY_STORE }
            apps.value = AppRepository.ordered(loaded.filter { it.pkg != AppRepository.PLAY_STORE }, prefs.appOrder)
        }
    }

    fun launchIntent(pkg: String) = appRepo.launchIntent(pkg)

    /** Moves an app one place left (-1) or right (+1) and saves the new order. */
    fun moveApp(pkg: String, delta: Int) {
        val list = apps.value.toMutableList()
        val from = list.indexOfFirst { it.pkg == pkg }
        val to = from + delta
        if (from < 0 || to !in list.indices) return
        list.add(to, list.removeAt(from))
        apps.value = list
        prefs.appOrder = list.map { it.pkg }
    }

    fun setShowAppNames(value: Boolean) {
        showAppNames.value = value
        prefs.showAppNames = value
    }

    fun setPanelAlpha(value: Float) {
        panelAlpha.value = value
        prefs.panelAlpha = value
    }

    fun setDockAlpha(value: Float) {
        dockAlpha.value = value
        prefs.dockAlpha = value
    }

    fun setThemeMode(mode: ThemeMode) {
        themeMode.value = mode
        prefs.themeMode = mode
    }

    fun setTileStyle(style: TileStyle) {
        tileStyle.value = style
        prefs.tileStyle = style
    }

    fun setGreetingStyle(style: GreetingStyle) {
        greetingStyle.value = style
        prefs.greetingStyle = style
    }

    fun setFont(value: LauncherFont) {
        font.value = value
        prefs.font = value.name
    }

    fun setTempUnit(unit: TempUnit) {
        tempUnit.value = unit
        prefs.tempUnit = unit
    }

    fun setWallpaperSource(source: WallpaperSource) {
        wallpaperSource.value = source
        prefs.wallpaperSource = source
        restartWallpapers()
    }

    fun setWallpaperMinutes(minutes: Int) {
        wallpaperMinutes.value = minutes
        prefs.wallpaperMinutes = minutes
        restartWallpapers()
    }

    /** Cycles through wallpapers, preloading each one so the crossfade never shows a blank frame. */
    private fun restartWallpapers() {
        wallpaperJob?.cancel()
        wallpaperJob = viewModelScope.launch {
            val ctx = getApplication<Application>()
            val loader = SingletonImageLoader.get(ctx)
            var list = emptyList<Wallpaper>()
            var listFetchedAt = 0L
            var index = 0
            while (true) {
                if (list.isEmpty() || System.currentTimeMillis() - listFetchedAt > 6 * 60 * 60 * 1000L) {
                    list = wallpaperRepo.fetch(wallpaperSource.value)
                    listFetchedAt = System.currentTimeMillis()
                    index = list.indexOfFirst { it.url == wallpaper.value?.url }.coerceAtLeast(-1) + 1
                }
                val next = list[index % list.size]
                val loaded = runCatching {
                    loader.execute(dev.hew7.launcher.data.wallpaperRequest(ctx, next.url)) is SuccessResult
                }.getOrDefault(false)
                if (!loaded) {
                    // Usually the internet isn't up yet (just after the TV starts): try again soon,
                    // and fetch a fresh list in case the first fetch failed too.
                    list = emptyList()
                    delay(20_000)
                    continue
                }
                index++
                wallpaper.value = next
                prefs.currentWallpaper = next.url
                delay(wallpaperMinutes.value * 60 * 1000L)
            }
        }
    }
}
