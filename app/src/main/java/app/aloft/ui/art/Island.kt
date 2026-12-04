package app.aloft.ui.art

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import app.aloft.R
import app.aloft.domain.Building
import app.aloft.domain.Decor
import app.aloft.domain.Element
import app.aloft.domain.Guest
import app.aloft.domain.Issue
import app.aloft.domain.Mode
import app.aloft.domain.Stage
import app.aloft.domain.Wx
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

enum class TimeOfDay { MORNING, DAY, EVENING, NIGHT;

    companion object {
        fun of(hour: Int) = when (hour) {
            in 5..8 -> MORNING
            in 9..16 -> DAY
            in 17..20 -> EVENING
            else -> NIGHT
        }
    }
}

/** Everything the island picture needs. */
data class IsleLook(
    val level: Map<Element, Double>,
    val mode: Mode,
    val issues: Set<Issue>,
    val buildings: Set<Building>,
    val height: Double,
    val time: TimeOfDay,
    val wx: Wx? = null,
    val guest: Guest? = null,
    val decor: Set<Decor> = emptySet(),
    /** One pennant for each request done this week, in its islander's colour. */
    val bunting: List<Int> = emptyList(),
    /** How close the next stop is, 0 far … 1 here: it shows on the horizon. */
    val horizon: Double = 0.0,
    /** A light just released from a training, flying to its spirit. */
    val orb: Element? = null,
    val orbId: Int = 0,
)

/** Decoded pictures, shared by every canvas that draws them. */
object Bitmaps {
    private val cache = LruCache<Int, ImageBitmap>(48)

    fun get(ctx: Context, id: Int): ImageBitmap = cache.get(id) ?: BitmapFactory.decodeResource(ctx.resources, id, BitmapFactory.Options().apply { inScaled = false })
        .asImageBitmap().also { cache.put(id, it) }
}

/** Draws [img] fitted into a [box]-sized square whose bottom centre is at ([x], [foot]); returns where it went. */
fun DrawScope.sprite(img: ImageBitmap, x: Float, foot: Float, box: Float, alpha: Float = 1f, filter: ColorFilter? = null, flip: Boolean = false): Rect {
    val s = box / max(img.width, img.height)
    val w = img.width * s
    val h = img.height * s
    val r = Rect(x - w / 2, foot - h, x + w / 2, foot)
    val draw = {
        drawImage(img, IntOffset.Zero, IntSize(img.width, img.height), IntOffset(r.left.roundToInt(), r.top.roundToInt()), IntSize(w.roundToInt(), h.roundToInt()),
            alpha = alpha, colorFilter = filter, filterQuality = FilterQuality.High)
    }
    if (flip) withTransform({ scale(-1f, 1f, Offset(x, foot)) }) { draw() } else draw()
    return r
}

/** A stable pseudo-random number in 0..1 for a pair of ints. */
fun hash(i: Int, j: Int): Float {
    var h = i * 374761393 + j * 668265263
    h = (h xor (h ushr 13)) * 1274126177
    return (((h xor (h ushr 16)).toLong() and 0xFFFFFFFFL) / 4294967296.0).toFloat()
}

/** The ink of the engraved outlines round clouds. */
private val CloudInk = Color(0xFF3B4566)

private fun oval(c: Offset, rx: Float, ry: Float) = Path().apply { addOval(Rect(c.x - rx, c.y - ry, c.x + rx, c.y + ry)) }

private fun union(parts: List<Path>): Path = parts.reduce { acc, p -> Path.combine(androidx.compose.ui.graphics.PathOperation.Union, acc, p) }

