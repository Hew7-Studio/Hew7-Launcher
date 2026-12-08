package dev.hew7.launcher.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.os.SystemClock
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import org.json.JSONObject
import kotlin.math.roundToInt
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import dev.hew7.launcher.data.Festival
import dev.hew7.launcher.data.Season
import dev.hew7.launcher.data.Sky
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// Seasonal touches, drawn to look real: things fall with weight and drag, turn in 3D, lean with
// a gusty wind and, when nobody is using the TV, come to rest on the dock, the weather pill and
// the screensaver's clock and glass. A button press shakes them off, a strong gust sweeps them
// away, and the weather pill shivers itself clear if they start to cover it.

/** The season's tint over the wallpaper: barely there, it just warms or cools the picture. */
fun seasonTint(season: Season): Color = when (season) {
    Season.SPRING -> Color(0x14A0DCAA)
    Season.SUMMER -> Color(0x1AFFBA6E)
    Season.AUTUMN -> Color(0x1CE68C3C)
    Season.WINTER -> Color(0x1C96BEFF)
}

// ---------- where things can land ----------

/** Surfaces on the home screen (dock tiles, the weather pill), and when someone last pressed a button. */
object SettleSurfaces {
    val home = ConcurrentHashMap<String, Rect>()
    @Volatile var lastInput = 0L
    /** Where the weather pill's temperature and words are: it only shivers when these get covered. */
    @Volatile var pillInfo: Rect? = null
    /** Set to the time the weather pill should shiver (shaking off what landed on it). */
    val pillShake = mutableLongStateOf(0L)
    /** Set to the time the weather pill was selected (its little resident reacts). */
    val pillPoke = mutableLongStateOf(0L)
}

/** Lets seasonal bits land on this (by its on-screen bounds). */
@Composable
fun Modifier.settleSurface(key: String): Modifier {
    DisposableEffect(key) { onDispose { SettleSurfaces.home.remove(key) } }
    return onGloballyPositioned { c -> if (c.isAttached) SettleSurfaces.home[key] = c.boundsInRoot() }
}

/**
 * Effects rendered in 3D in Blender (tools/miniatures/fx.py): leaves and petals tumbling through a
 * full turn, and the glass bulbs of the Christmas lights. Missing assets fall back to drawn shapes.
 */
object Fx {
    class Strip(val image: ImageBitmap, val frames: Int, val size: Int)

    @Volatile var strips: Map<String, Strip> = emptyMap()
        private set

    @Synchronized
    fun load(context: Context) {
        if (strips.isNotEmpty()) return
        strips = runCatching {
            val am = context.assets
            val j = JSONObject(am.open("fx/meta.json").bufferedReader().use { it.readText() })
            j.keys().asSequence().associateWith { k ->
                val c = j.getJSONObject(k)
                val img = am.open("fx/$k.webp").use { BitmapFactory.decodeStream(it) }.asImageBitmap()
                Strip(img, c.getInt("frames"), c.getInt("size"))
            }
        }.getOrDefault(emptyMap())
    }
}

private val LeafFx = listOf(
    "leaf_maple_red", "leaf_orange", "leaf_oak", "leaf_birch", "leaf_maple_orange", "leaf_red", "leaf_curl", "leaf_gold", "leaf_brown",
)
private val PetalFx = listOf("petal_pink", "petal_white", "petal_pink")

/**
 * Draws a rendered leaf or petal turning in 3D: the frame follows its flip, the picture is turned
 * to its spin. [s] is half its length, as for the drawn shapes. Returns false if not available.
 */
private fun DrawScope.fxBlade(p: Offset, s: Float, rot: Float, flip: Float, name: String, alpha: Float, muted: Boolean = false): Boolean {
    val st = Fx.strips[name] ?: return false
    val turn = ((flip / (2 * PI.toFloat())) % 1f + 1f) % 1f
    val f = (turn * st.frames).toInt().coerceIn(0, st.frames - 1)
    val d = (s * 2.25f).roundToInt().coerceAtLeast(2)
    rotate(rot, p) {
        drawImage(
            st.image, IntOffset(f * st.size, 0), IntSize(st.size, st.size),
            IntOffset((p.x - d / 2f).roundToInt(), (p.y - d / 2f).roundToInt()), IntSize(d, d),
            alpha = alpha.coerceIn(0f, 1f), filterQuality = FilterQuality.Low, colorFilter = if (muted) Muted else null,
        )
    }
    return true
}

/** Leaves blend into the picture rather than glow over it: colours softened and slightly darker. */
private val Muted = androidx.compose.ui.graphics.ColorFilter.colorMatrix(
    androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(0.6f) }.also { m ->
        m.timesAssign(androidx.compose.ui.graphics.ColorMatrix(floatArrayOf(
            0.85f, 0f, 0f, 0f, 0f, 0f, 0.85f, 0f, 0f, 0f, 0f, 0f, 0.85f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)))
    },
)

/** A spot on a surface: its key and the spot in that surface's own terms. */
class Landing(val key: String, val rx: Float, val ry: Float)

/** Where falling things can land, and where a landed thing is now (surfaces move: the dock scrolls, the screensaver drifts). */
interface SettleTarget {
    fun land(x: Float, y0: Float, y1: Float): Landing?
    fun where(l: Landing): Offset?
    /** True while things may come to rest (nobody has pressed a button for a while). */
    fun idle(): Boolean
    /** Time of the last button press; a newer one shakes everything off. */
    fun lastInput(): Long
}

/** Home screen: the dock tiles and the weather pill, after two minutes with no button pressed. */
object HomeTarget : SettleTarget {
    private const val IDLE_MS = 120_000L
    override fun land(x: Float, y0: Float, y1: Float): Landing? {
        for ((k, r) in SettleSurfaces.home) {
            if (x > r.left + 4 && x < r.right - 4 && y0 < r.top && y1 >= r.top) return Landing(k, x - r.left, 0f)
        }
        return null
    }
    override fun where(l: Landing): Offset? = SettleSurfaces.home[l.key]?.let { r -> if (l.rx <= r.width) Offset(r.left + l.rx, r.top) else null }
    override fun idle() = SystemClock.uptimeMillis() - SettleSurfaces.lastInput > IDLE_MS
    override fun lastInput() = SettleSurfaces.lastInput
}

/** Screensaver: the exact top edges of the clock, text and glass shapes, which drift slowly. */
object SaverTarget : SettleTarget {
    override fun land(x: Float, y0: Float, y1: Float): Landing? {
        val off = SceneSurfaces.off
        val col = (x - off.x).toInt()
        val c = SceneSurfaces.tops.getOrNull(col) ?: return null
        for (t in c) if (t > y0 - off.y && t <= y1 - off.y) return Landing("s", col.toFloat(), t.toFloat())
        return null
    }
    override fun where(l: Landing): Offset? {
        val c = SceneSurfaces.tops.getOrNull(l.rx.toInt()) ?: return null
        if (l.ry.toInt() !in c) return null // the minute changed: that edge is gone
        val off = SceneSurfaces.off
        return Offset(l.rx + off.x, l.ry + off.y)
    }
    override fun idle() = true // the screensaver only starts once the TV is idle
    override fun lastInput() = 0L
}

/** Nowhere to land (previews). */
private object NoTarget : SettleTarget {
    override fun land(x: Float, y0: Float, y1: Float): Landing? = null
    override fun where(l: Landing): Offset? = null
    override fun idle() = false
    override fun lastInput() = 0L
}

// ---------- shared drawing pieces, built once ----------

/** A repeatable pseudo-random number in 0..1 for [i] and stream [k]. */
private fun rnd(i: Int, k: Int): Float {
    val x = sin((i * 12.9898 + k * 78.233)) * 43758.5453
    return (x - Math.floor(x)).toFloat()
}

private fun lerp(a: Color, b: Color, k: Float) = Color(
    a.red + (b.red - a.red) * k, a.green + (b.green - a.green) * k, a.blue + (b.blue - a.blue) * k, a.alpha + (b.alpha - a.alpha) * k,
)

private fun lerpWhite(c: Color, k: Float) = lerp(c, Color.White.copy(alpha = c.alpha), k)

/** A soft round glow at unit size: scale it into place, tint it by drawing with alpha. */
internal fun glow(c: Color, mid: Float = 0.3f, midAlpha: Float = 0.35f) =
    Brush.radialGradient(0f to c, mid to c.copy(alpha = c.alpha * midAlpha), 1f to Color.Transparent, center = Offset.Zero, radius = 1f)

private val SoftDisc = glow(Color.White.copy(alpha = 0.9f), 0.35f, 0.6f)
private val SmokeDisc = glow(Color(0x33C8C8D0), 0.5f, 0.6f)

internal fun DrawScope.blob(brush: Brush, c: Offset, r: Float, alpha: Float = 1f, sx: Float = 1f) {
    if (r <= 0f || alpha <= 0f) return
    translate(c.x, c.y) { scale(r * sx, r, Offset.Zero) { drawCircle(brush, 1f, Offset.Zero, alpha = alpha.coerceIn(0f, 1f)) } }
}

/** A slow, uneven wind shared by everything: gusts build and fade, now and then strong. */
internal fun wind(t: Float) = 0.55f * sin(t * 0.11f) + 0.3f * sin(t * 0.037f + 1.3f) + 0.25f * sin(t * 0.23f + 0.5f) * max(0f, sin(t * 0.05f))

// A leaf at unit size (tip at +x): an outline with a slight point and a stem, and its veins.
private val LeafShape = Path().apply {
    moveTo(-1f, 0f)
    cubicTo(-0.6f, -0.62f, 0.45f, -0.55f, 1f, 0f)
    cubicTo(0.45f, 0.55f, -0.6f, 0.62f, -1f, 0f)
    close()
}
private val LeafVeins = Path().apply {
    moveTo(-1.25f, 0f); lineTo(0.95f, 0f)
    for (k in listOf(-0.55f, -0.15f, 0.25f)) {
        moveTo(k, 0f); lineTo(k + 0.32f, -0.34f)
        moveTo(k, 0f); lineTo(k + 0.32f, 0.34f)
    }
}
// A cherry blossom petal at unit size: rounded, with the little notch at its outer end.
private val PetalShape = Path().apply {
    moveTo(-1f, 0f)
    cubicTo(-0.7f, -0.7f, 0.55f, -0.75f, 0.95f, -0.25f)
    lineTo(0.72f, 0f)
    lineTo(0.95f, 0.25f)
    cubicTo(0.55f, 0.75f, -0.7f, 0.7f, -1f, 0f)
    close()
}

