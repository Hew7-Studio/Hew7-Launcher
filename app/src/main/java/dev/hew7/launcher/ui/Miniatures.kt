package dev.hew7.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import android.content.Context
import android.graphics.BitmapFactory
import org.json.JSONObject
import kotlin.math.roundToInt
import dev.hew7.launcher.data.Festival
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// Little residents of the season: one sits on the weather pill on the home screen, one on the
// glass box of the screensaver. They breathe, blink, look about, groom and wander; they brace
// against gusts and shake off snow; on the home screen they glance up at each button press and
// react when the weather pill is selected. Drawn with light from the top left, soft fur edges and
// a contact shadow, so they sit in the scene rather than on top of it.

/** Who lives on the pill or the box. */
enum class Mini { CAT, REINDEER, SLEIGH, OWL, PENGUIN, LION, CAMEL, ELEPHANT, DREIDEL }

/** Today's festive resident, if the festival has one; ordinary days have none, so it stays a surprise. [saver] picks the screensaver's. */
fun miniFor(festival: Festival?, saver: Boolean): Mini? = when (festival) {
    Festival.CHRISTMAS -> if (saver) Mini.SLEIGH else Mini.REINDEER
    Festival.HALLOWEEN -> Mini.CAT
    Festival.DIWALI -> Mini.OWL
    Festival.NEW_YEAR -> Mini.PENGUIN
    Festival.LUNAR_NEW_YEAR -> Mini.LION
    Festival.EID -> Mini.CAMEL
    Festival.HOLI -> Mini.ELEPHANT
    Festival.HANUKKAH -> Mini.DREIDEL
    null -> null
}


/**
 * Draws [mini] standing on the top edge of [perch] (read each frame, as surfaces move), [size]
 * tall. [poke] changing makes it react; [watchInput] makes it glance up at button presses.
 * While not [running] it sleeps (eyes shut, still).
 */
@Composable
fun Miniature(
    mini: Mini,
    running: Boolean,
    size: Dp,
    perch: () -> Rect?,
    poke: Long = 0L,
    watchInput: Boolean = false,
    scene: Boolean = false,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    val context = LocalContext.current
    // Decoding the strips takes a moment: do it off the main thread, and show nothing until ready
    // (never a drawn stand-in).
    val sprites by produceState<MiniSprites?>(null, mini, scene) {
        value = withContext(Dispatchers.IO) { (if (scene) MiniSprites.load(context, mini, scene = true) else null) ?: MiniSprites.load(context, mini) }
    }
    val sp = sprites ?: return
    val sim = remember(mini, scene, sp) {
        // A screensaver scene (visitor plus its surroundings) stays put on the glass box.
        MiniSim(mini, watchInput, stationary = sp.scene).also { it.sprites = sp }
    }
    LaunchedEffect(poke) { if (poke > 0L) sim.poke() }
    val tick = frames(running) { sim.step(it) }
    Canvas(modifier) { tick; sim.draw(this, perch(), size.toPx(), asleep = !running) }
}

/**
 * A visitor rendered in 3D in Blender: one image strip per animation (idle, walk, graze, look,
 * paw, react, fly), the strip's frame size, and where the feet sit in a frame.
 */
class MiniSprites(val scene: Boolean, val ortho: Float, val anchorX: Float, val anchorY: Float, val size: Int, val clips: Map<String, Clip>) {
    class Clip(val image: ImageBitmap, val frames: Int, val fps: Float, val cols: Int)

    companion object {
        private val cache = HashMap<String, MiniSprites>()

        /** Drops the cached visitors (Hew7 went behind another app); they're read again when needed. */
        @Synchronized
        fun clear() = cache.clear()

        /** The rendered visitor from assets/minis/<name>/, or null if it has none (it's drawn instead). */
        @Synchronized
        fun load(context: Context, mini: Mini, scene: Boolean = false): MiniSprites? {
            val name = mini.name.lowercase() + if (scene) "_scene" else ""
            return cache[name] ?: read(context, name, scene)?.also { cache[name] = it }
        }

        private fun read(context: Context, name: String, scene: Boolean): MiniSprites? = runCatching {
            val dir = "minis/$name"
            val am = context.assets
            val j = JSONObject(am.open("$dir/meta.json").bufferedReader().use { it.readText() })
            val a = j.getJSONArray("anchor")
            val cj = j.getJSONObject("clips")
            // Home-screen visitors show at about 100 px: half-size frames look the same and use a
            // quarter of the memory. Screensaver scenes are bigger on screen and keep full size.
            val sample = if (scene) 1 else 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val clips = cj.keys().asSequence().associateWith { k ->
                val c = cj.getJSONObject(k)
                val img = am.open("$dir/$k.webp").use { BitmapFactory.decodeStream(it, null, opts) }!!.asImageBitmap()
                Clip(img, c.getInt("frames"), c.getDouble("fps").toFloat(), c.optInt("cols", c.getInt("frames")))
            }
            MiniSprites(scene, j.getDouble("ortho").toFloat(), a.getDouble(0).toFloat(), a.getDouble(1).toFloat(), j.getInt("size") / sample, clips)
        }.getOrNull()
    }
}

private enum class Act { IDLE, MOVE, PECK, LOOK, GROOM, FLICK, SHAKE, FLUFF, REACT, HIDE, FLY }

/** One frame's pose, worked out from what the creature is doing. */
private class Pose {
    var t = 0f; var hop = 0f; var head = 0f; var headDown = 0f; var tail = 0f; var blink = 0f
    var wing = 0f; var ear = 0f; var leg = 0f; var walking = false; var fluff = 0f; var breathe = 0f
    var hide = 0f; var mouth = 0f; var paw = 0f; var arm = 0f; var sit = 0f; var shiver = 0f
    var stretch = 0f; var fly = false; var bell = 0f; var nose = 1f; var spin = 0f; var lean = 0f; var letter = 0
}

private class MiniSim(private val mini: Mini, private val watchInput: Boolean, private val stationary: Boolean = false) {
    private val rand = Random(mini.ordinal * 31 + 7)
    private var t = 0f
    private var x = 0.5f
    private var fromX = 0.5f
    private var toX = 0.5f
    private var facing = 1f
    private var act = Act.IDLE
    private var actT = 0f
    private var actDur = 2f
    private var blinkIn = 2f
    private var blinkT = 0f
    private var look = 0f
    private var lookHold = 0f
    private var seenInput = SettleSurfaces.lastInput
    private var flyIn = 150f + rand.nextFloat() * 90f
    private var foot = Offset.Zero
    private var unit = 0f
    // Loose bits (screen pixels): x, y, vx, vy, life, kind (0 snow, 1 gold sparkle, 2 colour), colour.
    private val bits = ArrayList<FloatArray>()
    private val p = Pose()
    var sprites: MiniSprites? = null
    private val snowy = mini == Mini.REINDEER || mini == Mini.SLEIGH || mini == Mini.PENGUIN
    private var spinA = 0f
    private var letter = rand.nextInt(4)
    private var burst = false

    private fun start(a: Act, dur: Float) { act = a; actT = 0f; actDur = dur }

    private fun move(dist: Float, dur: Float) {
        if (stationary) { start(Act.IDLE, dur.coerceAtLeast(2f)); return }
        val dir = if (rand.nextBoolean()) 1f else -1f
        var to = x + dir * dist
        if (to !in 0.08f..0.92f) to = x - dir * dist
        to = to.coerceIn(0.08f, 0.92f)
        if (abs(to - x) < 0.02f) { start(Act.IDLE, 1f); return }
        facing = if (to > x) 1f else -1f
        fromX = x; toX = to
        start(Act.MOVE, dur)
    }

    fun poke() {
        lookHold = 3f
        if (act == Act.FLY) return
        when (mini) {
            Mini.CAT -> start(Act.REACT, 1.6f)
            Mini.REINDEER, Mini.SLEIGH -> start(Act.REACT, 1.3f)
            Mini.DREIDEL -> if (act != Act.FLICK && act != Act.REACT) start(Act.REACT, 5f)
            Mini.ELEPHANT -> start(Act.REACT, 2f)
            else -> start(Act.REACT, 1.4f)
        }
        burst = false
    }