/** Fills a cloud shape as one piece, so it never shows seams, and inks its outline like an engraving. */
private fun DrawScope.inked(path: Path, color: Color, alpha: Float, ink: Float, body: Brush? = null) {
    if (body != null) drawPath(path, body, alpha = alpha) else drawPath(path, color, alpha = alpha)
    if (ink > 0f) drawPath(path, CloudInk, alpha = ink * alpha, style = Stroke(1.2f * density, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
}

/** A heaped cloud of puffs, [w] wide, its flat base at [base]. */
fun DrawScope.cloud(cx: Float, base: Float, w: Float, color: Color, alpha: Float = 1f, ink: Float = .35f) {
    val r = w / 4.4f
    val path = union(listOf(
        oval(Offset(cx - r * 1.1f, base - r * .55f), r * 1.05f, r * .95f),
        oval(Offset(cx + r * .15f, base - r * .95f), r * 1.4f, r * 1.3f),
        oval(Offset(cx + r * 1.35f, base - r * .5f), r * .95f, r * .85f),
        Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(cx - r * 2.1f, base - r * .9f, cx + r * 2.2f, base, r * .45f, r * .45f)) },
    ))
    inked(path, color, alpha, ink)
}

/** A sea of cloud along the bottom: a row of puffs over a body that fills to the bottom edge. */
private fun DrawScope.cloudBank(top: Float, color: Color, shade: Color, shift: Float, seed: Int, puff: Float, alpha: Float = 1f) {
    val w = size.width
    val n = (w / puff).toInt() + 3
    val period = n * puff
    val parts = ArrayList<Path>()
    parts += Path().apply { addRect(Rect(-puff, top + puff * .3f, w + puff, size.height + puff)) }
    for (i in 0 until n) {
        val x = ((i * puff + shift) % period + period) % period - puff
        val r = puff * (.55f + hash(i, seed) * .35f)
        parts += oval(Offset(x, top + puff * .35f - r * .45f + hash(i, seed + 1) * puff * .2f), r, r * .82f)
    }
    inked(union(parts), color, alpha, .3f, Brush.verticalGradient(listOf(color, shade), startY = top - puff * .4f, endY = size.height))
}

private class SkyLook(val sky: List<Color>, val cloud: Color, val cloudShade: Color, val tint: Color)

private val SKIES = mapOf(
    TimeOfDay.MORNING to SkyLook(listOf(Color(0xFF9DB0D0), Color(0xFFE4C2B4), Color(0xFFF4E3CC)), Color(0xFFFBF3E8), Color(0xFFEBD8CC), Color(0xFFFFF1E2)),
    TimeOfDay.DAY to SkyLook(listOf(Color(0xFF86A9D2), Color(0xFFB4CCE3), Color(0xFFEDE7D8)), Color(0xFFFCF9F1), Color(0xFFE4E2DA), Color.White),
    TimeOfDay.EVENING to SkyLook(listOf(Color(0xFF4A4C86), Color(0xFFA9708A), Color(0xFFE9B38E)), Color(0xFFF2D6C8), Color(0xFFC59A9C), Color(0xFFF2D2C2)),
    TimeOfDay.NIGHT to SkyLook(listOf(Color(0xFF151B3C), Color(0xFF232E5A), Color(0xFF3A4878)), Color(0xFF4F5B88), Color(0xFF303A66), Color(0xFF9AA3CF)),
)

/** The top colour of the sky at a time of day, for what continues it. */
fun skyTop(t: TimeOfDay): Color = SKIES.getValue(t).sky[0]

/** Where on the island picture its grass top lies: the line things stand on, as a fraction of its height. */
private const val STAND = .2f
/** How far either way from the centre things may stand, as a fraction of the picture's width. */
private const val REACH = .4f

/**
 * The island in the sky. Fills its bounds; [onSpirit] gets taps on a spirit, [onTap] any other tap.
 */