private val LeafColours = listOf(Color(0xFFD9822B), Color(0xFFB8462A), Color(0xFFE3A33A), Color(0xFF8F3A22), Color(0xFFC9A13B))
private val PetalColours = listOf(Color(0xFFF7C6D6), Color(0xFFF4B2C8), Color(0xFFFBDDE7))
private val PowderColours = listOf(Color(0xFFFF3FA0), Color(0xFFFFD23F), Color(0xFF3FD17A), Color(0xFF3FA2FF), Color(0xFFA35BFF), Color(0xFFFF7A33))
private val PowderGlows = PowderColours.map { glow(it.copy(alpha = 0.55f), 0.4f, 0.5f) }

// ---------- the frame loop ----------

/** Steps [step] about 30 times a second while [running], with the seconds since the last step; returns a tick to read in draw. */
@Composable
internal fun frames(running: Boolean, step: (Float) -> Unit): Long {
    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = -1L
        while (true) withFrameNanos { n ->
            if (last < 0) last = n
            val d = (n - last) / 1e9f
            if (d >= 0.032f) {
                last = n
                step(d.coerceAtMost(0.1f))
                tick++
            }
        }
    }
    return tick
}

// ---------- falling things that can land ----------

enum class FallKind { SNOW, LEAF, PETAL, POWDER }

/**
 * Snow, leaves, petals or coloured powder, falling in depth (far, middle, near the lens). Only the
 * middle layer lands. Landed snow builds small caps; leaves and petals lie where they fell.
 */
private class FallSim(private val kind: FallKind, private val target: SettleTarget) {
    private val rand = Random(7)
    private var w = 0f
    private var h = 0f
    private var u = 1f
    var t = 0f

    // Falling particles (fixed pool).
    private val far = if (kind == FallKind.SNOW) 70 else 0
    private val mid = when (kind) { FallKind.SNOW -> 70; FallKind.LEAF -> 9; FallKind.PETAL -> 11; FallKind.POWDER -> 32 }
    private val near = when (kind) { FallKind.SNOW -> 7; FallKind.LEAF -> 2; FallKind.PETAL -> 2; FallKind.POWDER -> 0 }
    private val n = far + mid + near
    private val x = FloatArray(n); private val y = FloatArray(n)
    private val vx = FloatArray(n); private val vy = FloatArray(n)
    private val rot = FloatArray(n); private val spin = FloatArray(n)
    private val flip = FloatArray(n); private val flipV = FloatArray(n)
    private val phase = FloatArray(n); private val sz = FloatArray(n)
    private val col = IntArray(n)
    private var seeded = false

    private fun depth(i: Int) = if (i < far) 0 else if (i < far + mid) 1 else 2

    // Resting things.
    private class Rest(val at: Landing, val col: Int, val size: Float, val rot: Float, var age: Float)
    private val rests = ArrayList<Rest>()
    // Snow caps: (surface key, bin, edge) -> height.
    private class Cap(val at: Landing, var height: Float)
    private val caps = HashMap<String, Cap>()
    // Things knocked loose: x, y, vx, vy, rot, spin, size, col, life, kind(0 piece, 1 puff)
    private val loose = ArrayList<FloatArray>()
    private var seenInput = 0L
    private var pillTop = 0f

    private fun seed(i: Int, anywhere: Boolean) {
        val d = depth(i)
        x[i] = rand.nextFloat() * w
        y[i] = if (anywhere) rand.nextFloat() * h else -20f * u - rand.nextFloat() * h * 0.3f
        val fall = when (kind) {
            FallKind.SNOW -> floatArrayOf(22f, 48f, 110f)[d]
            FallKind.LEAF -> floatArrayOf(0f, 62f, 120f)[d]
            FallKind.PETAL -> floatArrayOf(0f, 42f, 90f)[d]
            FallKind.POWDER -> floatArrayOf(0f, 30f, 0f)[d]
        }
        vy[i] = fall * u * (0.8f + rand.nextFloat() * 0.4f)
        vx[i] = 0f
        rot[i] = rand.nextFloat() * 360f
        spin[i] = (rand.nextFloat() - 0.5f) * 140f
        flip[i] = rand.nextFloat() * 6.28f
        flipV[i] = (1.5f + rand.nextFloat() * 2.5f) * (if (rand.nextBoolean()) 1 else -1)
        phase[i] = rand.nextFloat() * 6.28f
        sz[i] = when (kind) {
            FallKind.SNOW -> floatArrayOf(1.2f, 2.4f, 20f)[d] * (0.7f + rand.nextFloat() * 0.6f)
            FallKind.LEAF -> floatArrayOf(0f, 10f, 19f)[d] * (0.8f + rand.nextFloat() * 0.4f)
            FallKind.PETAL -> floatArrayOf(0f, 6.5f, 14f)[d] * (0.8f + rand.nextFloat() * 0.4f)
            FallKind.POWDER -> 1.6f + rand.nextFloat() * 1.8f
        } * u
        col[i] = rand.nextInt(1000)
    }

    fun step(dt: Float) {
        if (w == 0f) return
        t += dt
        if (!seeded) { repeat(n) { seed(it, true) }; seeded = true }
        val wv = wind(t)
        val gust = ((abs(wv) - 0.6f) / 0.5f).coerceIn(0f, 1f)
        val canRest = target.idle()

        // A button press since the last frame: everything resting tumbles off.
        val input = target.lastInput()
        if (input != seenInput) {
            seenInput = input
            releaseAll(null, kick = 1f)
        }

        for (i in 0 until n) {
            val d = depth(i)
            val y0 = y[i]
            phase[i] += dt * (if (kind == FallKind.PETAL) 2.6f else 1.8f)
            flip[i] += flipV[i] * dt
            rot[i] += spin[i] * dt
            // The wind carries things sideways, near ones more (parallax); leaves and petals flutter.
            val push = floatArrayOf(28f, 55f, 95f)[d] * u
            val flutter = when (kind) {
                FallKind.LEAF -> sin(phase[i]) * 38f * u
                FallKind.PETAL -> sin(phase[i]) * 30f * u
                else -> sin(phase[i] * 0.7f) * 8f * u
            }
            val targetVx = wv * push + flutter
            vx[i] += (targetVx - vx[i]) * min(1f, dt * 2.5f)
            // Leaves fall faster when edge-on and float when flat (they glide and swoop).
            val glide = if (kind == FallKind.LEAF) 0.75f + 0.5f * abs(sin(flip[i])) else 1f
            x[i] += vx[i] * dt
            y[i] += vy[i] * glide * dt
            if (x[i] < -60 * u) x[i] += w + 120 * u
            if (x[i] > w + 60 * u) x[i] -= w + 120 * u
            if (d == 1 && canRest) {
                target.land(x[i], y0, y[i])?.let { l ->
                    if (rests.size < 60) settle(l, i)
                    seed(i, false)
                }
            }
            if (y[i] > h + 40 * u) seed(i, false)
        }

        // Resting things: snow caps slowly settle down; leaves and petals stay a while. A strong
        // gust sweeps them away (snow in little puffs).
        val now = rests.iterator()
        while (now.hasNext()) {
            val r = now.next()
            r.age += dt
            val p = target.where(r.at)
            val life = if (kind == FallKind.POWDER) 90f else 40f
            if (p == null || r.age > life) { if (p != null) loosen(p, r.col, r.size, r.rot, 0.3f); now.remove(); continue }
            if (gust > 0f && rand.nextFloat() < gust * 0.9f * dt) { loosen(p, r.col, r.size, r.rot, gust); now.remove() }
        }
        val ci = caps.entries.iterator()
        while (ci.hasNext()) {
            val (_, c) = ci.next()
            val p = target.where(c.at)
            if (p == null) { ci.remove(); continue }
            c.height -= dt * 0.03f * u // melts and compacts slowly
            if (gust > 0f && c.height > 0.5f * u) {
                val take = min(c.height, gust * 2.2f * u * dt)
                c.height -= take
                if (rand.nextFloat() < gust * 2.5f * dt) puff(p, c.height)
            }
            if (c.height <= 0.2f * u) ci.remove()
        }

        // The weather pill shivers itself clear only when what landed actually hides its
        // temperature and words; a few bits resting along its top edge are left alone.
        if (target === HomeTarget && SystemClock.uptimeMillis() - SettleSurfaces.pillShake.longValue > 4_000) {
            val info = SettleSurfaces.pillInfo
            if (info != null && coveredWidth("pill", info) > info.width * 0.3f) {
                SettleSurfaces.pillShake.longValue = SystemClock.uptimeMillis()
                releaseAll("pill", kick = 0.8f)
            }
        }

        // Loose things fall and blow away.
        val li = loose.iterator()
        while (li.hasNext()) {
            val q = li.next()
            q[8] -= dt
            q[2] += (wv * 90f * u - q[2]) * min(1f, dt * 1.5f)
            q[3] += (if (q[9] == 1f) 30f else 160f) * u * dt
            q[3] = min(q[3], (if (q[9] == 1f) 60f else 140f) * u)
            q[0] += q[2] * dt
            q[1] += q[3] * dt
            q[4] += q[5] * dt
            if (q[8] <= 0f || q[1] > h + 40 * u) li.remove()
        }
    }

    /** How much of [info]'s width the things resting on surface [key] reach down over. */
    private fun coveredWidth(key: String, info: Rect): Float {
        var covered = 0f
        for (r in rests) {
            if (r.at.key != key) continue
            val p = target.where(r.at) ?: continue
            val bottom = p.y + r.size * (if (kind == FallKind.POWDER) 0.5f else 0.1f)
            if (bottom > info.top && p.x > info.left && p.x < info.right) covered += r.size * 2f
        }
        for (c in caps.values) {
            if (c.at.key != key) continue
            val p = target.where(c.at) ?: continue
            if (p.y + c.height > info.top && p.x > info.left && p.x < info.right) covered += 5f * u
        }
        return covered
    }

    private fun settle(l: Landing, i: Int) {
        if (kind == FallKind.SNOW) {
            val bin = (l.rx / (5f * u)).toInt()
            val key = l.key + "|" + bin + "|" + l.ry.toInt()
            if (caps.size >= 140 && key !in caps) return // enough snow lying about
            val c = caps.getOrPut(key) { Cap(Landing(l.key, (bin + 0.5f) * 5f * u, l.ry), 0f) }
            c.height = min(c.height + 2.2f * u, 9f * u)
        } else {
            rests += Rest(l, col[i], sz[i], (rand.nextFloat() - 0.5f) * 40f, 0f)
        }
    }

    private fun loosen(p: Offset, c: Int, s: Float, r: Float, kick: Float) {
        loose += floatArrayOf(p.x, p.y - s * 0.3f, (rand.nextFloat() - 0.5f) * 80f * u * kick, -40f * u * kick, r, (rand.nextFloat() - 0.5f) * 300f, s, c.toFloat(), 6f, 0f)
    }

    private fun puff(p: Offset, hgt: Float) {
        if (loose.size > 80) return
        repeat(3) {
            loose += floatArrayOf(p.x + (rand.nextFloat() - 0.5f) * 6 * u, p.y - hgt, wind(t) * 60f * u, -20f * u * rand.nextFloat(), 0f, 0f, (1.2f + rand.nextFloat()) * u, 0f, 3f, 1f)
        }
    }

