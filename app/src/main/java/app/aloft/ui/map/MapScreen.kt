package app.aloft.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.aloft.R
import app.aloft.domain.Journey
import app.aloft.ui.Home
import app.aloft.ui.Nav
import app.aloft.ui.Overlay
import app.aloft.ui.Talk
import app.aloft.ui.Words
import app.aloft.ui.art.ChartView
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import app.aloft.ui.components.Bar
import app.aloft.ui.components.Dialog
import app.aloft.ui.components.Eyebrow
import app.aloft.ui.components.Panel
import app.aloft.ui.components.AButton
import app.aloft.ui.theme.C
import app.aloft.ui.theme.T

/** The season's route on a sky chart, and every stop on it. */
@Composable
fun MapScreen(h: Home, nav: Nav) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Panel(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
            ChartView(h.route, h.dist, Modifier.fillMaxWidth())
            Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                Eyebrow(stringResource(R.string.season_n, h.season + 1))
                val last = h.route.last()
                Text(stringResource(R.string.route_to, last.to.of(h.ru)), style = T.Title, modifier = Modifier.padding(top = 2.dp))
                Bar((h.dist.toFloat() / last.at).coerceIn(0f, 1f), C.accent, Modifier.padding(vertical = 10.dp))
                Text(stringResource(R.string.route_done, Talk.versts(h.dist, h.ru), Talk.versts(last.at, h.ru)), style = T.Small)
                h.next?.let { Text(stringResource(R.string.route_next, it.to.of(h.ru), Talk.versts(it.at - h.dist, h.ru)), style = T.Body.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.padding(top = 6.dp)) }
                Text(stringResource(R.string.route_hint), style = T.Small, modifier = Modifier.padding(top = 6.dp))
            }
        }
        h.route.forEachIndexed { i, st ->
            val reached = st.at <= h.dist
            val arrival = h.g.arrivals.firstOrNull { it.season == h.season && it.stop == i }
            Panel(Modifier.fillMaxWidth(), onClick = if (reached) ({ nav.push(Overlay.Letter(h.season, i)) }) else null, padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(32.dp).clip(RoundedCornerShape(50)).background(if (reached) C.accent else C.soft), contentAlignment = Alignment.Center) {
                        Text("$i", style = T.Small.copy(color = if (reached) C.onAccent else C.muted, fontWeight = FontWeight.Bold))
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(st.name.of(h.ru), style = T.Body.copy(color = if (reached) C.ink else C.muted, fontWeight = FontWeight.SemiBold))
                        Text(
                            when {
                                arrival != null -> stringResource(R.string.stop_reached, Words.day(ctx, app.aloft.data.Island.day(arrival.at), h.today))
                                reached -> stringResource(R.string.stop_start)
                                else -> Talk.versts(st.at, h.ru)
                            },
                            style = T.Small,
                        )
                    }
                    if (reached) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = C.faint)
                    else Icon(Icons.Rounded.Lock, null, tint = C.line, modifier = Modifier.size(18.dp))
                }
            }
        }
        if (h.season > 0) Text(stringResource(R.string.seasons_past, h.season), style = T.Small, modifier = Modifier.padding(bottom = 12.dp, start = 4.dp))
    }
}

/** A stop's letter, read again. */
@Composable
fun LetterDialog(h: Home, season: Int, stop: Int, onClose: () -> Unit) {
    val st = Journey.route(season).getOrNull(stop) ?: return onClose()
    Dialog(onDismiss = onClose) {
        Text(st.name.of(h.ru), style = T.Title)
        Text(st.letter.of(h.ru), style = T.Body)
        if (st.gift.en.isNotEmpty()) Text(stringResource(R.string.gift, st.gift.of(h.ru)), style = T.Body.copy(color = C.goldDeep, fontWeight = FontWeight.SemiBold))
        AButton(stringResource(R.string.close), onClose, Modifier.fillMaxWidth())
    }
}
