package dev.hew7.launcher.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Accessibility
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.ProvideTextStyle
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import dev.hew7.launcher.CloseHelperService
import dev.hew7.launcher.HomeViewModel
import dev.hew7.launcher.R
import dev.hew7.launcher.RemoteKeys
import dev.hew7.launcher.data.DeviceInfo
import dev.hew7.launcher.data.Festival
import dev.hew7.launcher.data.FestivalRegion
import dev.hew7.launcher.data.Hemisphere
import dev.hew7.launcher.data.Seasonal
import dev.hew7.launcher.data.SeasonalMode
import dev.hew7.launcher.data.GreetingStyle
import dev.hew7.launcher.data.Prefs
import dev.hew7.launcher.data.RemoteAction
import dev.hew7.launcher.data.RemoteButtons
import dev.hew7.launcher.data.RemoteChoice
import dev.hew7.launcher.data.RunningApp
import dev.hew7.launcher.data.RunningApps
import dev.hew7.launcher.data.SystemSnapshot
import dev.hew7.launcher.data.SystemStats
import dev.hew7.launcher.data.TempUnit
import dev.hew7.launcher.data.ThemeMode
import dev.hew7.launcher.data.TileStyle
import dev.hew7.launcher.data.WallpaperSource
import dev.hew7.launcher.data.WhatsNew
import dev.hew7.launcher.dream.ScreensaverActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

// Hew7 2.0's Settings and Machine Room: a compact glass panel in the top-right corner, in the
// weather pill's smoky glass, with a soft glow in the colour of what's selected.

private val GlassShape = RoundedCornerShape(18.dp)

/** Settings' sections, by position. */
private const val QuickSection = 3
private const val AboutSection = 4

/** Where a button is on the screen, so Hew7 Helper can show its progress right on it. */
private class ScreenRect {
    var rect: android.graphics.Rect? = null

    fun anchor(round: Boolean, fill: Color, ink: Color, stroke: Color = Color.Transparent, label: Boolean = false) =
        rect?.let { CloseHelperService.Anchor(it, round, fill.toArgb(), ink.toArgb(), if (stroke == Color.Transparent) 0 else stroke.toArgb(), label) }
}

@Composable
private fun Modifier.onScreen(holder: ScreenRect): Modifier {
    val view = LocalView.current
    return onGloballyPositioned { c ->
        val b = c.boundsInWindow()
        val at = IntArray(2).also { view.getLocationOnScreen(it) }
        holder.rect = android.graphics.Rect(
            at[0] + b.left.roundToInt(), at[1] + b.top.roundToInt(),
            at[0] + b.right.roundToInt(), at[1] + b.bottom.roundToInt(),
        )
    }
}
private val RowShape = RoundedCornerShape(11.dp)

/**
 * The glass panel: opens out sideways from the weather pill's corner, lives in its own dialog
 * window (so focus can't wander behind it), and passes remote buttons on to Hew7 as before.
 */
@Composable
private fun GlassPanel(
    title: String,
    icon: ImageVector,
    alpha: Float,
    accent: Color,
    width: Dp,
    first: FocusRequester,
    onBack: () -> Unit,
    detail: String? = null,
    focusKey: Any = Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = panelColors(LocalLauncherColors.current)
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    Dialog(onDismissRequest = onBack, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        (LocalView.current.parent as? DialogWindowProvider)?.window?.setDimAmount(0.15f)
        val windowFocused = LocalWindowInfo.current.isWindowFocused
        LaunchedEffect(focusKey, windowFocused) {
            if (!windowFocused) return@LaunchedEffect
            delay(120)
            runCatching { first.requestFocus() }
        }
        Box(
            Modifier.fillMaxSize().onPreviewKeyEvent { e -> RemoteKeys.onKey(e.nativeKeyEvent) },
            contentAlignment = Alignment.TopEnd,
        ) {
            AnimatedVisibility(
                visibleState = visible,
                enter = expandHorizontally(spring(dampingRatio = 0.85f, stiffness = 240f), expandFrom = Alignment.End) + fadeIn(tween(250)),
            ) {
                val glow by animateColorAsState(accent, tween(500), label = "glow")
                CompositionLocalProvider(LocalLauncherColors provides c) {
                    Column(
                        Modifier
                            .padding(top = 24.dp, end = 48.dp)
                            .width(width)
                            .clip(GlassShape)
                            .background(Color(0xFF0A0E18).copy(alpha = (0.35f + 0.4f * alpha).coerceIn(0.5f, 0.8f)))
                            .drawBehind {
                                // A soft glow in the selected colour from the top-left corner, and a
                                // fine highlight along the top edge, so it reads as glass.
                                drawRect(Brush.radialGradient(listOf(glow.copy(alpha = 0.3f), Color.Transparent), center = Offset.Zero, radius = size.width * 0.7f))
                                val inset = 20.dp.toPx()
                                drawLine(
                                    Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.5f), Color.Transparent), inset, size.width - inset),
                                    Offset(inset, 0.5f), Offset(size.width - inset, 0.5f), 1.dp.toPx(),
                                )
                            }
                            .border(1.dp, Color.White.copy(alpha = 0.22f), GlassShape)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        ProvideTextStyle(LocalTextStyle.current.copy(shadow = null, color = c.text)) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(30.dp)) {
                                Icon(icon, contentDescription = null, tint = c.text, modifier = Modifier.size(18.dp))
                                Text(title, color = c.text, fontFamily = DisplayFont, fontWeight = FontWeight.Light, fontSize = 21.sp, modifier = Modifier.padding(start = 8.dp))
                                Spacer(Modifier.weight(1f))
                                if (detail != null) {
                                    Box(Modifier.size(6.dp).clip(CircleShape).background(glow))
                                    Text(detail, color = c.subtext, fontSize = 10.sp, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
                                }
                            }
                            Box(Modifier.padding(top = 8.dp, bottom = 9.dp).fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.2f)))
                            // Never taller than the space above the dock; extra lines (like a Hew7
                            // Helper notice) scroll instead of covering the apps.
                            Column(Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState())) { content() }
                        }
                    }
                }
            }
        }
    }
}

// ---------- Settings ----------

/** One setting in a category. */
private sealed interface SRow {
    val key: String
    val icon: ImageVector
    val name: String
}

/** After OK, Left and Right step through [options] one by one; each applies as you land on it. */
private class StepRow(
    override val key: String,
    override val icon: ImageVector,
    override val name: String,
    val options: List<String>,
    val index: Int,
    val onPick: (Int) -> Unit,
    /** Each option shown in its own typeface (Font). */
    val faces: List<FontFamily>? = null,
    /** Power: stepping only chooses; OK does it. */
    val confirm: ((Int) -> Unit)? = null,
    /** Icons for [confirm] rows' buttons. */
    val buttonIcons: List<ImageVector>? = null,
    /** Where each button is on screen (for the progress). */
    val buttonRects: List<ScreenRect>? = null,
) : SRow

