package app.aloft.ui.isle

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.aloft.R
import app.aloft.container
import app.aloft.data.Arrival
import app.aloft.data.Meeting
import app.aloft.data.Thanks
import app.aloft.domain.Element
import app.aloft.domain.Guest
import app.aloft.domain.Journey
import app.aloft.domain.Mode
import app.aloft.domain.Requests
import app.aloft.domain.Stage
import app.aloft.ui.Home
import app.aloft.ui.Line
import app.aloft.ui.Nav
import app.aloft.ui.Orb
import app.aloft.ui.Overlay
import app.aloft.ui.Talk
import app.aloft.ui.Words
import app.aloft.ui.components.Dialog
import app.aloft.ui.components.AButton
import app.aloft.ui.components.Badge
import app.aloft.ui.components.Dot
import app.aloft.ui.components.Level
import app.aloft.ui.art.IslandView
import app.aloft.ui.art.skyTop
import app.aloft.ui.theme.Radius
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import app.aloft.ui.components.Eyebrow
import app.aloft.ui.components.GuestIcon
import app.aloft.ui.components.Kind
import app.aloft.ui.components.Panel
import app.aloft.ui.components.SpiritIcon
import app.aloft.ui.theme.C
import app.aloft.ui.theme.T
import kotlinx.coroutines.delay

@Composable
fun IsleScreen(h: Home, nav: Nav, orb: Orb?) {
    val ctx = LocalContext.current
    val c = ctx.container
    val lines = remember(h) { Talk.lines(h) }
    var i by remember(h) { mutableIntStateOf(0) }
    var said by remember { mutableStateOf<Line?>(null) }
    LaunchedEffect(orb) {
        if (orb == null) return@LaunchedEffect
        delay(2600)
        said = Talk.caught(orb.e, h.ru, orb.id)
        delay(6000)
        said = null
    }
    val line = said ?: lines.getOrNull(i % lines.size.coerceAtLeast(1))
    // Everything fits on one screen: the island takes whatever height is left.
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).padding(top = 4.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(Radius.sheet)).background(skyTop(h.look.time))) {
            IslandView(
                if (orb != null) h.look.copy(orb = orb.e, orbId = orb.id) else h.look, Modifier.fillMaxSize(),
                onSpirit = { nav.push(Overlay.Spirit(it)) }, onTap = { said = null; i++ },
            )
            if (line != null) Row(
                Modifier.align(Alignment.BottomCenter).padding(10.dp).fillMaxWidth().clip(RoundedCornerShape(Radius.card))
                    .background(C.card.copy(alpha = .94f)).clickable { said = null; i++ }.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Dot(line.color, 8.dp, Modifier.padding(top = 6.dp))
                Column(Modifier.padding(start = 10.dp).heightIn(min = 44.dp)) {
                    Text(line.who, style = T.Small.copy(color = line.color, fontWeight = FontWeight.Bold), maxLines = 1)
                    Text(line.text, style = T.Body, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (e in Element.entries) {
                val v = h.isle.of(e)
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(C.card).clickable { nav.push(Overlay.Spirit(e)) }.padding(top = 6.dp, bottom = 8.dp, start = 8.dp, end = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    SpiritIcon(e, v, 40.dp, sleep = h.isle.mode == Mode.CALM)
                    Text(e.word.of(h.ru), style = T.Small.copy(color = C.ink, fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Level(v, C.element(e), Modifier.padding(top = 4.dp), height = 4.dp)
                }
            }
        }
        val done = h.requests.count { it.done }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).heightIn(min = 52.dp).clip(RoundedCornerShape(16.dp)).background(C.card).clickable { nav.push(Overlay.Requests) }.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (a in h.requests) Dot(if (a.done) C.gold else C.soft, 10.dp, Modifier.padding(end = 5.dp))
                Text(stringResource(R.string.requests_strip, done, h.requests.size), style = T.Body.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f).padding(start = 4.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = C.faint)
            }
            AButton(stringResource(when { h.isle.mode == Mode.ANCHOR -> R.string.anchored; h.calmToday -> R.string.calm_today; else -> R.string.calm_on }), { nav.push(Overlay.Rest) }, kind = Kind.SECONDARY)
        }
    }
}

