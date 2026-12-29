@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package app.breeze.breeze.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AlarmAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.breeze.breeze.Breeze
import app.breeze.breeze.Entry
import app.breeze.breeze.Kind
import app.breeze.breeze.Mode
import app.breeze.breeze.Point
import app.breeze.breeze.Program
import app.breeze.breeze.R
import app.breeze.breeze.Scene
import app.breeze.breeze.Screen
import app.breeze.breeze.minutes
import app.breeze.breeze.readProgram
import org.json.JSONObject
import java.text.DateFormatSymbols
import java.util.Calendar

private val allModes = Mode.entries.filter { it != Mode.UNKNOWN }
private val draft = Saver<Program, String>({ it.json(all = true).toString() }, { readProgram(JSONObject(it)) })

@Composable
fun Kind.text() = stringResource(when (this) { Kind.FAVOURITE -> R.string.program_kind_favourite; Kind.SCHEDULE -> R.string.program_kind_schedule; Kind.CURVE -> R.string.program_kind_curve })

/** The days of the week from Monday, whole or as short as the seven can be told apart. */
private fun dayNames(short: Boolean): List<String> {
    val s = DateFormatSymbols.getInstance()
    val all = (0..6).map { (if (short) s.shortWeekdays else s.weekdays)[(it + 1) % 7 + Calendar.SUNDAY] }
    if (!short) return all
    // 一, 二 in Chinese, and two letters elsewhere.
    val last = all.map { it.takeLast(1) }
    return if (all.all { it.length == 2 && it[0] == '周' }) last else all.map { d -> d.take(2).replaceFirstChar(Char::uppercase) }
}

@Composable
fun daysText(days: List<Int>): String = when (days.sorted()) {
    emptyList<Int>(), (0..6).toList() -> stringResource(R.string.program_days_every_day)
    (0..4).toList() -> stringResource(R.string.program_days_weekdays)
    listOf(5, 6) -> stringResource(R.string.program_days_weekends)
    else -> { val names = DateFormatSymbols.getInstance().shortWeekdays; days.sorted().joinToString(stringResource(R.string.program_days_separator)) { names[(it + 1) % 7 + Calendar.SUNDAY] } }
}

@Composable
fun ProgramPage(screen: Screen, id: String) {
    val way = LocalWay.current
    val haptics = LocalHaptics.current
    var p by rememberSaveable(stateSaver = draft) { mutableStateOf(screen.programs.find { it.program.id == id }?.program ?: Program()) }
    var missing by rememberSaveable { mutableStateOf<Int?>(null) }
    // Sent, and not yet taken: how many had been by then.
    var sent by rememberSaveable { mutableLongStateOf(-1) }
    val noted = remember { screen.note?.n }
    LaunchedEffect(screen.saved) { if (sent >= 0 && screen.saved > sent) { haptics.success(); way.back() } }
    LaunchedEffect(screen.note) { if (screen.note?.bad == true && screen.note.n != noted) sent = -1 }

    fun save() {
        missing = when {
            p.name.isBlank() -> R.string.program_needs_name
            p.kind == Kind.SCHEDULE && p.schedule.isEmpty() -> R.string.program_needs_time
            p.kind == Kind.CURVE && p.points.size < 2 -> R.string.program_needs_two_points
            else -> null
        }
        if (missing != null) return haptics.failure()
        sent = screen.saved
        Breeze.act("save_program", "program" to p.copy(name = p.name.trim()).json())
    }

    Page(stringResource(if (id.isEmpty()) R.string.program_new else R.string.program_edit_title), screen, {
        Button(::save, Modifier.padding(end = 10.dp), enabled = sent < 0) {
            if (sent >= 0) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Icon(Icons.Rounded.Check, null, Modifier.size(18.dp))
            Text(stringResource(R.string.action_save), Modifier.padding(start = 8.dp))
        }
    }) {
        val scheme = MaterialTheme.colorScheme
        missing?.let { Text(stringResource(it), Modifier.fillMaxWidth().background(scheme.errorContainer, RoundedCornerShape(20.dp)).padding(16.dp).semantics { liveRegion = LiveRegionMode.Assertive }, scheme.onErrorContainer) }
        OutlinedTextField(p.name, { if (it.length <= 64) { p = p.copy(name = it); missing = null } }, Modifier.fillMaxWidth(), textStyle = MaterialTheme.typography.titleLarge,
            label = { Text(stringResource(R.string.program_name)) }, leadingIcon = { Icon(p.kind.icon(), null) }, singleLine = true, shape = RoundedCornerShape(20.dp),
            placeholder = { Text(stringResource(when (p.kind) { Kind.FAVOURITE -> R.string.program_name_hint_favourite; Kind.SCHEDULE -> R.string.program_name_hint_schedule; Kind.CURVE -> R.string.program_name_hint_curve })) },
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences))
        Kinds(p.kind) { p = p.copy(kind = it); missing = null }
        Text(stringResource(when (p.kind) { Kind.FAVOURITE -> R.string.program_blurb_favourite; Kind.SCHEDULE -> R.string.program_blurb_schedule; Kind.CURVE -> R.string.program_blurb_curve }), Modifier.padding(horizontal = 6.dp), scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Section(stringResource(R.string.program_units)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(p.units.isEmpty(), { haptics.select(); p = p.copy(units = emptyList()) }, { Text(stringResource(R.string.program_all_units)) }, shape = CircleShape)
                for (u in screen.units) FilterChip(u.id in p.units, { haptics.select(); p = p.copy(units = if (u.id in p.units) p.units - u.id else p.units + u.id) }, { Text(u.name) }, shape = CircleShape)
            }
        }
        // Whether it runs is the server's business; a favourite is only ever applied.
        if (p.kind != Kind.FAVOURITE) Section {
            Row(Modifier.fillMaxWidth().toggleable(p.enabled, role = Role.Switch) { haptics.select(); p = p.copy(enabled = it) }, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(if (p.enabled) R.string.program_on else R.string.program_off), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(if (p.kind == Kind.SCHEDULE) R.string.program_off_keeps_times else R.string.program_off_keeps_curve), color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
                Switch(p.enabled, null)
            }
        }
        when (p.kind) {
            Kind.FAVOURITE -> Section(stringResource(R.string.program_scene)) { SceneForm(p.scene) { p = p.copy(scene = it) } }
            Kind.SCHEDULE -> Times(p.schedule) { p = p.copy(schedule = it); missing = null }
            Kind.CURVE -> CurveForm(p) { p = it; missing = null }
        }
    }
}

