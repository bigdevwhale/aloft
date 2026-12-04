package app.aloft.ui.spirits

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.aloft.R
import app.aloft.container
import app.aloft.domain.Element
import app.aloft.domain.Guest
import app.aloft.domain.Mode
import app.aloft.domain.Stage
import app.aloft.domain.Tx
import app.aloft.ui.Home
import app.aloft.ui.Nav
import app.aloft.ui.Overlay
import app.aloft.ui.Words
import app.aloft.ui.components.AButton
import app.aloft.ui.components.Badge
import app.aloft.ui.components.Bar
import app.aloft.ui.components.Centered
import app.aloft.ui.components.Chip
import app.aloft.ui.components.Dialog
import app.aloft.ui.components.Eyebrow
import app.aloft.ui.components.GuestIcon
import app.aloft.ui.components.Level
import app.aloft.ui.components.Page
import app.aloft.ui.components.Panel
import app.aloft.ui.components.SpiritIcon
import app.aloft.ui.components.Stat
import app.aloft.ui.theme.C
import app.aloft.ui.theme.T

val CHARACTER = mapOf(
    Element.AIR to Tx("Never tires and always calls you out for a run. Holds the island up in the sky.", "Носится без устали и вечно зовёт на пробежку. Держит остров в небе."),
    Element.EARTH to Tx("Quiet. Every weight you lift is a stone in the island's foundations.", "Молчалив. Каждый поднятый тобой вес — камень в основании острова."),
    Element.WATER to Tx("Giggly. Without her the springs dry up and the grass turns yellow.", "Смешливая. Без неё пересыхают родники и желтеет трава."),
    Element.WOOD to Tx("Unhurried. Makes sure nothing on the island goes stiff — except the trees.", "Неторопливая. Следит, чтобы на острове ничего не одеревенело — кроме деревьев."),
    Element.FIRE to Tx("Hot-tempered. Loves the heat, but is the first to notice when it's time to cool down.", "Вспыльчивая. Любит жару, но первой замечает, когда пора остыть."),
)

/** A spirit's card: its own colour washing down from the top, the picture, its name, how strong. */
@Composable
private fun SpiritCard(h: Home, e: Element, nav: Nav, modifier: Modifier = Modifier, big: Boolean = false) {
    val ctx = LocalContext.current
    val v = h.isle.of(e)
    val sleep = h.isle.mode == Mode.CALM
    Panel(modifier, onClick = { nav.push(Overlay.Spirit(e)) }, padding = PaddingValues(0.dp)) {
        Box(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(C.elementSoft(e), C.card)))) {
            if (big) Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                SpiritIcon(e, v, 128.dp, sleep = sleep)
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(stringResource(R.string.needs_you).uppercase(), style = T.Eyebrow.copy(color = C.goldDeep))
                    Text(e.spirit.of(h.ru), style = T.Title, modifier = Modifier.padding(top = 4.dp))
                    Text(CHARACTER.getValue(e).of(h.ru), style = T.Small, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                    Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Level(v, C.element(e), Modifier.weight(1f), height = 8.dp)
                        Text(Words.stage(ctx, Stage.of(v)), style = T.Small.copy(color = C.elementInk(e), fontWeight = FontWeight.Bold), modifier = Modifier.padding(start = 10.dp))
                    }
                }
            } else Column(Modifier.padding(12.dp)) {
                Box(Modifier.fillMaxWidth()) {
                    Box(Modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.Center) { SpiritIcon(e, v, 104.dp, sleep = sleep) }
                    Box(Modifier.align(Alignment.TopEnd)) { Badge(Words.stage(ctx, Stage.of(v)), C.card, C.elementInk(e)) }
                }
                Text(e.spirit.of(h.ru), style = T.Heading, modifier = Modifier.padding(top = 8.dp))
                Text(e.word.of(h.ru), style = T.Small.copy(color = C.elementInk(e)))
                Level(v, C.element(e), Modifier.padding(top = 8.dp))
            }
        }
    }
}