    private fun next() {
        val r = rand.nextFloat()
        when (mini) {
            Mini.CAT -> when {
                r < 0.25f -> start(Act.GROOM, 3f)
                r < 0.45f -> start(Act.FLICK, 2f)
                r < 0.6f -> start(Act.LOOK, 2.2f)
                r < 0.7f -> move(0.2f, 2.6f)
                else -> start(Act.IDLE, 2f + rand.nextFloat() * 3f)
            }
            Mini.REINDEER -> when {
                r < 0.25f -> start(Act.PECK, 2.4f)
                r < 0.4f -> start(Act.LOOK, 1.8f)
                r < 0.55f -> move(0.2f, 2.2f)
                r < 0.65f -> start(Act.IDLE, 1.5f)
                r < 0.75f -> start(Act.GROOM, 1.4f)
                else -> start(Act.IDLE, 1.5f + rand.nextFloat() * 2f)
            }
            Mini.OWL -> when {
                r < 0.3f -> start(Act.LOOK, 2.4f)
                r < 0.45f -> start(Act.FLICK, 1f)
                r < 0.55f -> start(Act.GROOM, 1.6f)
                r < 0.62f -> move(0.12f, 0.5f)
                else -> start(Act.IDLE, 1.5f + rand.nextFloat() * 3f)
            }
            Mini.PENGUIN -> when {
                r < 0.3f -> move(0.18f, 2.2f)
                r < 0.5f -> start(Act.LOOK, 2f)
                r < 0.62f -> start(Act.FLICK, 1f)
                else -> start(Act.IDLE, 1.5f + rand.nextFloat() * 2.5f)
            }
            Mini.LION -> when {
                r < 0.3f -> move(0.3f, 1.6f)
                r < 0.5f -> start(Act.LOOK, 2f)
                r < 0.65f -> start(Act.PECK, 1.6f)
                r < 0.75f -> start(Act.IDLE, 1.5f)
                else -> start(Act.IDLE, 1.2f + rand.nextFloat() * 2f)
            }
            Mini.CAMEL -> when {
                r < 0.3f -> start(Act.PECK, 3f)
                r < 0.5f -> start(Act.LOOK, 2.2f)
                r < 0.65f -> move(0.2f, 3f)
                r < 0.75f -> start(Act.FLICK, 1f)
                else -> start(Act.IDLE, 2f + rand.nextFloat() * 3f)
            }
            Mini.ELEPHANT -> when {
                r < 0.25f -> move(0.2f, 2.6f)
                r < 0.4f -> start(Act.FLICK, 1.5f)
                r < 0.6f -> start(Act.PECK, 2.5f)
                r < 0.75f -> start(Act.LOOK, 2f)
                else -> start(Act.IDLE, 1.5f + rand.nextFloat() * 2.5f)
            }
            Mini.DREIDEL -> {
                if (act == Act.FLICK || act == Act.REACT) letter = rand.nextInt(4)
                if (r < 0.3f) start(Act.FLICK, 5f) else start(Act.IDLE, 6f + rand.nextFloat() * 8f)
            }
            Mini.SLEIGH -> when {
                r < 0.25f -> start(Act.LOOK, 2.4f)
                r < 0.45f -> start(Act.PECK, 2.4f)
                r < 0.55f -> start(Act.IDLE, 1.5f)
                r < 0.65f -> start(Act.GROOM, 1.4f)
                else -> start(Act.IDLE, 2f + rand.nextFloat() * 2f)
            }
        }
    }

    fun step(dt: Float) {
        t += dt
        actT += dt
        if (blinkT > 0f) blinkT -= dt else {
            blinkIn -= dt
            if (blinkIn <= 0f) { blinkT = 0.16f; blinkIn = 2f + rand.nextFloat() * 4f }
        }
        if (watchInput) {
            val li = SettleSurfaces.lastInput
            if (li != seenInput) { seenInput = li; lookHold = 2.5f }
        }
        lookHold -= dt
        look += ((if (lookHold > 0f) 1f else 0f) - look) * min(1f, dt * 5f)

        // Now and then Santa's team takes off for a lap of the sky.
        if (mini == Mini.SLEIGH && act != Act.FLY) {
            flyIn -= dt
            if (flyIn <= 0f) { flyIn = 180f + rand.nextFloat() * 120f; start(Act.FLY, 11f) }
        }
        if (act == Act.MOVE) x = fromX + (toX - fromX) * smooth(actT / actDur)
        if (mini == Mini.DREIDEL && (act == Act.FLICK || act == Act.REACT)) spinA += (40f * (1f - actT / actDur) + 2f) * dt
        if (actT >= actDur) next()

        val s = unit
        if (s > 0f) {
            if (act == Act.SHAKE && snowy && rand.nextFloat() < dt * 30f) {
                bits += floatArrayOf(foot.x + (rand.nextFloat() - 0.5f) * s, foot.y - s * (0.4f + rand.nextFloat() * 0.5f), (rand.nextFloat() - 0.5f) * s * 2f, -s * rand.nextFloat(), 0.9f, 0f, 0f)
            }
            if (act == Act.REACT && (mini == Mini.REINDEER || mini == Mini.SLEIGH) && rand.nextFloat() < dt * 18f) {
                val bx = if (mini == Mini.SLEIGH) 1.2f else 0.42f
                bits += floatArrayOf(foot.x + bx * s * facing, foot.y - 0.7f * s, (rand.nextFloat() - 0.5f) * s, -s * 0.8f, 0.8f, 1f, 0f)
            }
            // New Year's party popper and Holi's trunkful of colour.
            if (act == Act.REACT && mini == Mini.PENGUIN && !burst && actT > 0.4f) { // after the pill has opened
                burst = true
                repeat(40) { bits += colourBit(foot + Offset(0.3f * s * facing, -1.0f * s), s * 1.6f) }
            }
            if (act == Act.REACT && mini == Mini.ELEPHANT && actT > 0.4f && rand.nextFloat() < dt * 45f) {
                bits += colourBit(foot + Offset(0.78f * s * facing, -1.05f * s), s * 1.1f)
            }
            if (act == Act.REACT && mini == Mini.LION && rand.nextFloat() < dt * 15f) {
                bits += floatArrayOf(foot.x + 0.3f * s * facing + (rand.nextFloat() - 0.5f) * s * 0.6f, foot.y - 0.9f * s, (rand.nextFloat() - 0.5f) * s, -s * 0.8f, 0.8f, 1f, 0f)
            }
            if (act == Act.FLY && rand.nextFloat() < dt * 40f) {
                bits += floatArrayOf(foot.x + s * 1.3f + (rand.nextFloat() - 0.5f) * s * 0.3f, foot.y - s * 0.1f, 0f, s * 0.2f, 1.4f, 1f, 0f)
            }
        }
        val it = bits.iterator()
        while (it.hasNext()) {
            val b = it.next()
            b[4] -= dt
            if (b[5] == 0f) b[3] += unit * 4f * dt
            if (b[5] == 2f) { b[3] += unit * 3f * dt; b[2] *= 1f - dt * 1.5f }
            b[0] += b[2] * dt; b[1] += b[3] * dt
            if (b[4] <= 0f) it.remove()
        }
        if (bits.size > 120) bits.subList(0, bits.size - 120).clear()
    }

    private fun colourBit(at: Offset, speed: Float): FloatArray {
        val a = -Pi / 2 + (rand.nextFloat() - 0.5f) * 1.6f
        val v = speed * (0.5f + rand.nextFloat())
        return floatArrayOf(at.x, at.y, cos(a) * v, sin(a) * v, 1.2f + rand.nextFloat() * 0.6f, 2f, rand.nextInt(ConfettiColours.size).toFloat())
    }

    /** Height in creature units, with room for a small hop. */
    private fun tall() = sprites?.let { it.anchorY * it.ortho + 0.1f } ?: when (mini) {
        Mini.CAT -> 1.75f
        Mini.REINDEER -> 1.95f
        Mini.SLEIGH -> 1.5f
        Mini.OWL -> 1.35f
        Mini.PENGUIN -> 1.6f
        Mini.LION -> 1.35f
        Mini.CAMEL -> 1.6f
        Mini.ELEPHANT -> 1.35f
        Mini.DREIDEL -> 1.1f
    }

    private fun half() = when (mini) {
        Mini.CAT -> 0.55f
        Mini.SLEIGH -> 1.55f
        Mini.OWL -> 0.75f
        Mini.PENGUIN -> 0.45f
        Mini.DREIDEL -> 0.4f
        Mini.LION, Mini.CAMEL -> 0.85f
        else -> 0.78f
    }

    fun draw(s: DrawScope, perch: Rect?, size: Float, asleep: Boolean) = with(s) {
        // Near the top of the screen there may be less room above the perch than the creature is tall.
        val size = min(size, perch?.let { it.top * 0.92f / tall() } ?: size)
        unit = size
        if (perch == null || perch.width < size * 2f * half()) { drawBits(); return@with }
        val half = half() * size
        val home = Offset(perch.left + half + x * (perch.width - 2 * half), perch.top)
        var pos = home
        var tilt = 0f
        var face = facing
        if (act == Act.FLY) {
            val k = (actT / actDur).coerceIn(0f, 1f)
            face = -1f
            val off = 3.5f * size * 1.6f
            if (k < 0.45f) {
                val q = k / 0.45f
                pos = bezier(home, Offset(home.x, this.size.height * 0.2f), Offset(-off, this.size.height * 0.15f), q * q)
                tilt = 12f * (1f - q)
            } else if (k < 0.55f) {
                pos = Offset(-1e5f, 0f)
            } else {
                val q = (k - 0.55f) / 0.45f
                val e = 1f - (1f - q) * (1f - q)
                pos = bezier(Offset(this.size.width + off, this.size.height * 0.1f), Offset(home.x + this.size.width * 0.15f, this.size.height * 0.12f), home, e)
                tilt = -8f * sin(q * PI.toFloat())
            }
            if (k >= 0.99f) facing = -1f
        }
        foot = pos
        pose(asleep)
        if (act != Act.FLY) {
            val a = 0.3f * (1f - p.hop * 1.6f).coerceIn(0.35f, 1f)
            drawOval(Color.Black.copy(alpha = a), Offset(pos.x - half * 0.85f, pos.y - size * 0.05f), Size(half * 1.7f, size * 0.1f))
        }
        sprites?.let { sp ->
            drawSprite(sp, pos, size, face, asleep, tilt)
            drawBits()
            return@with
        }
        translate(pos.x, pos.y - p.hop * size) {
            rotate(tilt + p.shiver, Offset.Zero) {
                scale(size * face, size, Offset.Zero) {
                    when (mini) {
                        Mini.CAT -> cat(p)
                        Mini.REINDEER -> reindeer(p)
                        Mini.SLEIGH -> sleigh(p)
                        Mini.OWL -> owl(p)
                        Mini.PENGUIN -> penguin(p)
                        Mini.LION -> lion(p)
                        Mini.CAMEL -> camel(p)
                        Mini.ELEPHANT -> elephant(p)
                        Mini.DREIDEL -> dreidel(p)
                    }
                }
            }
        }
        drawBits()
    }