    /** Everything resting (or only on [key]) tumbles off. */
    private fun releaseAll(key: String?, kick: Float) {
        val it = rests.iterator()
        while (it.hasNext()) {
            val r = it.next()
            if (key != null && r.at.key != key) continue
            target.where(r.at)?.let { loosen(it, r.col, r.size, r.rot, kick) }
            it.remove()
        }
        val ci = caps.entries.iterator()
        while (ci.hasNext()) {
            val (_, c) = ci.next()
            if (key != null && c.at.key != key) continue
            target.where(c.at)?.let { p -> var k = 0f; while (k < c.height) { puff(Offset(p.x, p.y + k), 0f); k += 2.5f * u } }
            ci.remove()
        }
    }

    fun draw(s: DrawScope) = with(s) {
        if (size.width != w || size.height != h) {
            w = size.width; h = size.height; u = h / 1080f
            seeded = false
        }
        if (!seeded) return@with
        // Far and middle layers, then what rests, then loose bits, then the near (out of focus) layer.
        if (kind == FallKind.SNOW) snowPoints() else for (i in 0 until far + mid) piece(i)
        drawRests()
        drawLoose()
        for (i in far + mid until n) piece(i)
    }

    private val pts = ArrayList<Offset>(80)

    /**
     * Far and middle snowflakes, drawn as a few batches of round points (glow, then core) instead
     * of two circles per flake: the same look for a fraction of the drawing work.
     */
    private fun DrawScope.snowPoints() {
        for (b in 0..2) {
            pts.clear()
            for (i in 0 until far + mid) {
                val bucket = if (i < far) 0 else if (sz[i] < 2.4f * u) 1 else 2
                if (bucket == b) pts += Offset(x[i], y[i])
            }
            if (pts.isEmpty()) continue
            val r = floatArrayOf(1.2f, 2.0f, 2.9f)[b] * u
            val a = if (b == 0) 0.4f else 0.65f
            drawPoints(pts, PointMode.Points, Color.White.copy(alpha = a * 0.3f), r * 3.6f, StrokeCap.Round)
            drawPoints(pts, PointMode.Points, Color.White.copy(alpha = a), r * 2f, StrokeCap.Round)
        }
    }

    private fun DrawScope.piece(i: Int) {
        val d = depth(i)
        val p = Offset(x[i], y[i])
        when (kind) {
            FallKind.SNOW -> if (d == 2) {
                blob(SoftDisc, p, sz[i], 0.14f)
            } else {
                val a = if (d == 0) 0.55f else 0.85f
                drawCircle(Color.White.copy(alpha = a * 0.3f), sz[i] * 1.8f, p)
                drawCircle(Color.White.copy(alpha = a), sz[i], p)
            }
            FallKind.LEAF -> if (!fxBlade(p, sz[i], rot[i], flip[i], LeafFx[col[i] % LeafFx.size], if (d == 2) 0.35f else 0.7f, muted = true))
                leaf(p, sz[i], rot[i], flip[i], LeafColours[col[i] % LeafColours.size], if (d == 2) 0.6f else 1f, d == 2)
            FallKind.PETAL -> if (!fxBlade(p, sz[i], rot[i], flip[i], PetalFx[col[i] % PetalFx.size], if (d == 2) 0.35f else 0.7f, muted = true))
                petal(p, sz[i], rot[i], flip[i], PetalColours[col[i] % PetalColours.size], if (d == 2) 0.55f else 0.95f, d == 2)
            FallKind.POWDER -> drawCircle(PowderColours[col[i] % PowderColours.size].copy(alpha = 0.6f), sz[i], p)
        }
    }

    private fun DrawScope.drawRests() {
        for (r in rests) {
            val p = target.where(r.at) ?: continue
            val fade = if (r.age < 0.4f) r.age / 0.4f else 1f
            when (kind) {
                FallKind.LEAF -> {
                    // Lying flat (foreshortened), with a soft shadow under it.
                    drawOval(Color.Black.copy(alpha = 0.18f * fade), Offset(p.x - r.size, p.y - r.size * 0.12f), Size(r.size * 2, r.size * 0.4f))
                    translate(p.x, p.y - r.size * 0.22f) { scale(1f, 0.42f, Offset.Zero) { rotate(r.rot, Offset.Zero) {
                        scale(r.size, r.size, Offset.Zero) {
                            drawPath(LeafShape, lerp(LeafColours[r.col % LeafColours.size], Color(0xFF6B5A4A), 0.35f).copy(alpha = 0.75f * fade))
                            drawPath(LeafVeins, Color(0x55301A0A), style = Stroke(0.05f))
                        }
                    } } }
                }
                FallKind.PETAL -> translate(p.x, p.y - r.size * 0.15f) { scale(1f, 0.4f, Offset.Zero) { rotate(r.rot, Offset.Zero) {
                    scale(r.size, r.size, Offset.Zero) { drawPath(PetalShape, PetalColours[r.col % PetalColours.size].copy(alpha = 0.7f * fade)) }
                } } }
                FallKind.POWDER -> drawCircle(PowderColours[r.col % PowderColours.size].copy(alpha = 0.55f * fade), r.size * 0.9f, Offset(p.x, p.y - r.size * 0.4f))
                FallKind.SNOW -> Unit
            }
        }
        // Snow caps: soft white mounds along each edge, a little shade under the white, drawn in
        // three batches by height (one batch per size costs far less than two shapes per mound).
        for (b in 0..2) {
            pts.clear()
            val top = floatArrayOf(3f, 6f, 99f)[b] * u
            val low = floatArrayOf(0f, 3f, 6f)[b] * u
            val hgt = floatArrayOf(2.5f, 5f, 8f)[b] * u
            for (c in caps.values) {
                if (c.height <= low || c.height > top) continue
                val p = target.where(c.at) ?: continue
                pts += p
            }
            if (pts.isEmpty()) continue
            val d = 6f * u + hgt
            val shade = pts.map { Offset(it.x, it.y + d / 2 - hgt) }
            drawPoints(shade, PointMode.Points, Color(0xFFC9D3E0), d, StrokeCap.Round)
            drawPoints(shade.map { Offset(it.x, it.y - hgt * 0.12f) }, PointMode.Points, Color.White.copy(alpha = 0.96f), d * 0.85f, StrokeCap.Round)
        }
    }

    private fun DrawScope.drawLoose() {
        for (q in loose) {
            val p = Offset(q[0], q[1])
            val fade = (q[8] / 1.5f).coerceIn(0f, 1f)
            if (q[9] == 1f) { drawCircle(Color.White.copy(alpha = 0.75f * fade), q[6], p); continue }
            val c = q[7].toInt()
            when (kind) {
                FallKind.LEAF -> if (!fxBlade(p, q[6], q[4], q[4] * 0.05f, LeafFx[c % LeafFx.size], fade * 0.7f, muted = true))
                    leaf(p, q[6], q[4], q[4] * 0.05f, LeafColours[c % LeafColours.size], fade, false)
                FallKind.PETAL -> if (!fxBlade(p, q[6], q[4], q[4] * 0.05f, PetalFx[c % PetalFx.size], fade * 0.7f, muted = true))
                    petal(p, q[6], q[4], q[4] * 0.05f, PetalColours[c % PetalColours.size], fade, false)
                FallKind.POWDER -> drawCircle(PowderColours[c % PowderColours.size].copy(alpha = 0.55f * fade), q[6], p)
                FallKind.SNOW -> Unit
            }
        }
    }
}

/** A leaf turning in 3D: its width follows the flip, the lit side is brighter, the back side paler. */
private fun DrawScope.leaf(p: Offset, s: Float, rot: Float, flip: Float, base: Color, alpha: Float, soft: Boolean) {
    val c = cos(flip)
    val face = if (c >= 0) lerp(base, Color.Black, 0.25f * (1 - c)) else lerp(base, Color(0xFFE8D3A8), 0.35f)
    val shade = 0.75f + 0.25f * abs(c)
    val col = Color(face.red * shade, face.green * shade, face.blue * shade, alpha)
    translate(p.x, p.y) { rotate(rot, Offset.Zero) { scale(s * max(0.12f, abs(c)), s, Offset.Zero) {
        if (soft) scale(1.25f, 1.25f, Offset.Zero) { drawPath(LeafShape, col.copy(alpha = alpha * 0.25f)) }
        drawPath(LeafShape, col)
        drawPath(LeafVeins, Color(0x66301A0A).copy(alpha = 0.4f * alpha), style = Stroke(0.05f))
    } } }
}

/** A petal turning: translucent pink, a whiter base, lit as it turns. */
private fun DrawScope.petal(p: Offset, s: Float, rot: Float, flip: Float, base: Color, alpha: Float, soft: Boolean) {
    val c = cos(flip)
    val col = lerpWhite(base, 0.25f * abs(c)).copy(alpha = alpha * (0.75f + 0.25f * abs(c)))
    translate(p.x, p.y) { rotate(rot, Offset.Zero) { scale(s * max(0.15f, abs(c)), s, Offset.Zero) {
        if (soft) scale(1.3f, 1.3f, Offset.Zero) { drawPath(PetalShape, col.copy(alpha = alpha * 0.25f)) }
        drawPath(PetalShape, col)
        drawOval(Color.White.copy(alpha = 0.35f * alpha), Offset(-1f, -0.25f), Size(0.7f, 0.5f))
    } } }
}

// ---------- summer: fireflies at night, drifting pollen by day ----------

private val FireflyGlow = glow(Color(0xFFD8FF6A).copy(alpha = 0.8f), 0.25f, 0.4f)
private val PollenGlow = glow(Color(0xFFFFF3D0).copy(alpha = 0.7f), 0.4f, 0.5f)

private class SummerSim(private val night: Boolean) {
    private val rand = Random(11)
    private val n = if (night) 18 else 40
    private val x = FloatArray(n); private val y = FloatArray(n)
    private val vx = FloatArray(n); private val vy = FloatArray(n)
    private val depth = FloatArray(n); private val timer = FloatArray(n); private val on = FloatArray(n)
    private var w = 0f; private var h = 0f; private var u = 1f
    private var seeded = false
    var t = 0f

