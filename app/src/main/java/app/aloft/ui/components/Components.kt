package app.aloft.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.aloft.ui.theme.C
import app.aloft.ui.theme.Radius
import app.aloft.ui.theme.T

private val CardShape = RoundedCornerShape(Radius.card)

/** A soft press: things shrink a little under the finger. */
@Composable
private fun pressScale(interaction: MutableInteractionSource, enabled: Boolean = true): Float {
    val pressed by interaction.collectIsPressedAsState()
    return animateFloatAsState(if (pressed && enabled) .97f else 1f, label = "press").value
}

/** A white card with rounded corners; tappable when [onClick] is given. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    fill: Color = C.card,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val s = pressScale(interaction, onClick != null)
    Column(
        modifier
            .scale(s)
            .clip(CardShape)
            .background(fill)
            .then(if (onClick != null) Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

/** What a spirit says, in a quiet card. */
@Composable
fun Says(text: String, modifier: Modifier = Modifier, style: TextStyle = T.Say) {
    Box(modifier.fillMaxWidth().clip(CardShape).background(C.card).padding(horizontal = 18.dp, vertical = 16.dp)) { Text(text, style = style) }
}

enum class Kind { PRIMARY, SECONDARY, DANGER }

@Composable
fun AButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, kind: Kind = Kind.PRIMARY, enabled: Boolean = true) {
    val (fill, ink) = when (kind) {
        Kind.PRIMARY -> C.accent to C.onAccent
        Kind.SECONDARY -> C.accentSoft to C.accent
        Kind.DANGER -> C.redSoft to C.red
    }
    val interaction = remember { MutableInteractionSource() }
    val s = pressScale(interaction, enabled)
    Box(
        modifier
            .scale(s)
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(Radius.button))
            .background(if (enabled) fill else C.soft)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = T.Button.copy(color = if (enabled) ink else C.faint), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A round icon-sized button, for − and +. */
@Composable
fun RoundButton(onClick: () -> Unit, enabled: Boolean = true, content: @Composable BoxScope.() -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val s = pressScale(interaction, enabled)
    Box(
        Modifier.scale(s).size(44.dp).clip(RoundedCornerShape(50)).background(if (enabled) C.accentSoft else C.soft)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center, content = content,
    )
}

/** A thin rounded bar, with an optional target band. */
@Composable
fun Bar(fraction: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 8.dp) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), label = "bar")
    Box(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(50)).background(C.soft)) {
        if (f > 0f) Box(Modifier.fillMaxWidth(f).height(height).clip(RoundedCornerShape(50)).background(color))
    }
}

@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier, color: Color = C.muted) =
    Text(text.uppercase(), style = T.Eyebrow.copy(color = color), modifier = modifier)

/** A plain title bar with a back arrow. */
@Composable
fun TopBar(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().background(C.bg).statusBarsPadding().padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(50)).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = C.ink)
        }
        Spacer(Modifier.width(4.dp))
        Text(title, style = T.Title, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        action?.invoke()
    }
}

/** A full-screen page over the tabs, with its own title bar; back closes it. */
@Composable
fun Page(title: String, onBack: () -> Unit, action: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(C.bg).clickable(remember { MutableInteractionSource() }, null) {}.imePadding()) {
        TopBar(title, onBack, action = action)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 4.dp, bottom = 16.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

/** A sheet rising from the bottom over a dim layer; tap outside or back to close. */
@Composable
fun Dialog(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    BackHandler(onBack = onDismiss)
    val enter = remember { androidx.compose.animation.core.Animatable(if (app.aloft.ui.art.Art.still) 1f else 0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) { enter.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = .85f, stiffness = 420f)) }
    Box(
        Modifier.fillMaxSize().graphicsLayer { alpha = enter.value.coerceIn(0f, 1f) }.background(C.p.scrim)
            .clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss).imePadding(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier.fillMaxWidth().widthIn(max = 560.dp)
                .graphicsLayer { translationY = (1f - enter.value) * size.height }
                .clip(RoundedCornerShape(topStart = Radius.sheet, topEnd = Radius.sheet))
                .background(C.card)
                .clickable(remember { MutableInteractionSource() }, null) {}
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp).padding(top = 10.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).padding(bottom = 6.dp).width(36.dp).height(4.dp).clip(RoundedCornerShape(50)).background(C.line))
            content()
        }
    }
}