@Composable
fun IslandView(look: IsleLook, modifier: Modifier = Modifier, onSpirit: (Element) -> Unit = {}, onTap: () -> Unit = {}) {
    val ctx = LocalContext.current
    var t by remember { mutableFloatStateOf(7f) }
    if (!Art.still) LaunchedEffect(Unit) {
        val t0 = withFrameNanos { it }
        while (true) withFrameNanos { t = 7f + (it - t0) / 1e9f }
    }
    val orbStart = remember(look.orbId) { floatArrayOf(-1f) }
    val spots = remember { HashMap<Element, Rect>() }
    val text = rememberTextMeasurer()
    val zStyle = remember { TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) }

    Canvas(modifier.clipToBounds().pointerInput(Unit) {
        detectTapGestures { p ->
            val hit = spots.entries.firstOrNull { it.value.inflate(8f).contains(p) }?.key
            if (hit != null) onSpirit(hit) else onTap()
        }
    }) {
        val time = t
        val lk = look
        val sky = SKIES.getValue(lk.time)
        val storm = lk.mode == Mode.STORM
        val night = lk.time == TimeOfDay.NIGHT
        val W = size.width
        val H = size.height
        val e = { k: Element -> lk.level[k] ?: 0.0 }

        // The sky, the sun or the moon, the stars.
        drawRect(Brush.verticalGradient(sky.sky))
        if (night) for (i in 0 until 60) {
            val tw = .45f + .55f * abs(sin(time * (.4f + hash(i, 3)) + i))
            drawCircle(Color.White, 1f + hash(i, 4) * 1.6f, Offset(hash(i, 1) * W, hash(i, 2) * H * .62f), tw * .9f)
        }
        val (sunAt, sunCol) = when (lk.time) {
            TimeOfDay.MORNING -> Offset(W * .2f, H * .3f) to Color(0xFFFFE9B8)
            TimeOfDay.DAY -> Offset(W * .8f, H * .13f) to Color(0xFFFFF7DA)
            TimeOfDay.EVENING -> Offset(W * .82f, H * .36f) to Color(0xFFFFCB8E)
            TimeOfDay.NIGHT -> Offset(W * .8f, H * .13f) to Color(0xFFF3F0E2)
        }
        val sunR = min(W, H) * .055f
        drawCircle(Brush.radialGradient(listOf(sunCol.copy(alpha = .55f), sunCol.copy(alpha = 0f)), sunAt, sunR * 3.2f), sunR * 3.2f, sunAt)
        if (night) {
            val moon = Path().apply { addOval(Rect(sunAt, sunR)) }
            val bite = Path().apply { addOval(Rect(sunAt + Offset(sunR * .5f, -sunR * .3f), sunR * .88f)) }
            drawPath(Path.combine(androidx.compose.ui.graphics.PathOperation.Difference, moon, bite), sunCol)
        } else drawCircle(sunCol, sunR, sunAt)

        // Far clouds drifting, and the next stop small on the horizon.
        val far = sky.cloud
        for (i in 0 until 4) {
            val cw = W * (.18f + hash(i, 9) * .14f)
            val x = ((hash(i, 7) * (W + cw) + time * W * .004f * (1 + i % 2)) % (W + cw * 2)) - cw
            cloud(x, H * (.16f + hash(i, 8) * .3f), cw, far, if (night) .4f else .8f)
        }
        val iw = min(W * (.84f + e(Element.EARTH).toFloat() * .1f), H * .78f)
        if (lk.horizon > 0) {
            val mini = Bitmaps.get(ctx, R.drawable.art_isle_mini)
            sprite(mini, W * .14f, H * .64f, iw * (.07f + lk.horizon.toFloat() * .1f), alpha = .55f, filter = ColorFilter.tint(sky.sky[2].copy(alpha = .35f), BlendMode.SrcAtop))
        }
        if (lk.height > .5 && !storm) {
            val ship = Bitmaps.get(ctx, R.drawable.art_build_airship)
            val sw = iw * .2f
            val x = ((time * W * .012f) % (W + sw * 2)) - sw
            sprite(ship, x, H * .19f + sin(time * .5f) * H * .006f, sw, filter = tintFor(lk, storm))
        }
        cloudBank(H * .7f, sky.cloud, sky.cloudShade, time * W * .006f, 21, W * .2f, alpha = .55f)

        // The island itself: it rises with the average of the five, sways in gusts.
        val gust = Issue.GUSTS in lk.issues
        val isle = Bitmaps.get(ctx, R.drawable.art_isle)
        val ih = iw * isle.height / isle.width
        val cx = W / 2 + if (gust) sin(time * .9f) * W * .012f else 0f
        val stand = H * (.8f - lk.height.toFloat() * .4f) + sin(time * .45f) * H * .006f
        val top = stand - ih * STAND
        val reach = iw * REACH
        val tint = tintFor(lk, storm)

        if ((Building.RAINBOW in lk.buildings || lk.mode == Mode.CALM) && !storm) rainbow(Offset(cx, stand + ih * .25f), iw * .78f)
        val water = e(Element.WATER)
        val dry = Issue.DROUGHT in lk.issues
        if (water > .3 && !dry) waterfall(cx + reach * .92f, stand + ih * .04f, iw * (.012f + water.toFloat() * .02f), time)
        if (water > .7 && !dry) waterfall(cx - reach * .9f, stand + ih * .05f, iw * .014f, time)

        val isleFilter = when {
            dry -> ColorFilter.tint(mul(Color(0xFFF0D9A0), tintColor(lk, storm)), BlendMode.Modulate)
            Issue.HEAVY in lk.issues -> ColorFilter.tint(mul(Color(0xFFC9C3C6), tintColor(lk, storm)), BlendMode.Modulate)
            else -> tint
        }
        val isleRect = sprite(isle, cx, top + ih, iw, filter = isleFilter)
        if (Issue.CRACK in lk.issues) cracks(cx, stand, ih, iw)
        if (Issue.SLIDE in lk.issues) for (i in 0 until 6) {
            val f = ((time * .35f + hash(i, 31)) % 1f)
            val side = if (i % 2 == 0) 1 else -1
            drawCircle(Color(0xFF7A6656), iw * (.006f + hash(i, 32) * .006f), Offset(cx + side * reach * (.75f + hash(i, 33) * .2f), stand + ih * .2f + f * (H - stand)), 1f - f)
        }
        if (lk.bunting.isNotEmpty()) bunting(cx, stand + ih * .06f, reach * .8f, lk.bunting, time)
        if (lk.mode == Mode.ANCHOR) {
            val y0 = isleRect.bottom - ih * .05f
            drawLine(Color(0xFF6E7182), Offset(cx, y0), Offset(cx, H), strokeWidth = iw * .012f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(iw * .02f, iw * .012f)), cap = StrokeCap.Round)
        }

        // What stands on the grass: back row first, the spirits in front.
        val back = iw * .03f
        val bs = lk.buildings
        val spots0 = buildingSpots
        for ((b, at) in spots0) if (b in bs) {
            val id = Sprites.building(b) ?: continue
            sprite(Bitmaps.get(ctx, id), cx + at.first * reach, stand - back, iw * at.second, filter = tint)
        }
        val trees = (e(Element.WOOD) * 6).roundToInt()
        val treeAt = floatArrayOf(-.55f, .45f, -.92f, .78f, -.3f, .1f).take(trees)
        val tree = Bitmaps.get(ctx, R.drawable.art_build_tree)
        val treeFilter = if (dry) ColorFilter.tint(mul(Color(0xFFE8C98A), tintColor(lk, storm)), BlendMode.Modulate) else tint
        for ((i, x) in treeAt.withIndex()) {
            if (bs.any { b -> buildingSpots.firstOrNull { it.first == b }?.let { abs(it.second.first - x) < .2f } == true }) continue
            sprite(tree, cx + x * reach + (if (gust) sin(time * 1.3f + i) * iw * .004f else 0f), stand - back * .6f, iw * (.11f + (i % 2) * .03f), filter = treeFilter, flip = i % 2 == 1)
        }
        for (d in lk.decor) {
            val at = DECOR_AT[d] ?: 0f
            val box = iw * if (d == Decor.KITE) .09f else .085f
            val foot = if (d == Decor.KITE) stand - iw * .22f + sin(time * .8f) * iw * .01f else stand - back * .3f
            sprite(Bitmaps.get(ctx, Sprites.decor(d)), cx + at * reach, foot, box, filter = tint)
        }

        val sleep = lk.mode == Mode.CALM
        val spirit = iw * .2f
        spots.clear()
        for (k in Element.entries) {
            val v = e(k)
            val st = Stage.of(v)
            val box = spirit * Sprites.scale(st)
            val (x, foot) = when (k) {
                Element.AIR -> (cx + sin(time * .12f) * reach * .5f) to (stand - spirit * 1.05f + sin(time * .9f) * spirit * .06f)
                Element.EARTH -> (cx - reach * .68f) to (stand + ih * .07f)
                Element.WOOD -> (cx - reach * .24f) to (stand + ih * .11f)
                Element.FIRE -> (cx + reach * .2f) to (stand + ih * .11f)
                Element.WATER -> (cx + reach * .64f) to (stand + ih * .07f)
            }
            if (k != Element.AIR) drawOval(Color.Black.copy(alpha = .12f), Offset(x - box * .32f, foot - box * .05f), Size(box * .64f, box * .1f))
            if (st == Stage.GREAT && !sleep) drawCircle(Brush.radialGradient(listOf(Color(k.color).copy(alpha = .45f), Color.Transparent), Offset(x, foot - box * .45f), box * .7f), box * .7f, Offset(x, foot - box * .45f))
            val breathe = 1f + sin(time * 2.2f + k.ordinal) * .012f
            val img = Bitmaps.get(ctx, Sprites.spirit(k, st, sleep))
            val r = sprite(img, x, foot, box * breathe, filter = if (st == Stage.SPARK) combine(Faded, lk, storm) else tint, alpha = if (st == Stage.SPARK) .75f else 1f)
            spots[k] = r
            if (sleep) for (z in 0..1) {
                val f = (time * .25f + z * .5f + k.ordinal * .13f) % 1f
                drawText(text, "z", Offset(r.right - box * .1f + f * box * .25f, r.top - f * box * .4f), zStyle.copy(color = Color.White.copy(alpha = 1f - f), fontSize = (11 + z * 3).sp))
            }
        }
        lk.guest?.let { g ->
            sprite(Bitmaps.get(ctx, Sprites.guest(g)), cx - reach * 1.22f, stand - spirit * .45f + sin(time * .7f) * spirit * .06f, spirit * .9f, filter = tint)
        }

        // The sea of cloud in front, mist when the island sinks low, wind and weather.
        cloudBank(H * .86f, sky.cloud, sky.cloudShade, -time * W * .012f, 5, W * .26f)
        if (lk.height < .32) {
            val dens = ((.32 - lk.height) / .32).toFloat()
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, sky.cloud.copy(alpha = .85f * dens)), startY = stand - ih * .3f, endY = stand + ih * .6f))
        }
        if (gust && !storm) for (i in 0 until 6) {
            val y = H * (.12f + hash(i, 51) * .55f)
            val len = W * (.08f + hash(i, 53) * .08f)
            val x = ((time * W * .25f + hash(i, 52) * W * 2) % (W + len * 2)) - len
            drawLine(Color.White.copy(alpha = .7f), Offset(x, y), Offset(x + len, y), strokeWidth = 2.5f, cap = StrokeCap.Round)
        }
        weather(lk, time, cx, stand, iw, storm)
        orb(lk, time, orbStart, spots)
    }
}

