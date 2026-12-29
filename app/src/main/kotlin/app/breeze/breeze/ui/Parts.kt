@file:OptIn(ExperimentalMaterial3Api::class)

package app.breeze.breeze.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.floor

/** How everything here moves: quickly, and with a little give at the end. */
fun <T> give() = spring<T>(dampingRatio = .72f, stiffness = 420f)

/** Text of which only what changes moves: up when it grows, down when it shrinks. */
@Composable
fun Rolling(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) = Row(modifier) { text.forEach { Digit(it, style, color) } }

@Composable
private fun Digit(char: Char, style: TextStyle, color: Color) {
    // Most of them never move, and at the start none does: it is made ready
    // for that when it happens, and not five times over for the first picture.
    val first = remember { char }
    val roll = remember { arrayOfNulls<MutableTransitionState<Char>>(1) }
    if (char == first && roll[0] == null) return Text("$char", style = style, color = color, softWrap = false, maxLines = 1)
    val state = roll[0] ?: MutableTransitionState(first).also { roll[0] = it }
    state.targetState = char
    rememberTransition(state, "digit").AnimatedContent(transitionSpec = {
        val way = if (targetState > initialState) 1 else -1
        (slideInVertically(give()) { it / 3 * way } + fadeIn(give())) togetherWith
            (slideOutVertically(give()) { -it / 3 * way } + fadeOut(give())) using SizeTransform(clip = false)
    }) { Text("$it", style = style, color = color, softWrap = false, maxLines = 1) }
}

/**
 * Room, weather and target on one bar. The warmest is its end; the other two
 * are drawn from the start, the warmer of them lighter, the cooler on top.
 */
@Composable
fun ClimateBar(indoor: Double?, outdoor: Double?, target: Double, tone: Color, modifier: Modifier = Modifier, height: Dp = 10.dp) {
    val all = listOfNotNull(indoor, outdoor, target).sorted()
    if (all.size < 2) return
    val from = minOf(0.0, floor(all.first()))
    val to = maxOf(all.last(), from + 1)
    fun at(t: Double) = ((t - from) / (to - from)).toFloat().coerceIn(0f, 1f)
    val lighter by animateFloatAsState(if (all.size > 2) at(all[1]) else 0f, give(), label = "lighter")
    val darker by animateFloatAsState(at(all[0]), give(), label = "darker")
    val behind = tone.copy(alpha = .16f)
    Canvas(modifier.fillMaxWidth().height(height)) {
        val round = CornerRadius(size.height / 2)
        drawRoundRect(behind, cornerRadius = round)
        if (lighter > 0) drawRoundRect(tone.copy(alpha = .45f), Offset.Zero, Size(size.width * lighter, size.height), round)
        drawRoundRect(tone, Offset.Zero, Size(maxOf(size.width * darker, size.height), size.height), round)
    }
}

/** A thick one, easy to catch. `onDone` when the finger leaves it. */
@Composable
fun Thick(value: Float, range: ClosedFloatingPointRange<Float>, steps: Int, tone: Color, label: String, spoken: String,
          onChange: (Float) -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, height: Dp = 18.dp, ticks: Boolean = false) {
    val touch = remember { MutableInteractionSource() }
    val held = touch.collectIsDraggedAsState().value || touch.collectIsPressedAsState().value
    val wide by animateDpAsState(if (held) 4.dp else 7.dp, give(), label = "thumb")
    val color = if (enabled) tone else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .4f)
    val colors = SliderDefaults.colors(activeTrackColor = color, inactiveTrackColor = color.copy(alpha = .2f), disabledActiveTrackColor = color, disabledInactiveTrackColor = color.copy(alpha = .2f),
        activeTickColor = MaterialTheme.colorScheme.surface.copy(alpha = .5f), inactiveTickColor = color.copy(alpha = .6f), disabledActiveTickColor = Color.Transparent, disabledInactiveTickColor = Color.Transparent)
    val state = remember(range, steps) { SliderState(value, steps, trackRange = range) }
    state.value = value
    Slider(state, onChange, modifier.semantics { contentDescription = label; stateDescription = spoken }, enabled, onDone, colors, touch,
        thumb = { Box(Modifier.size(wide, height + 24.dp).background(color, CircleShape)) },
        track = { s ->
            if (ticks) SliderDefaults.Track(s, Modifier.height(height), enabled, colors, drawStopIndicator = null, thumbTrackGapSize = 6.dp, trackInsideCornerSize = 4.dp)
            else SliderDefaults.Track(s, Modifier.height(height), enabled, colors, drawStopIndicator = null, drawTick = { _, _ -> }, thumbTrackGapSize = 6.dp, trackInsideCornerSize = 4.dp)
        })
}

/** Round, and held down it goes on by itself. */
@Composable
fun Step(icon: ImageVector, label: String, tone: Color, enabled: Boolean, onStep: () -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier, size: Dp = 56.dp) {
    val scheme = MaterialTheme.colorScheme
    val ground = if (enabled) tone.copy(alpha = .18f) else scheme.surfaceContainerHigh
    var down by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (down) .9f else 1f, give(), label = "step")
    val step by rememberUpdatedState(onStep)
    val done by rememberUpdatedState(onDone)
    val scope = rememberCoroutineScope()
    Box(modifier.size(size).scale(scale).clip(CircleShape).background(ground)
        .semantics { contentDescription = label; role = Role.Button; onClick { if (enabled) { step(); done() }; enabled } }
        .pointerInput(enabled) {
            if (enabled) detectTapGestures(onPress = {
                down = true
                step()
                val more = scope.launch { delay(450); while (true) { step(); delay(130) } }
                tryAwaitRelease()
                more.cancel()
                down = false
                done()
            })
        }, Alignment.Center) {
        Icon(icon, null, Modifier.size(size / 2), if (enabled) tone.readable(ground.compositeOver(scheme.surface)) else scheme.onSurfaceVariant.copy(alpha = .5f))
    }
}

/** A tile that is on or off. It rounds off when it is on. */
@Composable
fun Tile(on: Boolean, tone: Color, enabled: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, corners: Corners = Corners(24.dp), content: @Composable (ink: Color) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val under = scheme.surfaceContainerHigh
    val ground by animateColorAsState(if (on) tone.copy(alpha = .24f).compositeOver(under) else under, give(), label = "ground")
    val ink = if (on) tone.readable(tone.copy(alpha = .24f).compositeOver(under)) else scheme.onSurfaceVariant
    val a by animateDpAsState(if (on) corners.on else corners.start, give(), label = "corner")
    val b by animateDpAsState(if (on) corners.on else corners.end, give(), label = "corner")
    val fade by animateFloatAsState(if (enabled) 1f else .45f, label = "fade")
    Box(modifier.clip(RoundedCornerShape(a.coerceAtLeast(0.dp), b.coerceAtLeast(0.dp), b.coerceAtLeast(0.dp), a.coerceAtLeast(0.dp))).background(ground)
        .toggleable(on, enabled = enabled, role = Role.Switch, onValueChange = onChange), Alignment.Center) {
        Box(Modifier.scale(1f)) { content(ink.copy(alpha = fade)) }
    }
}

/** How round a tile is at its two ends while it is off, and all over when on. */
data class Corners(val start: Dp, val end: Dp = start, val on: Dp = 34.dp)

fun snapHalf(t: Double) = (ceil(t * 2 - .5) / 2).coerceIn(16.0, 30.0)