    fun step(dt: Float) {
        if (w == 0f) return
        t += dt
        if (!seeded) {
            repeat(n) {
                x[it] = rand.nextFloat() * w
                y[it] = h * (if (night) 0.35f + rand.nextFloat() * 0.6f else rand.nextFloat())
                depth[it] = 0.5f + rand.nextFloat() * 1.1f
                timer[it] = rand.nextFloat() * 4f
            }
            seeded = true
        }
        for (i in 0 until n) {
            // A slow wander: velocity drifts randomly, gently pulled back into the scene.
            val sp = (if (night) 26f else 10f) * u
            vx[i] += (rand.nextFloat() - 0.5f) * sp * dt * 3 + wind(t) * (if (night) 2f else 6f) * u * dt
            vy[i] += (rand.nextFloat() - 0.5f) * sp * dt * 3 - (if (night) 0f else 1.5f * u * dt)
            vx[i] *= 1f - dt * 0.6f; vy[i] *= 1f - dt * 0.6f
            x[i] += vx[i] * dt; y[i] += vy[i] * dt
            if (x[i] < -20) x[i] = w + 10; if (x[i] > w + 20) x[i] = -10f
            if (night) y[i] = y[i].coerceIn(h * 0.3f, h * 0.98f) else if (y[i] < -20) y[i] = h + 10
            if (night) {
                // Fireflies flash: about a second on, a few seconds off.
                timer[i] -= dt
                if (timer[i] <= 0f) { on[i] = 1.1f; timer[i] = 1.1f + 1.5f + rand.nextFloat() * 4f }
                on[i] = max(0f, on[i] - dt)
            }
        }
    }

    fun draw(s: DrawScope) = with(s) {
        if (size.width != w || size.height != h) { w = size.width; h = size.height; u = h / 1080f; seeded = false }
        if (!seeded) return@with
        for (i in 0 until n) {
            val p = Offset(x[i], y[i])
            if (night) {
                val k = on[i] / 1.1f
                val b = sin(k * PI.toFloat()).coerceAtLeast(0f)
                if (b <= 0.02f) continue
                blob(FireflyGlow, p, 30f * u * depth[i], b * (0.3f + 0.3f * depth[i]))
                drawCircle(Color(0xFFF4FFC8).copy(alpha = b), 2.2f * u * depth[i], p)
            } else {
                val tw = 0.5f + 0.5f * sin(t * 1.3f + i * 2.1f)
                blob(PollenGlow, p, 5f * u * depth[i], 0.18f + 0.25f * tw)
            }
        }
    }
}

// ---------- the composables ----------


/**
 * The season's particles over the home screen or screensaver: petals in spring, fireflies on
 * summer nights (pollen by day), leaves in autumn, snow in winter. [running] false holds it still.
 */
@Composable
fun SeasonalParticles(
    season: Season,
    running: Boolean,
    sky: Sky?,
    weatherDrawn: Boolean,
    night: Boolean = true,
    target: SettleTarget = NoTarget,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    if (season == Season.SUMMER && sky !in setOf(Sky.RAIN, Sky.STORM, Sky.SNOW)) {
        val sim = remember(night) { SummerSim(night) }
        val tick = frames(running) { sim.step(it) }
        Canvas(modifier) { tick; sim.draw(this) }
        return
    }
    val wanted = when (season) { Season.WINTER -> FallKind.SNOW; Season.SPRING -> FallKind.PETAL; Season.SUMMER -> null; else -> FallKind.LEAF }
    val kind = fallFor(wanted, sky, weatherDrawn) ?: return
    val context = LocalContext.current
    LaunchedEffect(Unit) { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Fx.load(context) } }
    val sim = remember(kind, target) { FallSim(kind, target) }
    val tick = frames(running) { sim.step(it) }
    Canvas(modifier) { tick; sim.draw(this) }
}

/**
 * A festive day's scene for the screensaver, drawn under the clock and glass panels. [nightsLit]
 * is only used for Hanukkah (candles lit tonight, 1–8).
 */
@Composable
fun FestiveScene(
    festival: Festival,
    running: Boolean,
    nightsLit: Int = 8,
    target: SettleTarget = NoTarget,
    light: Color = Color.White,
    sky: Sky? = null,
    weatherDrawn: Boolean = false,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    // Festivals that also have things falling and landing, if the weather allows it.
    val fall = fallFor(
        when (festival) {
            Festival.CHRISTMAS -> FallKind.SNOW
            Festival.HALLOWEEN -> FallKind.LEAF
            Festival.HOLI -> FallKind.POWDER
            else -> null
        },
        sky, weatherDrawn,
    )
    val context = LocalContext.current
    LaunchedEffect(Unit) { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Fx.load(context) } }
    val sim = remember(fall, target) { fall?.let { FallSim(it, target) } }
    val back = remember(festival) { Backdrops.load(context, festival) }
    val drawn = back == null
    val fireworks = remember(festival) { if (festival == Festival.NEW_YEAR) Fireworks() else null }
    var time by remember { mutableLongStateOf(0L) }
    val clock = remember { floatArrayOf(0f) }
    val tick = frames(running) { dt ->
        clock[0] += dt
        sim?.step(dt)
        fireworks?.step(dt)
        time++
    }
    Canvas(modifier) {
        tick
        val t = clock[0]
        when (festival) {
            Festival.CHRISTMAS -> {
                sim?.draw(this)
                if (drawn) realLights(t)
                back?.let { backdrop(festival, it, t, light) }
            }
            Festival.NEW_YEAR -> { back?.let { backdrop(festival, it, t, light) }; fireworks?.draw(this) }
            Festival.DIWALI -> { diwali(t); back?.let { backdrop(festival, it, t, light) } }
            Festival.HALLOWEEN -> { halloween(t, drawn); back?.let { backdrop(festival, it, t, light) }; sim?.draw(this) }
            Festival.LUNAR_NEW_YEAR -> { lanterns(t, drawn); back?.let { backdrop(festival, it, t, light) } }
            Festival.EID -> { eid(t, drawn); back?.let { backdrop(festival, it, t, light) } }
            Festival.HOLI -> { holi(t); sim?.draw(this) }
            Festival.HANUKKAH -> { menorah(t, nightsLit.coerceIn(1, 8), drawn); back?.let { backdrop(festival, it, t, light) } }
        }
    }
}

// ---------- Christmas lights ----------

/** Warm incandescent tints: amber, red, green, warm white, blue (as real coloured glass). */
private val Bulbs = listOf(Color(0xFFFFB347), Color(0xFFFF4B3E), Color(0xFF4FD27A), Color(0xFFFFE6B8), Color(0xFF5AA8FF))
private val Halos = Bulbs.map { c ->
    Brush.radialGradient(0f to c.copy(alpha = 0.55f), 0.3f to c.copy(alpha = 0.22f), 1f to Color.Transparent, center = Offset.Zero, radius = 1f)
}
private val Cores = Bulbs.map { c ->
    Brush.radialGradient(0f to Color.White, 0.35f to lerpWhite(c, 0.6f), 1f to c, center = Offset.Zero, radius = 1f)
}

/**
 * A real string of lights: dark flex hanging in swags and swaying slightly, glass bulbs on little
 * sockets that swing, each with a bright filament, a halo, a wide bloom and uneven flicker; the
 * nearest few catch a star-shaped lens flare, and together they throw a warm glow on the picture.
 */
private const val SpriteHalf = 50f
private var castFor = -1f
private var cast: Brush? = null

/**
 * Each bulb colour drawn once into a small picture (halos, socket, glass, filament, highlight);
 * a frame then draws one picture per bulb instead of eight shapes.
 */
private val BulbFx = listOf("bulb_amber", "bulb_red", "bulb_green", "bulb_white", "bulb_blue")
private var bulbSprites: List<ImageBitmap>? = null
private var bulbsFromFx = false

/** Built once (again once the 3D bulbs have loaded). */
private val BulbSprites: List<ImageBitmap>
    get() {
        val fx = Fx.strips.isNotEmpty()
        if (bulbSprites == null || fx != bulbsFromFx) { bulbSprites = makeBulbs(); bulbsFromFx = fx }
        return bulbSprites!!
    }

private fun makeBulbs(): List<ImageBitmap> =
    Bulbs.indices.map { ci ->
        val img = ImageBitmap((SpriteHalf * 2).toInt(), (SpriteHalf * 2).toInt())
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(img), Size(SpriteHalf * 2, SpriteHalf * 2)) {
            val c = Offset(SpriteHalf, SpriteHalf)
            blob(Halos[ci], c, 46f, 0.55f)
            blob(Halos[ci], c, 16f, 1f)
            val glass = Fx.strips[BulbFx[ci]]
            if (glass != null) {
                // The rendered glass bulb on its socket: socket top 14 px above the bulb's middle.
                val k = 0.38f
                val d = (glass.size * k).roundToInt()
                drawImage(glass.image, IntOffset.Zero, IntSize(glass.size, glass.size),
                    IntOffset((c.x - d / 2f).roundToInt(), (c.y - 45f * k).roundToInt()), IntSize(d, d), filterQuality = FilterQuality.Medium)
                return@draw
            }
            drawRoundRect(Color(0xFF223322), Offset(c.x - 3.5f, c.y - 14f), Size(7f, 7f), CornerRadius(1.5f))
            translate(c.x, c.y) {
                scale(5.2f, 8.2f, Offset.Zero) { drawCircle(Cores[ci], 1f, Offset.Zero) }
                drawCircle(Color.White.copy(alpha = 0.9f), 1.7f, Offset(0f, 1f))
                drawOval(Color.White.copy(alpha = 0.35f), Offset(-3.2f, -6f), Size(2f, 5f))
            }
        }
        img
    }

private fun DrawScope.realLights(t: Float) {
    val w = size.width
    val h = size.height
    val swags = 4
    val swag = w / swags
    val top = h * 0.025f
    if (castFor != h) { castFor = h; cast = Brush.verticalGradient(listOf(Color(0x1FFFC27A), Color.Transparent), 0f, h * 0.28f) }
    drawRect(cast!!, size = Size(w, h * 0.28f))
    fun sagOf(s: Int) = h * (0.07f + 0.006f * sin(t * 0.45f + s * 1.7f))
    fun wireY(x: Float): Float {
        val s = (x / swag).toInt().coerceIn(0, swags - 1)
        val u = (x - s * swag) / swag
        return top + sagOf(s) * 4 * u * (1 - u)
    }
    val wire = Path().apply {
        moveTo(0f, top)
        for (s in 0 until swags) quadraticTo(swag * s + swag / 2, top + sagOf(s) * 2, swag * (s + 1), top)
    }
    drawPath(wire, Color(0xFF1C2A1E), style = Stroke(3.2f))
    drawPath(wire, Color(0x33FFFFFF), style = Stroke(1f))
    val n = 26
    for (i in 0 until n) {
        val x = (i + 0.5f) * w / n
        val y = wireY(x)
        val ci = i % Bulbs.size
        val c = Bulbs[ci]
        val flick = 0.9f + 0.06f * sin(t * 7.3f + i * 2.1f) + 0.04f * sin(t * 13.1f + i * 0.7f)
        val dip = if (sin(t * 0.7f + i * 3.3f) > 0.985f) 0.55f else 1f
        val b = (flick * dip).coerceIn(0f, 1f)
        val swing = sin(t * 0.9f + i * 0.8f) * 7f + wind(t) * 6f
        rotate(swing, Offset(x, y)) {
            val by = y + 15f
            drawImage(BulbSprites[ci], Offset(x - SpriteHalf, by - SpriteHalf), alpha = b)
            if (i % 5 == 2) {
                val len = 26f * b
                val fc = lerpWhite(c, 0.5f).copy(alpha = 0.55f * b)
                drawLine(fc, Offset(x - len, by), Offset(x + len, by), 1.4f)
                drawLine(fc, Offset(x, by - len), Offset(x, by + len), 1.4f)
                drawLine(fc.copy(alpha = 0.25f * b), Offset(x - len * 0.6f, by - len * 0.6f), Offset(x + len * 0.6f, by + len * 0.6f), 1f)
                drawLine(fc.copy(alpha = 0.25f * b), Offset(x - len * 0.6f, by + len * 0.6f), Offset(x + len * 0.6f, by - len * 0.6f), 1f)
            }
        }
    }
}

