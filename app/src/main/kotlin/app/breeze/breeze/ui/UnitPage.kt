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
import app.breeze.breeze.Breeze
import app.breeze.breeze.Card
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

/** One unit, filling the screen. It scrolls only where it does not fit. */
@Composable
fun UnitPage(card: Card, onTimer: () -> Unit, onRename: () -> Unit, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    val tone by animateColorAsState(toneOf(card.mode), give(), label = "tone")
    BoxWithConstraints(modifier.fillMaxSize()) {
        val sideways = maxWidth >= 560.dp && maxWidth > maxHeight * 1.15f
        val side = if (sideways) 28.dp else 20.dp
        val large = LocalDensity.current.fontScale > 1.1f
        Column(Modifier.fillMaxSize().padding(horizontal = side)) {
            Header(card, tone, onTimer, onRename, onRemove)
            AnimatedVisibility(!card.online) {
                Text(stringResource(R.string.unit_offline_note), Modifier.padding(start = 22.dp).semantics { liveRegion = LiveRegionMode.Polite }, MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            if (sideways) Row(Modifier.fillMaxSize().padding(bottom = 8.dp), Arrangement.spacedBy(28.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    Hero(card, tone, Modifier.weight(1f))
                    Spacer(Modifier.height(12.dp))
                    Extras(card)
                }
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()), Arrangement.spacedBy(14.dp, Alignment.CenterVertically)) {
                    Modes(card, tone); Fan(card, tone); Flaps(card, tone)
                }
            } else BoxWithConstraints(Modifier.weight(1f)) {
                // The number takes whatever is left over; if that is too
                // little, the page is as long as it has to be.
                val fits = maxHeight >= 540.dp && !large
                val page = if (fits) Modifier.fillMaxSize() else Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                Column(page.padding(bottom = 6.dp)) {
                    Hero(card, tone, if (fits) Modifier.weight(1f) else Modifier.height(if (large) 270.dp else 230.dp))
                    Modes(card, tone)
                    Spacer(Modifier.height(16.dp))
                    Fan(card, tone)
                    Spacer(Modifier.height(16.dp))
                    Flaps(card, tone)
                    Spacer(Modifier.height(10.dp))
                    Extras(card)
                }
            }
        }
    }
}

// ---- the name, the timer, the switch -------------------------------------------------

@Composable
private fun Header(card: Card, tone: Color, onTimer: () -> Unit, onRename: () -> Unit, onRemove: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHaptics.current
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        // Always as wide, so that the name stands still.
        Box(Modifier.size(22.dp), Alignment.CenterStart) {
            if (card.busy) CircularProgressIndicator(Modifier.size(14.dp), tone, 2.dp)
            else Box(Modifier.size(10.dp).background(if (card.online) tone else scheme.error, CircleShape))
        }
        Text(card.name, Modifier.weight(1f).semantics { heading() }, scheme.onSurface, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        TimerButton(card, tone, onTimer)
        Power(card) { haptics.toggle(); Breeze.control(card.id, "power_state" to it) }
        Box {
            IconButton({ menu = true }, Modifier.offset(x = 8.dp)) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.unit_more_options, card.name)) }
            DropdownMenu(menu, { menu = false }, shape = RoundedCornerShape(20.dp)) {
                DropdownMenuItem({ Text(stringResource(R.string.action_rename)) }, { menu = false; onRename() })
                DropdownMenuItem({ Text(stringResource(R.string.action_remove)) }, { menu = false; onRemove() })
            }
        }
    }
}

