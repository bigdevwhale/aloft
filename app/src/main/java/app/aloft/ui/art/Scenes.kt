package app.aloft.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import app.aloft.R
import app.aloft.domain.Element
import app.aloft.domain.Stage
import app.aloft.domain.Stop
import app.aloft.ui.theme.C
import app.aloft.ui.theme.Nunito
import kotlin.math.sin

/** Where the stops lie on the chart, as fractions of its width and height, from the start upwards. */
private val PTS = listOf(.2f to .9f, .7f to .8f, .28f to .67f, .75f to .55f, .26f to .43f, .73f to .32f, .3f to .21f, .72f to .12f)

/** The season's route: a winding course from stop to stop, the part sailed in colour, and our island on it. */
@Composable
fun ChartView(route: List<Stop>, dist: Int, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val text = rememberTextMeasurer()
    val pulse = loop(2400, "pulse")
    val numStyle = TextStyle(fontFamily = Nunito, fontSize = 11.sp, color = C.onAccent)
    Canvas(modifier.aspectRatio(.82f).clipToBounds()) {
        val W = size.width
        val H = size.height
        drawRect(Brush.verticalGradient(C.p.chart))
        for (i in 0 until 6) cloud(hash(i, 5) * W, H * (.1f + hash(i, 6) * .85f), W * (.16f + hash(i, 7) * .1f), if (C.dark) C.soft else Color(0xFFFCF8EF), .9f, ink = .25f)

        val pts = PTS.take(route.size).map { Offset(it.first * W, it.second * H) }
        // A smooth course through the stops, and how far along it the island is.
        val path = Path().apply {
            moveTo(pts[0].x, pts[0].y)
            for (i in 1 until pts.size) {
                val a = pts[i - 1]
                val b = pts[i]
                val my = (a.y + b.y) / 2
                cubicTo(a.x, my, b.x, my, b.x, b.y)
            }
        }
        val measure = PathMeasure().apply { setPath(path, false) }
        val seg = (1 until pts.size).map { i ->
            val p = Path().apply {
                val a = pts[i - 1]; val b = pts[i]; val my = (a.y + b.y) / 2
                moveTo(a.x, a.y); cubicTo(a.x, my, b.x, my, b.x, b.y)
            }
            PathMeasure().apply { setPath(p, false) }.length
        }
        var along = 0f
        for (i in 0 until route.size - 1) {
            val a = route[i].at
            val b = route[i + 1].at
            along += when {
                dist >= b -> seg[i]
                dist > a -> seg[i] * (dist - a) / (b - a)
                else -> 0f
            }
            if (dist < b) break
        }
        val sw = W * .012f
        drawPath(path, C.p.chartInk, style = Stroke(sw, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(sw * .1f, sw * 2.2f))))
        if (along > 0) {
            val done = Path()
            measure.getSegment(0f, along, done, true)
            drawPath(done, C.accent, style = Stroke(sw * 1.1f, cap = StrokeCap.Round))
        }

        val mini = Bitmaps.get(ctx, R.drawable.art_isle_mini)
        route.forEachIndexed { i, st ->
            val p = pts[i]
            val seen = st.at <= dist
            sprite(mini, p.x, p.y + W * .05f, W * (if (i == route.lastIndex) .2f else .15f), alpha = if (seen) 1f else .45f, filter = if (seen) null else Faded)
            val r = W * .03f
            val c = Offset(p.x + W * .085f, p.y - W * .03f)
            drawCircle(if (seen) C.accent else C.faint, r, c)
            val lay = text.measure("$i", numStyle)
            drawText(lay, topLeft = c - Offset(lay.size.width / 2f, lay.size.height / 2f))
        }

        val here = if (along > 0) measure.getPosition(along) else pts[0]
        val u = pulse.value
        drawCircle(C.accent.copy(alpha = .35f * (1 - u)), W * (.03f + u * .05f), here)
        drawCircle(C.card, W * .028f, here)
        drawCircle(C.accent, W * .019f, here)
    }
}

/** Sunday night: the five spirits round the fire under the stars. */
@Composable
fun CampfireView(level: Map<Element, Double>, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val flick = loop(1400, "flicker")
    Canvas(modifier.aspectRatio(1.9f).clipToBounds()) {
        val W = size.width
        val H = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFF141A44), Color(0xFF26306A), Color(0xFF3A3F78))))
        for (i in 0 until 26) drawCircle(Color.White, 1f + hash(i, 62) * 1.5f, Offset(hash(i, 61) * W, hash(i, 63) * H * .45f), .5f + .5f * hash(i, 64))
        drawOval(Color(0xFF1E2A3E), Offset(-W * .1f, H * .78f), androidx.compose.ui.geometry.Size(W * 1.2f, H * .5f))
        val fire = Offset(W / 2, H * .9f)
        val f = flick.value
        val glow = 1f + sin(f * 2 * Math.PI.toFloat()) * .06f
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFB45A).copy(alpha = .55f), Color(0x00FFB45A)), fire - Offset(0f, H * .15f), H * .75f * glow), H * .75f * glow, fire - Offset(0f, H * .15f))
        val seats = listOf(
            Element.EARTH to Offset(.16f, .93f), Element.WOOD to Offset(.33f, .9f), Element.FIRE to Offset(.67f, .9f),
            Element.WATER to Offset(.84f, .93f), Element.AIR to Offset(.5f, .48f),
        )
        val warm = androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFFFFE2C4), androidx.compose.ui.graphics.BlendMode.Modulate)
        for ((e, at) in seats) {
            val v = level[e] ?: 0.0
            val st = Stage.of(v)
            val box = H * .36f * Sprites.scale(st)
            val bob = if (e == Element.AIR) sin(f * 2 * Math.PI.toFloat()) * H * .02f else 0f
            sprite(Bitmaps.get(ctx, Sprites.spirit(e, st)), at.x * W, at.y * H + bob, box, filter = if (st == Stage.SPARK) Faded else warm, alpha = if (st == Stage.SPARK) .7f else 1f, flip = at.x > .5f)
        }
        sprite(Bitmaps.get(ctx, R.drawable.art_build_campfire), fire.x, fire.y, H * .34f * (1f + sin(f * 4 * Math.PI.toFloat()) * .02f))
    }
}
