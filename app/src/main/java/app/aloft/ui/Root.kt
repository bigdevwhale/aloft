package app.aloft.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import app.aloft.ui.art.loop
import app.aloft.R
import app.aloft.container
import app.aloft.data.IslandState
import app.aloft.data.Settings
import app.aloft.domain.Element
import app.aloft.domain.Guest
import app.aloft.ru
import app.aloft.ui.isle.IsleScreen
import app.aloft.ui.isle.LogDialog
import app.aloft.ui.isle.RequestsDialog
import app.aloft.ui.isle.RestDialog
import app.aloft.ui.isle.Unread
import app.aloft.ui.journal.JournalScreen
import app.aloft.ui.journal.WorkoutDialog
import app.aloft.ui.map.LetterDialog
import app.aloft.ui.map.MapScreen
import app.aloft.ui.onboarding.Onboarding
import app.aloft.ui.settings.SettingsPage
import app.aloft.ui.spirits.GuestDialog
import app.aloft.ui.spirits.SpiritPage
import app.aloft.ui.spirits.SpiritsScreen
import app.aloft.ui.theme.C
import app.aloft.ui.theme.T
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime

enum class Tab { ISLE, MAP, LOG, SPIRITS }

sealed interface Overlay {
    data class Spirit(val e: Element) : Overlay
    data class GuestCard(val g: Guest) : Overlay
    data class Letter(val season: Int, val stop: Int) : Overlay
    data class Workout(val id: Long) : Overlay
    data object Log : Overlay
    data object Settings : Overlay
    data object Requests : Overlay
    data object Rest : Overlay
}

/** What the screens can ask the root to do. */
class Nav(val push: (Overlay) -> Unit, val pop: () -> Unit, val tab: (Tab) -> Unit)

/** A light released by a training, flying to its spirit: [id] restarts the flight. */
data class Orb(val e: Element, val id: Int)

@Composable
fun AloftRoot(settings: Settings) {
    val ctx = LocalContext.current
    val c = ctx.container
    val state: IslandState? by c.island.state.collectAsStateWithLifecycle(initialValue = null)
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { delay(30_000); now = LocalDateTime.now() } }
    LifecycleResumeEffect(Unit) {
        now = LocalDateTime.now()
        val job = c.scope.launch { runCatching { c.refreshWeather() } }
        onPauseOrDispose { job.cancel() }
    }
    val seeding by c.seeding.collectAsStateWithLifecycle()
    if (seeding) { Box(Modifier.fillMaxSize().background(C.bg)); return }
    if (!settings.onboarded) { Onboarding(); return }
    val g = state ?: run { Box(Modifier.fillMaxSize().background(C.bg)); return }
    val home = remember(g, settings, now.hour, now.minute / 10, ctx.ru) { Home(g, settings, now, ctx.ru) }

    var tab by remember { mutableStateOf(Tab.ISLE) }
    val overlays = remember { mutableStateListOf<Overlay>() }
    val nav = remember { Nav(push = { overlays.add(it) }, pop = { if (overlays.isNotEmpty()) overlays.removeAt(overlays.lastIndex) }, tab = { tab = it }) }
    var orb by remember { mutableStateOf<Orb?>(null) }
    var orbs by remember { mutableIntStateOf(0) }
    BackHandler(enabled = overlays.isEmpty() && tab != Tab.ISLE) { tab = Tab.ISLE }

    Box(Modifier.fillMaxSize().background(C.bg)) {
        Column(Modifier.fillMaxSize()) {
            Header(home, onSettings = { nav.push(Overlay.Settings) })
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    Tab.ISLE -> IsleScreen(home, nav, orb)
                    Tab.MAP -> MapScreen(home, nav)
                    Tab.LOG -> JournalScreen(home, nav)
                    Tab.SPIRITS -> SpiritsScreen(home, nav)
                }
            }
            TabBar(tab, { tab = it }, { nav.push(Overlay.Log) })
        }
        for (o in overlays) {
            key(o) {
                when (o) {
                    is Overlay.Spirit -> SpiritPage(home, o.e, nav)
                    is Overlay.GuestCard -> GuestDialog(home, o.g, onClose = nav.pop)
                    is Overlay.Letter -> LetterDialog(home, o.season, o.stop, onClose = nav.pop)
                    is Overlay.Workout -> WorkoutDialog(home, o.id, onClose = nav.pop)
                    Overlay.Log -> LogDialog(home, onClose = nav.pop, onLogged = { e -> nav.pop(); tab = Tab.ISLE; orb = Orb(e, ++orbs) })
                    Overlay.Settings -> SettingsPage(home, nav)
                    Overlay.Requests -> RequestsDialog(home, onClose = nav.pop)
                    Overlay.Rest -> RestDialog(home, onClose = nav.pop)
                }
            }
        }
        // Arrivals, new guests and thanks, told one at a time over everything.
        if (overlays.isEmpty()) home.unread.firstOrNull()?.let { u -> key(u) { Unread(home, u) } }
    }
}