    /** Plays the rendered clip for what it's doing: loops for idle, walk and flight, once through for the rest. */
    private fun DrawScope.drawSprite(sp: MiniSprites, pos: Offset, size: Float, face: Float, asleep: Boolean, tilt: Float) {
        val (name, loop) = if (asleep) "idle" to true else when (act) {
            Act.MOVE -> "walk" to true
            Act.PECK -> "graze" to false
            Act.LOOK -> "look" to false
            Act.GROOM -> "paw" to false
            Act.REACT -> "react" to false
            Act.FLY -> "fly" to true
            Act.FLICK -> if (mini == Mini.DREIDEL) "graze" to false else "idle" to true // the dreidel's own spin
            else -> "idle" to true
        }
        val clip = sp.clips[name] ?: sp.clips["idle"] ?: return
        val frame = when {
            asleep -> (clip.frames * 3 / 4).coerceAtMost(clip.frames - 1) // the blink: eyes shut
            loop -> ((if (name == "idle") t else actT) * clip.fps).toInt() % clip.frames
            else -> ((actT / actDur) * clip.frames).toInt().coerceIn(0, clip.frames - 1)
        }
        val dim = size * sp.ortho
        val px = dim.roundToInt()
        translate(pos.x, pos.y) {
            rotate(tilt, Offset.Zero) {
                scale(face, 1f, Offset.Zero) {
                    drawImage(
                        clip.image, IntOffset((frame % clip.cols) * sp.size, (frame / clip.cols) * sp.size), IntSize(sp.size, sp.size),
                        IntOffset((-sp.anchorX * dim).roundToInt(), (-sp.anchorY * dim).roundToInt()), IntSize(px, px),
                        filterQuality = FilterQuality.Medium,
                    )
                }
            }
        }
    }

    private fun DrawScope.drawBits() {
        val s = unit / 40f
        for (b in bits) {
            val a = b[4].coerceIn(0f, 1f)
            if (b[5] == 0f) {
                drawCircle(Color.White.copy(alpha = 0.9f * a), 1.6f * s, Offset(b[0], b[1]))
            } else if (b[5] == 2f) {
                drawCircle(ConfettiColours[b[6].toInt()].copy(alpha = 0.9f * a), 1.8f * s, Offset(b[0], b[1]))
            } else {
                drawCircle(Color(0xFFFFE08A).copy(alpha = 0.25f * a), 4f * s, Offset(b[0], b[1]))
                drawCircle(Color(0xFFFFF6D0).copy(alpha = a), 1.3f * s, Offset(b[0], b[1]))
            }
        }
    }

    private fun pose(asleep: Boolean) {
        val k = (actT / actDur).coerceIn(0f, 1f)
        val bell = sin(k * PI.toFloat())
        p.t = t; p.hop = 0f; p.head = 0f; p.headDown = 0f; p.wing = 0f; p.leg = 0f; p.walking = false
        p.fluff = 0f; p.hide = 0f; p.mouth = 0f; p.paw = 0f; p.arm = 0f; p.sit = 0f; p.shiver = 0f
        p.stretch = 0f; p.fly = false; p.bell = 0f
        p.breathe = sin(t * 2.4f) * 0.015f
        p.blink = if (asleep || blinkT > 0f) 1f else 0f
        p.tail = sin(t * 1.1f) * 0.25f + wind(t) * 0.3f
        p.ear = sin(t * 0.7f) * 0.1f + wind(t) * 0.25f
        p.nose = 0.75f + 0.25f * sin(t * 3f)
        p.spin = spinA; p.letter = letter
        p.lean = 28f
        if (mini == Mini.DREIDEL && (act == Act.FLICK || act == Act.REACT)) {
            p.lean = if (k < 0.85f) sin(t * 9f) * (3f + 10f * k * k) else 28f * (k - 0.85f) / 0.15f
        }
        if (asleep) { p.headDown = 0.25f; return }
        when (act) {
            Act.MOVE -> when (mini) {
                Mini.OWL -> p.hop = bell * 0.15f
                Mini.LION -> { p.hop = abs(sin(k * PI.toFloat() * 4f)) * 0.12f; p.walking = true; p.leg = t * 10f }
                else -> { p.walking = true; p.leg = t * 9f }
            }
            Act.PECK -> when (mini) {
                Mini.REINDEER, Mini.SLEIGH, Mini.LION, Mini.OWL -> p.headDown = min(1f, bell * 2f)
                Mini.CAMEL -> p.mouth = sin(t * 6f)
                Mini.ELEPHANT -> p.headDown = sin(actT * 2.5f)
                else -> Unit
            }
            Act.LOOK -> {
                p.head = sin(actT * 2.2f) * 14f
                when (mini) {
                    Mini.OWL -> p.head = sin(actT * 1.5f) * 35f
                    Mini.CAT -> p.blink = maxOf(p.blink, min(1f, bell * 1.6f))
                    Mini.SLEIGH -> p.arm = min(1f, bell * 3f)
                    else -> Unit
                }
            }
            Act.GROOM -> {
                p.paw = if (mini == Mini.REINDEER || mini == Mini.SLEIGH) sin(t * 10f) else 1f
                if (mini != Mini.REINDEER && mini != Mini.SLEIGH) p.headDown = 0.3f + 0.1f * sin(t * 10f)
            }
            Act.FLICK -> when (mini) {
                Mini.OWL -> p.wing = bell * 0.6f
                Mini.PENGUIN -> p.wing = abs(sin(actT * 14f)) * bell
                Mini.ELEPHANT -> p.ear += sin(actT * 12f) * bell
                else -> p.tail += sin(actT * 22f) * bell * 1.2f
            }
            Act.SHAKE -> p.shiver = sin(t * 55f) * bell * 6f
            Act.FLUFF -> { p.fluff = min(1f, bell * 3f); p.shiver = sin(t * 40f) * min(1f, bell * 3f) * 1.5f }
            Act.REACT -> when (mini) {
                Mini.CAT -> { p.mouth = bell; p.ear -= 0.3f; p.tail += sin(actT * 8f) * bell }
                Mini.REINDEER, Mini.SLEIGH -> { p.hop = abs(sin(k * PI.toFloat() * 2f)) * 0.25f; p.bell = bell; p.nose = 1.6f }
                Mini.OWL -> { p.hop = bell * 0.2f; p.wing = abs(sin(actT * 20f)) * bell }
                Mini.PENGUIN -> { p.wing = abs(sin(actT * 20f)) * bell; p.mouth = bell; p.hop = bell * 0.15f }
                Mini.LION -> { p.hop = abs(sin(k * PI.toFloat() * 3f)) * 0.2f; p.mouth = abs(sin(actT * 14f)) * bell; if (sin(actT * 25f) > 0f) p.blink = 1f }
                Mini.CAMEL -> { p.headDown = -0.4f * bell; p.hop = bell * 0.08f }
                Mini.ELEPHANT -> p.arm = min(1f, bell * 3f)
                Mini.DREIDEL -> Unit
            }
            Act.HIDE -> p.hide = if (k < 0.12f) k / 0.12f else if (k > 0.6f) 1f - (k - 0.6f) / 0.4f else 1f
            Act.FLY -> { p.fly = true; p.walking = false }
            Act.IDLE -> Unit
        }
        p.head -= 10f * look
    }
}

private fun smooth(k: Float): Float { val c = k.coerceIn(0f, 1f); return c * c * (3 - 2 * c) }

private fun bezier(a: Offset, c: Offset, b: Offset, q: Float): Offset {
    val m = 1 - q
    return Offset(m * m * a.x + 2 * m * q * c.x + q * q * b.x, m * m * a.y + 2 * m * q * c.y + q * q * b.y)
}

// ---------- drawing helpers (creature space: feet at 0,0, 1 = the creature's height, facing right) ----------

private data class LitKey(val light: Color, val dark: Color, val c: Offset, val r: Float)
private val litCache = HashMap<LitKey, Brush>()

/** Shading lit from the top left; brushes are kept, so their shaders aren't rebuilt every frame. */
private fun lit(light: Color, dark: Color, c: Offset, r: Float) =
    litCache.getOrPut(LitKey(light, dark, c, r)) { Brush.radialGradient(listOf(light, dark), center = c, radius = r) }