// ---------- New Year's Eve: fireworks ----------

private val FireColours = listOf(Color(0xFFFFD27A), Color(0xFFFF5C8A), Color(0xFF7FD1FF), Color(0xFFB9F27A), Color(0xFFFFFFFF), Color(0xFFC88BFF))
private val FireGlows = FireColours.map { glow(it.copy(alpha = 0.6f), 0.2f, 0.35f) }

/** Shells launched from below that climb, slow, burst into sparks with trails, crackle, and leave smoke. */
private class Fireworks {
    private val rand = Random(3)
    private var w = 0f; private var h = 0f; private var u = 1f
    private val shells = ArrayList<FloatArray>() // x, y, vx, vy, colour, colour2
    private val sparks = ArrayList<FloatArray>() // x, y, px, py, vx, vy, life, max, colour, crackle
    private val flashes = ArrayList<FloatArray>() // x, y, age, colour, size
    private val smoke = ArrayList<FloatArray>() // x, y, r, age
    private var next = 0.5f

    fun step(dt: Float) {
        if (w == 0f) return
        next -= dt
        if (next <= 0f && shells.size < 3) {
            next = 0.9f + rand.nextFloat() * 1.8f
            val c = rand.nextInt(FireColours.size).toFloat()
            val c2 = if (rand.nextFloat() < 0.4f) rand.nextInt(FireColours.size).toFloat() else c
            shells += floatArrayOf(w * (0.12f + rand.nextFloat() * 0.76f), h + 10, (rand.nextFloat() - 0.5f) * 40 * u, -(0.95f + rand.nextFloat() * 0.25f) * h, c, c2)
        }
        val g = h * 0.55f
        val si = shells.iterator()
        while (si.hasNext()) {
            val s = si.next()
            s[0] += s[2] * dt; s[1] += s[3] * dt; s[3] += g * dt
            if (rand.nextFloat() < 0.8f) sparks += floatArrayOf(s[0], s[1], s[0], s[1], (rand.nextFloat() - 0.5f) * 20 * u, 30 * u, 0.5f, 0.5f, -1f, 0f)
            if (s[3] > -h * 0.08f) {
                burst(s[0], s[1], s[4].toInt(), s[5].toInt())
                si.remove()
            }
        }
        val drag = 1.8f
        val pi = sparks.iterator()
        while (pi.hasNext()) {
            val p = pi.next()
            p[2] = p[0]; p[3] = p[1]
            p[4] *= 1f - drag * dt; p[5] *= 1f - drag * dt
            p[5] += h * 0.2f * dt
            p[0] += p[4] * dt; p[1] += p[5] * dt
            p[6] -= dt
            if (p[6] <= 0f) pi.remove()
        }
        flashes.removeAll { it[2] += dt; it[2] > 0.5f }
        smoke.removeAll { it[3] += dt; it[0] += wind(it[3]) * 8 * u * dt; it[1] -= 3 * u * dt; it[2] += 6 * u * dt; it[3] > 7f }
    }

    private fun burst(x: Float, y: Float, c: Int, c2: Int) {
        val count = 70
        val speed = h * (0.28f + rand.nextFloat() * 0.1f)
        for (i in 0 until count) {
            if (sparks.size > 600) break
            val a = i / count.toFloat() * 2 * PI.toFloat() + rand.nextFloat() * 0.08f
            val v = speed * (0.75f + rand.nextFloat() * 0.25f)
            val life = 1.6f + rand.nextFloat() * 0.9f
            sparks += floatArrayOf(x, y, x, y, cos(a) * v, sin(a) * v, life, life, (if (i % 2 == 0) c else c2).toFloat(), if (rand.nextFloat() < 0.4f) 1f else 0f)
        }
        flashes += floatArrayOf(x, y, 0f, c.toFloat(), speed * 0.9f)
        repeat(6) { smoke += floatArrayOf(x + (rand.nextFloat() - 0.5f) * speed * 0.6f, y + (rand.nextFloat() - 0.5f) * speed * 0.6f, speed * 0.25f, 0f) }
    }

    fun draw(s: DrawScope) = with(s) {
        if (size.width != w || size.height != h) { w = size.width; h = size.height; u = h / 1080f }
        for (m in smoke) blob(SmokeDisc, Offset(m[0], m[1]), m[2], (1f - m[3] / 7f) * 0.9f)
        for (f in flashes) blob(FireGlows[f[3].toInt()], Offset(f[0], f[1]), f[4], (1f - f[2] / 0.5f) * 0.5f)
        for (p in sparks) {
            val k = (p[6] / p[7]).coerceIn(0f, 1f)
            if (p[8] < 0f) { // a climbing shell's sparkle trail
                drawCircle(Color(0xFFFFE2B0).copy(alpha = k * 0.8f), 1.6f * u, Offset(p[0], p[1]))
                continue
            }
            // Late in life some sparks crackle (flicker on and off), and all cool towards orange.
            if (p[9] == 1f && k < 0.35f && sin(p[6] * 60f) < 0f) continue
            val base = FireColours[p[8].toInt()]
            val col = lerp(base, Color(0xFFFF8A3D), (1f - k) * 0.6f)
            drawLine(col.copy(alpha = 0.45f * k), Offset(p[2] - (p[0] - p[2]) * 3, p[3] - (p[1] - p[3]) * 3), Offset(p[0], p[1]), 2.4f * u, StrokeCap.Round)
            drawCircle(lerpWhite(col, 0.5f).copy(alpha = k), 1.9f * u, Offset(p[0], p[1]))
        }
    }
}

// ---------- flames (diyas and candles) ----------

private val FlameGlow = glow(Color(0xFFFFB347).copy(alpha = 0.55f), 0.25f, 0.4f)
private val FloorGlow = glow(Color(0xFFFFA040).copy(alpha = 0.35f), 0.4f, 0.4f)

/** A living flame at [base], [hgt] tall: blue root, white core, yellow body, orange tips, flickering and leaning in the air. */
internal fun DrawScope.flame(base: Offset, hgt: Float, t: Float, seed: Int) {
    val n1 = sin(t * 9.1f + seed * 1.7f) * 0.5f + sin(t * 15.3f + seed) * 0.3f + sin(t * 3.7f + seed * 2.3f) * 0.2f
    val hh = hgt * (1f + 0.12f * n1)
    val lean = (sin(t * 2.3f + seed) * 0.15f + wind(t) * 0.15f) * hgt
    val ww = hgt * 0.32f * (1f - 0.08f * n1)
    blob(FlameGlow, Offset(base.x + lean * 0.5f, base.y - hh * 0.5f), hgt * 2.2f, 0.85f)
    fun shape(k: Float) = Path().apply {
        val top = Offset(base.x + lean * k, base.y - hh * k)
        moveTo(top.x, top.y)
        cubicTo(base.x + ww * k * 0.9f + lean * 0.3f, base.y - hh * k * 0.45f, base.x + ww * k, base.y - hh * 0.05f, base.x, base.y)
        cubicTo(base.x - ww * k, base.y - hh * 0.05f, base.x - ww * k * 0.9f + lean * 0.3f, base.y - hh * k * 0.45f, top.x, top.y)
        close()
    }
    drawPath(shape(1f), Color(0xFFFF8A1F).copy(alpha = 0.85f))
    drawPath(shape(0.78f), Color(0xFFFFC94A))
    drawPath(shape(0.5f), Color(0xFFFFF6D8))
    drawOval(Color(0xFF6FA8FF).copy(alpha = 0.55f), Offset(base.x - ww * 0.35f, base.y - hh * 0.12f), Size(ww * 0.7f, hh * 0.14f))
}

// ---------- Diwali ----------

private val BokehWarm = listOf(glow(Color(0xFFFFC15E).copy(alpha = 0.5f), 0.7f, 0.8f), glow(Color(0xFFFF8F3C).copy(alpha = 0.45f), 0.7f, 0.8f), glow(Color(0xFFFFE3A0).copy(alpha = 0.45f), 0.7f, 0.8f))

/** Out-of-focus lamps far behind, a row of clay diyas with living flames, their light pooling below, and embers rising. */
private fun DrawScope.diwali(t: Float) {
    val w = size.width; val h = size.height; val u = h / 1080f
    repeat(16) { i ->
        val c = Offset(w * rnd(i, 0), h * (0.35f + rnd(i, 1) * 0.4f))
        blob(BokehWarm[i % 3], c, (24f + rnd(i, 2) * 40f) * u, 0.45f + 0.15f * sin(t * 0.6f + i))
    }
    val n = 9
    val base = h * 0.955f
    for (i in 0 until n) {
        val x = w * (0.08f + 0.84f * i / (n - 1))
        val y = base - (i % 2) * 10f * u
        blob(FloorGlow, Offset(x, y + 6 * u), 120f * u, 0.9f, sx = 1.8f)
        // The clay lamp: a shallow bowl, lit from the flame above, with a rim and a spout.
        val bowl = Path().apply {
            moveTo(x - 34 * u, y - 18 * u)
            cubicTo(x - 30 * u, y + 6 * u, x + 30 * u, y + 6 * u, x + 34 * u, y - 18 * u)
            lineTo(x + 42 * u, y - 24 * u)
            lineTo(x + 30 * u, y - 21 * u)
            close()
        }
        drawPath(bowl, Brush.verticalGradient(listOf(Color(0xFFD2733A), Color(0xFF8A3A16), Color(0xFF4A1C0A)), y - 22 * u, y + 4 * u))
        drawOval(Color(0xFF2A1206), Offset(x - 32 * u, y - 24 * u), Size(64 * u, 10 * u))
        drawOval(Color(0xFFB8862E).copy(alpha = 0.7f), Offset(x - 28 * u, y - 22.5f * u), Size(56 * u, 6 * u))
        drawLine(Color(0xFFF2B160).copy(alpha = 0.8f), Offset(x - 33 * u, y - 19 * u), Offset(x + 33 * u, y - 19 * u), 1.6f * u)
        flame(Offset(x + 24 * u, y - 24 * u), 34f * u, t, i)
    }
    // Embers drift up and curl in the warm air.
    repeat(28) { i ->
        val dur = 3f + rnd(i, 1) * 3
        val p = ((t / dur) + rnd(i, 2)) % 1f
        val x = w * (0.08f + 0.84f * rnd(i, 0)) + sin(p * 9f + i) * 20 * u + wind(t) * 40 * u * p
        val y = base - 50 * u - p * h * 0.4f
        drawCircle(Color(0xFFFFD88A).copy(alpha = (1 - p) * 0.9f), (1.4f + rnd(i, 3)) * u, Offset(x, y))
    }
}

