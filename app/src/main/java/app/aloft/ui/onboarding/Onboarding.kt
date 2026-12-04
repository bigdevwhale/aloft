package app.aloft.ui.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.aloft.R
import app.aloft.container
import app.aloft.domain.Element
import app.aloft.domain.Mode
import app.aloft.ru
import app.aloft.ui.art.IslandView
import app.aloft.ui.art.IsleLook
import app.aloft.ui.theme.Radius
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import app.aloft.ui.art.TimeOfDay
import app.aloft.ui.components.Kind
import app.aloft.ui.components.Panel
import app.aloft.ui.components.AButton
import app.aloft.ui.components.SpiritIcon
import app.aloft.ui.isle.ELEMENT_HINTS
import app.aloft.ui.settings.PlacePicker
import app.aloft.ui.theme.C
import app.aloft.ui.theme.T

/** Three pages: what this is, the five spirits, the town for the weather. */
@Composable
fun Onboarding() {
    val ctx = LocalContext.current
    val c = ctx.container
    var page by rememberSaveable { mutableIntStateOf(0) }
    var town by rememberSaveable { mutableStateOf<String?>(null) }
    val notify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val look = remember { IsleLook(Element.entries.associateWith { .5 }, Mode.DAY, emptySet(), emptySet(), .55, TimeOfDay.DAY) }
    Column(Modifier.fillMaxSize().background(C.bg).statusBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.app_title), style = T.Title, modifier = Modifier.weight(1f))
            for (k in 0..2) Box(Modifier.padding(start = 6.dp).height(6.dp).width(if (k == page) 22.dp else 6.dp).clip(RoundedCornerShape(50)).background(if (k == page) C.accent else C.line))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (page) {
                0 -> {
                    Box(Modifier.fillMaxWidth().aspectRatio(.9f).clip(RoundedCornerShape(Radius.sheet))) { IslandView(look, Modifier.fillMaxSize()) }
                    Text(stringResource(R.string.ob_1), style = T.Title, modifier = Modifier.padding(top = 6.dp, start = 4.dp, end = 4.dp))
                    Text(stringResource(R.string.ob_1b), style = T.Body.copy(color = C.muted), modifier = Modifier.padding(horizontal = 4.dp))
                }
                1 -> {
                    Text(stringResource(R.string.ob_2), style = T.Title, modifier = Modifier.padding(horizontal = 4.dp))
                    for (e in Element.entries) Panel(Modifier.fillMaxWidth(), padding = PaddingValues(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)).background(C.elementSoft(e)), contentAlignment = Alignment.Center) { SpiritIcon(e, .5, 56.dp) }
                            Column(Modifier.padding(start = 14.dp)) {
                                Text(e.spirit.of(ctx.ru), style = T.Heading)
                                Text(ctx.getString(ELEMENT_HINTS.getValue(e)), style = T.Small)
                            }
                        }
                    }
                    Text(stringResource(R.string.ob_2b), style = T.Body.copy(color = C.muted), modifier = Modifier.padding(horizontal = 4.dp))
                }
                else -> {
                    Text(stringResource(R.string.ob_3), style = T.Title, modifier = Modifier.padding(horizontal = 4.dp))
                    Text(stringResource(R.string.ob_3b), style = T.Body.copy(color = C.muted), modifier = Modifier.padding(horizontal = 4.dp))
                    if (town != null) Text(stringResource(R.string.place_now, town!!), style = T.Body.copy(color = C.accent, fontWeight = FontWeight.Bold), modifier = Modifier.padding(horizontal = 4.dp))
                    PlacePicker(ctx.ru) { p -> town = p.name; c.write { settings.update { it.copy(place = p, wxAt = 0) }; refreshWeather(force = true) } }
                }
            }
        }
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (page > 0) AButton(stringResource(R.string.back), { page-- }, Modifier.weight(1f), kind = Kind.SECONDARY)
            AButton(stringResource(when { page == 2 && town == null -> R.string.skip_start; page == 2 -> R.string.ob_start; else -> R.string.next }), {
                if (page < 2) page++ else {
                    if (Build.VERSION.SDK_INT >= 33) runCatching { notify.launch(Manifest.permission.POST_NOTIFICATIONS) }
                    c.write { settings.update { it.copy(onboarded = true, seasonStart = System.currentTimeMillis()) } }
                }
            }, Modifier.weight(if (page > 0) 1.6f else 1f))
        }
    }
}