/** Left and Right move it in 5% steps. */
private class SlideRow(
    override val key: String,
    override val icon: ImageVector,
    override val name: String,
    val value: Float,
    val range: ClosedFloatingPointRange<Float>,
    val lo: String,
    val hi: String,
    val onChange: (Float) -> Unit,
) : SRow

/** OK opens something (a TV settings page, the screensaver, a note). */
private class LinkRow(
    override val key: String,
    override val icon: ImageVector,
    override val name: String,
    val value: String,
    /** Where its pill is on screen, for links Hew7 Helper opens (progress shows on the pill). */
    val rect: ScreenRect? = null,
    val onOpen: () -> Unit,
) : SRow

private class Category(val label: String, val blurb: String, val icon: ImageVector, val color: Color, val tint: Color, val rows: List<SRow>)

/**
 * Settings: five sections across the top (Look, Home, Screensaver, Quick Settings, About), each in
 * its own colour, with the selected one's settings below in two columns. OK starts changing a
 * setting; Back goes from a setting to its section, and from the sections closes the panel.
 */
@Composable
fun GlassSettingsPanel(vm: HomeViewModel, alpha: Float, startOnQuick: Boolean = false, onClose: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    val apps by vm.apps.collectAsStateWithLifecycle()
    val theme by vm.themeMode.collectAsStateWithLifecycle()
    val unit by vm.tempUnit.collectAsStateWithLifecycle()
    val source by vm.wallpaperSource.collectAsStateWithLifecycle()
    val minutes by vm.wallpaperMinutes.collectAsStateWithLifecycle()
    val tiles by vm.tileStyle.collectAsStateWithLifecycle()
    val font by vm.font.collectAsStateWithLifecycle()
    val greeting by vm.greetingStyle.collectAsStateWithLifecycle()
    val panelAlpha by vm.panelAlpha.collectAsStateWithLifecycle()
    val dockAlpha by vm.dockAlpha.collectAsStateWithLifecycle()
    val showNames by vm.showAppNames.collectAsStateWithLifecycle()
    val weatherFx by vm.weatherEffects.collectAsStateWithLifecycle()
    val saverDelay by vm.screensaverDelay.collectAsStateWithLifecycle()
    var calmMinutes by remember { mutableStateOf(prefs.screensaverCalmMinutes) }
    var sleepMinutes by remember { mutableStateOf(prefs.screensaverSleepMinutes) }
    var remoteVersion by remember { mutableIntStateOf(0) }
    var listening by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    val helper = rememberHelperState()
    val network = remember { DeviceInfo.network(context).name }
    val versionName = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "" }
    // Seasonal touches: read straight from the settings, again whenever one changes.
    val seasonalVersion by vm.seasonal.collectAsStateWithLifecycle()
    val homeFx by vm.seasonalHomeEffects.collectAsStateWithLifecycle()
    seasonalVersion
    val country = Seasonal.country(prefs)
    val countryName = country?.let { Locale("", it).getDisplayCountry(Locale.ENGLISH) }
    val enabledFestivals = Seasonal.enabled(prefs)
    val today = java.time.LocalDate.now()

    DisposableEffect(listening) {
        if (listening) {
            RemoteKeys.learner = { _ ->
                listening = false
                remoteVersion++
            }
        }
        onDispose { RemoteKeys.learner = null }
    }

    val powerRects = remember { List(3) { ScreenRect() } }
    val displayRect = remember { ScreenRect() }
    val accountsRect = remember { ScreenRect() }
    fun linkAnchor(r: ScreenRect) = r.anchor(round = false, fill = Color(0xFF2A303C), ink = Color.White, stroke = Color.White.copy(alpha = 0.5f))
    fun power(i: Int) {
        val h = CloseHelperService.instance.takeIf { helper == HelperState.RUNNING }
        // Restart and Shut down show their progress on the button itself.
        val at = powerRects[i].anchor(round = false, fill = Color(0xFFF5B14A), ink = Color.White, stroke = Color.White.copy(alpha = 0.9f))
        when (i) {
            0 -> { onClose(); if (!CloseHelperService.sleepTv()) context.explainHelper() }
            1 -> if (h != null) h.restart(at) else context.explainHelper()
            else -> if (h != null) h.shutDown(at) else context.explainHelper()
        }
    }

    // The remote's buttons and every job each can have: Hew7's actions, then opening any app.
    remoteVersion
    val jobs = remember(apps) {
        RemoteAction.entries.filter { it != RemoteAction.OPEN_APP }.map { RemoteChoice(it) } +
            apps.map { RemoteChoice(RemoteAction.OPEN_APP, it.pkg) }
    }
    fun jobLabel(name: String, ch: RemoteChoice) = when (ch.action) {
        RemoteAction.DEFAULT -> RemoteButtons.defaultFor(name).let { d -> if (d == RemoteAction.DEFAULT) "Default (TV)" else "Default (${d.short})" }
        RemoteAction.OPEN_APP -> "Open " + (apps.firstOrNull { it.pkg == ch.pkg }?.label ?: "app")
        else -> ch.action.label
    }
    val seen = prefs.remoteSeen.map { n -> if (n.all { it.isDigit() }) RemoteButtons.name(n.toInt()) else n }.distinct()

    // Sub-pages: Seasonal touches (from Look), Remote buttons (from Quick Settings) and About's
    // reading pages ("read:<row key>"). Back returns to the row that opened one.
    var page by remember { mutableStateOf<String?>(null) }
    // A row (by key) or a section tile ("tile:<i>") to move to once it has been drawn.
    var focusTo by remember { mutableStateOf<String?>(null) }
    val rowFocus = remember { mutableMapOf<String, FocusRequester>() }
    fun fr(key: String) = rowFocus.getOrPut(key) { FocusRequester() }
    fun open(p: String, first: String) { page = p; note = null; focusTo = first }
    val whatsNewUnseen by vm.whatsNewUnseen.collectAsStateWithLifecycle()
    val newRecent = remember { WhatsNew.recent(prefs) }

    val seasonalRows = listOf(
        StepRow("s_mode", Icons.Rounded.AutoAwesome, "Seasonal touches", SeasonalMode.entries.map { it.label }, SeasonalMode.entries.indexOf(prefs.seasonalMode),
            { vm.setSeasonalMode(SeasonalMode.entries[it]) }),
        StepRow("s_home", Icons.Rounded.Image, "On the home screen", listOf("Tint and effects", "Tint only"), if (homeFx) 0 else 1,
            { vm.setSeasonalHomeEffects(it == 0) }),
        StepRow("s_hemi", Icons.Rounded.Public, "Hemisphere",
            Hemisphere.entries.map { h -> if (h == Hemisphere.AUTO) "Auto (" + (if (Seasonal.locatedSouth(prefs)) "Southern" else "Northern") + ")" else h.label },
            Hemisphere.entries.indexOf(prefs.hemisphere), { vm.setHemisphere(Hemisphere.entries[it]) }),
        StepRow("s_region", Icons.Rounded.Place, "Festivals from",
            listOf("Auto (" + (countryName ?: "your location") + ")") + FestivalRegion.entries.map { it.label },
            prefs.festivalRegion?.let { r -> FestivalRegion.entries.indexOfFirst { it.name == r } + 1 }?.coerceAtLeast(0) ?: 0,
            { vm.setFestivalRegion(if (it == 0) null else FestivalRegion.entries[it - 1]) }),
    ) + Festival.entries.map { f ->
        StepRow("f_${f.name}", Icons.Rounded.Celebration,
            f.label + (f.next(today)?.let { " · " + it.format(java.time.format.DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)) } ?: ""),
            listOf("Off", "On"), if (f in enabledFestivals) 1 else 0, { vm.setFestival(f, it == 1) })
    }
    val remoteRows = seen.map { name ->
        val current = RemoteChoice.decode(prefs.remoteButton(name)) ?: RemoteChoice(RemoteAction.DEFAULT)
        StepRow(
            "b_$name", Icons.Rounded.RadioButtonChecked, RemoteButtons.label(name),
            jobs.map { jobLabel(name, it) }, jobs.indexOf(current).coerceAtLeast(0),
            { i ->
                val ch = jobs[i]
                prefs.setRemoteButton(name, if (ch.action == RemoteAction.DEFAULT) null else ch.encode())
                remoteVersion++
            },
        )
    } + LinkRow("add", Icons.Rounded.Add, "Add a button", if (listening) "Press a button…" else "Press one") { listening = !listening }

    val sections = listOf(
        Category(
            "Look", "Theme, font, wallpapers", Icons.Rounded.Palette, Color(0xFFC58AF9), Color(0xFF7B4BC4),
            listOf(
                StepRow("theme", Icons.Rounded.Palette, "Theme", ThemeMode.entries.map { it.label }, ThemeMode.entries.indexOf(theme), { vm.setThemeMode(ThemeMode.entries[it]) }),
                StepRow("font", Icons.Rounded.TextFields, "Font", LauncherFont.entries.map { it.label }, LauncherFont.entries.indexOf(font), { vm.setFont(LauncherFont.entries[it]) }, faces = LauncherFont.entries.map { it.family }),
                StepRow("wall", Icons.Rounded.Image, "Wallpapers", WallpaperSource.entries.map { it.label }, WallpaperSource.entries.indexOf(source), { vm.setWallpaperSource(WallpaperSource.entries[it]) }),
                StepRow("every", Icons.Rounded.Schedule, "Change every", WallpaperIntervals.map { minutesLabel(it) }, WallpaperIntervals.indexOf(minutes).coerceAtLeast(0), { vm.setWallpaperMinutes(WallpaperIntervals[it]) }),
                SlideRow("panels", Icons.Rounded.Contrast, "Panel glass", panelAlpha, PanelRange, "Clear", "Solid") { vm.setPanelAlpha(it) },
                LinkRow("seasonal", Icons.Rounded.Celebration, "Seasonal touches", prefs.seasonalMode.label) { open("seasonal", "s_mode") },
            ),
        ),
        Category(
            "Home", "Dock, greetings, weather", Icons.Rounded.GridView, Color(0xFF8AB4F8), Color(0xFF2F6FCF),
            listOf(
                StepRow("tiles", Icons.Rounded.GridView, "App tiles", TileStyle.entries.map { it.label }, TileStyle.entries.indexOf(tiles), { vm.setTileStyle(TileStyle.entries[it]) }),
                StepRow("names", Icons.Rounded.Label, "App names", listOf("Off", "On"), if (showNames) 1 else 0, { vm.setShowAppNames(it == 1) }),
                SlideRow("dock", Icons.Rounded.Layers, "Dock glass", dockAlpha, DockRange, "None", "Solid") { vm.setDockAlpha(it) },
                StepRow("greet", Icons.Rounded.EmojiEmotions, "Greetings", GreetingStyle.entries.map { it.label }, GreetingStyle.entries.indexOf(greeting), { vm.setGreetingStyle(GreetingStyle.entries[it]) }),
                StepRow("temp", Icons.Rounded.Thermostat, "Temperature", listOf("Celsius (°C)", "Fahrenheit (°F)"), TempUnit.entries.indexOf(unit), { vm.setTempUnit(TempUnit.entries[it]) }),
            ),
        ),
        Category(
            "Screensaver", "When the TV rests", Icons.Rounded.Bedtime, Color(0xFF7FD1AE), Color(0xFF2B8A6A),
            listOf(
                LinkRow("start", Icons.Rounded.PlayArrow, "Start now", "Preview") {
                    onClose()
                    context.startActivity(Intent(context, ScreensaverActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                },
                StepRow("fx", Icons.Rounded.Cloud, "Weather effects", listOf("On", "Off"), if (weatherFx) 0 else 1, { vm.setWeatherEffects(it == 0) }),
                StepRow(
                    "after", Icons.Rounded.Timer, "Start after", ScreensaverDelays.map { delayLabel(it) },
                    ScreensaverDelays.indices.minByOrNull { kotlin.math.abs(ScreensaverDelays[it].toLong() - saverDelay) } ?: 0,
                    { if (!vm.setScreensaverDelay(ScreensaverDelays[it])) note = "Hew7 isn't allowed to change the screensaver timer yet." },
                ),
                StepRow("calm", Icons.Rounded.Spa, "Calm after", CalmAfter.map { if (it == 0) "Never" else minutesLabel(it) }, CalmAfter.indexOf(calmMinutes).coerceAtLeast(0), {
                    prefs.screensaverCalmMinutes = CalmAfter[it]; calmMinutes = CalmAfter[it]
                }),
                StepRow("sleep", Icons.Rounded.Bedtime, "Sleep after", SleepAfter.map { if (it == 0) "Never" else minutesLabel(it) }, SleepAfter.indexOf(sleepMinutes).coerceAtLeast(0), {
                    prefs.screensaverSleepMinutes = SleepAfter[it]; sleepMinutes = SleepAfter[it]
                }),
            ),
        ),
        Category(
            "Quick Settings", "The TV, your remote, power", Icons.Rounded.Tv, Color(0xFFF5B14A), Color(0xFFB9781C),
            listOf(
                LinkRow("display", Icons.Rounded.Tv, "Display & sound", "Open", displayRect) {
                    context.openSettingsEntry("Display and sound", "Display & sound", "Display and Sound", at = linkAnchor(displayRect))
                },
                LinkRow("net", Icons.Rounded.Wifi, "Network", network.ifBlank { "Open" }) { context.openSetting(Intent(Settings.ACTION_WIFI_SETTINGS)) },
                LinkRow("bt", Icons.Rounded.Bluetooth, "Bluetooth & remotes", "Open") {
                    context.openSetting(component("com.android.tv.settings", "com.tcl.android.tv.settings.accessories.AccessoriesActivity"), Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                },
                LinkRow("acc", Icons.Rounded.Accessibility, "Accessibility", "Open") { context.openAccessibilitySettings() },
                LinkRow("apps", Icons.Rounded.Apps, "Apps", "Open") { context.openSetting(Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)) },
                LinkRow("acct", Icons.Rounded.Person, "Accounts", "Open", accountsRect) {
                    context.openSettingsEntry("Accounts and sign-in", "Accounts & sign-in", "Accounts and Sign-In", at = linkAnchor(accountsRect))
                },
                LinkRow("remote", Icons.Rounded.SettingsRemote, "Remote buttons", when (seen.size) { 0 -> "Add one"; 1 -> "1 button"; else -> "${seen.size} buttons" }) {
                    open("remote", remoteRows.first().key)
                },
                LinkRow("all", Icons.Rounded.Settings, "All TV settings", "Open") { context.openSetting() },
                StepRow("power", Icons.Rounded.PowerSettingsNew, "Power", listOf("Sleep", "Restart", "Shut down"), 0, {}, confirm = { power(it) },
                    buttonIcons = listOf(Icons.Rounded.Bedtime, Icons.Rounded.RestartAlt, Icons.Rounded.PowerSettingsNew), buttonRects = powerRects),
            ),
        ),
        Category(
            "About", "Hew7 $versionName", Icons.Rounded.Info, Color(0xFF9AA4B2), Color(0xFF5B6576),
            // What's new only for the 14 days after an update; then its features join All features.
            (if (newRecent) listOf(LinkRow("a_new", Icons.Rounded.NewReleases, "What's new", if (whatsNewUnseen) "New" else "Read") { open("read:a_new", "t:0") }) else emptyList()) +
                listOf(
                    LinkRow("a_all", Icons.Rounded.GridView, "All features", "Read") { open("read:a_all", "t:0") },
                    LinkRow("a_priv", Icons.Rounded.Shield, "Privacy", "Read") { open("read:a_priv", "t:0") },
                    LinkRow("a_sec", Icons.Rounded.Shield, "Security", "Read") { open("read:a_sec", "t:0") },
                    LinkRow("a_lic", Icons.Rounded.Favorite, "Licences", "Read") { open("read:a_lic", "t:0") },
                    LinkRow("a_help", Icons.Rounded.Info, "Help & feedback", "Read") { open("read:a_help", "t:0") },
                ),
        ),
    )
    val subPages = mapOf(
        "seasonal" to Category("Seasonal touches", "Seasons and festive days", Icons.Rounded.Celebration, Color(0xFFFF9F6E), Color(0xFFC4622D), seasonalRows),
        "remote" to Category("Remote buttons", "Settings, Input and Menu use Hew7 Helper", Icons.Rounded.SettingsRemote, Color(0xFFF28BB5), Color(0xFFB8487A), remoteRows),
    )
    val reads = mapOf(
        "a_new" to (WhatsNew.TITLE to WhatsNew.items),
        "a_all" to ("All features" to WhatsNew.allFeatures(newRecent)),
        "a_priv" to ("Privacy" to listOf(
            WhatsNew.Item("No account, no tracking", "No account, ads or analytics. Your settings, and what apps played, stay on this TV; Now playing history is deleted after 14 days."),
            WhatsNew.Item("What Hew7 asks for", "The weather from Open-Meteo, using your approximate location from your internet address (ipwho.is, ipapi.co). Wallpapers come from Bing or Picsum."),
            WhatsNew.Item("Hew7 Helper", "It sees each remote button press so your buttons can do what you chose. Presses are never stored or sent."),
        )),
        "a_sec" to ("Security" to listOf(
            WhatsNew.Item("Hew7 Helper", "It presses the TV's own buttons for you, such as Force stop when closing apps, and only when you ask."),
            WhatsNew.Item("Downloads", "Wallpapers come only from Bing's own image paths or Picsum, and every reply Hew7 downloads is limited to 1 MB."),
            WhatsNew.Item("Reporting a problem", "The security policy on Hew7's project page says how to report one privately."),
        )),
        "a_lic" to ("Licences" to listOf(
            WhatsNew.Item("Hew7", stringResource(R.string.copyright)),
            WhatsNew.Item("Weather", "Weather data by Open-Meteo.com, under CC BY 4.0."),
            WhatsNew.Item("Fonts", "The fonts are under the SIL Open Font License."),
            WhatsNew.Item("Libraries", "Built with AndroidX, Jetpack Compose, Kotlin, Coil and OkHttp, under the Apache License 2.0."),
        )),
        "a_help" to ("Help & feedback" to listOf(
            WhatsNew.Item("Hew7 Helper stopped", "Android stops it whenever Hew7 is updated. Open the TV's Settings › Accessibility › Hew7 Helper and switch it off and on again."),
            WhatsNew.Item("The TV's own home screen", "Run the undo script from Hew7's project page on your computer."),
            WhatsNew.Item("Ideas and bugs", "Open an issue on Hew7's project page. A photo of the screen helps."),
        )),
    )

    val startCat = remember { if (startOnQuick) QuickSection else if (whatsNewUnseen) AboutSection else 0 }
    var cat by remember { mutableIntStateOf(startCat) }
    val tileFocus = remember { List(5) { FocusRequester() } }
    // Android first focuses the first tile when the panel opens; ignore that until the panel's own
    // starting section has had focus, or it would always open on Look.
    var settled by remember { mutableStateOf(false) }
    var inRows by remember { mutableStateOf(false) }
    // The row being changed (OK starts it), and how to put its old value back if Back cancels.
    var editKey by remember { mutableStateOf<String?>(null) }
    var restore by remember { mutableStateOf<(() -> Unit)?>(null) }
    val readKey = page?.takeIf { it.startsWith("read:") }?.removePrefix("read:")
    val reading = readKey?.let { reads[it] }
    val current = page?.let { subPages[it] } ?: sections[cat]
    val firstKey = if (reading != null) "t:0" else current.rows.firstOrNull()?.key
    // Opening What's new clears the dot on the weather pill and the Settings button.
    LaunchedEffect(readKey) { if (readKey == "a_new") vm.markWhatsNewSeen() }
    LaunchedEffect(focusTo) {
        val k = focusTo ?: return@LaunchedEffect
        delay(80)
        runCatching { (if (k.startsWith("tile:")) tileFocus[k.removePrefix("tile:").toInt()] else fr(k)).requestFocus() }
        focusTo = null
    }

    GlassPanel(
        title = "Settings",
        icon = Icons.Rounded.Settings,
        alpha = alpha,
        accent = current.color,
        width = 680.dp,
        first = tileFocus[startCat],
        detail = when {
            reading != null -> "About › " + reading.first
            page != null -> sections[cat].label + " › " + current.label
            else -> sections[cat].label
        },
        onBack = {
            when {
                listening -> listening = false
                editKey != null -> { restore?.invoke(); editKey = null; restore = null }
                page != null -> { focusTo = readKey ?: page; page = null; note = null }
                inRows -> focusTo = "tile:$cat"
                else -> onClose()
            }
        },
    ) {
        // The sections across the top; Down goes into the selected one's settings.
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            sections.forEachIndexed { i, k ->
                SectionTile(
                    k, selected = i == cat, dimmed = editKey != null,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(tileFocus[i])
                        .onFocusChanged {
                            if (!it.isFocused || (!settled && i != startCat)) return@onFocusChanged
                            // Opening a page removes the row that had focus, and Android parks focus on
                            // the first tile until the page's first row is ready: that isn't a choice.
                            if (focusTo != null && !focusTo!!.startsWith("tile:")) return@onFocusChanged
                            settled = true
                            if (cat != i || page != null) { cat = i; page = null }
                            note = null
                        }
                        .onPreviewKeyEvent { e ->
                            if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionDown && firstKey != null) {
                                focusTo = firstKey; true
                            } else false
                        },
                    onClick = { focusTo = firstKey },
                )
            }
        }
        // Up from the top settings goes back to this section's tile, not whichever tile is above.
        // Inside a page (Seasonal touches, Remote buttons, About's reading pages) Up stops at the top:
        // only Back leaves a page.
        val upToTile = Modifier.onPreviewKeyEvent { e ->
            if (editKey == null && e.type == KeyEventType.KeyDown && e.key == Key.DirectionUp) {
                if (page == null) focusTo = "tile:$cat"
                true
            } else false
        }
        Column(Modifier.padding(top = 10.dp).fillMaxWidth().onFocusChanged { inRows = it.hasFocus }) {
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)) {
                Text(reading?.first ?: current.label, fontFamily = DisplayFont, fontWeight = FontWeight.Light, fontSize = 17.sp)
                Text(
                    if (reading != null) (if (readKey == "a_new") "Joins All features 14 days after the update" else "") else current.blurb,
                    color = LocalLauncherColors.current.subtext, fontSize = 10.sp, maxLines = 1, modifier = Modifier.padding(start = 8.dp, bottom = 2.dp),
                )
            }
            if (reading != null) {
                Reader(reading.second, current.color, fr("t:0"), upToTile)
            } else {
                val helperFor = when (current.label) {
                    "Remote buttons" -> "The Settings, Input and Menu buttons, and app buttons inside other apps,"
                    "Quick Settings" -> "Display and Sound, Accounts and Power (Restart, Shut Down)"
                    "Screensaver" -> "Sleep After"
                    else -> null
                }
                helperFor?.let { Column(upToTile) { HelperNotice(it) } }
                Column(Modifier.heightIn(max = 196.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (current === sections[AboutSection]) AboutHeader(versionName)
                    // Two settings a line; Power's buttons get a line of their own.
                    val lines = mutableListOf<MutableList<SRow>>()
                    current.rows.forEach { r ->
                        val wide = (r as? StepRow)?.confirm != null
                        if (wide || lines.isEmpty() || lines.last().size == 2 || (lines.last().first() as? StepRow)?.confirm != null) lines += mutableListOf(r) else lines.last() += r
                    }
                    lines.forEachIndexed { n, line ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            line.forEach { r ->
                                SettingRow(
                                    r, current, Modifier.weight(1f).focusRequester(fr(r.key)).then(if (n == 0 && (helperFor == null || helper == HelperState.RUNNING)) upToTile else Modifier),
                                    editing = editKey == r.key,
                                    dimmed = editKey != null && editKey != r.key,
                                    startEdit = { undo -> editKey = r.key; restore = undo },
                                    endEdit = { editKey = null; restore = null },
                                )
                            }
                            if (line.size == 1 && (line[0] as? StepRow)?.confirm == null) Spacer(Modifier.weight(1f))
                        }
                    }
                    note?.let {
                        Text(
                            it, fontSize = 11.sp, color = LocalLauncherColors.current.text.copy(alpha = 0.88f),
                            modifier = Modifier.padding(top = 4.dp).fillMaxWidth().clip(RowShape).background(Color.White.copy(alpha = 0.07f)).padding(10.dp),
                        )
                    }
                }
            }
        }
        Text(
            when {
                editKey != null -> "◀ ▶ change · OK keeps it · Back cancels"
                reading != null -> "▲ ▼ choose · Back to About"
                !inRows -> "◀ ▶ sections · ▼ into the settings · Back closes"
                page != null -> "▲ ▼ ◀ ▶ move · OK changes or opens · Back to ${sections[cat].label}"
                else -> "▲ ▼ ◀ ▶ move · OK changes or opens · Back to the sections"
            },
            fontSize = 9.sp, color = LocalLauncherColors.current.subtext.copy(alpha = 0.75f), modifier = Modifier.padding(top = 9.dp),
        )
    }
}

