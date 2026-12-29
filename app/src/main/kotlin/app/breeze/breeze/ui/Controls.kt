package app.breeze.breeze.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import app.breeze.breeze.Mode
import app.breeze.breeze.PendingTimer
import app.breeze.breeze.R

private val green = Color(0xFF4CAF50)
private val orange = Color(0xFFFF7043)

fun Mode.icon(): ImageVector = when (this) {
    Mode.COOL -> Icons.Rounded.AcUnit
    Mode.DRY -> Icons.Rounded.WaterDrop
    Mode.HEAT -> Icons.Rounded.LocalFireDepartment
    Mode.FAN_ONLY -> Icons.Rounded.Air
    else -> Icons.Rounded.AutoMode
}

@Composable
fun Mode.text() = when (this) {
    Mode.COOL -> stringResource(R.string.mode_cool)
    Mode.DRY -> stringResource(R.string.mode_dry)
    Mode.HEAT -> stringResource(R.string.mode_heat)
    Mode.FAN_ONLY -> stringResource(R.string.mode_fan)
    Mode.AUTO -> stringResource(R.string.mode_auto)
    Mode.UNKNOWN -> "?"
}

/** The one with a consequence across the room. */
@Composable
fun Power(on: Boolean, whose: String, enabled: Boolean, onChange: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHaptics.current
    val under = scheme.surfaceContainerHigh
    val ground by animateColorAsState(if (on) green.copy(alpha = .28f).compositeOver(under) else under, give(), label = "power")
    val edge by animateColorAsState(if (on) green else scheme.outlineVariant, give(), label = "edge")
    val at by animateDpAsState(if (on) 28.dp else 0.dp, give(), label = "thumb")
    val name = stringResource(R.string.label_power)
    Box(Modifier.size(66.dp, 48.dp).clip(CircleShape).toggleable(on, enabled = enabled, role = Role.Switch) { haptics.toggle(); onChange(it) }.semantics { contentDescription = if (whose.isEmpty()) name else "$name, $whose" }, Alignment.Center) {
        Box(Modifier.size(66.dp, 40.dp).alpha(if (enabled) 1f else .45f).background(ground, CircleShape).border(1.5.dp, edge, CircleShape), Alignment.CenterStart) {
            Box(Modifier.padding(5.dp).offset(x = at.coerceIn(-1.dp, 29.dp)).size(30.dp).background(if (on) green else scheme.onSurfaceVariant.copy(alpha = .55f), CircleShape), Alignment.Center) {
                Icon(Icons.Rounded.PowerSettingsNew, null, Modifier.size(19.dp), if (on) Color.White else scheme.surface)
            }
        }
    }
}

/** Down, along, up. `onChange` with every half degree, `onDone` when the finger leaves it. */
@Composable
fun Temperature(t: Double, tone: Color, enabled: Boolean, onChange: (Double) -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = LocalHaptics.current
    fun set(to: Double) { val s = snapHalf(to); if (s != t) { haptics.tick(); onChange(s) } }
    Row(modifier, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Step(Icons.Rounded.Remove, stringResource(R.string.temp_lower), tone, enabled && t > 16, { set(t - .5) }, onDone)
        Thick(t.toFloat(), 16f..30f, 27, tone, stringResource(R.string.temp_target), degrees(t), { set(it.toDouble()) }, onDone, Modifier.weight(1f), enabled)
        Step(Icons.Rounded.Add, stringResource(R.string.temp_raise), tone, enabled && t < 30, { set(t + .5) }, onDone)
    }
}

@Composable
fun Modes(all: List<Mode>, mode: Mode, tone: Color, enabled: Boolean, onPick: (Mode) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHaptics.current
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = 72.dp).clip(RoundedCornerShape(28.dp)).background(scheme.surfaceContainerHigh).padding(5.dp).selectableGroup(), Arrangement.spacedBy(3.dp)) {
        for (m in all) {
            val now = m == mode
            val wide by animateFloatAsState(if (now) 1.22f else 1f, give(), label = "wide")
            val ground by animateColorAsState(if (now) tone.copy(alpha = .30f).compositeOver(scheme.surfaceContainerHigh) else Color.Transparent, give(), label = "mode")
            val ink = if (now) tone.readable(tone.copy(alpha = .30f).compositeOver(scheme.surfaceContainerHigh)) else scheme.onSurfaceVariant
            Column(Modifier.weight(wide).fillMaxHeight().clip(RoundedCornerShape(23.dp)).background(ground).alpha(if (enabled) 1f else .45f)
                .selectable(now, enabled = enabled, role = Role.RadioButton) { haptics.select(); onPick(m) }.padding(vertical = 10.dp),
                Arrangement.spacedBy(4.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                Icon(m.icon(), null, Modifier.size(25.dp), ink)
                Fitting(m.text(), ink, MaterialTheme.typography.labelMedium.copy(fontWeight = if (now) FontWeight.Bold else FontWeight.Medium), Modifier.padding(horizontal = 2.dp))
            }
        }
    }
}

private val fans = listOf(20, 40, 60, 80, 100)

@Composable
fun fanText(speed: Int) = when (speed) {
    20 -> stringResource(R.string.fan_speed_silent)
    40 -> stringResource(R.string.fan_speed_low)
    60 -> stringResource(R.string.fan_speed_medium)
    80 -> stringResource(R.string.fan_speed_high)
    100 -> stringResource(R.string.fan_speed_max)
    102 -> stringResource(R.string.fan_speed_auto)
    else -> "$speed %"
}

