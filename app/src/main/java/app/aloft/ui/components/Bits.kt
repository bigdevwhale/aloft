package app.aloft.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.aloft.domain.Element
import app.aloft.domain.Guest
import app.aloft.ui.art.GuestArt
import app.aloft.ui.art.SpiritArt

/** A spirit breathing in place, [size] square. */
@Composable
fun SpiritIcon(e: Element, level: Double, size: Dp, sleep: Boolean = false, modifier: Modifier = Modifier) =
    SpiritArt(e, level, size, sleep, modifier)

/** A guest, or its pale shape if never met. */
@Composable
fun GuestIcon(g: Guest, met: Boolean, size: Dp, modifier: Modifier = Modifier) = GuestArt(g, met, size, modifier)

/** How strong a spirit is, as a thin bar in its colour. */
@Composable
fun Level(v: Double, color: Color, modifier: Modifier = Modifier, height: Dp = 6.dp) = Bar(v.toFloat(), color, modifier, height)