private fun DrawScope.oval(c: Offset, rx: Float, ry: Float, brush: Brush) = drawOval(brush, Offset(c.x - rx, c.y - ry), Size(rx * 2, ry * 2))
private fun DrawScope.oval(c: Offset, rx: Float, ry: Float, color: Color) = drawOval(color, Offset(c.x - rx, c.y - ry), Size(rx * 2, ry * 2))

/** Short hairs standing out along part of an ellipse's edge, so it reads as fur or feathers, not a flat shape. */
private fun fur(cx: Float, cy: Float, rx: Float, ry: Float, n: Int, len: Float, a0: Float, a1: Float, seed: Int) = Path().apply {
    val r = Random(seed)
    for (i in 0 until n) {
        val a = a0 + (a1 - a0) * (i + r.nextFloat()) / n
        val px = cx + cos(a) * rx
        val py = cy + sin(a) * ry
        var nx = cos(a) / rx
        var ny = sin(a) / ry
        val m = sqrt(nx * nx + ny * ny)
        nx /= m; ny /= m
        val tw = (r.nextFloat() - 0.5f) * 0.6f
        val tx = nx * cos(tw) - ny * sin(tw)
        val ty = nx * sin(tw) + ny * cos(tw)
        val l = len * (0.5f + r.nextFloat())
        moveTo(px - nx * l * 0.7f, py - ny * l * 0.7f)
        lineTo(px + tx * l * 0.55f, py + ty * l * 0.55f)
    }
}

private val Pi = PI.toFloat()

private fun DrawScope.eye(c: Offset, r: Float, blink: Float, iris: Color = Color(0xFF120E0C)) {
    if (blink > 0.5f) {
        drawLine(Color(0xFF1A1410), c - Offset(r, -r * 0.2f), c + Offset(r, r * 0.2f), r * 0.45f, StrokeCap.Round)
        return
    }
    drawCircle(iris, r, c)
    drawCircle(Color.White.copy(alpha = 0.9f), r * 0.32f, c + Offset(-r * 0.3f, -r * 0.35f))
    drawCircle(Color.White.copy(alpha = 0.45f), r * 0.14f, c + Offset(r * 0.35f, r * 0.3f))
}

private fun fs(w: Float) = Stroke(w, cap = StrokeCap.Round)

// ---------- black cat in a witch's hat (Halloween) ----------

private val CatGlow = glow(Color(0xFFD8F060).copy(alpha = 0.5f), 0.3f, 0.4f)
private val CatRim = Path().apply {
    addPath(fur(-0.14f, -0.28f, 0.33f, 0.28f, 40, 0.03f, -Pi * 0.95f, -Pi * 0.35f, 11))
    addPath(fur(0.1f, -0.54f, 0.19f, 0.36f, 30, 0.03f, -Pi * 0.9f, -Pi * 0.5f, 12))
}
private val CatEarBack = Path().apply { moveTo(-0.15f, -0.08f); lineTo(-0.11f, -0.3f); lineTo(-0.01f, -0.14f); close() }
private val CatEarFront = Path().apply { moveTo(0.03f, -0.14f); lineTo(0.11f, -0.31f); lineTo(0.16f, -0.06f); close() }
private val CatEarInner = Path().apply { moveTo(0.06f, -0.13f); lineTo(0.11f, -0.25f); lineTo(0.13f, -0.09f); close() }
private val HatCone = Path().apply {
    moveTo(-0.14f, -0.01f); quadraticTo(-0.05f, -0.2f, -0.02f, -0.36f)
    quadraticTo(0.02f, -0.44f, 0.15f, -0.42f); quadraticTo(0.05f, -0.32f, 0.13f, -0.01f); close()
}

private fun DrawScope.cat(p: Pose) {
    val base = Color(0xFF17151D)
    val body = lit(Color(0xFF34323F), Color(0xFF0C0B10), Offset(-0.2f, -0.6f), 0.7f)
    val tip = p.tail
    val tail = Path().apply {
        moveTo(-0.38f, -0.06f); quadraticTo(-0.1f, 0.04f, 0.2f, 0f)
        quadraticTo(0.42f, -0.03f, 0.44f + tip * 0.06f, -0.16f - abs(tip) * 0.05f)
    }
    drawPath(tail, base, style = fs(0.09f))
    drawPath(tail, Color(0x336A6880), style = fs(0.02f))
    oval(Offset(-0.14f, -0.28f), 0.33f, 0.28f, body)
    scale(1f, 1f + p.breathe, Offset.Zero) { oval(Offset(0.1f, -0.54f), 0.19f, 0.36f, body) }
    drawLine(base, Offset(0.06f, -0.3f), Offset(0.06f, -0.02f), 0.08f, StrokeCap.Round)
    if (p.paw > 0.5f) drawLine(base, Offset(0.16f, -0.45f), Offset(0.3f, -0.85f + sin(p.t * 10f) * 0.03f), 0.07f, StrokeCap.Round)
    else drawLine(base, Offset(0.16f, -0.3f), Offset(0.17f, -0.02f), 0.08f, StrokeCap.Round)
    drawPath(CatRim, Color(0x667A7890), style = fs(0.018f))
    translate(0.2f, -0.98f + p.headDown * 0.12f) {
        rotate(p.head + p.headDown * 25f, Offset.Zero) {
            rotate(p.ear * 20f, Offset(-0.08f, -0.12f)) { drawPath(CatEarBack, base) }
            drawPath(CatEarFront, base)
            drawPath(CatEarInner, Color(0xFF3A262E))
            oval(Offset.Zero, 0.2f, 0.17f, lit(Color(0xFF36343F), Color(0xFF0C0B10), Offset(-0.06f, -0.08f), 0.3f))
            oval(Offset(0.1f, 0.06f), 0.1f, 0.07f, Color(0xFF201E28))
            val open = 1f - p.blink
            if (open > 0.1f) {
                blob(CatGlow, Offset(0.08f, -0.03f), 0.12f, 0.6f * open)
                oval(Offset(0.08f, -0.03f), 0.055f, 0.04f * open, lit(Color(0xFFF2FF8A), Color(0xFF86A820), Offset(0.07f, -0.04f), 0.07f))
                oval(Offset(0.09f, -0.03f), 0.012f, 0.032f * open, Color.Black)
                drawCircle(Color.White.copy(alpha = 0.8f), 0.009f, Offset(0.07f, -0.045f))
                oval(Offset(0.175f, -0.03f), 0.018f, 0.03f * open, lit(Color(0xFFE2F07A), Color(0xFF6E8A18), Offset(0.17f, -0.04f), 0.04f))
            } else {
                drawLine(Color(0xFF4A4858), Offset(0.03f, -0.03f), Offset(0.13f, -0.02f), 0.014f, StrokeCap.Round)
            }
            drawPath(Path().apply { moveTo(0.18f, 0.03f); lineTo(0.215f, 0.03f); lineTo(0.2f, 0.055f); close() }, Color(0xFF4A2E36))
            for (k in -1..1) drawLine(Color(0x77FFFFFF), Offset(0.17f, 0.07f), Offset(0.34f, 0.05f + k * 0.04f), 0.005f)
            if (p.mouth > 0.05f) oval(Offset(0.15f, 0.1f), 0.03f, 0.025f * p.mouth, Color(0xFF5A2030))
            translate(-0.02f, -0.15f) {
                rotate(-14f, Offset.Zero) {
                    oval(Offset.Zero, 0.27f, 0.05f, Color(0xFF1E1628))
                    drawPath(HatCone, lit(Color(0xFF4A3864), Color(0xFF140E1C), Offset(-0.06f, -0.3f), 0.4f))
                    drawRect(Color(0xFFE07A20), Offset(-0.125f, -0.07f), Size(0.25f, 0.045f))
                    drawRect(Color(0xFFF2C14A), Offset(-0.02f, -0.075f), Size(0.04f, 0.055f), style = Stroke(0.012f))
                }
            }
        }
    }
}

// ---------- reindeer (Christmas, home) ----------

private val Antler = Path().apply {
    moveTo(-0.02f, -0.06f); cubicTo(-0.12f, -0.28f, -0.04f, -0.44f, -0.2f, -0.6f)
    moveTo(-0.07f, -0.24f); lineTo(0.05f, -0.36f)
    moveTo(-0.08f, -0.38f); lineTo(0.02f, -0.52f)
    moveTo(-0.15f, -0.52f); lineTo(-0.08f, -0.66f)
    moveTo(-0.04f, -0.13f); lineTo(0.06f, -0.17f)
}
private val DeerFur = fur(0f, -0.58f, 0.45f, 0.2f, 44, 0.035f, -Pi * 0.95f, -Pi * 0.05f, 13)
private val NoseGlow = glow(Color(0xFFFF4A3A).copy(alpha = 0.6f), 0.25f, 0.35f)