@Composable
private fun TimerButton(card: Card, tone: Color, onOpen: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHaptics.current
    val pending = listOfNotNull(
        card.off?.let { stringResource(R.string.unit_turns_off_at, it.at) },
        card.on?.let { stringResource(R.string.unit_turns_on, it.at) },
    )
    val name = stringResource(R.string.unit_timer)
    val said = if (pending.isEmpty()) stringResource(R.string.unit_timer_with_action, stringResource(R.string.unit_timer_idle).lowercase()) else "$name, ${pending.joinToString()}"
    val ink = tone.readable(scheme.surface)
    TextButton({ haptics.tick(); onOpen() }, Modifier.clearAndSetSemantics { contentDescription = said }.semantics { }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp)) {
        @Composable
        fun one(icon: ImageVector, t: PendingTimer?, words: Boolean) {
            Icon(icon, null, Modifier.size(21.dp), if (t == null) scheme.onSurfaceVariant else ink)
            if (t != null && words) Text(t.short, Modifier.padding(start = 3.dp), ink, style = MaterialTheme.typography.labelLarge)
        }
        // Both would crowd the name: the one that is soon has the words.
        if (card.off != null || card.on == null) one(if (card.off == null) Icons.Rounded.HourglassEmpty else Icons.Rounded.HourglassBottom, card.off, true)
        if (card.on != null) { if (card.off != null) Spacer(Modifier.width(6.dp)); one(Icons.Rounded.AlarmOn, card.on, card.off == null) }
    }
}

/** The one with a consequence across the room. */
@Composable
private fun Power(card: Card, onChange: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val on = card.power
    val under = scheme.surfaceContainerHigh
    val ground by animateColorAsState(if (on) green.copy(alpha = .28f).compositeOver(under) else under, give(), label = "power")
    val edge by animateColorAsState(if (on) green else scheme.outlineVariant, give(), label = "edge")
    val at by animateDpAsState(if (on) 28.dp else 0.dp, give(), label = "thumb")
    val name = stringResource(R.string.label_power)
    Box(Modifier.size(66.dp, 40.dp).alpha(if (card.online) 1f else .45f).clip(CircleShape).background(ground).border(1.5.dp, edge, CircleShape)
        .toggleable(on, enabled = card.online, role = Role.Switch, onValueChange = onChange).semantics { contentDescription = "$name, ${card.name}" }, Alignment.CenterStart) {
        Box(Modifier.padding(5.dp).offset(x = at.coerceIn(-1.dp, 29.dp)).size(30.dp).background(if (on) green else scheme.onSurfaceVariant.copy(alpha = .55f), CircleShape), Alignment.Center) {
            Icon(Icons.Rounded.PowerSettingsNew, null, Modifier.size(19.dp), if (on) Color.White else scheme.surface)
        }
    }
}

// ---- the temperature --------------------------------------------------------------------