// ---------- Halloween ----------

private val MoonGlow = glow(Color(0xFFF7B46A).copy(alpha = 0.45f), 0.35f, 0.35f)
private val CloudDisc = glow(Color(0xCC14101C), 0.5f, 0.7f)

/** A big low moon with its marks, clouds drifting across it, bats flapping past and fog rolling low. */
private fun DrawScope.halloween(t: Float, drawn: Boolean = true) {
    val w = size.width; val h = size.height; val u = h / 1080f
    if (drawn) {
    val mc = Offset(w * 0.56f, h * 0.22f)
    val mr = 96f * u
    blob(MoonGlow, mc, mr * 3.2f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE2A8), Color(0xFFF4A64A), Color(0xFFC8641E)), mc - Offset(mr * 0.25f, mr * 0.25f), mr * 1.3f), mr, mc)
    // Maria and craters.
    listOf(floatArrayOf(-0.3f, -0.2f, 0.32f), floatArrayOf(0.25f, 0.1f, 0.26f), floatArrayOf(-0.05f, 0.4f, 0.2f), floatArrayOf(0.35f, -0.35f, 0.12f), floatArrayOf(-0.45f, 0.25f, 0.1f)).forEach { (dx, dy, r) ->
        drawCircle(Color(0xFF8A4A1A).copy(alpha = 0.16f), mr * r, mc + Offset(mr * dx, mr * dy))
    }
    // Clouds slide across.
    repeat(3) { i ->
        val cx = ((t * (8f + i * 4f) * u + i * w * 0.4f) % (w * 1.4f)) - w * 0.2f
        blob(CloudDisc, Offset(cx, mc.y + (i - 1) * 50f * u), 150f * u, 0.55f, sx = 2.6f)
    }
    // Bats: wings beat, bodies bob, they cross at different heights and speeds.
    repeat(6) { i ->
        val dur = 14f + i * 3
        val p = ((t / dur) + i * 0.19f) % 1f
        val x = -80f * u + p * (w + 160 * u)
        val y = h * (0.12f + i * 0.07f) + sin(p * 14f + i) * 24 * u
        val k = (0.7f + (i % 3) * 0.3f) * u
        val beat = sin(t * (10f + i)) // -1 wings down, 1 up
        bat(x, y, k, beat)
    }
    }
    // Fog banks low down, in two speeds.
    repeat(4) { i ->
        val dx = sin(t * (0.05f + i * 0.02f) + i * 2f) * w * 0.15f
        blob(SmokeDisc, Offset(w * (0.2f + i * 0.22f) + dx, h * (0.86f - (i % 2) * 0.06f)), 260f * u, 0.9f, sx = 2.8f)
    }
}

private fun DrawScope.bat(x: Float, y: Float, k: Float, beat: Float) {
    val span = 26f * k
    val lift = beat * 12f * k
    val p = Path().apply {
        moveTo(x, y)
        cubicTo(x - span * 0.3f, y - 6 * k - lift * 0.5f, x - span * 0.7f, y - lift, x - span, y - lift * 0.8f + 2 * k)
        cubicTo(x - span * 0.75f, y - lift * 0.3f + 4 * k, x - span * 0.55f, y + 2 * k, x - span * 0.45f, y + 6 * k)
        cubicTo(x - span * 0.3f, y + 2 * k, x - span * 0.15f, y + 5 * k, x, y + 7 * k)
        cubicTo(x + span * 0.15f, y + 5 * k, x + span * 0.3f, y + 2 * k, x + span * 0.45f, y + 6 * k)
        cubicTo(x + span * 0.55f, y + 2 * k, x + span * 0.75f, y - lift * 0.3f + 4 * k, x + span, y - lift * 0.8f + 2 * k)
        cubicTo(x + span * 0.7f, y - lift, x + span * 0.3f, y - 6 * k - lift * 0.5f, x, y)
        close()
    }
    drawPath(p, Color(0xFF0B0A10))
    drawOval(Color(0xFF0B0A10), Offset(x - 3.5f * k, y - 4 * k), Size(7f * k, 11f * k))
}

// ---------- Lunar New Year: paper lanterns ----------

private val RedGlow = glow(Color(0xFFFF5A2E).copy(alpha = 0.5f), 0.3f, 0.4f)

/** Red paper lanterns lit from inside: ribs, gold caps, tassels swinging behind them; gold sparks drifting. */
private fun DrawScope.lanterns(t: Float, drawn: Boolean = true) {
    val w = size.width; val h = size.height; val u = h / 1080f
    val xs = if (drawn) listOf(0.08f, 0.21f, 0.35f, 0.5f, 0.64f) else emptyList()
    xs.forEachIndexed { i, fx ->
        val x = w * fx
        val len = h * (0.1f + (i % 3) * 0.05f)
        val sway = sin(t * 0.9f + i * 1.4f) * 5f + wind(t) * 6f
        rotate(sway, Offset(x, 0f)) {
            drawLine(Color(0xFF5A3A1E), Offset(x, 0f), Offset(x, len), 2f * u)
            val rw = 44f * u; val rh = 40f * u
            val c = Offset(x, len + 8 * u + rh)
            blob(RedGlow, c, 130f * u, 0.8f)
            // Paper lit from within: bright at the middle, deep red at the edges.
            drawOval(Brush.radialGradient(listOf(Color(0xFFFFC07A), Color(0xFFE8392A), Color(0xFF8A1410)), c, rw * 1.05f), Offset(c.x - rw, c.y - rh), Size(rw * 2, rh * 2))
            // Ribs: narrower ovals outlining the paper's folds.
            for (k in listOf(0.35f, 0.7f)) {
                drawOval(Color(0x55600A08), Offset(c.x - rw * k, c.y - rh), Size(rw * 2 * k, rh * 2), style = Stroke(1.6f * u))
            }
            drawLine(Color(0x55600A08), Offset(c.x, c.y - rh), Offset(c.x, c.y + rh), 1.6f * u)
            drawRoundRect(Color(0xFFE6B04A), Offset(c.x - 18 * u, c.y - rh - 6 * u), Size(36f * u, 9f * u), CornerRadius(3 * u))
            drawRoundRect(Color(0xFFE6B04A), Offset(c.x - 18 * u, c.y + rh - 3 * u), Size(36f * u, 9f * u), CornerRadius(3 * u))
            // Tassel lags behind the swing.
            val lag = -sway * 1.6f * u
            for (j in -2..2) drawLine(Color(0xFFD4202A), Offset(c.x + j * 2 * u, c.y + rh + 6 * u), Offset(c.x + j * 3 * u + lag, c.y + rh + 42 * u), 1.4f * u)
        }
    }
    repeat(22) { i ->
        val dur = 5f + rnd(i, 1) * 4
        val p = ((t / dur) + rnd(i, 2)) % 1f
        val x = w * rnd(i, 0) + sin(p * 6f + i) * 25 * u
        val y = h * (0.15f + 0.6f * p)
        drawCircle(Color(0xFFFFD27A).copy(alpha = sin(p * PI.toFloat()) * 0.8f), 1.8f * u, Offset(x, y))
    }
}

// ---------- Eid ----------

private val GoldGlow = glow(Color(0xFFFFD27A).copy(alpha = 0.45f), 0.3f, 0.4f)

/** A thin crescent with the rest of the moon faintly lit (earthshine), bright stars with spikes, and hanging lanterns. */
private fun DrawScope.eid(t: Float, drawn: Boolean = true) {
    val w = size.width; val h = size.height; val u = h / 1080f
    repeat(60) { i ->
        val a = 0.3f + 0.7f * (0.5f + 0.5f * sin(t * (0.8f + rnd(i, 1) * 2) + i))
        val p = Offset(w * rnd(i, 0), h * rnd(i, 3) * 0.6f)
        val r = (0.8f + rnd(i, 2) * 1.6f) * u
        drawCircle(Color.White.copy(alpha = a * 0.85f), r, p)
        if (i % 9 == 0) {
            val len = r * 7 * a
            drawLine(Color.White.copy(alpha = a * 0.4f), p - Offset(len, 0f), p + Offset(len, 0f), 0.8f * u)
            drawLine(Color.White.copy(alpha = a * 0.4f), p - Offset(0f, len), p + Offset(0f, len), 0.8f * u)
        }
    }
    if (!drawn) return
    val c = Offset(w * 0.56f, h * 0.2f)
    val r = 80f * u
    blob(GoldGlow, c, r * 2.8f)
    drawCircle(Color(0x1FE8E4D8), r, c) // earthshine
    val moon = Path().apply { addOval(Rect(c, r)) }
    val bite = Path().apply { addOval(Rect(c + Offset(r * 0.42f, -r * 0.12f), r * 0.92f)) }
    drawPath(Path().apply { op(moon, bite, PathOperation.Difference) }, Brush.linearGradient(listOf(Color(0xFFFFF2C4), Color(0xFFF2C25A)), c - Offset(r, r), c + Offset(r, r)))
    // Fanoos lanterns: gold frame, amber glass glowing, swaying on chains.
    listOf(0.14f, 0.3f, 0.82f).forEachIndexed { i, fx ->
        val x = w * fx
        val len = h * (0.12f + i * 0.04f)
        rotate(sin(t * 0.8f + i * 2f) * 4f + wind(t) * 4f, Offset(x, 0f)) {
            drawLine(Color(0xFF8A6A2A), Offset(x, 0f), Offset(x, len), 1.6f * u)
            val top = len
            blob(GoldGlow, Offset(x, top + 50 * u), 110f * u, 0.9f)
            val body = Path().apply {
                moveTo(x - 10 * u, top); lineTo(x + 10 * u, top); lineTo(x + 24 * u, top + 22 * u)
                lineTo(x + 20 * u, top + 78 * u); lineTo(x - 20 * u, top + 78 * u); lineTo(x - 24 * u, top + 22 * u); close()
            }
            drawPath(body, Brush.radialGradient(listOf(Color(0xFFFFF0B8), Color(0xFFF2A93A), Color(0xFF8A4A10)), Offset(x, top + 48 * u), 40f * u))
            drawPath(body, Color(0xFFC89A3A), style = Stroke(2.2f * u))
            for (k in listOf(-10f, 0f, 10f)) drawLine(Color(0xFFC89A3A), Offset(x + k * u, top + 22 * u), Offset(x + k * 0.9f * u, top + 78 * u), 1.4f * u)
            drawOval(Color(0xFFC89A3A), Offset(x - 8 * u, top + 76 * u), Size(16f * u, 8f * u))
        }
    }
}