private val buildingSpots = listOf(
    Building.TOWER to (.02f to .3f),
    Building.MILL to (-.58f to .27f),
    Building.GROVE to (.78f to .3f),
    Building.FORGE to (.48f to .2f),
    Building.SPRING to (-.3f to .19f),
    Building.GARDEN to (.2f to .19f),
)

private val DECOR_AT = mapOf(
    Decor.FEATHER to -.97f, Decor.TELESCOPE to -.66f, Decor.OAK to -.06f, Decor.LANTERN to .72f,
    Decor.CRYSTAL to .3f, Decor.KITE to .12f, Decor.APPLE to .55f, Decor.WELL to -.44f,
    Decor.AURORA to .9f, Decor.HIVE to .38f, Decor.ORRERY to -.78f, Decor.NEST to -.2f,
    Decor.TENT to -.52f, Decor.SIGNPOST to .98f, Decor.BIRDHOUSE to -.3f, Decor.SWING to .62f,
    Decor.BELL to -.88f, Decor.WINDVANE to .16f,
)

private fun mul(a: Color, b: Color) = Color(a.red * b.red, a.green * b.green, a.blue * b.blue)

/** The light falling on things: warm in the morning and evening, blue at night, grey in a storm. */
private fun tintColor(lk: IsleLook, storm: Boolean): Color {
    val c = SKIES.getValue(lk.time).tint
    return if (storm) mul(c, Color(0xFFA9AEC4)) else c
}