/** A section across the top of Settings: its icon in its colour, its name and what's in it. */
@Composable
private fun SectionTile(k: Category, selected: Boolean, dimmed: Boolean, modifier: Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shown by animateFloatAsState(if (dimmed && !selected) 0.35f else 1f, tween(200), label = "dim")
    Surface(
        onClick = onClick,
        modifier = modifier.height(40.dp).graphicsLayer { alpha = shown }.onFocusChanged { focused = it.isFocused },
        shape = ClickableSurfaceDefaults.shape(RowShape),
        colors = ClickableSurfaceDefaults.colors(containerColor = Color.Transparent, contentColor = Color.White, focusedContainerColor = Color.Transparent, focusedContentColor = Color.White),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
    ) {
        Row(
            Modifier
                .fillMaxSize()
                .background(if (selected) k.color.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f), RowShape)
                .border(1.5.dp, if (focused) Color.White.copy(alpha = 0.9f) else if (selected) k.color.copy(alpha = 0.6f) else Color.Transparent, RowShape)
                .padding(horizontal = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(22.dp).clip(CircleShape).background(Brush.linearGradient(listOf(k.color, k.tint))), contentAlignment = Alignment.Center) {
                Icon(k.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
            }
            Column(Modifier.padding(start = 7.dp)) {
                Text(k.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(k.blurb, fontSize = 8.sp, color = LocalLauncherColors.current.subtext, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** About's header: the Hew7 logo, name and version. */
@Composable
private fun AboutHeader(version: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 2.dp, bottom = 4.dp)) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(androidx.compose.ui.res.colorResource(R.color.icon_bg))) {
            Image(androidx.compose.ui.res.painterResource(R.drawable.ic_hew7_fg), contentDescription = null, modifier = Modifier.fillMaxSize())
        }
        Column(Modifier.padding(start = 10.dp)) {
            Text("Hew7", fontFamily = DisplayFont, fontWeight = FontWeight.Light, fontSize = 20.sp)
            Text("Version $version", fontSize = 10.sp, color = LocalLauncherColors.current.subtext)
        }
    }
}

/** A reading page in About: topics down the left, the one you're on to the right. */
@Composable
private fun Reader(items: List<WhatsNew.Item>, color: Color, first: FocusRequester, topUp: Modifier) {
    var at by remember(items) { mutableIntStateOf(0) }
    val item = items.getOrNull(at) ?: return
    Row(Modifier.height(196.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(Modifier.width(190.dp).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            items.forEachIndexed { i, it ->
                TopicItem(
                    it.name, selected = i == at, color,
                    Modifier.then(if (i == 0) Modifier.focusRequester(first).then(topUp) else Modifier).onFocusChanged { f -> if (f.isFocused) at = i },
                ) {}
            }
        }
        Column(Modifier.weight(1f).padding(top = 2.dp)) {
            Text(item.name, fontFamily = DisplayFont, fontWeight = FontWeight.Light, fontSize = 18.sp)
            Text(item.text, fontSize = 11.5.sp, lineHeight = 17.sp, color = LocalLauncherColors.current.text.copy(alpha = 0.88f), modifier = Modifier.padding(top = 6.dp))
            item.how?.let { Text(it, fontSize = 10.5.sp, lineHeight = 15.sp, color = LocalLauncherColors.current.subtext, modifier = Modifier.padding(top = 10.dp)) }
        }
    }
}

@Composable
private fun TopicItem(name: String, selected: Boolean, color: Color, modifier: Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(30.dp).onFocusChanged { focused = it.isFocused },
        shape = ClickableSurfaceDefaults.shape(RowShape),
        colors = ClickableSurfaceDefaults.colors(containerColor = Color.Transparent, contentColor = Color.White, focusedContainerColor = Color.Transparent, focusedContentColor = Color.White),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(if (selected) color.copy(alpha = 0.18f) else Color.Transparent, RowShape)
                .border(1.5.dp, if (focused) Color.White.copy(alpha = 0.85f) else Color.Transparent, RowShape)
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.CenterStart,
        ) { Text(name, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}

/**
 * One setting: icon tile, name, and its control (◀ value ▶, a slider, or an Open link). Moving onto
 * a row never changes it: OK starts changing it ([editing]), Left and Right then step the value, OK
 * keeps it and Back (in the panel) cancels.
 */
@Composable
private fun SettingRow(
    r: SRow,
    k: Category,
    modifier: Modifier,
    editing: Boolean,
    dimmed: Boolean,
    startEdit: (undo: () -> Unit) -> Unit,
    endEdit: () -> Unit,
) {
    val c = LocalLauncherColors.current
    var focused by remember { mutableStateOf(false) }
    // Power keeps its own choice until OK.
    var powerPick by remember { mutableIntStateOf(0) }
    val step = r as? StepRow
    val index = if (step?.confirm != null) powerPick else step?.index ?: 0
    val shown by animateFloatAsState(if (dimmed) 0.35f else 1f, tween(200), label = "dim")
    Surface(
        onClick = {
            when (r) {
                is LinkRow -> r.onOpen()
                is StepRow -> when {
                    r.confirm != null -> r.confirm.invoke(powerPick)
                    editing -> endEdit()
                    else -> { val was = r.index; startEdit { r.onPick(was) } }
                }
                is SlideRow -> if (editing) endEdit() else { val was = r.value; startEdit { r.onChange(was) } }
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .graphicsLayer { alpha = shown }
            // Losing focus keeps whatever was chosen.
            .onFocusChanged { focused = it.isFocused; if (!it.isFocused && editing) endEdit() }
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                // While changing, Up and Down stay on this row.
                if (editing && (e.key == Key.DirectionUp || e.key == Key.DirectionDown)) return@onPreviewKeyEvent true
                val d = when (e.key) {
                    Key.DirectionLeft -> -1
                    Key.DirectionRight -> 1
                    else -> return@onPreviewKeyEvent false
                }
                // Not changing: Left and Right move between the two columns (and back to the sections).
                if (!editing && step?.confirm == null) return@onPreviewKeyEvent false
                when (r) {
                    is StepRow -> {
                        val n = r.options.size
                        if (r.confirm != null) {
                            // Buttons: no wrapping; Left on the first goes back to the categories.
                            val next = powerPick + d
                            if (next < 0) return@onPreviewKeyEvent false
                            powerPick = next.coerceAtMost(n - 1)
                        } else {
                            r.onPick((r.index + d + n) % n)
                        }
                        true
                    }
                    is SlideRow -> {
                        val span = r.range.endInclusive - r.range.start
                        val f = ((r.value - r.range.start) / span).coerceIn(0f, 1f)
                        val next = ((f + d * 0.05f) * 20).roundToInt().coerceIn(0, 20) / 20f
                        r.onChange(r.range.start + next * span)
                        true
                    }
                    // Left from a link goes back to the categories (normal focus); Right does nothing.
                    is LinkRow -> d > 0
                }
            },
        shape = ClickableSurfaceDefaults.shape(RowShape),
        colors = ClickableSurfaceDefaults.colors(containerColor = Color.Transparent, contentColor = c.text, focusedContainerColor = Color.Transparent, focusedContentColor = c.text),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
    ) {
        Row(
            Modifier
                .fillMaxSize()
                .background(
                    if (focused) Brush.horizontalGradient(listOf(k.color.copy(alpha = 0.24f), Color.White.copy(alpha = 0.07f))) else Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.035f), Color.White.copy(alpha = 0.035f))),
                    RowShape,
                )
                .border(if (editing) 2.dp else 1.5.dp, if (editing) k.color else if (focused) Color.White.copy(alpha = 0.85f) else Color.Transparent, RowShape)
                .padding(start = 6.dp, end = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(24.dp).clip(RoundedCornerShape(7.dp)).background(Brush.linearGradient(listOf(k.color, k.tint))),
                contentAlignment = Alignment.Center,
            ) { Icon(r.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp)) }
            Text(r.name, fontFamily = DisplayFont, fontWeight = FontWeight.Medium, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 9.dp).weight(1f))
            when (r) {
                is StepRow -> if (r.confirm != null) {
                    ActionButtons(r.options, r.buttonIcons, r.buttonRects, index, focused, k.color)
                } else {
                    // The arrows light up only while changing, so they read as "you can step now".
                    Stepper(r.options[index], index, r.options.size, r.faces?.getOrNull(index), editing, k.color)
                }
                is SlideRow -> Slider(r, editing, k.color)
                is LinkRow -> Row(
                    Modifier.then(r.rect?.let { Modifier.onScreen(it) } ?: Modifier).height(24.dp).clip(CircleShape).border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape).background(Color.White.copy(alpha = 0.05f)).padding(start = 10.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(r.value, fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

/** Separate buttons (Power): the highlighted one fills with the category colour; OK runs it. */
@Composable
private fun ActionButtons(labels: List<String>, icons: List<ImageVector>?, rects: List<ScreenRect>?, index: Int, focused: Boolean, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        labels.forEachIndexed { i, label ->
            val on = focused && i == index
            val fill by animateColorAsState(if (on) color else Color.White.copy(alpha = 0.06f), tween(180), label = "btn")
            Row(
                Modifier
                    .then(rects?.getOrNull(i)?.let { Modifier.onScreen(it) } ?: Modifier)
                    .height(24.dp)
                    .clip(CircleShape)
                    .background(fill)
                    .border(1.dp, if (on) Color.White.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.25f), CircleShape)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                icons?.getOrNull(i)?.let { Icon(it, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp).padding(end = 1.dp)) }
                Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = Color.White, modifier = Modifier.padding(start = 5.dp))
            }
        }
    }
}

/** ◀ value ▶ in a small dark capsule, with dots for where you are among the options. */
@Composable
private fun Stepper(value: String, index: Int, count: Int, face: FontFamily?, focused: Boolean, color: Color) {
    val arrow = if (focused) color else Color.White.copy(alpha = 0.08f)
    Row(
        Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.2f)).border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape).padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(20.dp).clip(CircleShape).background(arrow), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
        }
        Column(Modifier.width(112.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = face, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (count <= 13) {
                Row(Modifier.padding(top = 2.dp).height(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(count) { j ->
                        Box(Modifier.width(if (j == index) 10.dp else 3.dp).fillMaxHeight().clip(CircleShape).background(Color.White.copy(alpha = if (j == index) 0.95f else 0.35f)))
                    }
                }
            } else {
                Text("${index + 1} / $count", fontSize = 8.sp, color = Color.White.copy(alpha = 0.6f))
            }
        }
        Box(Modifier.size(20.dp).clip(CircleShape).background(arrow), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun Slider(r: SlideRow, focused: Boolean, color: Color) {
    val f = ((r.value - r.range.start) / (r.range.endInclusive - r.range.start)).coerceIn(0f, 1f)
    val shown by animateFloatAsState(f, tween(200), label = "slider")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("−", fontSize = 14.sp, color = if (focused) color else Color.White.copy(alpha = 0.5f))
        Column(Modifier.width(118.dp).padding(horizontal = 6.dp)) {
            Row {
                Text(r.lo, fontSize = 8.sp, color = Color.White.copy(alpha = 0.7f))
                Spacer(Modifier.weight(1f))
                Text("${(f * 100).roundToInt()}%", fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Text(r.hi, fontSize = 8.sp, color = Color.White.copy(alpha = 0.7f))
            }
            Box(Modifier.padding(top = 3.dp).fillMaxWidth().height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(shown).background(color))
            }
        }
        Text("+", fontSize = 14.sp, color = if (focused) color else Color.White.copy(alpha = 0.5f))
    }
}

// ---------- Machine Room ----------

/**
 * Machine Room: four live gauges (CPU, Memory, Storage, Network) and the running apps right under
 * them. It opens on the first running app, so closing one is a single OK.
 */
@Composable
fun GlassMachineRoomPanel(vm: HomeViewModel, alpha: Float, onClose: () -> Unit) {
    val context = LocalContext.current
    val apps by vm.apps.collectAsStateWithLifecycle()
    val stats = remember { SystemStats(context) }
    var snap by remember { mutableStateOf<SystemSnapshot?>(null) }
    var running by remember { mutableStateOf<List<RunningApp>?>(null) }
    val helperOn = rememberHelperState() == HelperState.RUNNING
    val first = remember { FocusRequester() }
    val anchor = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        while (true) {
            snap = withContext(Dispatchers.IO) { stats.read() }
            delay(1_000)
        }
    }
    LaunchedEffect(apps) {
        while (true) {
            // Keep each app where it was: re-sorting by memory moved a different app under the
            // highlight between refreshes, so OK closed the wrong app. New apps go at the end.
            val shown = running?.map { it.app.pkg }.orEmpty()
            running = RunningApps.read(context, apps)?.sortedBy { shown.indexOf(it.app.pkg).let { i -> if (i < 0) Int.MAX_VALUE else i } }
            delay(5_000)
        }
    }
    val closeAllRect = remember { ScreenRect() }
    fun close(pkgs: List<String>, at: CloseHelperService.Anchor?) {
        val helper = CloseHelperService.instance
        if (helperOn && helper != null) {
            vm.runningBeforeClose = running
            helper.close(pkgs, at)
        } else {
            context.explainHelper()
            if (pkgs.size == 1) context.startFirst(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${pkgs[0]}")))
        }
    }

    val s = snap
    val r = running
    GlassPanel(
        title = "Machine Room",
        icon = Icons.Rounded.Memory,
        alpha = alpha,
        accent = Color(0xFF8AB4F8),
        width = 680.dp,
        first = if (r.isNullOrEmpty()) anchor else first,
        focusKey = r?.isNotEmpty() == true,
        detail = s?.let { "${it.model} · Android ${it.android.removePrefix("Android ")} · up ${duration(it.uptimeMillis)}" },
        onBack = onClose,
    ) {
        Box(Modifier.size(1.dp).focusRequester(anchor).focusable())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val cpu = s?.cpu?.usagePercent
            Gauge("CPU", cpu?.let { "$it%" } ?: "${s?.cpu?.cores ?: "–"} cores", s?.cpu?.currentMhz?.let { "%.1f GHz".format(Locale.US, it / 1000f) } ?: "", (cpu ?: 0) / 100f, Color(0xFF8AB4F8), Modifier.weight(1f))
            Gauge("Memory", s?.let { gb(it.ramUsed) } ?: "–", s?.let { "of ${gb(it.ramTotal)}" } ?: "", s?.let { it.ramUsed.toFloat() / it.ramTotal } ?: 0f, Color(0xFFF5B14A), Modifier.weight(1f))
            Gauge("Storage", s?.let { gb(it.storageUsed) } ?: "–", s?.let { "of ${gb(it.storageTotal)}" } ?: "", s?.let { it.storageUsed.toFloat() / it.storageTotal } ?: 0f, Color(0xFF7FD1AE), Modifier.weight(1f))
            val n = s?.network
            Gauge(
                "Network", n?.let { speed(it.downBytesPerSec) } ?: "–",
                n?.let { "↑ ${speed(it.upBytesPerSec)}" + (it.signalPercent?.let { p -> " · ${it.type} $p%" } ?: "") } ?: "",
                ((n?.downBytesPerSec ?: 0L) / 3_000_000f).coerceIn(0f, 1f), Color(0xFFC58AF9), Modifier.weight(1f),
            )
        }
        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)) {
            Text("RUNNING APPS", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, color = LocalLauncherColors.current.subtext)
            if (!r.isNullOrEmpty()) Text("${r.size} apps · ${mb(r.sumOf { it.bytes })}", fontSize = 10.sp, color = LocalLauncherColors.current.subtext, modifier = Modifier.padding(start = 8.dp))
        }
        HelperNotice("Closing apps and Close All Apps")
        when {
            r == null -> Text(
                if (RunningApps.hasPermission(context)) "Reading…" else "Hew7 needs the memory permission (granted over ADB) to list running apps.",
                fontSize = 11.sp, color = LocalLauncherColors.current.subtext,
            )
            r.isEmpty() -> Text("No apps are running. Everything's closed.", fontSize = 11.sp, color = LocalLauncherColors.current.subtext)
            else -> {
                val biggest = r.maxOf { it.bytes }.coerceAtLeast(1)
                Column(Modifier.heightIn(max = 150.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    r.chunked(2).forEachIndexed { row, pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEachIndexed { i, app ->
                                AppRunningRow(
                                    app, biggest, { at -> close(listOf(app.app.pkg), at) },
                                    Modifier.weight(1f).then(if (row == 0 && i == 0) Modifier.focusRequester(first) else Modifier),
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                // The panel's scrolling area clips: no grow-on-focus, and room under the focus ring.
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 9.dp, bottom = 3.dp)) {
                    Surface(
                        onClick = { close(r.map { it.app.pkg }, closeAllRect.anchor(round = false, fill = Color.White, ink = Color(0xFF0B1624), stroke = Color(0xFF8AB4F8), label = true)) },
                        modifier = Modifier.onScreen(closeAllRect).height(30.dp),
                        shape = ClickableSurfaceDefaults.shape(CircleShape),
                        colors = ClickableSurfaceDefaults.colors(containerColor = Color(0xFFF5F5F7), contentColor = Color(0xFF0B1624), focusedContainerColor = Color.White, focusedContentColor = Color(0xFF0B1624)),
                        border = ClickableSurfaceDefaults.border(focusedBorder = androidx.tv.material3.Border(androidx.compose.foundation.BorderStroke(2.dp, Color(0xFF8AB4F8)), shape = CircleShape)),
                        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
                    ) {
                        Row(Modifier.fillMaxHeight().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.RocketLaunch, contentDescription = null, tint = Color(0xFF0B1624), modifier = Modifier.size(14.dp))
                            Text("Close all apps", color = Color(0xFF0B1624), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                    Text("OK on an app closes it", fontSize = 9.sp, color = LocalLauncherColors.current.subtext, modifier = Modifier.padding(start = 10.dp))
                }
            }
        }
    }
}

/** A gauge card: a ring filled to [fraction], with a label, a big figure and a small one. */
@Composable
private fun Gauge(label: String, big: String, small: String, fraction: Float, color: Color, modifier: Modifier) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(800), label = "gauge")
    Row(
        modifier.clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.06f)).padding(horizontal = 9.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(40.dp)) {
            val w = 4.5.dp.toPx()
            val inset = w / 2
            val arcSize = androidx.compose.ui.geometry.Size(size.width - w, size.height - w)
            drawArc(Color.White.copy(alpha = 0.14f), 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(w))
            drawArc(color, -90f, 360f * f, false, Offset(inset, inset), arcSize, style = Stroke(w, cap = StrokeCap.Round))
        }
        Column(Modifier.padding(start = 8.dp)) {
            Text(label.uppercase(), fontSize = 8.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, color = Color.White.copy(alpha = 0.72f))
            Text(big, fontFamily = DisplayFont, fontWeight = FontWeight.Light, fontSize = 16.sp, maxLines = 1)
            Text(small, fontSize = 8.sp, color = Color.White.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AppRunningRow(app: RunningApp, biggest: Long, onClose: (CloseHelperService.Anchor?) -> Unit, modifier: Modifier) {
    var focused by remember { mutableStateOf(false) }
    val xRect = remember { ScreenRect() }
    Surface(
        onClick = { onClose(xRect.anchor(round = true, fill = Color(0xFF323A4A), ink = Color(0xFF8AB4F8))) },
        modifier = modifier.height(42.dp).onFocusChanged { focused = it.isFocused },
        shape = ClickableSurfaceDefaults.shape(RowShape),
        colors = ClickableSurfaceDefaults.colors(containerColor = Color.Transparent, contentColor = Color.White, focusedContainerColor = Color.Transparent, focusedContentColor = Color.White),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
    ) {
        Row(
            Modifier
                .fillMaxSize()
                .background(if (focused) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f), RowShape)
                .border(1.5.dp, if (focused) Color.White.copy(alpha = 0.9f) else Color.Transparent, RowShape)
                .padding(horizontal = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(app.app.icon, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)))
            Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                Row {
                    Text(app.app.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(mb(app.bytes), fontSize = 10.sp, color = Color.White.copy(alpha = 0.75f), modifier = Modifier.padding(start = 6.dp))
                }
                Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f))) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(app.bytes.toFloat() / biggest).background(Color(0xFF8AB4F8)))
                }
            }
            Box(Modifier.onScreen(xRect).size(24.dp).clip(CircleShape).background(if (focused) Color.White.copy(alpha = 0.22f) else Color.Transparent), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, contentDescription = "Close ${app.app.label}", tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
    }
}