@Composable
private fun Kinds(kind: Kind, onPick: (Kind) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHaptics.current
    val label = stringResource(R.string.program_kind_label)
    Row(Modifier.fillMaxWidth().selectableGroup().semantics { contentDescription = label }, Arrangement.spacedBy(8.dp)) {
        for (k in Kind.entries) {
            val ground by animateColorAsState(if (k == kind) scheme.primaryContainer else scheme.surfaceContainerHigh, give(), label = "kind")
            val ink = if (k == kind) scheme.onPrimaryContainer else scheme.onSurfaceVariant
            Column(Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(ground).selectable(k == kind, role = Role.RadioButton) { haptics.select(); onPick(k) }.heightIn(min = 80.dp).padding(8.dp),
                Arrangement.spacedBy(6.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                Icon(k.icon(), null, tint = ink)
                Text(k.text(), color = ink, style = MaterialTheme.typography.labelLarge, fontWeight = if (k == kind) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// ---- a scene ----------------------------------------------------------------------------------------

/** With the unit page's own controls: a scene is set up as a unit is used. */
@Composable
fun SceneForm(s: Scene, onChange: (Scene) -> Unit) {
    val tone by animateColorAsState(toneOf(s.mode), give(), label = "tone")
    val scheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(if (s.power) R.string.scene_switches_on else R.string.scene_switches_off), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(if (s.power) R.string.scene_with_everything_below else R.string.scene_settings_still_sent), color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        Power(s.power, "", true) { onChange(s.copy(power = it)) }
    }
    val big = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Light, fontFeatureSettings = "tnum")
    val spoken = stringResource(R.string.temp_target_value, degrees(s.target))
    Box(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = spoken }, Alignment.Center) { Rolling(degrees(s.target), big, scheme.onSurface) }
    Temperature(s.target, tone, true, { onChange(s.copy(target = it)) }, {})
    Modes(allModes, s.mode, tone, true) { onChange(s.copy(mode = it)) }
    Fan(s.fan, tone, true) { onChange(s.copy(fan = it)) }
    Flaps(s.vertical, s.horizontal, true, true, tone, true) { v, h -> onChange(s.copy(vertical = v, horizontal = h)) }
    Extras(s.eco, s.turbo, true, true, true, { onChange(s.copy(eco = it)) }) { onChange(s.copy(turbo = it)) }
}

/** The same in a line of small pills. */
@Composable
private fun ScenePills(s: Scene, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val tone = if (s.power) toneOf(s.mode) else scheme.error
    val strong = tone.copy(alpha = .2f).compositeOver(scheme.surfaceContainerLow)
    @Composable
    fun pill(text: String, icon: ImageVector? = null, main: Boolean = false) = Row(Modifier.background(if (main) strong else scheme.surfaceContainerHighest, CircleShape).padding(horizontal = 11.dp, vertical = 6.dp), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
        val ink = if (main) tone.readable(strong) else scheme.onSurface
        if (icon != null) Icon(icon, null, Modifier.size(15.dp), ink)
        Text(text, color = ink, style = MaterialTheme.typography.labelMedium)
    }
    FlowRow(modifier.semantics(mergeDescendants = true) {}, Arrangement.spacedBy(6.dp), Arrangement.spacedBy(6.dp)) {
        if (!s.power) return@FlowRow pill(stringResource(R.string.scene_off), Icons.Rounded.PowerSettingsNew, true)
        pill(s.mode.text(), s.mode.icon(), true)
        pill(degrees(s.target), main = true)
        pill(fanText(s.fan), Icons.Rounded.Air)
        if (s.vertical || s.horizontal) pill(stringResource(if (s.vertical && s.horizontal) R.string.swing_both else if (s.vertical) R.string.swing_vertical else R.string.swing_horizontal))
        if (s.eco) pill(stringResource(R.string.label_eco))
        if (s.turbo) pill(stringResource(R.string.label_turbo))
    }
}

// ---- a schedule ---------------------------------------------------------------------------------------

@Composable
private fun Times(all: List<Entry>, onChange: (List<Entry>) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHaptics.current
    var adding by rememberSaveable { mutableStateOf(false) }
    var moving by rememberSaveable { mutableStateOf(-1) }
    var open by rememberSaveable { mutableStateOf(-1) }
    fun put(i: Int, e: Entry) = onChange(all.toMutableList().also { it[i] = e })
    Heading(stringResource(R.string.program_times), Modifier.padding(horizontal = 6.dp), pluralStringResource(R.plurals.program_times_count, all.size, all.size))
    if (all.isEmpty()) Text(stringResource(R.string.program_no_times_yet), Modifier.fillMaxWidth().padding(8.dp), scheme.onSurfaceVariant, textAlign = TextAlign.Center)
    for ((i, e) in all.withIndex().sortedBy { minutes(it.value.time) }) Section {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val change = stringResource(R.string.program_time_change, e.time)
            Text(e.time, Modifier.clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button) { moving = i }.padding(horizontal = 6.dp, vertical = 4.dp).semantics { contentDescription = change },
                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.SemiBold)
            Text(daysText(e.days), Modifier.weight(1f).padding(start = 8.dp), scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            IconButton({ haptics.select(); onChange(all.filterIndexed { n, _ -> n != i }) }) { Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.program_delete_time, e.time)) }
        }
        Days(e.days) { put(i, e.copy(days = it)) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            ScenePills(e.scene, Modifier.weight(1f))
            TextButton({ open = i }) { Icon(Icons.Rounded.Tune, null, Modifier.size(18.dp)); Text(stringResource(R.string.program_scene), Modifier.padding(start = 6.dp)) }
        }
    }
    FilledTonalButton({ adding = true }, Modifier.fillMaxWidth().height(52.dp)) { Icon(Icons.Rounded.AlarmAdd, null); Text(stringResource(R.string.program_add_time), Modifier.padding(start = 8.dp)) }

    if (adding) TimeDialog(stringResource(R.string.program_add_time_help), "07:00", { adding = false }) { t ->
        // Most often it is like the one before, at another time.
        val last = all.lastOrNull()
        onChange(all + Entry(last?.days ?: (0..4).toList(), t, last?.scene ?: Scene())); adding = false
    }
    all.getOrNull(moving)?.let { e -> TimeDialog(stringResource(R.string.program_add_time_help), e.time, { moving = -1 }) { put(moving, e.copy(time = it)); moving = -1 } }
    all.getOrNull(open)?.let { e ->
        ModalBottomSheet({ open = -1 }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(bottom = 28.dp), Arrangement.spacedBy(14.dp)) {
                Text(stringResource(R.string.program_scene_at, daysText(e.days).lowercase(), e.time), style = MaterialTheme.typography.titleLarge)
                SceneForm(e.scene) { put(open, e.copy(scene = it)) }
                Button({ open = -1 }, Modifier.fillMaxWidth().height(52.dp)) { Text(stringResource(R.string.action_done)) }
            }
        }
    }
}

