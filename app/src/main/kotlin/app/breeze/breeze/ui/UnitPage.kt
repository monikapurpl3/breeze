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
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.unit.Density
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

/** One unit, filling the space there is. It scrolls only where it does not fit. */
@Composable
fun UnitPage(card: Card, onTimer: () -> Unit, onRename: () -> Unit, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    val tone by animateColorAsState(toneOf(card.mode), give(), label = "tone")
    BoxWithConstraints(modifier.fillMaxSize(), Alignment.TopCenter) {
        val sideways = maxWidth >= 560.dp && maxWidth > maxHeight * 1.15f
        // On a tablet everything is a size larger, and not only further apart.
        val room = if (sideways) minOf(maxWidth / 720.dp, maxHeight / 430.dp) else minOf(maxWidth / 430.dp, maxHeight / 680.dp)
        val density = LocalDensity.current
        val large = density.fontScale > 1.1f
        CompositionLocalProvider(LocalDensity provides Density(density.density * room.coerceIn(1f, 1.4f), density.fontScale)) {
            Column(Modifier.widthIn(max = if (sideways) 1100.dp else 620.dp).fillMaxHeight().padding(horizontal = if (sideways) 26.dp else 20.dp)) {
                Header(card, tone, onTimer, onRename, onRemove)
                AnimatedVisibility(!card.online) {
                    Text(stringResource(R.string.unit_offline_note), Modifier.padding(start = 22.dp).semantics { liveRegion = LiveRegionMode.Polite }, MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
                BoxWithConstraints(Modifier.weight(1f)) { if (sideways) Sideways(card, tone, maxHeight >= 330.dp && !large, large) else Upright(card, tone, maxHeight, large) }
            }
        }
    }
}

@Composable
private fun Eco(card: Card) = Extras(card.eco, card.turbo, card.hasEco, card.hasTurbo, card.online, { Breeze.control(card.id, "eco" to it) }) { Breeze.control(card.id, "turbo" to it) }

/** The number takes whatever is left over; if that is too little, the page is as long as it has to be. */
@Composable
private fun Upright(card: Card, tone: Color, height: Dp, large: Boolean) {
    val fits = height >= 500.dp && !large
    val apart = if (height < 580.dp) 10.dp else 16.dp
    Column((if (fits) Modifier.fillMaxSize() else Modifier.fillMaxWidth().verticalScroll(rememberScrollState())).padding(bottom = 6.dp)) {
        Hero(card, tone, if (fits) Modifier.weight(1f) else Modifier.height(if (large) 270.dp else 230.dp), if (fits) apart else 16.dp)
        Column(verticalArrangement = Arrangement.spacedBy(apart)) { Controls(card, tone) }
        Spacer(Modifier.height(10.dp))
        Eco(card)
    }
}

/** How warm on the left, and how on the right. */
@Composable
private fun Sideways(card: Card, tone: Color, roomy: Boolean, large: Boolean) = Row(Modifier.fillMaxSize().padding(bottom = 6.dp), Arrangement.spacedBy(28.dp)) {
    Column(Modifier.weight(1f).fillMaxHeight().then(if (large) Modifier.verticalScroll(rememberScrollState()) else Modifier)) {
        Hero(card, tone, if (large) Modifier.height(270.dp) else Modifier.weight(1f))
        if (roomy) Eco(card)
    }
    Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()), Arrangement.spacedBy(14.dp, if (roomy) Alignment.CenterVertically else Alignment.Top)) {
        Controls(card, tone)
        if (!roomy) Eco(card)
    }
}

// ---- the name, the timer, the switch -------------------------------------------------

@Composable
private fun Header(card: Card, tone: Color, onTimer: () -> Unit, onRename: () -> Unit, onRemove: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        // Always as wide, so that the name stands still.
        Box(Modifier.size(22.dp), Alignment.CenterStart) {
            if (card.busy) CircularProgressIndicator(Modifier.size(14.dp), tone, 2.dp)
            else Box(Modifier.size(10.dp).background(if (card.online) tone else scheme.error, CircleShape))
        }
        Column(Modifier.weight(1f)) {
            Text(card.name, Modifier.semantics { heading() }, scheme.onSurface, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (LocalLikes.current.addresses) Text(card.ip, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
        }
        TimerButton(card, tone, onTimer)
        Power(card.power, card.name, card.online) { Breeze.control(card.id, "power_state" to it) }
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
    TextButton({ haptics.tick(); onOpen() }, Modifier.semantics { contentDescription = said }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp)) {
        @Composable
        fun one(icon: ImageVector, t: PendingTimer?, words: Boolean) {
            Icon(icon, null, Modifier.size(21.dp), if (t == null) scheme.onSurfaceVariant else ink)
            if (t != null && words) Text(t.short, Modifier.padding(start = 3.dp).clearAndSetSemantics { }, ink, style = MaterialTheme.typography.labelLarge)
        }
        // Both would crowd the name: the one that is soon has the words.
        if (card.off != null || card.on == null) one(if (card.off == null) Icons.Rounded.HourglassEmpty else Icons.Rounded.HourglassBottom, card.off, true)
        if (card.on != null) { if (card.off != null) Spacer(Modifier.width(6.dp)); one(Icons.Rounded.AlarmOn, card.on, card.off == null) }
    }
}

@Composable
private fun Controls(card: Card, tone: Color) {
    Modes(card.modes, card.mode, tone, card.online) { Breeze.control(card.id, "operational_mode" to it.name) }
    Fan(card.fan, tone, card.online) { Breeze.control(card.id, "fan_speed" to it) }
    Flaps(card.vertical, card.horizontal, card.hasVertical, card.hasHorizontal, tone, card.online) { v, h -> Breeze.swing(card.id, v, h) }
}

// ---- the temperature --------------------------------------------------------------------

@Composable
private fun Hero(card: Card, tone: Color, modifier: Modifier = Modifier, apart: Dp = 16.dp) {
    val scheme = MaterialTheme.colorScheme
    // While a finger is on it, it is the finger's.
    var held by remember { mutableStateOf<Double?>(null) }
    val shown = held ?: card.target
    val spoken = degrees(shown)
    fun hold(t: Double) { held = t }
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
        Spacer(Modifier.height(apart - 2.dp))
        Temperature(shown, tone, card.online, { hold(it) }, ::done, Modifier.widthIn(max = 520.dp))
        Spacer(Modifier.height(apart + 2.dp))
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