/** The title, how high the island floats, and the settings. */
@Composable
private fun Header(h: Home, onSettings: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(C.bg).statusBarsPadding().padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.app_title), style = T.Title)
        Spacer(Modifier.weight(1f))
        Row(
            Modifier.clip(RoundedCornerShape(50)).background(C.card).padding(start = 8.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.ArrowUpward, null, tint = C.accent, modifier = Modifier.size(16.dp))
            Text(stringResource(R.string.height_m, Talk.metres(h.isle.metres)), style = T.Small.copy(color = C.ink, fontWeight = FontWeight.Bold), modifier = Modifier.padding(start = 4.dp))
        }
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(50)).clickable(onClick = onSettings), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Settings, stringResource(R.string.settings), tint = C.muted)
        }
    }
}

/**
 * The bottom bar floats over the page: four tabs with a pill that slides to the chosen one, and in the
 * middle a round button to log a training, the thing you come here to do.
 */
/** The cradle the round button sits in: the bar's top edge dips round it in a smooth arc. */
private fun notchPath(size: Size, d: Density): Path = with(d) {
    val w = size.width
    val h = size.height
    val r = 26.dp.toPx()
    val n = NOTCH.toPx()
    val f = 14.dp.toPx()
    val cx = w / 2
    val a = 8.0 * Math.PI / 180
    Path().apply {
        moveTo(0f, r)
        quadraticTo(0f, 0f, r, 0f)
        lineTo(cx - n - f, 0f)
        val cy = SINK.toPx()
        quadraticTo(cx - n + 1f, 0f, cx - n * kotlin.math.cos(a).toFloat(), cy + n * kotlin.math.sin(a).toFloat())
        arcTo(Rect(Offset(cx, cy), n), 180f - 8f, -(180f - 2 * 8f), false)
        quadraticTo(cx + n - 1f, 0f, cx + n + f, 0f)
        lineTo(w - r, 0f)
        quadraticTo(w, 0f, w, r)
        lineTo(w, h - r)
        quadraticTo(w, h, w - r, h)
        lineTo(r, h)
        quadraticTo(0f, h, 0f, h - r)
        close()
    }
}

private val NOTCH = 37.dp

/** How far below the bar's top edge the medallion's centre sits. */
private val SINK = 12.dp

private object NotchShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) = Outline.Generic(notchPath(size, density))
}

/**
 * The bottom bar: four little engravings for the four places, the round medallion in the middle for
 * logging a training. The chosen picture lifts, takes its colour and a glow, and a gold mark slides under it;
 * the rest wait in faded ink.
 */