private fun DrawScope.reindeer(p: Pose) {
    val legC = Color(0xFF4A321E)
    val farC = Color(0xFF34220F)
    fun leg(hip: Offset, ang: Float, c: Color, w: Float) {
        val a = ang * Pi / 180f
        val knee = hip + Offset(sin(a) * 0.25f, cos(a) * 0.25f)
        val a2 = ang * 0.3f * Pi / 180f
        val hoof = knee + Offset(sin(a2) * 0.25f, cos(a2) * 0.25f)
        drawLine(c, hip, knee, w, StrokeCap.Round)
        drawLine(c, knee, hoof, w * 0.7f, StrokeCap.Round)
        drawOval(Color(0xFF1E1610), hoof - Offset(0.035f, 0.02f), Size(0.07f, 0.035f))
    }
    fun swing(i: Int, front: Boolean) = when {
        p.fly -> if (front) 55f else -55f
        p.walking -> sin(p.leg + i * Pi / 2f) * 22f
        else -> 0f
    }
    leg(Offset(-0.26f, -0.5f), swing(1, false), farC, 0.065f)
    leg(Offset(0.28f, -0.5f), swing(3, true), farC, 0.065f)
    val f = 1f + p.breathe
    scale(1f, f, Offset(0f, -0.5f)) {
        oval(Offset(0f, -0.58f), 0.45f, 0.2f, lit(Color(0xFFB88C60), Color(0xFF5A3A20), Offset(-0.12f, -0.72f), 0.6f))
        oval(Offset(0.02f, -0.44f), 0.32f, 0.06f, Color(0x80EADCC6))
        drawPath(DeerFur, Color(0x44E8D0B0), style = fs(0.012f))
    }
    oval(Offset(-0.42f, -0.6f), 0.06f, 0.08f, Color(0xFFEDE4D6))
    rotate(p.tail * 20f, Offset(-0.44f, -0.66f)) { oval(Offset(-0.48f, -0.66f), 0.04f, 0.025f, Color(0xFFEDE4D6)) }
    leg(Offset(-0.34f, -0.52f), swing(0, false), legC, 0.075f)
    val nearFront = if (p.paw != 0f && !p.walking && !p.fly) 25f + p.paw * 20f else swing(2, true)
    leg(Offset(0.2f, -0.52f), nearFront, legC, 0.075f)
    val hd = p.headDown
    val hc = Offset(0.5f + hd * 0.1f, -1.0f + hd * 0.62f)
    val neck = Path().apply {
        moveTo(0.22f, -0.66f)
        quadraticTo(0.36f, -0.86f + hd * 0.3f, hc.x - 0.08f, hc.y - 0.02f)
        lineTo(hc.x + 0.06f, hc.y + 0.03f)
        quadraticTo(0.5f, -0.76f + hd * 0.2f, 0.42f, -0.5f)
        close()
    }
    drawPath(neck, lit(Color(0xFFB08458), Color(0xFF5A3A20), Offset(0.3f, -0.85f), 0.5f))
    drawPath(
        Path().apply { moveTo(0.42f, -0.52f); quadraticTo(0.5f, -0.76f + hd * 0.2f, hc.x + 0.04f, hc.y + 0.04f) },
        Color(0x99EDE4D6), style = fs(0.05f),
    )
    val collar = Offset(0.4f + hd * 0.05f, -0.78f + hd * 0.25f)
    drawLine(Color(0xFFB01E1E), collar - Offset(0.07f, 0.03f), collar + Offset(0.08f, 0.02f), 0.05f, StrokeCap.Round)
    rotate(sin(p.t * 3f) * 8f + p.bell * sin(p.t * 40f) * 30f, collar) {
        val b = collar + Offset(0.02f, 0.06f)
        drawCircle(lit(Color(0xFFFFE08A), Color(0xFFA07018), b - Offset(0.015f, 0.015f), 0.05f), 0.04f, b)
        drawLine(Color(0xFF6A4810), b + Offset(0f, 0.015f), b + Offset(0f, 0.035f), 0.01f)
    }
    translate(hc.x, hc.y) {
        rotate(p.head + hd * 55f, Offset.Zero) {
            translate(0.04f, 0f) { drawPath(Antler, Color(0xFFA89474), style = fs(0.03f)) }
            rotate(-20f + p.ear * 30f, Offset(-0.04f, -0.04f)) { oval(Offset(-0.12f, -0.07f), 0.07f, 0.03f, Color(0xFF7A5434)) }
            rotate(22f, Offset.Zero) { oval(Offset(0.06f, 0f), 0.17f, 0.09f, lit(Color(0xFFB88C60), Color(0xFF5A3A20), Offset(0.02f, -0.06f), 0.2f)) }
            oval(Offset(0.18f, 0.07f), 0.07f, 0.055f, Color(0xFF6A4A30))
            blob(NoseGlow, Offset(0.24f, 0.08f), 0.22f * p.nose, 0.7f)
            drawCircle(lit(Color(0xFFFF8070), Color(0xFFB01010), Offset(0.23f, 0.07f), 0.05f), 0.038f, Offset(0.24f, 0.08f))
            drawCircle(Color.White.copy(alpha = 0.6f), 0.01f, Offset(0.23f, 0.065f))
            eye(Offset(0.03f, -0.02f), 0.03f, p.blink)
            drawPath(Antler, Color(0xFFDCC8A4), style = fs(0.036f))
        }
    }
}

// ---------- Santa's sleigh and reindeer (Christmas, screensaver) ----------

private val SleighBody = Path().apply {
    moveTo(-1.3f, -0.18f); lineTo(-0.3f, -0.18f)
    cubicTo(-0.1f, -0.18f, -0.06f, -0.46f, -0.2f, -0.56f)
    quadraticTo(-0.3f, -0.62f, -0.36f, -0.5f)
    lineTo(-0.46f, -0.42f); lineTo(-1.1f, -0.42f)
    quadraticTo(-1.3f, -0.42f, -1.36f, -0.72f)
    quadraticTo(-1.46f, -0.5f, -1.3f, -0.18f)
    close()
}
private val SleighTrim = Path().apply {
    moveTo(-1.36f, -0.7f); quadraticTo(-1.3f, -0.42f, -1.1f, -0.42f)
    lineTo(-0.46f, -0.42f); lineTo(-0.36f, -0.5f); quadraticTo(-0.3f, -0.62f, -0.2f, -0.56f)
}
private val SleighScroll = Path().apply { moveTo(-1.2f, -0.28f); cubicTo(-1.0f, -0.36f, -0.8f, -0.2f, -0.6f, -0.3f); moveTo(-0.6f, -0.3f); quadraticTo(-0.5f, -0.36f, -0.45f, -0.28f) }
private val Runner = Path().apply { moveTo(-1.45f, -0.02f); lineTo(-0.2f, -0.02f); cubicTo(0.02f, -0.02f, 0.06f, -0.26f, -0.08f, -0.3f) }
private val BeardFur = fur(-0.68f, -0.82f, 0.13f, 0.11f, 30, 0.035f, 0f, Pi, 14)
private val Gold = Color(0xFFE2B455)
private val SleighPaint = Brush.verticalGradient(listOf(Color(0xFFE0382E), Color(0xFF6A0C0A)), -0.7f, -0.18f)

