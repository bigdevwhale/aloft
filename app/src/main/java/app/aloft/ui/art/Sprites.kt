package app.aloft.ui.art

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Dp
import app.aloft.R
import app.aloft.domain.Building
import app.aloft.domain.Decor
import app.aloft.domain.Element
import app.aloft.domain.Guest
import app.aloft.domain.Stage
import app.aloft.ui.theme.C

/** Global switches for the art. */
object Art {
    /** Screenshots and renders want a still frame: no loop, a fixed moment. */
    @Volatile var still = false
}

/**
 * The app's pictures, drawn with Codex image generation (tools/art.py) and kept as cut-out WebPs in
 * res/drawable-nodpi. Each spirit has a young, a grown and a great picture, and one asleep.
 */
object Sprites {
    @DrawableRes
    fun spirit(e: Element, stage: Stage, sleep: Boolean = false): Int = if (sleep) when (e) {
        Element.AIR -> R.drawable.art_spirit_air_sleep
        Element.EARTH -> R.drawable.art_spirit_earth_sleep
        Element.WATER -> R.drawable.art_spirit_water_sleep
        Element.WOOD -> R.drawable.art_spirit_wood_sleep
        Element.FIRE -> R.drawable.art_spirit_fire_sleep
    } else when (stage) {
        Stage.SPARK, Stage.EMBER -> when (e) {
            Element.AIR -> R.drawable.art_spirit_air_1
            Element.EARTH -> R.drawable.art_spirit_earth_1
            Element.WATER -> R.drawable.art_spirit_water_1
            Element.WOOD -> R.drawable.art_spirit_wood_1
            Element.FIRE -> R.drawable.art_spirit_fire_1
        }
        Stage.SPIRIT -> when (e) {
            Element.AIR -> R.drawable.art_spirit_air_2
            Element.EARTH -> R.drawable.art_spirit_earth_2
            Element.WATER -> R.drawable.art_spirit_water_2
            Element.WOOD -> R.drawable.art_spirit_wood_2
            Element.FIRE -> R.drawable.art_spirit_fire_2
        }
        Stage.GREAT -> when (e) {
            Element.AIR -> R.drawable.art_spirit_air_3
            Element.EARTH -> R.drawable.art_spirit_earth_3
            Element.WATER -> R.drawable.art_spirit_water_3
            Element.WOOD -> R.drawable.art_spirit_wood_3
            Element.FIRE -> R.drawable.art_spirit_fire_3
        }
    }

    /** How big a spirit stands at its stage, relative to a grown one. */
    fun scale(stage: Stage) = when (stage) {
        Stage.SPARK -> .62f
        Stage.EMBER -> .78f
        Stage.SPIRIT -> 1f
        Stage.GREAT -> 1.12f
    }

    @DrawableRes
    fun guest(g: Guest): Int = when (g) {
        Guest.WANDERER -> R.drawable.art_guest_wanderer
        Guest.THUNDERBIRD -> R.drawable.art_guest_thunderbird
        Guest.FROST -> R.drawable.art_guest_frost
        Guest.SUNHARE -> R.drawable.art_guest_sunhare
        Guest.SNOWOWL -> R.drawable.art_guest_snowowl
        Guest.MISTLING -> R.drawable.art_guest_mistling
        Guest.DRIZZLE -> R.drawable.art_guest_drizzle
        Guest.ROBIN -> R.drawable.art_guest_robin
        Guest.FIREFLY -> R.drawable.art_guest_firefly
    }