// ---------- Holi ----------

/** Clouds of coloured powder thrown up in bursts, billowing, drifting with the wind and fading. */
private fun DrawScope.holi(t: Float) {
    val w = size.width; val h = size.height; val u = h / 1080f
    // Each burst repeats every few seconds at its own place: it blooms, billows out and fades.
    repeat(6) { i ->
        val period = 7f + i * 1.3f
        val age = ((t + i * 2.3f) % period)
        val k = (age / period)
        val cx = w * (0.12f + 0.15f * i) + wind(t) * 60 * u * k
        val cy = h * (0.3f + 0.35f * rnd(i, 1)) - k * 40 * u
        val bloom = 1f - (1f - min(1f, age / 1.2f)).let { it * it }
        val fade = if (k < 0.15f) k / 0.15f else 1f - (k - 0.15f) / 0.85f
        repeat(7) { j ->
            val a = j / 7f * 2 * PI.toFloat() + i
            val d = (60f + rnd(i * 7 + j, 4) * 70f) * u * bloom
            val c = Offset(cx + cos(a) * d, cy + sin(a) * d * 0.7f)
            blob(PowderGlows[(i + j / 3) % PowderGlows.size], c, (90f + rnd(i * 7 + j, 5) * 80f) * u * (0.4f + 0.6f * bloom), fade * 0.8f)
        }
    }
}

// ---------- Hanukkah ----------

private val BrassGlow = glow(Color(0xFFFFC861).copy(alpha = 0.45f), 0.3f, 0.4f)
private val BokehCool = glow(Color(0xFF9CC6FF).copy(alpha = 0.35f), 0.7f, 0.8f)

/** A brass menorah with arms curving up to nine candles; tonight's are lit, the helper candle raised in the middle. */
private fun DrawScope.menorah(t: Float, nightsLit: Int, drawn: Boolean = true) {
    val w = size.width; val h = size.height; val u = h / 1080f
    repeat(10) { i -> blob(BokehCool, Offset(w * rnd(i, 0), h * (0.3f + rnd(i, 1) * 0.4f)), (30f + rnd(i, 2) * 40) * u, 0.5f) }
    if (!drawn) return
    val cx = w / 2
    val base = h * 0.97f
    val gap = 44f * u
    val armY = base - 70 * u
    val brass = Brush.verticalGradient(listOf(Color(0xFFF6D98A), Color(0xFFC89A3A), Color(0xFF7A5A1E)), armY - 80 * u, base)
    // Stem and foot.
    drawRect(brass, Offset(cx - 5 * u, armY - 70 * u), Size(10f * u, base - armY + 60 * u))
    drawOval(brass, Offset(cx - 60 * u, base - 14 * u), Size(120f * u, 18f * u))
    // Curved arms (semicircles) from the stem out to each pair of candles.
    for (k in 1..4) {
        val r = gap * k
        drawArc(brass, 0f, 180f, false, Offset(cx - r, armY - 70 * u - r + 40 * u), Size(r * 2, r * 2), style = Stroke(6f * u, cap = StrokeCap.Round))
    }
    for (slot in -4..4) {
        val x = cx + slot * gap
        val helper = slot == 0
        val cupY = if (helper) armY - 110 * u else armY - 70 * u + 40 * u + 0f
        val top = cupY - (if (helper) 70f else 60f) * u
        drawRoundRect(brass, Offset(x - 9 * u, cupY - 4 * u), Size(18f * u, 10f * u), CornerRadius(3 * u))
        // The candle: wax with a soft highlight and a drip.
        drawRect(Brush.horizontalGradient(listOf(Color(0xFFCFDCF5), Color(0xFFF4F8FF), Color(0xFFB9C8E6)), x - 6 * u, x + 6 * u), Offset(x - 6 * u, top), Size(12f * u, cupY - top - 4 * u))
        drawOval(Color(0xFFF4F8FF), Offset(x + 2 * u, top + 6 * u), Size(5f * u, 12f * u))
        val index = if (slot < 0) slot + 4 else slot - 1
        if (helper || index < nightsLit) {
            blob(BrassGlow, Offset(x, top - 14 * u), 70f * u, 0.8f)
            drawLine(Color(0xFF2A2018), Offset(x, top), Offset(x, top - 5 * u), 1.4f * u)
            flame(Offset(x, top - 4 * u), 26f * u, t, slot + 10)
        }
    }
}


// ---------- festival backdrops (pieces cut from the LCM backdrop sheets) ----------

/** One backdrop piece: its picture and its size in the original sheet (pieces share that scale). */
class BPiece(val img: ImageBitmap, val ow: Int, val oh: Int)

/** The backdrop pieces for a festival: assets/backdrop/<festival>/<n>.webp, in sheet order. */
object Backdrops {
    private val cache = HashMap<Festival, List<BPiece>?>()

    /** Drops the cached pieces (Hew7 went behind another app); they're read again when needed. */
    @Synchronized
    fun clear() = cache.clear()

    @Synchronized
    fun load(context: Context, festival: Festival): List<BPiece>? {
        val dir = when (festival) {
            Festival.CHRISTMAS -> "christmas"
            Festival.NEW_YEAR -> "newyear"
            Festival.DIWALI -> "diwali"
            Festival.HALLOWEEN -> "halloween"
            Festival.LUNAR_NEW_YEAR -> "lunar"
            Festival.EID -> "eid"
            Festival.HANUKKAH -> "hanukkah"
            Festival.HOLI -> return null
        }
        return cache.getOrPut(festival) {
            runCatching {
                val am = context.assets
                val ix = org.json.JSONArray(am.open("backdrop/$dir/index.json").bufferedReader().use { it.readText() })
                (0 until ix.length()).map { i ->
                    val e = ix.getJSONObject(i)
                    val img = am.open("backdrop/$dir/$i.webp").use { BitmapFactory.decodeStream(it) }.asImageBitmap()
                    val ow = if (e.has("x1")) e.getInt("x1") - e.getInt("x") + 1 else img.width
                    val oh = if (e.has("y1")) e.getInt("y1") - e.getInt("y") + 1 else img.height
                    BPiece(img, ow, oh)
                }
            }.getOrNull()
        }
    }
}

/**
 * Draws [img] [height] px tall with its top middle at (cx, top), turned by [rot] degrees about
 * that point (things hanging from a string swing from where they hang), tinted by [light].
 */
private fun DrawScope.hang(
    img: ImageBitmap, cx: Float, top: Float, height: Float, rot: Float = 0f, alpha: Float = 1f, sx: Float = 1f,
    light: androidx.compose.ui.graphics.ColorFilter? = null,
) {
    val hh = height.roundToInt().coerceAtLeast(1)
    val ww = (img.width * height / img.height * sx).roundToInt().coerceAtLeast(1)
    rotate(rot, Offset(cx, top)) {
        drawImage(
            img, IntOffset.Zero, IntSize(img.width, img.height), IntOffset((cx - ww / 2f).roundToInt(), top.roundToInt()),
            IntSize(ww, hh), alpha = alpha.coerceIn(0f, 1f), filterQuality = FilterQuality.Medium, colorFilter = light,
        )
    }
}

/**
 * Where a hung picture is on screen: [at] turns a spot on the picture (fractions of its width and
 * height from its top left) into a screen point, following its swing.
 */
private class Pin(val cx: Float, val top: Float, val w: Float, val h: Float, val rot: Float) {
    fun at(fx: Float, fy: Float): Offset {
        val x = (fx - 0.5f) * w
        val y = fy * h
        val a = rot * PI.toFloat() / 180f
        return Offset(cx + x * cos(a) - y * sin(a), top + x * sin(a) + y * cos(a))
    }
}

// ---------- hanging things: real pendulums in a gusty breeze ----------

/**
 * Each hanging thing is a damped pendulum: longer strings swing slower, gusts travel across the
 * screen (so neighbours start moving one after another), and things hanging from a garland are
 * pushed by the garland's own motion, so they lag behind it.
 */
private object Pendulums {
    class P { var th = 0f; var om = 0f; var x1 = Float.NaN; var x2 = Float.NaN }

    private val all = HashMap<String, P>()
    private var lastT = -1f
    var dt = 0f
        private set

    fun tick(t: Float) {
        dt = if (lastT < 0f || t < lastT) 0f else min(t - lastT, 0.1f)
        lastT = t
    }

    /** A gust reaching [x]: the shared wind, arriving later further right (it crosses in ~3 s). */
    fun gust(x: Float, w: Float, t: Float) = wind(t - 3f * x / w) + 0.25f * sin(t * 0.9f + x * 0.01f) * max(0f, wind(t * 0.7f))

    /**
     * Steps the pendulum [key] hanging [len] px from a pivot at [px] (which may itself move) and
     * returns its angle in degrees (+ = swung right). [mass] above 1 swings more sluggishly.
     */
    fun swing(key: String, px: Float, len: Float, w: Float, h: Float, t: Float, mass: Float = 1f): Float {
        val p = all.getOrPut(key) { P() }
        val d = dt
        if (d > 0f) {
            // How the pivot is accelerating (zero for a nail in the ceiling; the garland's sway otherwise).
            val ax = if (p.x1.isNaN() || p.x2.isNaN()) 0f else (px - 2 * p.x1 + p.x2) / (d * d)
            p.x2 = p.x1; p.x1 = px
            val g = h * 1.0f
            val steps = 3
            val s = d / steps
            repeat(steps) {
                val drive = 0.28f * gust(px, w, t) / mass
                val acc = -(g / len) * sin(p.th) - 0.45f * p.om + drive - (ax / len) * cos(p.th) * 0.6f
                p.om += acc * s
                p.th = (p.th + p.om * s).coerceIn(-0.5f, 0.5f)
            }
        } else if (p.x1.isNaN()) {
            p.x1 = px; p.x2 = px
        }
        return p.th * 180f / PI.toFloat()
    }
}

/** A string or chain from [from] to [to]: a dark core with a fine highlight, like real cord. */
private fun DrawScope.cord(from: Offset, to: Offset, colour: Color, width: Float) {
    drawLine(Color.Black.copy(alpha = 0.35f), from + Offset(width * 0.4f, 0f), to + Offset(width * 0.4f, 0f), width * 1.2f, StrokeCap.Round)
    drawLine(colour, from, to, width, StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.35f), from - Offset(width * 0.25f, 0f), to - Offset(width * 0.25f, 0f), width * 0.35f, StrokeCap.Round)
}

/**
 * Something hanging on its own string from the top edge of the screen at [x]: its picture top
 * hangs [top] px down. Returns where it is, for sparkles and things hanging from it.
 */