private fun tintFor(lk: IsleLook, storm: Boolean): ColorFilter? = tintColor(lk, storm).let { if (it == Color.White) null else ColorFilter.tint(it, BlendMode.Modulate) }

/** A faded spark still takes the light of the hour. */
private fun combine(f: ColorFilter, lk: IsleLook, storm: Boolean): ColorFilter = if (tintColor(lk, storm) == Color.White) f else tintFor(lk, storm) ?: f

private fun DrawScope.rainbow(c: Offset, r: Float) {
    val cols = listOf(0xFFE86A6A, 0xFFF2A65A, 0xFFF4DD6A, 0xFF7CCB7A, 0xFF62A4E6, 0xFF8B74CF)
    val w = r * .035f
    cols.forEachIndexed { i, col ->
        val rr = r - i * w
        drawArc(Color(col).copy(alpha = .4f), 180f, 180f, false, Offset(c.x - rr, c.y - rr * .85f), Size(rr * 2, rr * 1.7f), style = Stroke(w))
    }
}

private fun DrawScope.waterfall(x: Float, y: Float, w: Float, time: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFFBFE6FF), Color(0xFF8BCBF5).copy(alpha = .6f), Color(0x008BCBF5)), startY = y, endY = size.height), Offset(x - w / 2, y), Size(w, size.height - y))
    val step = w * 4
    var yy = y + (time * w * 12) % step
    while (yy < size.height) {
        drawLine(Color.White.copy(alpha = .75f * (1 - (yy - y) / (size.height - y))), Offset(x, yy), Offset(x, yy + step * .4f), strokeWidth = w * .35f, cap = StrokeCap.Round)
        yy += step
    }
}