    @DrawableRes
    fun decor(d: Decor): Int = when (d) {
        Decor.FEATHER -> R.drawable.art_decor_feather
        Decor.TELESCOPE -> R.drawable.art_decor_telescope
        Decor.OAK -> R.drawable.art_decor_oak
        Decor.LANTERN -> R.drawable.art_decor_lantern
        Decor.CRYSTAL -> R.drawable.art_decor_crystal
        Decor.KITE -> R.drawable.art_decor_kite
        Decor.APPLE -> R.drawable.art_decor_apple
        Decor.WELL -> R.drawable.art_decor_well
        Decor.AURORA -> R.drawable.art_decor_aurora
        Decor.HIVE -> R.drawable.art_decor_hive
        Decor.ORRERY -> R.drawable.art_decor_orrery
        Decor.NEST -> R.drawable.art_decor_nest
        Decor.TENT -> R.drawable.art_decor_tent
        Decor.SIGNPOST -> R.drawable.art_decor_signpost
        Decor.BIRDHOUSE -> R.drawable.art_decor_birdhouse
        Decor.SWING -> R.drawable.art_decor_swing
        Decor.BELL -> R.drawable.art_decor_bell
        Decor.WINDVANE -> R.drawable.art_decor_windvane
    }

    /** Buildings drawn as pictures; the rainbow is painted in the sky instead. */
    @DrawableRes
    fun building(b: Building): Int? = when (b) {
        Building.MILL -> R.drawable.art_build_mill
        Building.FORGE -> R.drawable.art_build_forge
        Building.SPRING -> R.drawable.art_build_spring
        Building.GARDEN -> R.drawable.art_build_garden
        Building.GROVE -> R.drawable.art_build_grove
        Building.TOWER -> R.drawable.art_build_tower
        Building.RAINBOW -> null
    }
}

/** Greys a picture out, for what is not met or not woken yet. */
val Faded: ColorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(.15f) })

/** A flat shape of a picture, for guests not met yet. */
val Shadow: ColorFilter get() = ColorFilter.tint(C.line, androidx.compose.ui.graphics.BlendMode.SrcIn)

/** A slow loop 0..1 that stays put in renders. */
@Composable
fun loop(ms: Int, label: String = "loop"): State<Float> {
    if (Art.still) return remember { mutableFloatStateOf(.25f) }
    val t = rememberInfiniteTransition(label)
    return t.animateFloat(0f, 1f, infiniteRepeatable(tween(ms, easing = LinearEasing), RepeatMode.Restart), label = label)
}

/** A picture filling [size], fitted and smoothly scaled. */
@Composable
fun Art(@DrawableRes res: Int, size: Dp, modifier: Modifier = Modifier, filter: ColorFilter? = null, alpha: Float = 1f) {
    Image(
        BitmapPainter(ImageBitmap.imageResource(res), filterQuality = FilterQuality.High), contentDescription = null, modifier = modifier.size(size),
        contentScale = ContentScale.Fit, alignment = Alignment.BottomCenter, colorFilter = filter, alpha = alpha,
    )
}

/** A spirit breathing in place: a slow rise and fall, a little lean. */
@Composable
fun SpiritArt(e: Element, level: Double, size: Dp, sleep: Boolean = false, modifier: Modifier = Modifier) {
    val st = Stage.of(level)
    val t = loop(2600 + e.ordinal * 230, "breath")
    Box(modifier.size(size), contentAlignment = Alignment.BottomCenter) {
        Art(
            Sprites.spirit(e, st, sleep), size,
            Modifier.graphicsLayer {
                val s = Sprites.scale(st)
                val ph = (t.value * 2 * Math.PI).toFloat()
                val breathe = if (sleep) .015f else .025f
                scaleX = s * (1 + kotlin.math.sin(ph) * breathe * .5f)
                scaleY = s * (1 + kotlin.math.sin(ph) * breathe)
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, 1f)
                if (e == Element.AIR && !sleep) translationY = kotlin.math.sin(ph) * size.toPx() * .03f - size.toPx() * .02f
            },
            filter = if (st == Stage.SPARK) Faded else null,
            alpha = if (st == Stage.SPARK) .7f else 1f,
        )
    }
}

/** A guest, or its flat shadow if never met. */
@Composable
fun GuestArt(g: Guest, met: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val t = loop(3000 + g.ordinal * 170, "hover")
    Art(
        Sprites.guest(g), size,
        modifier.graphicsLayer { if (met) translationY = kotlin.math.sin(t.value * 2 * Math.PI).toFloat() * size.toPx() * .025f },
        filter = if (met) null else Shadow,
    )
}
