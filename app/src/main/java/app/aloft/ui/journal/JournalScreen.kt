package app.aloft.ui.journal

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.aloft.R
import app.aloft.container
import app.aloft.data.Island
import app.aloft.domain.Element
import app.aloft.domain.Guest
import app.aloft.ui.Home
import app.aloft.ui.Nav
import app.aloft.ui.Overlay
import app.aloft.ui.Talk
import app.aloft.ui.Words
import app.aloft.ui.art.CampfireView
import app.aloft.ui.components.AButton
import app.aloft.ui.components.Centered
import app.aloft.ui.components.Dialog
import app.aloft.ui.components.Effort
import app.aloft.ui.components.Eyebrow
import app.aloft.ui.components.GuestIcon
import app.aloft.ui.components.Kind
import app.aloft.ui.components.Panel
import app.aloft.ui.components.Scale
import app.aloft.ui.components.SpiritIcon
import app.aloft.ui.components.Stat
import app.aloft.ui.components.Stepper
import app.aloft.ui.theme.C
import app.aloft.ui.theme.T

/** The council by the fire, the week at a glance, and every training, day by day. */
@Composable
fun JournalScreen(h: Home, nav: Nav) {
    val ctx = LocalContext.current
    var shown by remember { mutableIntStateOf(30) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // The fire, with the council's title laid over the night, and what they said under it.
        Panel(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
            Box {
                CampfireView(h.isle.level, Modifier.fillMaxWidth())
                Column(Modifier.align(Alignment.TopStart).padding(horizontal = 18.dp, vertical = 14.dp)) {
                    Text(stringResource(R.string.council), style = T.Title.copy(color = Color(0xFFFFF6E6)))
                    Text(stringResource(R.string.council_sub), style = T.Small.copy(color = Color(0xFFFFF6E6).copy(alpha = .75f)))
                }
            }
            Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                remember(h) { Talk.council(h) }.forEachIndexed { i, p -> Text(p, style = if (i == 0) T.Say else T.Body) }
            }
        }

        // The week: three numbers and a little chart, a column a day, stacked in the spirits' colours.
        Panel(Modifier.fillMaxWidth()) {
            Eyebrow(stringResource(R.string.this_week))
            val days = (0..6).map { h.monday.plusDays(it.toLong()) }
            val byDay = days.map { d -> h.g.workouts.filter { Island.day(it.at, h.zone) == d } }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat("${h.week.size}", stringResource(R.string.stat_trainings), Modifier.weight(1f))
                Stat(Words.hours(h.week.sumOf { it.minutes }), stringResource(R.string.stat_hours), Modifier.weight(1f))
                Stat("${byDay.count { it.isNotEmpty() }}/7", stringResource(R.string.stat_days), Modifier.weight(1f))
            }
            val top = byDay.maxOf { ws -> ws.sumOf { it.minutes * it.rpe } }.coerceAtLeast(300)
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                days.forEachIndexed { k, d ->
                    val ws = byDay[k]
                    val calm = h.g.calms.any { it.day == d.toEpochDay() }
                    val today = d == h.today
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        BoxWithConstraints(
                            Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(10.dp))
                                .background(if (calm) C.calm else if (today) C.accentSoft else C.soft.copy(alpha = .5f)),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            val full = maxHeight
                            Column(Modifier.fillMaxWidth()) {
                                for (w in ws.sortedBy { it.at }.reversed()) {
                                    val f = w.minutes * w.rpe / top.toFloat()
                                    Box(Modifier.fillMaxWidth().height(full * f.coerceAtMost(1f)).background(C.element(Element.of(w.element))))
                                }
                            }
                            if (calm && ws.isEmpty()) Text("☾", style = T.Body.copy(color = C.muted), modifier = Modifier.align(Alignment.Center))
                        }
                        Text(Words.weekday(ctx, d), style = T.Small.copy(color = if (today) C.accent else C.muted, fontWeight = if (today) FontWeight.ExtraBold else FontWeight.SemiBold),
                            modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        }

        // Every training, a card a day.
        Eyebrow(stringResource(R.string.all_trainings), Modifier.padding(top = 8.dp, start = 4.dp))
        if (h.g.workouts.isEmpty()) Text(stringResource(R.string.no_trainings), style = T.Body.copy(color = C.muted))
        for ((d, ws) in h.g.workouts.take(shown).groupBy { Island.day(it.at, h.zone) }) {
            Row(Modifier.padding(start = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(Words.day(ctx, d, h.today), style = T.Small.copy(color = C.ink, fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                Text(Words.minutes(ctx, ws.sumOf { it.minutes }), style = T.Small)
            }
            Panel(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
                ws.forEachIndexed { i, w ->
                    val el = Element.of(w.element)
                    if (i > 0) Box(Modifier.padding(start = 72.dp).fillMaxWidth().height(1.dp).background(C.line.copy(alpha = .6f)))
                    Row(Modifier.fillMaxWidth().clickable { nav.push(Overlay.Workout(w.id)) }.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(Brush.verticalGradient(listOf(C.elementSoft(el), C.card))), contentAlignment = Alignment.Center) {
                            SpiritIcon(el, h.isle.of(el).coerceAtLeast(.4), 42.dp)
                        }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(h.sport(w).name.of(h.ru).ifEmpty { w.name }, style = T.Body.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                            Text("${Words.time(w.at)} · ${Words.minutes(ctx, w.minutes)} · ${el.spirit.of(h.ru)}", style = T.Small, maxLines = 1)
                        }
                        Guest.of(w.guest)?.let { GuestIcon(it, true, 30.dp) }
                        Effort(w.rpe, Modifier.padding(start = 8.dp))
                    }
                }
            }
        }
        if (h.g.workouts.size > shown) AButton(stringResource(R.string.more), { shown += 30 }, Modifier.fillMaxWidth(), kind = Kind.SECONDARY)
        Box(Modifier.height(12.dp))
    }
}

/** One training: change how long or how hard, or take it out of the log. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutDialog(h: Home, id: Long, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val c = ctx.container
    val w = h.g.workouts.firstOrNull { it.id == id } ?: return onClose()
    var minutes by remember { mutableIntStateOf(w.minutes) }
    var rpe by remember { mutableIntStateOf(w.rpe) }
    var sure by remember { mutableStateOf(false) }
    Dialog(onDismiss = onClose) {
        Text(h.sport(w).name.of(h.ru), style = T.Title)
        Text("${Words.day(ctx, Island.day(w.at, h.zone), h.today)}, ${Words.time(w.at)} · ${h.sport(w).element.spirit.of(h.ru)}", style = T.Small)
        Guest.of(w.guest)?.let { Text(stringResource(R.string.guest_came, it.title.of(h.ru)), style = T.Small.copy(color = C.goldDeep, fontWeight = FontWeight.SemiBold)) }
        Centered(Modifier.padding(vertical = 4.dp)) { Stepper(Words.minutes(ctx, minutes), { minutes = (minutes - 5).coerceAtLeast(5) }, { minutes = (minutes + 5).coerceAtMost(600) }, minutes > 5, minutes < 600) }
        Scale(rpe) { rpe = it }
        Text(Words.rpe(ctx, rpe), style = T.Small)
        AButton(stringResource(R.string.save), {
            c.write { island.update(w.copy(minutes = minutes, rpe = rpe)); island.settle() }
            onClose()
        }, Modifier.fillMaxWidth(), enabled = minutes != w.minutes || rpe != w.rpe)
        AButton(stringResource(if (sure) R.string.delete_sure else R.string.delete), {
            if (!sure) sure = true else { c.write { island.delete(w) }; onClose() }
        }, Modifier.fillMaxWidth(), kind = Kind.DANGER)
    }
}