@Composable
private fun Hero(card: Card, tone: Color, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHaptics.current
    // While a finger is on it, it is the finger's.
    var held by remember { mutableStateOf<Double?>(null) }
    val shown = held ?: card.target
    val spoken = degrees(shown)
    fun hold(t: Double) { val s = snapHalf(t); if (s != (held ?: card.target)) { haptics.tick(); held = s } }
    fun done() { held?.let { if (it != card.target) Breeze.control(card.id, "target_temperature" to it) }; held = null }
    val glow by animateFloatAsState(if (card.power && card.online) .30f else .07f, give(), label = "glow")
    Column(modifier.fillMaxWidth(), Arrangement.Center, Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().drawBehind {
            // Warmth, or coolness, from behind the number: wider than high, so
            // that it is gone before it gets to anything else.
            val r = size.height * .8f
            scale(minOf(1.5f, size.width * .56f / r), 1f) {
                drawCircle(Brush.radialGradient(listOf(tone.copy(alpha = glow), tone.copy(alpha = glow * .35f), Color.Transparent), radius = r), r)
            }
        }, Alignment.Center) {
            val big = with(LocalDensity.current) { min(maxHeight * .74f, min(maxWidth * .33f, 150.dp)).toSp() }
            val label = stringResource(R.string.temp_target_value, spoken)
            Rolling(spoken, TextStyle(fontSize = big, lineHeight = 1.em, fontWeight = FontWeight.Light, letterSpacing = (-.03).em, fontFeatureSettings = "tnum"),
                if (card.online) scheme.onSurface else scheme.onSurfaceVariant,
                Modifier.clearAndSetSemantics { contentDescription = label; liveRegion = LiveRegionMode.Polite })
        }
        if (card.indoor != null || card.outdoor != null) Column(Modifier.widthIn(max = 460.dp).padding(horizontal = 18.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Reading(Icons.Rounded.Home, card.indoor) { stringResource(R.string.temp_indoor_spoken, it) }
                Reading(Icons.Rounded.Park, card.outdoor) { stringResource(R.string.temp_outdoor_spoken, it) }
            }
            Spacer(Modifier.height(7.dp))
            ClimateBar(card.indoor, card.outdoor, shown, tone)
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.widthIn(max = 520.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Step(Icons.Rounded.Remove, stringResource(R.string.temp_lower), tone, card.online && shown > 16, { hold((held ?: card.target) - .5) }, ::done)
            Thick(shown.toFloat(), 16f..30f, 27, tone, stringResource(R.string.temp_target), spoken, { hold(it.toDouble()) }, ::done, Modifier.weight(1f), card.online)
            Step(Icons.Rounded.Add, stringResource(R.string.temp_raise), tone, card.online && shown < 30, { hold((held ?: card.target) + .5) }, ::done)
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun Reading(icon: ImageVector, t: Double?, words: @Composable (String) -> String) {
    val ink = MaterialTheme.colorScheme.onSurfaceVariant
    if (t == null) return
    Row(Modifier.semantics(mergeDescendants = true) {}, Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(17.dp), ink)
        Text(words(degrees(t)), color = ink, style = MaterialTheme.typography.bodyMedium)
    }
}

// ---- modes, fan, flaps, eco and turbo ---------------------------------------------------------

@Composable
private fun Modes(card: Card, tone: Color) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHaptics.current
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = 72.dp).clip(RoundedCornerShape(28.dp)).background(scheme.surfaceContainerHigh).padding(5.dp).selectableGroup(), Arrangement.spacedBy(3.dp)) {
        for (m in card.modes) {
            val now = m == card.mode
            val wide by animateFloatAsState(if (now) 1.22f else 1f, give(), label = "wide")
            val ground by animateColorAsState(if (now) tone.copy(alpha = .30f).compositeOver(scheme.surfaceContainerHigh) else Color.Transparent, give(), label = "mode")
            val ink = if (now) tone.readable(tone.copy(alpha = .30f).compositeOver(scheme.surfaceContainerHigh)) else scheme.onSurfaceVariant
            Column(Modifier.weight(wide).fillMaxHeight().clip(RoundedCornerShape(23.dp)).background(ground).alpha(if (card.online) 1f else .45f)
                .selectable(now, enabled = card.online, role = Role.RadioButton) { haptics.select(); Breeze.control(card.id, "operational_mode" to m.name) }.padding(vertical = 10.dp),
                Arrangement.spacedBy(4.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                Icon(m.icon(), null, Modifier.size(25.dp), ink)
                Text(m.text(), color = ink, style = MaterialTheme.typography.labelMedium, fontWeight = if (now) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
private fun Fan(card: Card, tone: Color) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHaptics.current
    var held by remember { mutableStateOf<Int?>(null) }
    val auto = card.fan > 100 && held == null
    val at = held ?: fans.indexOf(card.fan).let { if (it < 0) 2 else it }
    val word = if (auto) stringResource(R.string.fan_slider_auto) else fanText(fans[at])
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Air, null, Modifier.size(22.dp), scheme.onSurfaceVariant)
            Text(stringResource(R.string.label_fan), Modifier.padding(start = 8.dp), scheme.onSurface, style = MaterialTheme.typography.titleSmall)
            // What it is at, in a word: a slider alone does not say.
            Text(if (auto) "" else fanText(fans[at]), Modifier.weight(1f).padding(horizontal = 10.dp), scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            val name = stringResource(R.string.label_fan)
            Tile(auto, tone, card.online, { haptics.select(); Breeze.control(card.id, "fan_speed" to 102) }, Modifier.height(44.dp).semantics { contentDescription = name }, Corners(22.dp, on = 22.dp)) { ink ->
                Row(Modifier.padding(horizontal = 15.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoMode, null, Modifier.size(18.dp), ink)
                    Text(stringResource(R.string.fan_auto_pill), color = ink, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Thick(at.toFloat(), 0f..4f, 3, if (auto) scheme.onSurfaceVariant.copy(alpha = .5f).compositeOver(scheme.surface) else tone, stringResource(R.string.fan_slider_label), word,
            { val i = Math.round(it); if (i != at || auto) { haptics.tick(); held = i } },
            { held?.let { Breeze.control(card.id, "fan_speed" to fans[it]) }; held = null }, Modifier.fillMaxWidth(), card.online, ticks = true)
    }
}

@Composable
private fun Flaps(card: Card, tone: Color) {
    val haptics = LocalHaptics.current
    if (!card.hasVertical && !card.hasHorizontal) return
    val both = card.hasVertical && card.hasHorizontal
    @Composable
    fun flap(icon: ImageVector, text: String, on: Boolean, corners: Corners, modifier: Modifier, set: (Boolean) -> Unit) = Tile(on, tone, card.online, { haptics.select(); set(it) }, modifier, corners) { ink ->
        Row(Modifier.padding(horizontal = 12.dp), Arrangement.spacedBy(9.dp), Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(25.dp), ink)
            Text(text, color = ink, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, maxLines = 2)
        }
    }
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = 62.dp), Arrangement.spacedBy(4.dp)) {
        val each = Modifier.weight(1f).fillMaxHeight().heightIn(min = 62.dp)
        if (card.hasVertical) flap(Icons.Rounded.SwapVert, stringResource(R.string.label_vertical_flap), card.vertical, if (both) Corners(31.dp, 12.dp, 31.dp) else Corners(31.dp, on = 31.dp), each) { Breeze.swing(card.id, it, card.horizontal) }
        if (card.hasHorizontal) flap(Icons.Rounded.SwapHoriz, stringResource(R.string.label_horizontal_flap), card.horizontal, if (both) Corners(12.dp, 31.dp, 31.dp) else Corners(31.dp, on = 31.dp), each) { Breeze.swing(card.id, card.vertical, it) }
    }
}

@Composable
private fun Extras(card: Card) {
    val haptics = LocalHaptics.current
    @Composable
    fun extra(icon: ImageVector, text: String, on: Boolean, tone: Color, modifier: Modifier, set: (Boolean) -> Unit) = Tile(on, tone, card.online, { haptics.select(); set(it) }, modifier) { ink ->
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).background(ink.copy(alpha = .15f), CircleShape), Alignment.Center) { Icon(icon, null, Modifier.size(22.dp), ink) }
            Text(text, Modifier.weight(1f), ink, style = MaterialTheme.typography.titleSmall, maxLines = 1)
            Knob(on, ink)
        }
    }
    if (!card.hasEco && !card.hasTurbo) return
    Row(Modifier.fillMaxWidth().height(70.dp), Arrangement.spacedBy(10.dp)) {
        val each = Modifier.weight(1f).fillMaxHeight()
        if (card.hasEco) extra(Icons.Rounded.Eco, stringResource(R.string.label_eco), card.eco, green, each) { Breeze.control(card.id, "eco" to it) }
        if (card.hasTurbo) extra(Icons.Rounded.Bolt, stringResource(R.string.label_turbo), card.turbo, orange, each) { Breeze.control(card.id, "turbo" to it) }
    }
}

/** A small switch to look at; what it stands on is the switch. */
@Composable
private fun Knob(on: Boolean, ink: Color, size: Dp = 22.dp) {
    val at by animateDpAsState(if (on) 14.dp else 0.dp, give(), label = "knob")
    Box(Modifier.size(38.dp, size + 2.dp).clip(CircleShape).background(ink.copy(alpha = if (on) .45f else .18f)).padding(3.dp), Alignment.CenterStart) {
        Box(Modifier.offset(x = at.coerceIn(0.dp, 14.dp)).size(size - 4.dp).background(ink, CircleShape))
    }
}