/**
 * The five spirits, the one that needs you most first and large, the other four in a grid; then the
 * guests from the weather.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpiritsScreen(h: Home, nav: Nav) {
    val weakest = Element.entries.minBy { h.isle.of(it) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SpiritCard(h, weakest, nav, Modifier.fillMaxWidth(), big = true)
        for (pair in Element.entries.filter { it != weakest }.chunked(2)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (e in pair) SpiritCard(h, e, nav, Modifier.weight(1f))
            }
        }

        Row(Modifier.fillMaxWidth().padding(top = 14.dp, start = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.guests_title, h.met.size, Guest.entries.size).substringBefore(" ·"), style = T.Heading, modifier = Modifier.weight(1f))
            Text("${h.met.size}/${Guest.entries.size}", style = T.Body.copy(color = C.goldDeep, fontWeight = FontWeight.ExtraBold))
        }
        Bar(h.met.size / Guest.entries.size.toFloat(), C.gold, Modifier.padding(horizontal = 4.dp), height = 6.dp)
        Text(stringResource(R.string.guests_hint), style = T.Small, modifier = Modifier.padding(start = 4.dp))
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), maxItemsInEachRow = 3) {
            for (g in Guest.entries) {
                val met = g in h.met
                Panel(Modifier.weight(1f), fill = if (met) C.card else C.soft.copy(alpha = .5f), onClick = { nav.push(Overlay.GuestCard(g)) }, padding = PaddingValues(10.dp)) {
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(if (met) Brush.verticalGradient(listOf(C.goldSoft, C.card)) else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent)))
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) { GuestIcon(g, met, 64.dp) }
                    Text(if (met) g.title.of(h.ru) else "?", style = T.Small.copy(color = if (met) C.ink else C.faint, fontWeight = FontWeight.Bold), textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp).heightIn(min = 36.dp), maxLines = 2)
                }
            }
        }
        Box(Modifier.height(12.dp))
    }
}

/** One spirit up close: what it is, what feeds it, how it has done lately. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpiritPage(h: Home, e: Element, nav: Nav) {
    val ctx = LocalContext.current
    val c = ctx.container
    val v = h.isle.of(e)
    val month = h.g.workouts.filter { Element.of(it.element) == e && h.nowMs - it.at < 28L * 86_400_000 }
    Page(e.spirit.of(h.ru), onBack = nav.pop) {
        Panel(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
            Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(C.elementSoft(e), C.card))).padding(20.dp)) {
                Centered { SpiritIcon(e, v, 210.dp, sleep = h.isle.mode == Mode.CALM) }
                Text(CHARACTER.getValue(e).of(h.ru), style = T.Say, modifier = Modifier.padding(top = 12.dp))
                Level(v, C.element(e), Modifier.padding(top = 14.dp), height = 8.dp)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Stat(Words.stage(ctx, Stage.of(v)), stringResource(R.string.stat_stage), Modifier.weight(1f), color = C.elementInk(e))
            Stat("${month.size}", stringResource(R.string.stat_trainings), Modifier.weight(1f))
            Stat(Words.hours(month.sumOf { it.minutes }), stringResource(R.string.stat_hours), Modifier.weight(1f))
        }
        Text(stringResource(R.string.four_weeks).lowercase().replaceFirstChar { it.uppercase() } + (if (month.isEmpty()) ": " + stringResource(R.string.four_weeks_none).lowercase() else ""), style = T.Small)
        Eyebrow(stringResource(if (e.female) R.string.feeds_her else R.string.feeds_him), Modifier.padding(top = 6.dp))
        Text(ctx.getString(app.aloft.ui.isle.ELEMENT_HINTS.getValue(e)), style = T.Small)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (s in h.sports.filter { it.element == e }) Chip(s.name.of(h.ru) + if (s.own) "  ✕" else "", false, dot = C.element(e), onClick = {
                if (s.own) h.g.own.firstOrNull { it.key == s.key }?.let { o -> c.write { island.hideOwn(o) } }
            })
        }
        if (h.sports.any { it.element == e && it.own }) Text(stringResource(R.string.own_remove_hint), style = T.Small)
        Text(stringResource(R.string.stage_hint), style = T.Small, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
fun GuestDialog(h: Home, g: Guest, onClose: () -> Unit) {
    val met = g in h.met
    val visits = h.g.meetings.firstOrNull { it.guest == g.name }?.count ?: 0
    Dialog(onDismiss = onClose) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GuestIcon(g, met, 96.dp)
            Column(Modifier.padding(start = 14.dp)) {
                Text(if (met) g.title.of(h.ru) else "?", style = T.Title)
                if (met) Text(stringResource(R.string.visits_n, visits), style = T.Small)
            }
        }
        if (met) Text(g.about.of(h.ru), style = T.Body)
        Text(stringResource(R.string.guest_when, g.whenTx.of(h.ru)), style = T.Small)
        AButton(stringResource(R.string.close), onClose, Modifier.fillMaxWidth())
    }
}