private fun DrawScope.hangFromTop(
    key: String, piece: BPiece, x: Float, top: Float, height: Float, t: Float, cordColour: Color,
    light: androidx.compose.ui.graphics.ColorFilter?, depth: Float = 0f, mass: Float = 1f,
): Pin {
    val w = size.width; val h = size.height
    val len = top + height * 0.45f
    val th = Pendulums.swing(key, x, len, w, h, t, mass)
    val a = th * PI.toFloat() / 180f
    val attach = Offset(x + sin(a) * top, cos(a) * top)
    cord(Offset(x, 0f), attach, cordColour.copy(alpha = 1f - 0.25f * depth), h * (0.0016f - 0.0004f * depth))
    hang(piece.img, attach.x, attach.y, height, -th, alpha = 1f - 0.15f * depth, light = light)
    return Pin(attach.x, attach.y, piece.img.width * height / piece.img.height, height, -th)
}

/**
 * A garland hanging from two strings at its ends: it swings sideways without turning, as a real
 * garland does. Returns where it is.
 */
private fun DrawScope.garland(
    key: String, piece: BPiece, cx: Float, top: Float, height: Float, t: Float, cordColour: Color,
    light: androidx.compose.ui.graphics.ColorFilter?,
): Pin {
    val w = size.width; val h = size.height
    val gw = piece.img.width * height / piece.img.height
    val th = Pendulums.swing(key, cx, h * 0.45f, w, h, t, mass = 2.5f)
    val a = th * PI.toFloat() / 180f
    val dx = sin(a) * h * 0.45f
    val dy = (1 - cos(a)) * h * 0.45f
    for (end in listOf(-0.42f, 0.42f)) {
        val nail = Offset(cx + gw * end, 0f)
        cord(nail, Offset(nail.x + dx, top + dy + height * 0.12f), cordColour, h * 0.0016f)
    }
    hang(piece.img, cx + dx, top + dy, height, light = light)
    return Pin(cx + dx, top + dy, gw, height, 0f)
}

/** Something hanging from a garland at [spot] (a point on the garland), with its own swing and lag. */
private fun DrawScope.hangFromGarland(
    key: String, piece: BPiece, spot: Offset, height: Float, t: Float, light: androidx.compose.ui.graphics.ColorFilter?,
): Pin {
    val w = size.width; val h = size.height
    val th = Pendulums.swing(key, spot.x, height * 0.6f, w, h, t, mass = 1.3f)
    hang(piece.img, spot.x, spot.y, height, -th, light = light)
    return Pin(spot.x, spot.y, piece.img.width * height / piece.img.height, height, -th)
}

/**
 * A garland trimming the top edge: [height] tall, its top just above the picture, swaying very
 * slightly. Returns where it is.
 */
private fun DrawScope.trim(piece: BPiece, cx: Float, height: Float, t: Float, light: androidx.compose.ui.graphics.ColorFilter?): Pin {
    val top = -height * 0.12f
    val dx = (sin(t * 0.35f) * 0.6f + wind(t) * 0.5f) * size.height * 0.004f
    hang(piece.img, cx + dx, top, height, alpha = 0.92f, light = light)
    return Pin(cx + dx, top, piece.img.width * height / piece.img.height, height, 0f)
}

private val SparkGlow = glow(Color(0xFFFFF1C8).copy(alpha = 0.9f), 0.25f, 0.35f)
private val FlameLight = glow(Color(0xFFFFB24A).copy(alpha = 0.85f), 0.35f, 0.5f)

/** A point of light: a soft glow with a fine four-pointed star through it. */
private fun DrawScope.sparkle(c: Offset, r: Float, a: Float, tint: Color = Color(0xFFFFF4D6)) {
    if (a <= 0.02f) return
    blob(SparkGlow, c, r * 2.2f, a * 0.7f)
    val l = r * 1.8f * (0.6f + 0.4f * a)
    val col = tint.copy(alpha = a.coerceIn(0f, 1f))
    drawLine(col, Offset(c.x - l, c.y), Offset(c.x + l, c.y), r * 0.14f, StrokeCap.Round)
    drawLine(col, Offset(c.x, c.y - l), Offset(c.x, c.y + l), r * 0.14f, StrokeCap.Round)
    drawCircle(Color.White.copy(alpha = a.coerceIn(0f, 1f)), r * 0.22f, c)
}

/** A small light twinkling on its own rhythm (0..1). */
private fun twinkle(t: Float, seed: Int) = (0.5f + 0.5f * sin(t * (1.3f + rnd(seed, 7) * 1.7f) + seed * 2.3f)).let { it * it }

/** A glint: a brief flash every few seconds, as a shiny surface catches the light while it sways (0..1). */
private fun glint(t: Float, seed: Int): Float {
    val period = 4f + rnd(seed, 8) * 4f
    val q = ((t / period) + rnd(seed, 9)) % 1f
    return if (q < 0.07f) sin(PI.toFloat() * q / 0.07f) else 0f
}

/** Candle light inside a lantern: a warm glow breathing unevenly. */
private fun DrawScope.flicker(c: Offset, r: Float, t: Float, seed: Int) {
    val f = 0.75f + 0.15f * sin(t * 7.3f + seed) + 0.1f * sin(t * 13.1f + seed * 2f)
    blob(FlameLight, c, r * (0.9f + 0.1f * f), 0.45f * f)
}

private val GoldCord = Color(0xFFC9A24A)
private val RedCord = Color(0xFFB0211B)
private val SilverCord = Color(0xFFC8CCD4)

/**
 * The festival decorations across the top of the screensaver. [light] is the colour of the
 * picture's light (warm by day, cool and dim at night): every piece is tinted by it so it sits in
 * the scene. Things further back ([depth]) are a little smaller, fainter and finer-stringed.
 */
private fun DrawScope.backdrop(festival: Festival, p: List<BPiece>, t: Float, light: Color) {
    val w = size.width
    val h = size.height
    val spark = h * 0.012f
    val tint = androidx.compose.ui.graphics.ColorFilter.tint(light, androidx.compose.ui.graphics.BlendMode.Modulate)
    Pendulums.tick(t)
    fun at(i: Int) = p.getOrNull(i)
    when (festival) {
        Festival.HALLOWEEN -> {
            // A big moon low in the sky, clouds drifting across it, bats flapping past.
            at(0)?.let { m ->
                val c = Offset(w * 0.42f, h * 0.25f)
                blob(MoonGlow, c, h * 0.42f)
                hang(m.img, c.x, c.y - h * 0.17f, h * 0.34f)
            }
            listOf(1, 3, 2).forEachIndexed { k, i ->
                at(i)?.let { cl ->
                    val x = ((t * (9f + k * 5f) * h / 1080f + k * w * 0.45f) % (w * 1.5f)) - w * 0.25f
                    hang(cl.img, x, h * (0.12f + k * 0.08f), h * (0.12f - k * 0.02f), alpha = 0.85f, light = tint)
                }
            }
            val wings = listOf(4, 5, 6, 5)  // wings up, level, down, level
            repeat(5) { b ->
                val dur = 16f + b * 3f
                val k = ((t / dur) + b * 0.21f) % 1f
                val x = -0.1f * w + k * 1.2f * w
                val y = h * (0.1f + b * 0.06f) + sin(k * 14f + b) * h * 0.02f
                at(wings[((t * (7f + b)).toInt() + b) % wings.size])?.let { hang(it.img, x, y, h * (0.05f + 0.012f * (b % 3)), light = tint) }
            }
        }
        // Everything else as simply as Halloween: decorations only peek in along the top edge (as
        // if the room above the picture were decorated), or belong to the sky. Small, soft, partly
        // see-through and lit like the picture; nothing dangles into it.
        Festival.CHRISTMAS -> at(0)?.let { g ->
            val pin = trim(g, w * 0.4f, h * 0.17f, t, tint)
            for (k in 0 until 10) sparkle(pin.at(0.05f + rnd(k, 1) * 0.9f, 0.45f + rnd(k, 2) * 0.4f), spark * 0.55f, twinkle(t, 70 + k) * 0.8f)
        }
        Festival.DIWALI -> at(0)?.let { tor ->
            val pin = trim(tor, w * 0.4f, h * 0.15f, t, tint)
            listOf(0.08f, 0.3f, 0.5f, 0.7f, 0.92f).forEachIndexed { k, fx -> sparkle(pin.at(fx, 0.85f), spark * 0.6f, glint(t, 10 + k) * 0.8f) }
        }
        Festival.LUNAR_NEW_YEAR -> {
            // Three small lanterns hanging just above the picture: only their lower part shows.
            listOf(floatArrayOf(0.12f, 0.2f, 0f), floatArrayOf(0.4f, 0.17f, 1f), floatArrayOf(0.62f, 0.15f, 2f)).forEach { v ->
                at(v[2].toInt())?.let {
                    val ht = h * v[1]
                    val sway = sin(t * 0.5f + v[2] * 2f) * 1.2f + wind(t) * 1f
                    blob(RedGlow, Offset(w * v[0], ht * 0.3f), ht * 0.45f, 0.35f)
                    hang(it.img, w * v[0], -ht * 0.4f, ht, sway, alpha = 0.9f, light = tint)
                }
            }
        }
        Festival.EID -> {
            // A crescent moon in the sky, as Halloween's moon, with a few stars twinkling.
            at(0)?.let {
                val c = Offset(w * 0.46f, h * 0.2f)
                blob(GoldGlow, c, h * 0.2f, 0.7f)
                hang(it.img, c.x, c.y - h * 0.1f, h * 0.2f, alpha = 0.92f, light = tint)
            }
            listOf(floatArrayOf(0.2f, 0.14f), floatArrayOf(0.62f, 0.1f), floatArrayOf(0.33f, 0.3f), floatArrayOf(0.56f, 0.34f)).forEachIndexed { k, v ->
                sparkle(Offset(w * v[0], h * v[1]), spark * 0.8f, 0.3f + 0.7f * twinkle(t, 45 + k))
            }
        }
        Festival.HANUKKAH -> at(3)?.let {
            val pin = trim(it, w * 0.4f, h * 0.055f, t, tint)
            for (k in 0 until 12) {
                val c = if (k % 2 == 0) Color(0xFFBFD8FF) else Color(0xFFFFF4D6)
                sparkle(pin.at(0.045f + k * 0.083f, 0.62f), spark * 0.6f, 0.25f + 0.6f * twinkle(t, 50 + k), c)
            }
        }
        Festival.NEW_YEAR -> at(0)?.let {
            val pin = trim(it, w * 0.4f, h * 0.12f, t, tint)
            for (k in 0 until 7) sparkle(pin.at(0.08f + k * 0.14f, 0.55f), spark * 0.7f, glint(t, 100 + k) * 0.8f)
        }
        Festival.HOLI -> Unit
    }
}