private fun DrawScope.sleigh(p: Pose) {
    // Sack of presents behind Santa.
    oval(Offset(-1.12f, -0.55f), 0.2f, 0.22f, lit(Color(0xFFA67A48), Color(0xFF5A3A1C), Offset(-1.18f, -0.66f), 0.3f))
    drawRoundRect(Color(0xFF3A8A5A), Offset(-1.22f, -0.84f), Size(0.11f, 0.11f), CornerRadius(0.01f))
    drawLine(Gold, Offset(-1.165f, -0.84f), Offset(-1.165f, -0.73f), 0.015f)
    drawRoundRect(Color(0xFF2A5AB0), Offset(-1.08f, -0.88f), Size(0.09f, 0.13f), CornerRadius(0.01f))
    drawLine(Color(0xFFF2F2F2), Offset(-1.08f, -0.82f), Offset(-0.99f, -0.82f), 0.015f)
    // Santa.
    oval(Offset(-0.74f, -0.58f), 0.2f, 0.22f, lit(Color(0xFFE8443A), Color(0xFF7A0E0C), Offset(-0.8f, -0.7f), 0.3f))
    drawLine(Color(0xFF1A1414), Offset(-0.92f, -0.5f), Offset(-0.56f, -0.5f), 0.05f)
    drawRect(Gold, Offset(-0.66f, -0.53f), Size(0.06f, 0.06f), style = Stroke(0.015f))
    val shoulder = Offset(-0.66f, -0.7f)
    val reins = Offset(-0.46f, -0.58f)
    val wave = Offset(-0.52f + sin(p.t * 10f) * 0.05f, -1.02f)
    val hand = Offset(reins.x + (wave.x - reins.x) * p.arm, reins.y + (wave.y - reins.y) * p.arm)
    if (p.arm < 0.9f) drawLine(Color(0xFF5A2E14).copy(alpha = 1f - p.arm), hand, Offset(1.15f, -0.68f), 0.015f)
    translate(-0.72f, -0.9f) {
        drawCircle(lit(Color(0xFFF6CDB0), Color(0xFFC8906E), Offset(-0.03f, -0.04f), 0.14f), 0.1f, Offset.Zero)
    }
    oval(Offset(-0.68f, -0.82f), 0.13f, 0.11f, lit(Color.White, Color(0xFFD8D4CC), Offset(-0.7f, -0.86f), 0.16f))
    drawPath(BeardFur, Color(0xDDFFFFFF), style = fs(0.02f))
    oval(Offset(-0.64f, -0.87f), 0.05f, 0.025f, Color(0xFFF4F4F2))
    drawCircle(Color(0xFFE8907A), 0.022f, Offset(-0.62f, -0.9f))
    drawCircle(Color(0x55FF6A5A), 0.03f, Offset(-0.69f, -0.88f))
    eye(Offset(-0.66f, -0.94f), 0.016f, p.blink)
    val flop = p.tail
    val hatTip = Offset(-0.93f + flop * 0.04f, -1.17f + abs(flop) * 0.02f)
    drawPath(
        Path().apply { moveTo(-0.83f, -0.99f); quadraticTo(-0.74f, -1.2f, hatTip.x, hatTip.y); quadraticTo(-0.8f, -1.1f, -0.6f, -0.99f); close() },
        lit(Color(0xFFE8443A), Color(0xFF8A1010), Offset(-0.75f, -1.1f), 0.2f),
    )
    drawRoundRect(Color(0xFFF6F4F0), Offset(-0.85f, -1.02f), Size(0.26f, 0.06f), CornerRadius(0.03f))
    drawCircle(Color(0xFFF6F4F0), 0.04f, hatTip)
    drawLine(Color(0xFFD8342C), shoulder, hand, 0.08f, StrokeCap.Round)
    drawCircle(Color(0xFFF6F4F0), 0.05f, Offset(shoulder.x + (hand.x - shoulder.x) * 0.85f, shoulder.y + (hand.y - shoulder.y) * 0.85f))
    drawCircle(Color(0xFF1E1A18), 0.045f, hand)
    // The sleigh: lacquered red, gold trim and scrollwork, curled runners.
    drawPath(SleighBody, SleighPaint)
    drawPath(SleighScroll, Gold.copy(alpha = 0.8f), style = fs(0.018f))
    drawPath(SleighTrim, Gold, style = fs(0.03f))
    drawLine(Color(0x55FFFFFF), Offset(-1.1f, -0.38f), Offset(-0.5f, -0.38f), 0.015f)
    drawLine(Gold, Offset(-1.2f, -0.02f), Offset(-1.2f, -0.19f), 0.03f)
    drawLine(Gold, Offset(-0.45f, -0.02f), Offset(-0.45f, -0.19f), 0.03f)
    drawPath(Runner, Gold, style = fs(0.04f))
    // Harness with bells, then the reindeer.
    drawLine(Color(0xFF5A2E14), Offset(-0.12f, -0.42f), Offset(1.02f, -0.5f), 0.025f)
    for (i in 1..4) drawCircle(Gold, 0.022f, Offset(-0.12f + i * 0.23f, -0.42f - i * 0.016f))
    translate(0.85f, 0f) { scale(0.85f, 0.85f, Offset.Zero) { reindeer(p) } }
}

// ---------- shared festive bits ----------

private val ConfettiColours = listOf(
    Color(0xFFFF3FA0), Color(0xFFFFD23F), Color(0xFF3FD17A), Color(0xFF3FA2FF), Color(0xFFA35BFF), Color(0xFFFF7A33),
)

/** A pair of legs swinging as it walks (or still), with a hoof or foot at the end. */
private fun DrawScope.legPair(hip: Offset, len: Float, w: Float, c: Color, foot: Color, p: Pose, phase: Float) {
    val a = if (p.walking) sin(p.leg + phase) * 0.35f else 0f
    val knee = hip + Offset(sin(a) * len * 0.5f, cos(a) * len * 0.5f)
    val end = knee + Offset(sin(a * 0.3f) * len * 0.5f, cos(a * 0.3f) * len * 0.5f)
    drawLine(c, hip, knee, w, StrokeCap.Round)
    drawLine(c, knee, end, w * 0.8f, StrokeCap.Round)
    drawOval(foot, end - Offset(w * 0.55f, w * 0.3f), Size(w * 1.1f, w * 0.5f))
}

// ---------- barn owl with a diya (Diwali: Lakshmi's owl) ----------

private val OwlBodyFur = fur(0f, -0.42f, 0.3f, 0.42f, 44, 0.04f, -Pi * 1.05f, 0.05f, 21)
private val OwlFace = Path().apply {
    moveTo(0f, -0.15f)
    quadraticTo(-0.22f, -0.24f, -0.2f, 0.02f)
    quadraticTo(-0.13f, 0.18f, 0f, 0.2f)
    quadraticTo(0.13f, 0.18f, 0.2f, 0.02f)
    quadraticTo(0.22f, -0.24f, 0f, -0.15f)
    close()
}
private val OwlWing = Path().apply {
    moveTo(-0.26f, -0.72f); quadraticTo(-0.02f, -0.66f, 0.02f, -0.3f); quadraticTo(-0.1f, -0.02f, -0.32f, -0.1f); close()
}
private val OwlWingBars = Path().apply {
    for (k in 0..4) { val y = -0.62f + k * 0.1f; moveTo(-0.27f, y); quadraticTo(-0.12f, y + 0.03f, 0f, y + 0.02f) }
}
private val Diya = Path().apply {
    moveTo(-0.14f, -0.07f); cubicTo(-0.12f, 0.02f, 0.12f, 0.02f, 0.14f, -0.07f); lineTo(0.2f, -0.1f); lineTo(0.12f, -0.09f); close()
}

private fun DrawScope.owl(p: Pose) {
    // The little clay lamp beside it, burning.
    translate(0.5f, 0f) {
        drawPath(Diya, Brush.verticalGradient(listOf(Color(0xFFD2733A), Color(0xFF6A2A0E)), -0.1f, 0.02f))
        drawOval(Color(0xFF2A1206), Offset(-0.13f, -0.1f), Size(0.26f, 0.04f))
        flame(Offset(0.13f, -0.1f), 0.14f, p.t, 3)
    }
    val talon = Color(0xFF9A8A78)
    for (dx in listOf(-0.08f, 0.08f)) for (k in -1..1) drawLine(talon, Offset(dx, -0.04f), Offset(dx + k * 0.04f + 0.03f, 0f), 0.02f, StrokeCap.Round)
    val f = 1f + p.breathe
    scale(f, f, Offset(0f, -0.2f)) {
        oval(Offset(0f, -0.42f), 0.3f, 0.42f, lit(Color(0xFFEACB94), Color(0xFF8A6638), Offset(-0.1f, -0.66f), 0.6f))
        oval(Offset(0.07f, -0.36f), 0.2f, 0.3f, lit(Color(0xFFFFFBF4), Color(0xFFE2D6C4), Offset(0.04f, -0.45f), 0.3f))
        for (i in 0..9) drawCircle(Color(0x667A5A3A), 0.008f, Offset(0f + (i % 3) * 0.06f, -0.55f + i * 0.04f))
        drawPath(OwlBodyFur, Color(0x55F2DDB4), style = fs(0.012f))
        rotate(-p.wing * 40f, Offset(-0.12f, -0.68f)) {
            drawPath(OwlWing, lit(Color(0xFFD8B47E), Color(0xFF7A5A34), Offset(-0.15f, -0.6f), 0.5f))
            drawPath(OwlWingBars, Color(0x557A5A34), style = fs(0.012f))
            for (i in 0..5) drawCircle(Color(0x99FFFFFF), 0.01f, Offset(-0.2f + (i % 3) * 0.07f, -0.6f + (i / 3) * 0.12f))
        }
    }
    translate(0.04f + p.head * 0.002f, -0.9f + p.headDown * 0.12f) {
        rotate(p.head * 0.4f + p.headDown * 20f, Offset.Zero) {
            oval(Offset.Zero, 0.26f, 0.23f, lit(Color(0xFFEACB94), Color(0xFF8A6638), Offset(-0.08f, -0.1f), 0.34f))
            drawPath(OwlFace, Color(0xFFFCF8F0))
            drawPath(OwlFace, Color(0xFFC89A5A), style = fs(0.02f))
            eye(Offset(-0.08f, -0.01f), 0.04f, p.blink)
            eye(Offset(0.08f, -0.01f), 0.04f, p.blink)
            drawPath(Path().apply { moveTo(-0.025f, 0.04f); lineTo(0.025f, 0.04f); lineTo(0f, 0.1f); close() }, Color(0xFFE8D2B4))
        }
    }
}

// ---------- penguin in a party hat (New Year's Eve) ----------

private val PenguinFlipper = Path().apply { moveTo(0f, 0f); quadraticTo(-0.1f, 0.18f, -0.06f, 0.42f); quadraticTo(0.02f, 0.2f, 0.05f, 0.02f); close() }