/** A rounded text field. */
@Composable
fun Field(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier, style: TextStyle = T.Body, single: Boolean = true) {
    BasicTextField(
        value, onChange,
        modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.button)).background(C.soft),
        textStyle = style, singleLine = single, cursorBrush = SolidColor(C.accent),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        decorationBox = { inner -> Box(Modifier.padding(horizontal = 16.dp, vertical = 15.dp)) { if (value.isEmpty()) Text(hint, style = style.copy(color = C.faint)); inner() } },
    )
}

/** − value + */
@Composable
fun Stepper(text: String, onMinus: () -> Unit, onPlus: () -> Unit, canMinus: Boolean = true, canPlus: Boolean = true) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        RoundButton(onMinus, canMinus) { Icon(Icons.Rounded.Remove, null, tint = if (canMinus) C.accent else C.faint) }
        Text(text, style = T.Number, modifier = Modifier.widthIn(min = 72.dp), textAlign = TextAlign.Center)
        RoundButton(onPlus, canPlus) { Icon(Icons.Rounded.Add, null, tint = if (canPlus) C.accent else C.faint) }
    }
}

/** A small coloured pill, like «air». */
@Composable
fun Badge(text: String, color: Color, ink: Color = C.ink) {
    Text(text, style = T.Small.copy(color = ink), modifier = Modifier.clip(RoundedCornerShape(50)).background(color).padding(horizontal = 10.dp, vertical = 3.dp))
}

/** A choice chip, filled when on. */
@Composable
fun Chip(text: String, on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, dot: Color? = null) {
    val bg by animateColorAsState(if (on) C.accent else C.card, label = "chip")
    val ink = if (on) C.onAccent else C.ink
    Row(
        modifier.defaultMinSize(minHeight = 40.dp).clip(RoundedCornerShape(Radius.chip)).background(bg)
            .then(if (on) Modifier else Modifier.border(1.dp, C.line, RoundedCornerShape(Radius.chip)))
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dot != null) Box(Modifier.padding(end = 7.dp).size(8.dp).clip(RoundedCornerShape(50)).background(if (on) C.onAccent else dot))
        Text(text, style = T.Body.copy(color = ink, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), maxLines = 1)
    }
}

@Composable
fun Gap(h: Dp = 8.dp) = Spacer(Modifier.height(h))

/** A box filling the width, its contents centred. */
@Composable
fun Centered(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) =
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center, content = content)

/** A small round dot of colour. */
@Composable
fun Dot(color: Color, size: Dp = 10.dp, modifier: Modifier = Modifier) =
    Box(modifier.size(size).clip(RoundedCornerShape(50)).background(color))

/** A row of numbers 1..[n] to pick one from, as how hard a training felt; the scale warms from cool to hot. */
@Composable
fun Scale(value: Int, n: Int = 10, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (i in 1..n) {
            val on = i == value
            val heat = heat(i, n)
            val bg by animateColorAsState(if (on) heat else if (i < value) heat.copy(alpha = .22f) else C.card, label = "scale")
            Box(
                Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(10.dp)).background(bg)
                    .then(if (on || i < value) Modifier else Modifier.border(1.dp, C.line, RoundedCornerShape(10.dp)))
                    .clickable { onPick(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text("$i", style = T.Body.copy(color = if (on) Color.White else C.ink, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
            }
        }
    }
}

/** How hard, as a colour: cool blue for an easy walk, hot coral for an all-out effort. */
fun heat(i: Int, n: Int = 10): Color = androidx.compose.ui.graphics.lerp(Color(0xFF7FB2F0), Color(0xFFF07A5A), ((i - 1f) / (n - 1)).coerceIn(0f, 1f))

/** A number with what it counts under it. */
@Composable
fun Stat(value: String, label: String, modifier: Modifier = Modifier, color: Color = C.ink) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(C.soft.copy(alpha = if (C.dark) .7f else .55f)).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Text(value, style = T.Number.copy(color = color), maxLines = 1)
        Text(label, style = T.Small, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A small effort pill, coloured by how hard. */
@Composable
fun Effort(rpe: Int, modifier: Modifier = Modifier) {
    val c = heat(rpe)
    Text("$rpe", style = T.Small.copy(color = if (C.dark) c else androidx.compose.ui.graphics.lerp(c, Color.Black, .35f), fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold),
        textAlign = TextAlign.Center,
        modifier = modifier.clip(RoundedCornerShape(50)).background(c.copy(alpha = .2f)).widthIn(min = 30.dp).padding(horizontal = 8.dp, vertical = 3.dp))
}