/** Seven round days from Monday. None picked is every day. */
@Composable
private fun Days(days: List<Int>, onChange: (List<Int>) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHaptics.current
    val (whole, short) = remember { dayNames(false) to dayNames(true) }
    Row(Modifier.fillMaxWidth()) {
        for (d in 0..6) {
            val on = d in days
            val ground by animateColorAsState(if (on) scheme.primary else if (days.isEmpty()) scheme.primary.copy(alpha = .16f) else Color.Transparent, give(), label = "day")
            Box(Modifier.weight(1f).height(48.dp).clip(CircleShape).toggleable(on, role = Role.Checkbox) { haptics.select(); onChange((if (on) days - d else days + d).sorted()) }.clearAndSetSemantics { contentDescription = whole[d] }, Alignment.Center) {
                Box(Modifier.size(38.dp).background(ground, CircleShape).border(1.dp, if (on) scheme.primary else scheme.outlineVariant, CircleShape), Alignment.Center) {
                    Text(short[d], color = if (on) scheme.onPrimary else scheme.onSurface, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// ---- a curve ----------------------------------------------------------------------------------------------

@Composable
private fun CurveForm(p: Program, onChange: (Program) -> Unit) {
    val haptics = LocalHaptics.current
    val scheme = MaterialTheme.colorScheme
    val tone by animateColorAsState(toneOf(p.mode), give(), label = "tone")
    var adding by rememberSaveable { mutableStateOf(false) }
    var moving by rememberSaveable { mutableStateOf(-1) }
    fun put(i: Int, new: Point) = onChange(p.copy(points = p.points.toMutableList().also { it[i] = new }))
    Section(stringResource(R.string.curve_through_the_day)) { CurvePicture(p.points, tone, Modifier.fillMaxWidth().height(190.dp)) }
    Section(stringResource(R.string.curve_mode_and_fan)) {
        Modes(allModes, p.mode, tone, true) { onChange(p.copy(mode = it)) }
        Fan(p.fan, tone, true) { onChange(p.copy(fan = it)) }
    }
    Section(stringResource(R.string.curve_points), "${p.points.size}") {
        Column(Modifier.animateContentSize(give())) {
            for ((i, at) in p.points.withIndex().sortedBy { minutes(it.value.time) }) Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
                val ground = tone.copy(alpha = .18f)
                val ink = tone.readable(ground.compositeOver(scheme.surfaceContainerLow))
                val change = stringResource(R.string.curve_point_change_time, at.time)
                Box(Modifier.weight(1f)) {
                    Row(Modifier.clip(CircleShape).background(ground).clickable(role = Role.Button) { moving = i }.heightIn(min = 48.dp).padding(horizontal = 16.dp).clearAndSetSemantics { contentDescription = change }, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Schedule, null, Modifier.size(18.dp), ink)
                        Text(at.time, color = ink, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
                fun step(d: Double) = put(i, at.copy(t = snapHalf(at.t + d))).also { haptics.tick() }
                Step(Icons.Rounded.Remove, stringResource(R.string.curve_point_lower, at.time), tone, at.t > 16, { step(-.5) }, {}, size = 48.dp)
                Text(degrees(at.t), Modifier.widthIn(min = 58.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.SemiBold, maxLines = 1)
                Step(Icons.Rounded.Add, stringResource(R.string.curve_point_raise, at.time), tone, at.t < 30, { step(.5) }, {}, size = 48.dp)
                IconButton({ haptics.select(); onChange(p.copy(points = p.points.filterIndexed { n, _ -> n != i })) }, enabled = p.points.size > 2) {
                    Icon(Icons.Rounded.DeleteOutline, if (p.points.size > 2) stringResource(R.string.curve_point_delete, at.time) else stringResource(R.string.curve_needs_two_points))
                }
            }
        }
        TextButton({ adding = true }) { Icon(Icons.Rounded.Add, null, Modifier.size(18.dp)); Text(stringResource(R.string.curve_add_point), Modifier.padding(start = 6.dp)) }
    }
    if (adding) TimeDialog(stringResource(R.string.curve_add_point_help), "12:00", { adding = false }) { t ->
        // Where the line already is: it changes nothing until it is moved.
        onChange(p.copy(points = p.points + Point(t, snapHalf(curveAt(p.points, minutes(t)))))); adding = false
    }
    p.points.getOrNull(moving)?.let { at -> TimeDialog(stringResource(R.string.curve_add_point_help), at.time, { moving = -1 }) { put(moving, at.copy(time = it)); moving = -1 } }
}
