package app.aloft.ui.isle

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.aloft.R
import app.aloft.container
import app.aloft.domain.Element
import app.aloft.domain.Sport
import app.aloft.domain.Wx
import app.aloft.ui.Home
import app.aloft.ui.Words
import app.aloft.ui.components.AButton
import app.aloft.ui.components.Chip
import app.aloft.ui.components.Eyebrow
import app.aloft.ui.components.Field
import app.aloft.ui.components.Kind
import app.aloft.ui.components.Panel
import app.aloft.ui.components.Scale
import app.aloft.ui.components.SpiritIcon
import app.aloft.ui.components.Stepper
import app.aloft.ui.components.TopBar
import app.aloft.ui.components.heat
import app.aloft.ui.theme.C
import app.aloft.ui.theme.T
import kotlinx.coroutines.launch
import java.time.LocalTime

/** When a training ended, roughly: the hour matters to the dawn and midnight guests. */
private enum class When { NOW, HOUR, MORNING, EVENING, YESTERDAY }

/**
 * Logging a training. First whose it is: the five spirits in a row, so only that spirit's handful of
 * kinds shows, and what you did lately is one tap away. Then how long and how hard. Weather and time
 * are folded away, already right most days. The button stays at the bottom, with what is about to happen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogDialog(h: Home, onClose: () -> Unit, onLogged: (Element) -> Unit) {
    val ctx = LocalContext.current
    val c = ctx.container
    val scope = rememberCoroutineScope()
    val recent = remember(h) {
        h.g.workouts.asSequence().map { it.sport }.distinct().mapNotNull { k -> h.sports.firstOrNull { it.key == k } }.take(4).toList()
    }
    var el by remember { mutableStateOf(recent.firstOrNull()?.element ?: Element.AIR) }
    var sport by remember { mutableStateOf<Sport?>(null) }
    var minutes by remember { mutableIntStateOf(45) }
    var rpe by remember { mutableIntStateOf(6) }
    var wx by remember { mutableStateOf(h.wx) }
    var whenAt by remember { mutableStateOf(When.NOW) }
    var more by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var ownName by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    val whenNames = listOf(R.string.when_now, R.string.when_hour, R.string.when_morning, R.string.when_evening, R.string.when_yesterday)

    BackHandler(onBack = onClose)
    Column(Modifier.fillMaxSize().background(C.bg).clickable(remember { MutableInteractionSource() }, null) {}.imePadding()) {
        TopBar(stringResource(R.string.log_title), onClose)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (recent.isNotEmpty()) {
                Eyebrow(stringResource(R.string.log_recent))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (s in recent) Chip(s.name.of(h.ru), sport?.key == s.key, { sport = s; el = s.element; adding = false }, dot = C.element(s.element))
                }
            }

            Eyebrow(stringResource(R.string.log_whose), Modifier.padding(top = 4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (e in Element.entries) {
                    val on = e == el
                    val fill by animateColorAsState(if (on) C.elementSoft(e) else C.card, label = "who")
                    val edge by animateColorAsState(if (on) C.element(e) else Color.Transparent, label = "edge")
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(fill).border(2.dp, edge, RoundedCornerShape(16.dp))
                            .clickable { if (el != e) { el = e; if (sport?.element != e) sport = null } }.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        SpiritIcon(e, h.isle.of(e).coerceAtLeast(.4), 44.dp)
                        Text(e.word.of(h.ru), style = T.Small.copy(color = if (on) C.elementInk(e) else C.muted, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold),
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
                    }
                }
            }
            Text(ctx.getString(ELEMENT_HINTS.getValue(el)), style = T.Small)
            FlowRow(Modifier.fillMaxWidth().animateContentSize(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (s in h.sports.filter { it.element == el }) Chip(s.name.of(h.ru) + if (s.own) " ✦" else "", sport?.key == s.key, { sport = s; adding = false })
                Chip(stringResource(R.string.own_add), adding, { adding = !adding; err = null })
            }
            AnimatedVisibility(adding) {
                Panel(Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
                    Text(stringResource(R.string.own_title), style = T.Heading)
                    Field(ownName, { ownName = it; err = null }, stringResource(R.string.own_hint), Modifier.padding(top = 10.dp))
                    err?.let { Text(it, style = T.Small.copy(color = C.red), modifier = Modifier.padding(top = 6.dp)) }
                    AButton(stringResource(R.string.add), {
                        val name = ownName.trim().replace(Regex("\\s+"), " ").replaceFirstChar { it.uppercase() }
                        err = when {
                            name.isEmpty() -> ctx.getString(R.string.own_err_name)
                            h.sports.any { it.name.of(h.ru).equals(name, true) } -> ctx.getString(R.string.own_err_dup)
                            else -> null
                        }
                        if (err == null) scope.launch {
                            sport = c.island.addOwn(name, el)
                            adding = false; ownName = ""
                        }
                    }, Modifier.fillMaxWidth().padding(top = 10.dp))
                }
            }

            Eyebrow(stringResource(R.string.log_long), Modifier.padding(top = 6.dp))
            Panel(Modifier.fillMaxWidth(), padding = PaddingValues(vertical = 14.dp)) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Stepper(Words.minutes(ctx, minutes), { minutes = (minutes - 5).coerceAtLeast(5) }, { minutes = (minutes + 5).coerceAtMost(600) }, minutes > 5, minutes < 600)
                }
                Row(Modifier.padding(top = 12.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (m in listOf(15, 20, 30, 45, 60, 90, 120)) Chip(Words.minutes(ctx, m), minutes == m, { minutes = m })
                }
            }

            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Eyebrow(stringResource(R.string.log_hard), Modifier.weight(1f))
                Text(Words.rpe(ctx, rpe), style = T.Small.copy(color = if (C.dark) heat(rpe) else androidx.compose.ui.graphics.lerp(heat(rpe), Color.Black, .35f), fontWeight = FontWeight.Bold))
            }
            Scale(rpe) { rpe = it }

            // Weather and time, folded: their summary on one line, the choices under it.
            Panel(Modifier.fillMaxWidth().padding(top = 6.dp).animateContentSize(), onClick = { more = !more }, padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.log_more), style = T.Body.copy(fontWeight = FontWeight.SemiBold))
                        Text(listOfNotNull(wx?.let { Words.wx(ctx, it) }, stringResource(whenNames[whenAt.ordinal])).joinToString(" · "), style = T.Small)
                    }
                    Icon(if (more) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = C.muted)
                }
                if (more) {
                    Eyebrow(stringResource(R.string.log_wx), Modifier.padding(top = 14.dp, bottom = 8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (w in Wx.entries) Chip(Words.wx(ctx, w), wx == w, { wx = if (wx == w) null else w })
                    }
                    if (h.wx != null && h.temp != null) Text(stringResource(R.string.log_wx_now, Words.wx(ctx, h.wx), h.temp.toInt()), style = T.Small, modifier = Modifier.padding(top = 6.dp))
                    Eyebrow(stringResource(R.string.log_when), Modifier.padding(top = 14.dp, bottom = 8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        When.entries.forEachIndexed { i, w -> Chip(stringResource(whenNames[i]), whenAt == w, { whenAt = w }) }
                    }
                }
            }
        }

        // What is about to happen, and the button, always in reach.
        val s = sport
        Column(
            Modifier.fillMaxWidth().shadow(18.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(C.card, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).navigationBarsPadding()
                .padding(horizontal = 16.dp).padding(top = 12.dp, bottom = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 10.dp)) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Brush.verticalGradient(listOf(C.elementSoft(el), C.card))), contentAlignment = Alignment.Center) {
                    SpiritIcon(el, h.isle.of(el).coerceAtLeast(.4), 38.dp)
                }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(s?.name?.of(h.ru) ?: stringResource(R.string.log_pick), style = T.Body.copy(fontWeight = FontWeight.Bold, color = if (s != null) C.ink else C.muted), maxLines = if (s != null) 1 else 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (s != null) "${Words.minutes(ctx, minutes)} · ${stringResource(R.string.effort_n, rpe)} · ${s.element.spirit.of(h.ru)}" else el.spirit.of(h.ru),
                        style = T.Small.copy(color = C.elementInk(el)), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            AButton(stringResource(R.string.log_go), {
                val sp = sport ?: return@AButton
                val at = when (whenAt) {
                    When.NOW -> h.nowMs
                    When.HOUR -> h.nowMs - 3_600_000L
                    When.MORNING -> h.today.atTime(LocalTime.of(8, 30)).atZone(h.zone).toInstant().toEpochMilli().coerceAtMost(h.nowMs)
                    When.EVENING -> h.today.atTime(LocalTime.of(20, 0)).atZone(h.zone).toInstant().toEpochMilli().coerceAtMost(h.nowMs)
                    When.YESTERDAY -> h.today.minusDays(1).atTime(LocalTime.of(19, 0)).atZone(h.zone).toInstant().toEpochMilli()
                }
                val temp = if (whenAt == When.NOW || whenAt == When.HOUR) h.temp else null
                c.write { island.log(sp, sp.name.of(h.ru), minutes, rpe, wx, temp, at) }
                onLogged(sp.element)
            }, Modifier.fillMaxWidth(), kind = Kind.PRIMARY, enabled = s != null)
        }
    }
}

val ELEMENT_HINTS = mapOf(
    Element.AIR to R.string.hint_air,
    Element.EARTH to R.string.hint_earth,
    Element.WATER to R.string.hint_water,
    Element.WOOD to R.string.hint_wood,
    Element.FIRE to R.string.hint_fire,
)