@Composable
fun RequestsDialog(h: Home, onClose: () -> Unit) {
    Dialog(onDismiss = onClose) {
        Text(stringResource(R.string.requests_title), style = T.Title)
        for (a in h.requests) {
            val who = a.req.who
            Panel(Modifier.fillMaxWidth(), fill = if (a.done) C.goldSoft else C.bg) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Dot(who.element?.let { C.element(it) } ?: C.faint)
                    Text(who.title.of(h.ru), style = T.Small.copy(color = C.ink, fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f).padding(start = 8.dp))
                    if (a.done) Badge(stringResource(R.string.req_done), C.gold) else Text("${a.have.coerceAtMost(a.req.goal)}/${a.req.goal}", style = T.Small.copy(color = C.ink, fontWeight = FontWeight.Bold))
                }
                Text(if (a.done) a.req.thanks.of(h.ru) else a.req.text.of(h.ru), style = T.Body)
            }
        }
        Text(stringResource(R.string.requests_hint), style = T.Small)
        AButton(stringResource(R.string.close), onClose, Modifier.fillMaxWidth(), kind = Kind.SECONDARY)
    }
}

@Composable
fun RestDialog(h: Home, onClose: () -> Unit) {
    val c = LocalContext.current.container
    Dialog(onDismiss = onClose) {
        val anchored = h.isle.mode == Mode.ANCHOR
        Text(stringResource(R.string.rest_title), style = T.Title)
        Text(stringResource(R.string.rest_hint), style = T.Body)
        AButton(stringResource(if (h.calmToday) R.string.calm_off else R.string.calm_set), { c.write { island.calm(h.today, !h.calmToday) }; onClose() }, Modifier.fillMaxWidth())
        AButton(stringResource(if (anchored) R.string.anchor_up else R.string.anchor_down), { c.write { island.anchor(!anchored) }; onClose() }, Modifier.fillMaxWidth(), kind = Kind.SECONDARY)
    }
}

/** Arrivals, new guests and thanks are told one at a time, as they happen. */
@Composable
fun Unread(h: Home, u: Any) {
    val c = LocalContext.current.container
    when (u) {
        is Arrival -> {
            val st = Journey.route(u.season).getOrNull(u.stop) ?: return
            Dialog(onDismiss = { c.write { island.read(u) } }) {
                Eyebrow(stringResource(R.string.arrived))
                Text(st.name.of(h.ru), style = T.Title)
                Text(st.letter.of(h.ru), style = T.Body)
                if (st.gift.en.isNotEmpty()) Text(stringResource(R.string.gift, st.gift.of(h.ru)), style = T.Body.copy(color = C.goldDeep, fontWeight = FontWeight.SemiBold))
                AButton(stringResource(R.string.onward), { c.write { island.read(u) } }, Modifier.fillMaxWidth())
            }
        }
        is Meeting -> {
            val g = Guest.of(u.guest) ?: return
            Dialog(onDismiss = { c.write { island.read(u) } }) {
                Eyebrow(stringResource(R.string.new_guest))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GuestIcon(g, true, 88.dp)
                    Text(g.title.of(h.ru), style = T.Title, modifier = Modifier.padding(start = 14.dp))
                }
                Text(g.about.of(h.ru), style = T.Body)
                Text(stringResource(R.string.guest_when, g.whenTx.of(h.ru)), style = T.Small)
                AButton(stringResource(R.string.welcome), { c.write { island.read(u) } }, Modifier.fillMaxWidth())
            }
        }
        is Thanks -> {
            val r = Requests.byId(u.req) ?: run { c.write { island.read(u) }; return }
            val n = h.g.thanks.count { it.at <= u.at }
            val gift = Journey.thanksDecor.firstOrNull { it.first == n }?.second?.let { Journey.thanksGift[it] }
            Dialog(onDismiss = { c.write { island.read(u) } }) {
                Eyebrow(r.who.title.of(h.ru))
                Text(r.thanks.of(h.ru), style = T.Say)
                if (gift != null) Text(stringResource(R.string.gift, gift.of(h.ru)), style = T.Body.copy(color = C.goldDeep, fontWeight = FontWeight.SemiBold))
                AButton(stringResource(R.string.ok), { c.write { island.read(u) } }, Modifier.fillMaxWidth())
            }
        }
    }
}