@Composable
fun Fan(speed: Int, tone: Color, enabled: Boolean, onPick: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHaptics.current
    var held by remember { mutableStateOf<Int?>(null) }
    val auto = speed > 100 && held == null
    // Between two steps, the nearer one.
    val at = held ?: if (speed > 100) 2 else (Math.round(speed / 20f) - 1).coerceIn(0, 4)
    val word = if (auto) stringResource(R.string.fan_slider_auto) else fanText(fans[at])
    val name = stringResource(R.string.label_fan)
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Air, null, Modifier.size(22.dp), scheme.onSurfaceVariant)
            Text(name, Modifier.padding(start = 8.dp), scheme.onSurface, style = MaterialTheme.typography.titleSmall)
            // What it is at, in a word: a slider alone does not say.
            Text(if (auto) "" else fanText(fans[at]), Modifier.weight(1f).padding(horizontal = 10.dp), scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            Tile(auto, tone, enabled, { haptics.select(); onPick(102) }, Modifier.height(48.dp).semantics { contentDescription = name }, Corners(24.dp, on = 24.dp)) { ink ->
                Row(Modifier.padding(horizontal = 16.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoMode, null, Modifier.size(18.dp), ink)
                    Text(stringResource(R.string.fan_auto_pill), color = ink, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Thick(at.toFloat(), 0f..4f, 3, if (auto) scheme.onSurfaceVariant.copy(alpha = .5f).compositeOver(scheme.surface) else tone, stringResource(R.string.fan_slider_label), word,
            { val i = Math.round(it); if (i != at || auto) { haptics.tick(); held = i } },
            { held?.let { onPick(fans[it]) }; held = null }, Modifier.fillMaxWidth(), enabled, ticks = true)
    }
}

@Composable
fun Flaps(vertical: Boolean, horizontal: Boolean, hasVertical: Boolean, hasHorizontal: Boolean, tone: Color, enabled: Boolean, onPick: (Boolean, Boolean) -> Unit) {
    val haptics = LocalHaptics.current
    if (!hasVertical && !hasHorizontal) return
    val both = hasVertical && hasHorizontal
    @Composable
    fun flap(icon: ImageVector, text: String, on: Boolean, corners: Corners, modifier: Modifier, set: (Boolean) -> Unit) = Tile(on, tone, enabled, { haptics.select(); set(it) }, modifier, corners) { ink ->
        Row(Modifier.padding(horizontal = 12.dp), Arrangement.spacedBy(9.dp), Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(25.dp), ink)
            Text(text, color = ink, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, maxLines = 2)
        }
    }
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = 62.dp), Arrangement.spacedBy(4.dp)) {
        val each = Modifier.weight(1f).fillMaxHeight().heightIn(min = 62.dp)
        if (hasVertical) flap(Icons.Rounded.SwapVert, stringResource(R.string.label_vertical_flap), vertical, if (both) Corners(31.dp, 12.dp, 31.dp) else Corners(31.dp, on = 31.dp), each) { onPick(it, horizontal) }
        if (hasHorizontal) flap(Icons.Rounded.SwapHoriz, stringResource(R.string.label_horizontal_flap), horizontal, if (both) Corners(12.dp, 31.dp, 31.dp) else Corners(31.dp, on = 31.dp), each) { onPick(vertical, it) }
    }
}

@Composable
fun Extras(eco: Boolean, turbo: Boolean, hasEco: Boolean, hasTurbo: Boolean, enabled: Boolean, onEco: (Boolean) -> Unit, onTurbo: (Boolean) -> Unit) {
    val haptics = LocalHaptics.current
    @Composable
    fun extra(icon: ImageVector, text: String, on: Boolean, tone: Color, modifier: Modifier, set: (Boolean) -> Unit) = Tile(on, tone, enabled, { haptics.select(); set(it) }, modifier) { ink ->
        BoxWithConstraints {
            // Where it is narrow, the word is what has to stay.
            val narrow = maxWidth < 165.dp * LocalDensity.current.fontScale
            Row(Modifier.fillMaxWidth().padding(horizontal = if (narrow) 13.dp else 16.dp), Arrangement.spacedBy(if (narrow) 8.dp else 12.dp), Alignment.CenterVertically) {
                Box(if (narrow) Modifier else Modifier.size(38.dp).background(ink.copy(alpha = .15f), CircleShape), Alignment.Center) { Icon(icon, null, Modifier.size(22.dp), ink) }
                Fitting(text, ink, MaterialTheme.typography.titleSmall, Modifier.weight(1f))
                Knob(on, ink)
            }
        }
    }
    if (!hasEco && !hasTurbo) return
    Row(Modifier.fillMaxWidth().height(70.dp), Arrangement.spacedBy(10.dp)) {
        val each = Modifier.weight(1f).fillMaxHeight()
        if (hasEco) extra(Icons.Rounded.Eco, stringResource(R.string.label_eco), eco, green, each, onEco)
        if (hasTurbo) extra(Icons.Rounded.Bolt, stringResource(R.string.label_turbo), turbo, orange, each, onTurbo)
    }
}

/** One line, smaller where it would not fit: half a word is of no use to anybody. */
@Composable
private fun Fitting(text: String, ink: Color, style: TextStyle, modifier: Modifier = Modifier) =
    Text(text, modifier, ink, style = style, maxLines = 1, autoSize = TextAutoSize.StepBased(8.sp, style.fontSize, .5.sp))

/** A small switch to look at; what it stands on is the switch. */
@Composable
private fun Knob(on: Boolean, ink: Color, size: Dp = 22.dp) {
    val at by animateDpAsState(if (on) 14.dp else 0.dp, give(), label = "knob")
    Box(Modifier.size(38.dp, size + 2.dp).clip(CircleShape).background(ink.copy(alpha = if (on) .45f else .18f)).padding(3.dp), Alignment.CenterStart) {
        Box(Modifier.offset(x = at.coerceIn(0.dp, 14.dp)).size(size - 4.dp).background(ink, CircleShape))
    }
}