private fun DrawScope.cracks(cx: Float, stand: Float, ih: Float, iw: Float) {
    for ((i, k) in floatArrayOf(-.28f, .06f, .3f).withIndex()) {
        val p = Path()
        var x = cx + k * iw
        var y = stand + ih * .12f
        p.moveTo(x, y)
        for (j in 0 until 5) { x += (hash(i, j) - .5f) * iw * .03f; y += ih * .07f; p.lineTo(x, y) }
        drawPath(p, Color(0xFF3B2C26).copy(alpha = .7f), style = Stroke(iw * .005f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.bunting(cx: Float, y: Float, half: Float, cols: List<Int>, time: Float) {
    val n = cols.size * 3
    val sag = half * .12f
    fun at(u: Float) = Offset(cx - half + u * 2 * half, y + sin(u * PI.toFloat()) * sag)
    val rope = Path().apply { moveTo(at(0f).x, at(0f).y); for (i in 1..20) at(i / 20f).let { lineTo(it.x, it.y) } }
    drawPath(rope, Color(0xFF6B5446), style = Stroke(1.5f))
    val f = half * .05f
    for (i in 0 until n) {
        val p = at((i + .5f) / n)
        val sway = sin(time * 2f + i) * f * .15f
        val tri = Path().apply { moveTo(p.x - f * .5f, p.y); lineTo(p.x + f * .5f, p.y); lineTo(p.x + sway, p.y + f * 1.1f); close() }
        drawPath(tri, Color(cols[i % cols.size]))
    }
}

private fun DrawScope.weather(lk: IsleLook, time: Float, cx: Float, stand: Float, iw: Float, storm: Boolean) {
    val W = size.width
    val H = size.height
    val wx = lk.wx
    if (storm) {
        drawRect(Color(0xFF151833).copy(alpha = .38f))
        for (i in 0 until 5) {
            val bx = cx - iw * .55f + i * iw * .28f + sin(time * .3f + i) * iw * .02f
            cloud(bx, stand - iw * .42f + (i % 2) * iw * .05f, iw * .42f, Color(0xFF3B3E5C), .95f, ink = 0f)
        }
    }
    if (storm || wx == Wx.RAIN || wx == Wx.STORM) {
        val n = if (storm || wx == Wx.STORM) 70 else 45
        val len = H * .035f
        for (i in 0 until n) {
            val y = ((hash(i, 21) * H + time * H * .9f) % (H + len)) - len
            val x = ((hash(i, 22) * W - time * W * .08f) % W + W) % W
            drawLine(Color(0xFFCADDF8).copy(alpha = .6f), Offset(x, y), Offset(x - len * .25f, y + len), strokeWidth = 2f, cap = StrokeCap.Round)
        }
    }
    if (wx == Wx.SNOW) for (i in 0 until 60) {
        val y = (hash(i, 23) * H + time * H * .08f * (.6f + hash(i, 25))) % H
        val x = ((hash(i, 24) * W + sin(time * .8f + i) * W * .015f) % W + W) % W
        drawCircle(Color.White.copy(alpha = .9f), 2f + hash(i, 26) * 2.5f, Offset(x, y))
    }
    if (wx == Wx.FOG) {
        drawRect(Color(0xFFEEF2F8).copy(alpha = .45f))
        for (i in 0 until 3) {
            val y = H * (.35f + i * .18f)
            val x = ((time * W * .01f * (i + 1) + hash(i, 41) * W) % (W * 1.6f)) - W * .3f
            drawOval(Color.White.copy(alpha = .35f), Offset(x - W * .4f, y - H * .05f), Size(W * .8f, H * .1f))
        }
    }
    if (storm && time % 9f < .35f) {
        drawRect(Color.White.copy(alpha = .35f * (1 - (time % 9f) / .35f)))
        val p = Path()
        var x = cx + iw * .15f
        var y = stand - iw * .4f
        p.moveTo(x, y)
        val k = (time / 9f).toInt()
        while (y < stand - iw * .05f) { x += (hash(k, y.toInt()) - .5f) * iw * .08f; y += iw * .05f; p.lineTo(x, y) }
        drawPath(p, Color(0xFFFFF6C8), style = Stroke(3f, cap = StrokeCap.Round))
    }
}

/** A light flying up from the bottom to its spirit, then a ring where it lands. */
private fun DrawScope.orb(lk: IsleLook, time: Float, start: FloatArray, spots: Map<Element, Rect>) {
    val k = lk.orb ?: return
    if (start[0] < 0) start[0] = time
    val f = (time - start[0]) / 2.2f
    val to = spots[k]?.center ?: return
    if (f > 1.6f) return
    val col = Color(k.color)
    if (f <= 1f) {
        val from = Offset(size.width / 2, size.height + 20f)
        val ctrl = Offset(size.width / 2 + (k.ordinal - 2) * size.width * .2f, size.height * .15f)
        for (j in 0 until 6) {
            val u = max(0f, f - j * .025f)
            val p = from * (1 - u) * (1 - u) + ctrl * (2 * u * (1 - u)) + to * (u * u)
            val r = size.minDimension * (.022f - j * .003f)
            if (j == 0) drawCircle(Brush.radialGradient(listOf(Color.White, col, col.copy(alpha = 0f)), p, r * 2.4f), r * 2.4f, p)
            else drawCircle(col.copy(alpha = .5f - j * .07f), r, p)
        }
    } else {
        val u = (f - 1) / .6f
        drawCircle(col.copy(alpha = 1 - u), size.minDimension * (.03f + u * .12f), to, style = Stroke(4f * (1 - u) + 1f))
    }
}