private fun DrawScope.penguin(p: Pose) {
    val waddle = if (p.walking) sin(p.leg) * 7f else 0f
    drawOval(Color(0xFFE8902A), Offset(-0.14f, -0.03f), Size(0.14f, 0.05f))
    drawOval(Color(0xFFE8902A), Offset(0.02f, -0.03f), Size(0.14f, 0.05f))
    rotate(waddle, Offset(0f, 0f)) {
        val f = 1f + p.breathe
        scale(f, f, Offset(0f, -0.2f)) {
            oval(Offset(0f, -0.5f), 0.3f, 0.48f, lit(Color(0xFF454B58), Color(0xFF0C0E12), Offset(-0.1f, -0.8f), 0.6f))
            oval(Offset(0.07f, -0.44f), 0.21f, 0.4f, lit(Color.White, Color(0xFFCDD3DA), Offset(0.04f, -0.55f), 0.42f))
            oval(Offset(0.12f, -0.76f), 0.1f, 0.07f, Color(0x88FFC840))
            rotate(-p.wing * 55f, Offset(-0.04f, -0.72f)) { translate(-0.04f, -0.72f) { drawPath(PenguinFlipper, Color(0xFF1A1E26)) } }
        }
        translate(0.04f, -0.98f + p.headDown * 0.06f) {
            rotate(p.head, Offset.Zero) {
                oval(Offset.Zero, 0.2f, 0.18f, lit(Color(0xFF3A404C), Color(0xFF0C0E12), Offset(-0.06f, -0.08f), 0.28f))
                oval(Offset(0.05f, 0.05f), 0.07f, 0.04f, Color(0xFFF6C040))
                eye(Offset(0.08f, -0.03f), 0.028f, p.blink)
                val open = p.mouth * 0.04f
                drawPath(Path().apply { moveTo(0.16f, -0.02f); lineTo(0.32f, 0.01f + open * 0.3f); lineTo(0.16f, 0.03f); close() }, Color(0xFF22262E))
                drawPath(Path().apply { moveTo(0.16f, 0.03f + open); lineTo(0.3f, 0.03f + open); lineTo(0.16f, 0.06f + open); close() }, Color(0xFF2A2E36))
                drawLine(Color(0xFFE8902A), Offset(0.17f, 0.035f), Offset(0.26f, 0.03f), 0.012f)
                // The party hat, striped, with a pompom.
                rotate(12f, Offset(0f, -0.15f)) {
                    drawPath(Path().apply { moveTo(-0.1f, -0.14f); lineTo(0.1f, -0.14f); lineTo(0.0f, -0.44f); close() }, lit(Color(0xFFFF6AA8), Color(0xFFB0205A), Offset(-0.03f, -0.3f), 0.25f))
                    for (k in 1..3) { val y = -0.14f - k * 0.075f; val hw = 0.1f * (1 - k * 0.25f); drawLine(Color(0xFFFFD24A), Offset(-hw, y), Offset(hw, y), 0.018f) }
                    drawCircle(Color(0xFFFFE680), 0.035f, Offset(0f, -0.45f))
                }
            }
        }
    }
}

// ---------- lion dance (Lunar New Year) ----------

private val LionMane = fur(0f, 0f, 0.3f, 0.26f, 60, 0.07f, -Pi * 1.1f, Pi * 0.3f, 22)
private val LionTuft = fur(-0.66f, -0.55f, 0.02f, 0.02f, 10, 0.08f, Pi * 0.6f, Pi * 1.4f, 25)
private val LionBeard = fur(0.06f, 0.16f, 0.16f, 0.05f, 24, 0.07f, 0f, Pi, 23)
private val LionFringe = Path().apply {
    val r = Random(24)
    for (i in 0 until 30) { val x = -0.6f + i * 0.026f; moveTo(x, -0.36f); lineTo(x + (r.nextFloat() - 0.5f) * 0.02f, -0.27f) }
}

private fun DrawScope.lion(p: Pose) {
    // Two dancers' legs in golden fur trousers, under a red cloth body.
    val trouser = Color(0xFFEFC23A)
    legPair(Offset(-0.45f, -0.38f), 0.38f, 0.09f, trouser, Color(0xFF1A1414), p, Pi)
    legPair(Offset(-0.3f, -0.38f), 0.38f, 0.09f, Color(0xFFD9AC2C), Color(0xFF1A1414), p, 0f)
    legPair(Offset(0.15f, -0.38f), 0.38f, 0.09f, Color(0xFFD9AC2C), Color(0xFF1A1414), p, Pi * 0.5f)
    legPair(Offset(0.28f, -0.38f), 0.38f, 0.09f, trouser, Color(0xFF1A1414), p, Pi * 1.5f)
    val cloth = Path().apply {
        moveTo(0.15f, -0.85f); cubicTo(-0.25f, -0.98f + p.tail * 0.05f, -0.55f, -0.75f, -0.62f, -0.36f)
        lineTo(0.2f, -0.36f); close()
    }
    drawPath(cloth, lit(Color(0xFFF0503A), Color(0xFF8A1410), Offset(-0.2f, -0.8f), 0.7f))
    for (row in 0..2) for (i in 0..5) {
        val c = Offset(-0.5f + i * 0.13f + row * 0.05f, -0.5f - row * 0.12f)
        if (c.x > 0.12f) continue
        drawArc(Color(0x99FFD24A), 200f, 140f, false, c - Offset(0.05f, 0.05f), Size(0.1f, 0.1f), style = Stroke(0.012f))
    }
    drawPath(LionFringe, Color(0xDDFFFFFF), style = fs(0.014f))
    rotate(p.tail * 25f, Offset(-0.6f, -0.5f)) { drawPath(LionTuft, Color(0xFFFFFFFF), style = fs(0.02f)) }
    translate(0.32f, -0.75f + p.headDown * 0.2f) {
        rotate(p.head - p.headDown * 18f, Offset.Zero) {
            drawPath(LionMane, Color(0xCCFFFFFF), style = fs(0.03f))
            oval(Offset.Zero, 0.3f, 0.25f, lit(Color(0xFFFF6A4A), Color(0xFF9A1610), Offset(-0.08f, -0.1f), 0.4f))
            // Gold forehead with a little mirror, and a horn.
            oval(Offset(0.02f, -0.16f), 0.16f, 0.07f, lit(Color(0xFFFFE08A), Color(0xFFB07A18), Offset(0f, -0.19f), 0.16f))
            drawCircle(Color(0xFFE8F4FF), 0.035f, Offset(0.04f, -0.17f))
            drawCircle(Color.White, 0.012f, Offset(0.03f, -0.18f))
            drawPath(Path().apply { moveTo(-0.02f, -0.22f); lineTo(0.02f, -0.34f); lineTo(0.06f, -0.22f); close() }, Color(0xFFFFD24A))
            // Big eyes with eyelids that flutter.
            for (k in 0..1) {
                val ec = Offset(0.04f + k * 0.13f, -0.05f)
                val er = if (k == 0) 0.075f else 0.065f
                drawCircle(Color.White, er, ec)
                drawCircle(Color(0xFF1A1414), er * 0.5f, ec + Offset(0.02f, 0f))
                drawCircle(Color.White, er * 0.18f, ec + Offset(0f, -er * 0.25f))
                if (p.blink > 0.5f) drawCircle(Color(0xFFE8402E), er * 1.02f, ec)
                drawArc(Color(0xFFFFFFFF), 200f, 140f, false, ec - Offset(er * 1.2f, er * 1.3f), Size(er * 2.4f, er * 2.4f), style = Stroke(0.025f))
            }
            oval(Offset(0.22f, 0.04f), 0.06f, 0.045f, Color(0xFFFFD24A))
            // Lower jaw that snaps open and shut, with a white beard.
            rotate(p.mouth * 22f, Offset(-0.05f, 0.1f)) {
                drawPath(LionBeard, Color(0xEEFFFFFF), style = fs(0.02f))
                oval(Offset(0.08f, 0.15f), 0.18f, 0.06f, lit(Color(0xFFE8402E), Color(0xFF7A0E0C), Offset(0.06f, 0.12f), 0.2f))
                drawLine(Color.White, Offset(-0.06f, 0.11f), Offset(0.22f, 0.11f), 0.02f)
            }
        }
    }
}

// ---------- camel with a festive saddle cloth (Eid) ----------

private val CamelFur = fur(0f, -0.72f, 0.42f, 0.18f, 40, 0.03f, -Pi * 0.95f, -Pi * 0.05f, 26)

