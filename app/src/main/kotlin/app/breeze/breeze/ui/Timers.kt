@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package app.breeze.breeze.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.breeze.breeze.Breeze
import app.breeze.breeze.Card
import app.breeze.breeze.R
import app.breeze.breeze.minutes
import java.util.Calendar
import kotlinx.coroutines.launch

/** Off after a while, or on at a time: at most one of each. */
@Composable
fun TimerSheet(card: Card, onClose: () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val haptics = LocalHaptics.current
    var custom by rememberSaveable { mutableStateOf(false) }
    var picking by rememberSaveable { mutableStateOf(false) }
    // The next seven in the morning, or the time that is set already.
    var time by rememberSaveable { mutableStateOf(card.on?.let { Regex("\\d\\d:\\d\\d").find(it.at)?.value } ?: "07:00") }
    var day by rememberSaveable { mutableIntStateOf(if (passed(time)) 1 else 0) }
    fun done(act: () -> Unit) { haptics.select(); act(); scope.launch { sheet.hide(); onClose() } }

    ModalBottomSheet(onClose, sheetState = sheet) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 28.dp), Arrangement.spacedBy(12.dp)) {
            Title(Icons.Rounded.HourglassBottom, card.off?.let { stringResource(R.string.timer_turning_off_in, it.short) } ?: stringResource(R.string.timer_turn_off_later))
            Hint(card.off?.let { stringResource(R.string.timer_sleep_active_blurb, card.name, it.at) } ?: stringResource(R.string.timer_sleep_idle_blurb, card.name))
            FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
                for (m in listOf(15, 30, 45, 60, 90, 120)) FilledTonalButton({ done { Breeze.offIn(card.id, m) } }) {
                    Text(when {
                        m < 60 -> stringResource(R.string.timer_preset_minutes, m)
                        m % 60 == 0 -> stringResource(R.string.timer_preset_hours, m / 60)
                        else -> stringResource(R.string.timer_preset_hours_minutes, m / 60, m % 60)
                    })
                }
                FilledTonalButton({ custom = true }) { Text(stringResource(R.string.timer_custom)) }
            }
            card.off?.let { t -> TextButton({ done { Breeze.act("cancel_timer", "id" to t.id) } }) { Text(stringResource(R.string.timer_cancel_sleep)) } }

            Title(Icons.Rounded.AlarmOn, card.on?.let { stringResource(R.string.timer_turning_on, it.at) } ?: stringResource(R.string.timer_turn_on_later), Modifier.padding(top = 12.dp))
            Hint(if (card.on != null) stringResource(R.string.timer_start_pending_blurb, card.name) else pluralStringResource(R.plurals.timer_start_idle_blurb, 30, 30, card.name))
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Days(day, { day = it }, Modifier.weight(1.25f))
                TimeField(time, { picking = true }, Modifier.weight(1f))
            }
            Button({ done { Breeze.onAt(card.id, day, time) } }, Modifier.fillMaxWidth().height(54.dp)) { Text(stringResource(if (card.on != null) R.string.timer_move_it else R.string.timer_turn_on_then)) }
            card.on?.let { t -> TextButton({ done { Breeze.act("cancel_timer", "id" to t.id) } }) { Text(stringResource(R.string.timer_cancel_start)) } }
        }
    }
    if (custom) Minutes({ custom = false }) { m -> custom = false; done { Breeze.offIn(card.id, m) } }
    if (picking) TimeDialog(stringResource(R.string.timer_picker_help), time, { picking = false }) { at ->
        picking = false
        time = at
        // Nobody means one that is over.
        if (day == 0 && passed(at)) day = 1
    }
}

/** Whether it has been that late today. */
private fun passed(time: String) = Calendar.getInstance().run { get(Calendar.HOUR_OF_DAY) * 60 + get(Calendar.MINUTE) } >= minutes(time)

/** It looks like the field beside it, and opens the clock. */
@Composable
private fun TimeField(time: String, onOpen: () -> Unit, modifier: Modifier) = Box(modifier) {
    val label = stringResource(R.string.app_time)
    OutlinedTextField(time, {}, Modifier.fillMaxWidth().clearAndSetSemantics { }, readOnly = true, singleLine = true, label = { Text(label) }, trailingIcon = { Icon(Icons.Rounded.Schedule, null) }, shape = RoundedCornerShape(16.dp))
    Box(Modifier.matchParentSize().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = onOpen).semantics { contentDescription = "$label, $time" })
}

@Composable
private fun Title(icon: ImageVector, text: String, modifier: Modifier = Modifier) = Row(modifier, Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
    Icon(icon, null, Modifier.size(24.dp), MaterialTheme.colorScheme.primary)
    Text(text, style = MaterialTheme.typography.titleLarge)
}

@Composable
private fun Hint(text: String) = Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)

@Composable
private fun Days(day: Int, onPick: (Int) -> Unit, modifier: Modifier) {
    var open by rememberSaveable { mutableStateOf(false) }
    @Composable
    fun name(d: Int) = when (d) {
        0 -> stringResource(R.string.timer_today)
        1 -> stringResource(R.string.timer_tomorrow)
        else -> pluralStringResource(R.plurals.timer_in_days, d, d)
    }
    ExposedDropdownMenuBox(open, { open = it }, modifier) {
        OutlinedTextField(name(day), {}, Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable), readOnly = true, singleLine = true, label = { Text(stringResource(R.string.timer_day_field)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(open) }, shape = RoundedCornerShape(16.dp))
        ExposedDropdownMenu(open, { open = false }) { for (d in 0..30) DropdownMenuItem({ Text(name(d)) }, { onPick(d); open = false }) }
    }
}

@Composable
private fun Minutes(onClose: () -> Unit, onSet: (Int) -> Unit) {
    var typed by rememberSaveable { mutableStateOf("") }
    val m = typed.toIntOrNull()?.takeIf { it in 1..1440 }
    AlertDialog(onClose, { Button({ m?.let(onSet) }, enabled = m != null) { Text(stringResource(R.string.timer_custom_set)) } },
        dismissButton = { TextButton(onClose) { Text(stringResource(R.string.action_cancel)) } },
        title = { Text(stringResource(R.string.timer_custom_title)) },
        text = {
            OutlinedTextField(typed, { typed = it.filter(Char::isDigit).take(4) }, suffix = { Text(stringResource(R.string.timer_custom_suffix)) }, supportingText = { Text(stringResource(R.string.timer_custom_helper)) },
                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(16.dp))
        })
}

/** `HH:MM`, always of 24 hours: it is the server's clock, and that one counts so. */
@Composable
fun TimeDialog(title: String, first: String, onClose: () -> Unit, onSet: (String) -> Unit) {
    val t = rememberTimePickerState(first.substringBefore(':').toInt(), first.substringAfter(':').toInt(), is24Hour = true)
    // Sideways there is no room for the clock face.
    val low = LocalConfiguration.current.screenHeightDp < 520
    AlertDialog(onClose, { Button({ onSet("%02d:%02d".format(java.util.Locale.ROOT, t.hour, t.minute)) }) { Text(stringResource(R.string.action_ok)) } },
        dismissButton = { TextButton(onClose) { Text(stringResource(R.string.action_cancel)) } },
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = { if (low) TimeInput(t) else TimePicker(t) })
}