@Composable
private fun TabBar(tab: Tab, onTab: (Tab) -> Unit, onLog: () -> Unit) {
    val items = listOf(
        Triple(Tab.ISLE, R.string.tab_isle, R.drawable.art_tab_isle),
        Triple(Tab.MAP, R.string.tab_map, R.drawable.art_tab_voyage),
        null,
        Triple(Tab.LOG, R.string.tab_log, R.drawable.art_tab_log),
        Triple(Tab.SPIRITS, R.string.tab_spirits, R.drawable.art_tab_spirits),
    )
    val haptic = LocalHapticFeedback.current
    val slot = items.indexOfFirst { it?.first == tab }
    val at by animateFloatAsState(slot.toFloat(), spring(dampingRatio = .7f, stiffness = Spring.StiffnessMediumLow), label = "mark")
    // A little burst of gold sparks each time a tab is chosen.
    val burst = remember { Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(tab) {
        if (first) { first = false; return@LaunchedEffect }
        burst.snapTo(0f)
        burst.animateTo(1f, tween(560, easing = FastOutSlowInEasing))
    }
    val spin = loop(40000, "bezel")
    val gold = C.gold
    val accent = C.accent
    val edge = lerp(C.line, C.gold, .35f)
    Box(Modifier.fillMaxWidth().background(C.bg).navigationBarsPadding().padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 8.dp)) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(74.dp)
                .shadow(16.dp, NotchShape, ambientColor = Color.Black.copy(alpha = .3f), spotColor = Color.Black.copy(alpha = .3f))
                .background(Brush.verticalGradient(listOf(C.card, lerp(C.card, C.soft, .55f))), NotchShape)
                .drawBehind { drawPath(notchPath(size, this), edge, style = Stroke(1.dp.toPx())) },
        ) {
            val w = maxWidth / items.size
            // The glow behind the chosen picture, the gold mark under its name and the sparks.
            Canvas(Modifier.fillMaxSize()) {
                val cx = w.toPx() * (at + .5f)
                val cy = 27.dp.toPx()
                drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = if (C.dark) .22f else .3f), gold.copy(alpha = 0f)), Offset(cx, cy), 26.dp.toPx()), 26.dp.toPx(), Offset(cx, cy))
                val my = 67.dp.toPx()
                val k = 3.dp.toPx()
                drawPath(Path().apply { moveTo(cx, my - k); lineTo(cx + k * 1.6f, my); lineTo(cx, my + k); lineTo(cx - k * 1.6f, my); close() }, gold)
                drawLine(gold.copy(alpha = .5f), Offset(cx - k * 5, my), Offset(cx - k * 2.3f, my), 1.dp.toPx(), StrokeCap.Round)
                drawLine(gold.copy(alpha = .5f), Offset(cx + k * 2.3f, my), Offset(cx + k * 5, my), 1.dp.toPx(), StrokeCap.Round)
                val b = burst.value
                if (b < 1f) for (i in 0 until 8) {
                    val ang = (i / 8f + .06f) * 2 * Math.PI.toFloat()
                    val d = (14.dp.toPx() + b * 18.dp.toPx())
                    val p = Offset(cx + kotlin.math.cos(ang) * d, cy + kotlin.math.sin(ang) * d * .8f)
                    val s = (1 - b) * (if (i % 2 == 0) 3.dp.toPx() else 2.dp.toPx())
                    val c = (if (i % 2 == 0) gold else accent).copy(alpha = 1 - b)
                    drawPath(Path().apply { moveTo(p.x, p.y - s); lineTo(p.x + s * .35f, p.y); lineTo(p.x, p.y + s); lineTo(p.x - s * .35f, p.y); close() }, c)
                    drawPath(Path().apply { moveTo(p.x - s, p.y); lineTo(p.x, p.y + s * .35f); lineTo(p.x + s, p.y); lineTo(p.x, p.y - s * .35f); close() }, c)
                }
            }
            Row(Modifier.fillMaxSize()) {
                for (it in items) {
                    if (it == null) { Spacer(Modifier.weight(1f)); continue }
                    val (t, label, art) = it
                    val sel = t == tab
                    val on by animateFloatAsState(if (sel) 1f else 0f, spring(dampingRatio = .42f, stiffness = Spring.StiffnessMediumLow), label = "on")
                    val tint by animateColorAsState(if (sel) C.goldDeep else C.muted, label = "tint")
                    Column(
                        Modifier.weight(1f).fillMaxSize().clickable(remember { MutableInteractionSource() }, null) {
                            if (!sel) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTab(t)
                        }.padding(top = 13.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Image(
                            BitmapPainter(ImageBitmap.imageResource(art), filterQuality = FilterQuality.High), null,
                            Modifier.size(30.dp).graphicsLayer {
                                val s = 1f + on * .1f
                                scaleX = s; scaleY = s
                                translationY = -on * 2.dp.toPx()
                                rotationZ = (on - on.coerceIn(0f, 1f)) * 60f
                                alpha = .72f + .28f * on.coerceIn(0f, 1f)
                                transformOrigin = TransformOrigin(.5f, .8f)
                            },
                            colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(.3f + .7f * on.coerceIn(0f, 1f)) }),
                        )
                        Text(stringResource(label), style = T.Small.copy(color = tint, fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.SemiBold, fontSize = 11.sp),
                            maxLines = 1, modifier = Modifier.padding(top = 3.dp))
                    }
                }
            }
        }
        // The medallion sits in the cradle: a slowly turning gold bezel round an ink-blue face.
        val press = remember { MutableInteractionSource() }
        val pressed by press.collectIsPressedAsState()
        val s by animateFloatAsState(if (pressed) .88f else 1f, spring(dampingRatio = .45f), label = "fab")
        val goldDeep = C.goldDeep
        Box(
            Modifier.align(Alignment.TopCenter).offset(y = SINK - FAB / 2).scale(s).size(FAB)
                .shadow(12.dp, CircleShape, ambientColor = gold, spotColor = gold)
                .clip(CircleShape)
                .drawBehind {
                    val r = size.minDimension / 2
                    val c = center
                    drawCircle(Brush.sweepGradient(listOf(gold, lerp(gold, Color.White, .35f), goldDeep, gold, lerp(gold, Color.White, .35f), goldDeep, gold), c), r, c)
                    rotate(spin.value * 360f, c) {
                        for (i in 0 until 24) {
                            val ang = i / 24f * 2 * Math.PI.toFloat()
                            val l = if (i % 6 == 0) 4.dp.toPx() else 2.dp.toPx()
                            val o = r - 1.5.dp.toPx()
                            drawLine(goldDeep, Offset(c.x + kotlin.math.cos(ang) * o, c.y + kotlin.math.sin(ang) * o),
                                Offset(c.x + kotlin.math.cos(ang) * (o - l), c.y + kotlin.math.sin(ang) * (o - l)), 1.2.dp.toPx(), StrokeCap.Round)
                        }
                    }
                    val face = r - 7.dp.toPx()
                    drawCircle(Brush.radialGradient(listOf(lerp(accent, Color.White, .18f), lerp(accent, Color.Black, .25f)), c - Offset(face * .3f, face * .4f), face * 1.6f), face, c)
                    drawCircle(goldDeep.copy(alpha = .6f), face, c, style = Stroke(1.dp.toPx()))
                }
                .clickable(press, null) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onLog() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Add, stringResource(R.string.log_training), tint = C.onAccent, modifier = Modifier.size(28.dp))
        }
    }
}

private val FAB = 62.dp
