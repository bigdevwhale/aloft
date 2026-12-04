package app.aloft.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.aloft.R
import app.aloft.domain.Element

/** One palette: every colour the screens use, by what it is for. */
@Immutable
class Palette(
    /** The app's background, behind the cards. */
    val bg: Color,
    /** Cards and sheets. */
    val card: Color,
    /** Quiet fills: chips that are off, tracks of bars, things not reached yet. */
    val soft: Color,
    val line: Color,
    val ink: Color,
    val muted: Color,
    val faint: Color,
    /** The one accent: buttons, the chosen chip, the chosen tab. */
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val red: Color,
    val redSoft: Color,
    val gold: Color,
    val goldDeep: Color,
    val goldSoft: Color,
    val calm: Color,
    /** The dim layer under sheets. */
    val scrim: Color,
    /** The chart's parchment, top and bottom, and the faint ink of its course. */
    val chart: List<Color>,
    val chartInk: Color,
)

/** Warm paper, cream cards, ink-blue for what you can do, old gold for what you have earned. */
val Light = Palette(
    bg = Color(0xFFF4EFE4), card = Color(0xFFFFFCF6), soft = Color(0xFFEBE4D5), line = Color(0xFFDDD3C1),
    ink = Color(0xFF2A251E), muted = Color(0xFF746A5B), faint = Color(0xFFAA9F8C),
    accent = Color(0xFF34477F), accentSoft = Color(0xFFE2E4EE), onAccent = Color(0xFFFFFCF6),
    red = Color(0xFFB04A3C), redSoft = Color(0xFFF4E2DB), gold = Color(0xFFCB9A34), goldDeep = Color(0xFF8A6116), goldSoft = Color(0xFFF5EBD0),
    calm = Color(0xFFE0E7EC), scrim = Color(0x802A251E),
    chart = listOf(Color(0xFFEDE3CD), Color(0xFFF7F1E4)), chartInk = Color(0xFFA89C86),
)

/** A library at night: dark oak, lamplit pages, pale ink-blue and old gold. */
val Dark = Palette(
    bg = Color(0xFF16140F), card = Color(0xFF221F19), soft = Color(0xFF2E2A22), line = Color(0xFF3B362C),
    ink = Color(0xFFEFE7D7), muted = Color(0xFFADA391), faint = Color(0xFF7D7466),
    accent = Color(0xFFA9B8EE), accentSoft = Color(0xFF2B3150), onAccent = Color(0xFF151A30),
    red = Color(0xFFE48676), redSoft = Color(0xFF3D2620), gold = Color(0xFFD9AE52), goldDeep = Color(0xFFE6C374), goldSoft = Color(0xFF3A3020),
    calm = Color(0xFF22303A), scrim = Color(0xB0000000),
    chart = listOf(Color(0xFF2B261E), Color(0xFF221F19)), chartInk = Color(0xFF6E6555),
)

/**
 * The colours of the current theme. Reading them in composition subscribes to the theme, so a switch
 * between light and dark redraws everything at once.
 */
object C {
    var p by mutableStateOf(Light)
    val dark get() = p === Dark

    val bg get() = p.bg
    val card get() = p.card
    val soft get() = p.soft
    val line get() = p.line
    val ink get() = p.ink
    val muted get() = p.muted
    val faint get() = p.faint
    val accent get() = p.accent
    val accentSoft get() = p.accentSoft
    val onAccent get() = p.onAccent
    val red get() = p.red
    val redSoft get() = p.redSoft
    val gold get() = p.gold
    val goldDeep get() = p.goldDeep
    val goldSoft get() = p.goldSoft
    val calm get() = p.calm

    /** The night behind the campfire and the island's evening. */
    val night = Color(0xFF1B2150)

    fun element(e: Element) = Color(e.color)

    /** An element's colour, darkened to read on paper or lightened to read in the dark. */
    fun elementInk(e: Element) = Color(e.color).let {
        if (dark) Color(it.red * .7f + .3f, it.green * .7f + .3f, it.blue * .7f + .28f)
        else Color(it.red * .58f + .02f, it.green * .58f + .03f, it.blue * .58f + .08f)
    }

    /** An element's colour washed out, for the background of its things. */
    fun elementSoft(e: Element) = Color(e.color).let {
        val k = if (dark) .2f else .16f
        Color(it.red * k + card.red * (1 - k), it.green * k + card.green * (1 - k), it.blue * k + card.blue * (1 - k))
    }
}

/** Corner radii and spacing, so the screens agree. */
object Radius {
    val card = 20.dp
    val button = 16.dp
    val chip = 12.dp
    val sheet = 28.dp
}

/** Lora, a book serif, for titles and what the spirits say: the old-book voice of the engravings. */
val Lora = FontFamily(
    Font(R.font.lora_semibold, FontWeight.SemiBold),
    Font(R.font.lora_bold, FontWeight.Bold),
)

/** Nunito: plain and legible, with Cyrillic, for everything you read quickly. */
val Nunito = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold),
)

object T {
    val Display get() = TextStyle(fontFamily = Lora, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp, color = C.ink)
    val Title get() = TextStyle(fontFamily = Lora, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 27.sp, color = C.ink)
    val Heading get() = TextStyle(fontFamily = Lora, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 23.sp, color = C.ink)
    val Body get() = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp, color = C.ink)
    val Say get() = TextStyle(fontFamily = Lora, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 23.sp, color = C.ink)
    val Small get() = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp, color = C.muted)
    val Eyebrow get() = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.08.em, color = C.muted)
    val Button get() = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 20.sp)
    val Number get() = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, lineHeight = 26.sp, color = C.ink)
}

/** "system", "light" or "dark", as the settings keep it. */
@Composable
fun AloftTheme(mode: String = "system", content: @Composable () -> Unit) {
    val dark = when (mode) { "dark" -> true; "light" -> false; else -> isSystemInDarkTheme() }
    val want = if (dark) Dark else Light
    if (C.p !== want) C.p = want
    MaterialTheme(
        colorScheme = (if (dark) darkColorScheme(
            primary = C.accent, onPrimary = C.onAccent, background = C.bg, onBackground = C.ink, surface = C.card, onSurface = C.ink,
            surfaceContainer = C.card, surfaceContainerHigh = C.card, surfaceContainerHighest = C.soft,
            outline = C.line, error = C.red,
        ) else lightColorScheme(
            primary = C.accent, onPrimary = C.onAccent, background = C.bg, onBackground = C.ink, surface = C.card, onSurface = C.ink,
            surfaceContainer = C.card, surfaceContainerHigh = C.card, surfaceContainerHighest = C.soft,
            outline = C.line, error = C.red,
        )),
        typography = MaterialTheme.typography.copy(bodyLarge = T.Body, bodyMedium = T.Body, bodySmall = T.Small, labelLarge = T.Button, titleLarge = T.Title),
        content = content,
    )
}