private fun DrawScope.camel(p: Pose) {
    val far = Color(0xFF9A7448)
    val near = Color(0xFFB88C5A)
    val hoof = Color(0xFF4A3A2A)
    legPair(Offset(-0.28f, -0.64f), 0.64f, 0.06f, far, hoof, p, Pi)
    legPair(Offset(0.3f, -0.64f), 0.64f, 0.06f, far, hoof, p, 0f)
    rotate(p.tail * 20f, Offset(-0.42f, -0.74f)) { drawLine(Color(0xFF8A6438), Offset(-0.42f, -0.74f), Offset(-0.47f, -0.5f), 0.025f, StrokeCap.Round) }
    val f = 1f + p.breathe
    scale(1f, f, Offset(0f, -0.62f)) {
        oval(Offset(0f, -0.72f), 0.42f, 0.17f, lit(Color(0xFFE0B884), Color(0xFF8A6438), Offset(-0.1f, -0.85f), 0.55f))
        oval(Offset(-0.06f, -0.86f), 0.2f, 0.14f, lit(Color(0xFFE6C08C), Color(0xFF8A6438), Offset(-0.1f, -0.96f), 0.28f))
        drawPath(CamelFur, Color(0x44FFE8C0), style = fs(0.012f))
        // Saddle cloth: deep green, gold border, tassels.
        val cloth = Path().apply { moveTo(-0.26f, -0.86f); quadraticTo(-0.06f, -1.02f, 0.14f, -0.86f); lineTo(0.18f, -0.62f); lineTo(-0.3f, -0.62f); close() }
        drawPath(cloth, lit(Color(0xFF2E8A5E), Color(0xFF0E4A2E), Offset(-0.08f, -0.85f), 0.35f))
        drawPath(cloth, Color(0xFFE2B455), style = fs(0.02f))
        for (i in 0..5) {
            val x = -0.28f + i * 0.09f
            drawLine(Color(0xFFE2B455), Offset(x, -0.62f), Offset(x + p.tail * 0.01f, -0.56f), 0.012f)
            drawCircle(Color(0xFFD83A2A), 0.016f, Offset(x + p.tail * 0.01f, -0.55f))
        }
    }
    legPair(Offset(-0.34f, -0.64f), 0.64f, 0.065f, near, hoof, p, 0f)
    legPair(Offset(0.24f, -0.64f), 0.64f, 0.065f, near, hoof, p, Pi)
    val hd = p.headDown
    val hc = Offset(0.62f, -1.1f + hd * 0.3f)
    val neck = Path().apply {
        moveTo(0.28f, -0.8f); quadraticTo(0.52f, -0.84f + hd * 0.1f, hc.x - 0.07f, hc.y)
        lineTo(hc.x + 0.03f, hc.y + 0.02f); quadraticTo(0.6f, -0.78f, 0.38f, -0.6f); close()
    }
    drawPath(neck, lit(Color(0xFFD8B07A), Color(0xFF8A6438), Offset(0.45f, -0.9f), 0.4f))
    translate(hc.x, hc.y) {
        rotate(p.head + hd * 30f, Offset.Zero) {
            rotate(12f, Offset.Zero) { oval(Offset(0.06f, 0f), 0.15f, 0.07f, lit(Color(0xFFE0B884), Color(0xFF8A6438), Offset(0.02f, -0.04f), 0.18f)) }
            oval(Offset(0.18f, 0.06f + p.mouth * 0.006f), 0.05f, 0.03f, Color(0xFFB08A5C))
            oval(Offset(-0.06f, -0.06f), 0.03f, 0.02f, Color(0xFF9A7448))
            eye(Offset(0.03f, -0.03f), 0.022f, p.blink)
            if (p.blink < 0.5f) for (k in 0..2) drawLine(Color(0xFF2A1E14), Offset(0.01f + k * 0.015f, -0.05f), Offset(0.0f + k * 0.02f, -0.075f), 0.006f)
            drawLine(Color(0xFFE2B455), Offset(-0.02f, 0.06f), Offset(0.16f, 0.03f), 0.015f)
        }
    }
}

// ---------- elephant calf painted for Holi ----------

private fun DrawScope.elephant(p: Pose) {
    val skinD = Color(0xFF5E646C)
    fun leg(x: Float, ph: Float, c: Color) {
        val dx = if (p.walking) sin(p.leg + ph) * 0.05f else 0f
        drawRoundRect(c, Offset(x - 0.07f + dx, -0.38f), Size(0.14f, 0.38f), CornerRadius(0.05f))
        drawOval(Color(0xFFE6E0D4), Offset(x - 0.05f + dx, -0.03f), Size(0.04f, 0.025f))
    }
    leg(-0.28f, Pi, skinD); leg(0.22f, 0f, skinD)
    rotate(p.tail * 25f, Offset(-0.48f, -0.55f)) {
        drawLine(Color(0xFF6A7078), Offset(-0.48f, -0.55f), Offset(-0.54f, -0.35f), 0.02f, StrokeCap.Round)
        drawCircle(Color(0xFF3A3E44), 0.025f, Offset(-0.54f, -0.34f))
    }
    val f = 1f + p.breathe
    scale(f, f, Offset(0f, -0.3f)) {
        oval(Offset(-0.05f, -0.52f), 0.46f, 0.3f, lit(Color(0xFFA8AEB6), Color(0xFF50565E), Offset(-0.2f, -0.72f), 0.65f))
        for (k in 0..3) drawArc(Color(0x22000000), 200f, 100f, false, Offset(-0.38f + k * 0.12f, -0.62f), Size(0.18f, 0.3f), style = Stroke(0.01f))
        // Holi colour: handprints and splashes of powder.
        drawCircle(Color(0xCCFF3FA0), 0.08f, Offset(-0.2f, -0.6f))
        drawCircle(Color(0xBBFFD23F), 0.06f, Offset(0.0f, -0.68f))
        drawCircle(Color(0xAA3FD17A), 0.07f, Offset(-0.32f, -0.45f))
        drawCircle(Color(0xAA3FA2FF), 0.05f, Offset(0.1f, -0.45f))
        for (i in 0..8) drawCircle(ConfettiColours[i % ConfettiColours.size].copy(alpha = 0.7f), 0.015f, Offset(-0.35f + i * 0.07f, -0.74f + (i % 3) * 0.03f))
    }
    leg(-0.18f, 0f, Color(0xFF7A8088)); leg(0.3f, Pi, Color(0xFF7A8088))
    translate(0.38f, -0.66f) {
        rotate(p.head, Offset.Zero) {
            // Trunk: swings while it browses, rises to spray colour.
            val swing = p.headDown * 0.1f
            val tip = Offset(0.3f + swing - p.arm * 0.05f, 0.5f - p.arm * 0.85f)
            val trunk = Path().apply { moveTo(0.18f, 0.02f); cubicTo(0.3f, 0.12f, 0.24f + swing + p.arm * 0.2f, 0.36f - p.arm * 0.5f, tip.x, tip.y) }
            drawPath(trunk, Color(0xFF6A7078), style = fs(0.11f))
            drawPath(trunk, Color(0xFF9AA0A8), style = fs(0.06f))
            drawCircle(Color(0xFF5A6068), 0.03f, tip)
            oval(Offset(0.05f, -0.03f), 0.22f, 0.21f, lit(Color(0xFFB0B6BE), Color(0xFF545A62), Offset(-0.03f, -0.12f), 0.3f))
            drawCircle(Color(0xCCFF3FA0), 0.05f, Offset(0.08f, -0.15f))
            drawCircle(Color(0xBBFFD23F), 0.03f, Offset(0.16f, -0.08f))
            eye(Offset(0.13f, -0.04f), 0.025f, p.blink)
            // A big ear that fans.
            rotate(-10f + p.ear * 30f + sin(p.t * 2f) * 4f, Offset(-0.06f, -0.08f)) {
                oval(Offset(-0.12f, 0.02f), 0.15f, 0.2f, lit(Color(0xFF9AA0A8), Color(0xFF50565E), Offset(-0.16f, -0.05f), 0.25f))
                oval(Offset(-0.11f, 0.03f), 0.1f, 0.14f, Color(0x33FF8AB0))
            }
        }
    }
}

// ---------- spinning dreidel (Hanukkah) ----------

private val DreidelLetters = listOf("נ", "ג", "ה", "ש")
private val DreidelPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
    textAlign = android.graphics.Paint.Align.CENTER
    typeface = android.graphics.Typeface.DEFAULT_BOLD
    color = 0xFFFFD86A.toInt()
}

private fun DrawScope.dreidel(p: Pose) {
    rotate(p.lean, Offset(0f, 0f)) {
        val w = 0.2f
        val body = Path().apply {
            moveTo(-w, -0.72f); lineTo(w, -0.72f); lineTo(w, -0.32f); quadraticTo(w, -0.12f, 0f, 0f); quadraticTo(-w, -0.12f, -w, -0.32f); close()
        }
        drawPath(body, Brush.horizontalGradient(listOf(Color(0xFF1E4E9A), Color(0xFF5A9AF0), Color(0xFF16386E)), -w, w))
        // The spinning faces: an edge sweeps across, each face lit as it turns to the light.
        val e = sin(p.spin) * w
        drawLine(Color(0x66FFFFFF), Offset(e, -0.72f), Offset(e * 0.5f, -0.06f), 0.012f)
        drawRect(Color(0xFFB8C8E0), Offset(-0.035f, -0.94f), Size(0.07f, 0.22f))
        drawRect(Color(0x66FFFFFF), Offset(-0.025f, -0.94f), Size(0.015f, 0.22f))
        drawOval(Color(0xFF9AAAC4), Offset(-w, -0.75f), Size(w * 2, 0.06f))
        val face = cos(p.spin)
        val letter = DreidelLetters[if (p.lean == 28f) p.letter else ((p.spin / Pi).toInt() and 3)]
        drawIntoCanvas { c ->
            DreidelPaint.textSize = 0.24f
            DreidelPaint.alpha = (255 * (0.4f + 0.6f * abs(face))).toInt()
            c.nativeCanvas.save()
            c.nativeCanvas.scale(abs(face).coerceAtLeast(0.15f), 1f, 0f, -0.45f)
            c.nativeCanvas.drawText(letter, 0f, -0.36f, DreidelPaint)
            c.nativeCanvas.restore()
        }
    }
}
