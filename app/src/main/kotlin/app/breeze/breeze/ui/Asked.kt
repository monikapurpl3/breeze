@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package app.breeze.breeze.ui

import android.content.ClipData
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.NetworkPing
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import app.breeze.breeze.Breeze
import app.breeze.breeze.Level
import app.breeze.breeze.Likes
import app.breeze.breeze.R
import app.breeze.breeze.Screen
import kotlinx.coroutines.launch

/** Ask when the page opens, and have it forgotten when it is left. */
@Composable
private fun Ask(vararg what: String) = DisposableEffect(Unit) {
    what.forEach { Breeze.act(it) }
    onDispose { Breeze.act("done") }
}

@Composable
private fun Wrong(text: String) {
    val scheme = MaterialTheme.colorScheme
    Text(text, Modifier.fillMaxWidth().background(scheme.errorContainer, RoundedCornerShape(20.dp)).padding(16.dp).semantics { liveRegion = LiveRegionMode.Polite }, scheme.onErrorContainer)
}

@Composable
private fun Hint(text: String, modifier: Modifier = Modifier) = Text(text, modifier.semantics { liveRegion = LiveRegionMode.Polite }, MaterialTheme.colorScheme.onSurfaceVariant)

// ---- one unit more -----------------------------------------------------------------------------

@Composable
fun AddPage(screen: Screen) {
    val way = LocalWay.current
    val haptics = LocalHaptics.current
    var ip by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var token by rememberSaveable { mutableStateOf("") }
    var key by rememberSaveable { mutableStateOf("") }
    var account by rememberSaveable { mutableStateOf("") }
    // Not saved anywhere, not even across a turn of the screen.
    var password by remember { mutableStateOf("") }
    var have by rememberSaveable { mutableStateOf(false) }
    val before by rememberSaveable { mutableLongStateOf(screen.saved) }
    val s = screen.asked.scan
    Ask("scan")
    LaunchedEffect(screen.saved) { if (screen.saved > before) { haptics.success(); way.back() } }
    Page(stringResource(R.string.home_add_a_unit), screen) {
        Section(stringResource(R.string.home_scan_title), inside = PaddingValues(vertical = 16.dp)) {
            val inside = Modifier.padding(horizontal = 18.dp)
            when {
                s == null || s.busy -> { Hint(stringResource(R.string.home_scanning), inside); LinearProgressIndicator(inside.fillMaxWidth()) }
                s.error != null -> Hint(stringResource(R.string.home_scan_failed, s.error), inside)
                s.found.isEmpty() -> Hint(stringResource(R.string.home_scan_none_found), inside)
                else -> for (f in s.found) Line(Icons.Rounded.AcUnit, f.ip, if (f.needsKey) stringResource(R.string.app_needs_key) else if (f.known) stringResource(R.string.home_scan_already_added) else f.ssid) {
                    if (!f.known || f.needsKey) FilledTonalButton({ haptics.select(); ip = f.ip }) { Text(stringResource(R.string.action_add)) }
                }
            }
            TextButton({ Breeze.act("scan") }, inside, enabled = s?.busy == false) { Icon(Icons.Rounded.Refresh, null, Modifier.size(18.dp)); Text(stringResource(R.string.home_scan_rescan), Modifier.padding(start = 8.dp)) }
        }
        Section(stringResource(R.string.home_add_by_ip_title)) {
            val round = RoundedCornerShape(18.dp)
            val plain = KeyboardOptions(keyboardType = KeyboardType.Ascii, autoCorrectEnabled = false, imeAction = ImeAction.Next)
            OutlinedTextField(ip, { ip = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.home_unit_ip_field)) }, singleLine = true, shape = round, keyboardOptions = plain.copy(keyboardType = KeyboardType.Uri))
            OutlinedTextField(name, { name = it.take(64) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.home_name_optional_field)) }, singleLine = true, shape = round, keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Next))
            Hint(stringResource(R.string.app_midea_hint))
            OutlinedTextField(account, { account = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.app_midea_account)) }, singleLine = true, shape = round, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, autoCorrectEnabled = false, imeAction = ImeAction.Next))
            OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.app_midea_password)) }, singleLine = true, shape = round, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false, imeAction = ImeAction.Done))
            if (!have) TextButton({ haptics.select(); have = true }) { Text(stringResource(R.string.app_have_key)) }
            else {
                OutlinedTextField(token, { token = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.app_token)) }, singleLine = true, shape = round, keyboardOptions = plain)
                OutlinedTextField(key, { key = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.app_key)) }, singleLine = true, shape = round, keyboardOptions = plain)
            }
            val busy = s?.adding == true
            Button({ Breeze.act("add_unit", "ip" to ip, "name" to name, "token" to token, "key" to key, "account" to account, "password" to password) }, Modifier.fillMaxWidth().height(54.dp), enabled = ip.isNotBlank() && !busy) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Text(stringResource(if (busy) R.string.home_discovering else R.string.action_add), Modifier.padding(start = if (busy) 10.dp else 0.dp))
            }
        }
    }
}

// ---- who is let in --------------------------------------------------------------------------------

@Composable
fun DevicesPage(screen: Screen) {
    val haptics = LocalHaptics.current
    var code by rememberSaveable { mutableStateOf("") }
    var out by rememberSaveable { mutableStateOf<String?>(null) }
    var before by rememberSaveable { mutableLongStateOf(screen.saved) }
    val d = screen.asked.devices
    Ask("devices")
    LaunchedEffect(screen.saved) { if (screen.saved > before) { before = screen.saved; haptics.success(); code = "" } }
    fun letIn() { if (code.isNotBlank()) Breeze.act("let_in", "code" to code.trim()) }
    Page(stringResource(R.string.app_devices), screen) {
        d?.error?.let { Wrong(it) }
        if (d?.error == null) Section(stringResource(R.string.app_let_in)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(code, { code = it.uppercase().take(9) }, Modifier.weight(1f), label = { Text(stringResource(R.string.app_code)) }, supportingText = { Text(stringResource(R.string.app_let_in_hint)) }, singleLine = true, shape = RoundedCornerShape(18.dp),
                    textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace), keyboardOptions = KeyboardOptions(KeyboardCapitalization.Characters, false, KeyboardType.Ascii, ImeAction.Done), keyboardActions = KeyboardActions { letIn() })
                Button(::letIn, enabled = code.isNotBlank()) { Text(stringResource(R.string.action_add)) }
            }
        }
        if (d == null || d.busy && d.all.isEmpty()) LinearProgressIndicator(Modifier.fillMaxWidth())
        else if (d.all.isNotEmpty()) Section(inside = PaddingValues(vertical = 8.dp)) {
            for (x in d.all) {
                val seen = x.seen?.let { stringResource(R.string.app_last_seen, DateUtils.getRelativeTimeSpanString(it * 1000, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)) } ?: stringResource(R.string.app_never_seen)
                val more = listOfNotNull(seen, if (x.me) stringResource(R.string.app_this_one) else null, if (x.login < 3) stringResource(R.string.app_old_login, x.login) else null)
                Line(Icons.Rounded.Smartphone, x.label, more.joinToString(" · ")) {
                    IconButton({ out = x.id }) { Icon(Icons.Rounded.DeleteOutline, "${stringResource(R.string.action_remove)}, ${x.label}") }
                }
            }
        }
    }
    d?.all?.find { it.id == out }?.let { x ->
        Sure(stringResource(R.string.app_remove_device_title, x.label), stringResource(R.string.app_remove_device_body), stringResource(R.string.action_remove), { out = null }, bad = true) { Breeze.act("put_out", "id" to x.id) }
    }
}

// ---- whether all is well ------------------------------------------------------------------------------

@Composable
private fun Level.tone() = when (this) { Level.PASSED -> Color(0xFF4CAF50); Level.WARNING -> Color(0xFFF0954B); Level.FAILED -> MaterialTheme.colorScheme.error; else -> MaterialTheme.colorScheme.onSurfaceVariant }
private fun Level.icon() = when (this) { Level.PASSED -> Icons.Rounded.CheckCircle; Level.WARNING -> Icons.Rounded.Warning; Level.FAILED -> Icons.Rounded.Error; else -> Icons.Rounded.Info }
@Composable
private fun Level.text() = stringResource(when (this) { Level.PASSED -> R.string.diag_level_passed; Level.WARNING -> R.string.diag_level_warning; Level.FAILED -> R.string.diag_level_failed; else -> R.string.diag_level_note })

@Composable
fun ChecksPage(screen: Screen) {
    val haptics = LocalHaptics.current
    val c = screen.asked.checks
    val busy = c?.busy == true
    Ask()
    LaunchedEffect(busy) { if (c != null && !busy) { if (c.all.any { it.level == Level.FAILED }) haptics.failure() else haptics.success() } }
    Page(stringResource(R.string.diag_title), screen) {
        Button({ haptics.select(); Breeze.act("check") }, Modifier.fillMaxWidth().height(56.dp), enabled = !busy) {
            if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Icon(Icons.Rounded.PlayArrow, null)
            Text(stringResource(if (busy) R.string.diag_running else R.string.diag_run), Modifier.padding(start = 10.dp), style = MaterialTheme.typography.titleMedium)
        }
        if (c == null) return@Page Hint(stringResource(R.string.diag_intro, stringResource(R.string.diag_run)), Modifier.padding(8.dp))
        // Each heading with what belongs to it.
        val groups = c.all.fold(mutableListOf<MutableList<app.breeze.breeze.Check>>()) { all, x -> if (x.level == Level.HEADING || all.isEmpty()) all.add(mutableListOf(x)) else all.last().add(x); all }
        // What came of it is what somebody wants to know first.
        val sum = groups.lastOrNull()?.takeIf { !busy }
        for (g in listOfNotNull(sum) + groups.filter { it !== sum }) Section(g[0].what.takeIf { g[0].level == Level.HEADING }, inside = PaddingValues(vertical = 16.dp, horizontal = 18.dp)) {
            for (x in g) if (x.level != Level.HEADING) Row(Modifier.semantics(mergeDescendants = true) {}, Arrangement.spacedBy(14.dp)) {
                Icon(x.level.icon(), x.level.text(), Modifier.size(22.dp), x.level.tone())
                Column { Text(x.what); if (x.how.isNotEmpty()) Text(x.how, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}

// ---- for nerds --------------------------------------------------------------------------------------------

@Composable
fun NerdPage(screen: Screen) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHaptics.current
    var inside by rememberSaveable { mutableStateOf(false) }
    val r = screen.asked.report
    Ask("report")
    Page(stringResource(R.string.nerd_title), screen, {
        if (!inside) {
            IconButton({ Breeze.act("report") }) { Icon(Icons.Rounded.Refresh, stringResource(R.string.nerd_refresh)) }
            IconButton({ scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Breeze", r?.raw.orEmpty()))); haptics.success() } }, enabled = !r?.raw.isNullOrEmpty()) { Icon(Icons.Rounded.ContentCopy, stringResource(R.string.nerd_copy_all)) }
        }
    }) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf(R.string.nerd_tab_system, R.string.nerd_tab_internal).forEachIndexed { i, t -> SegmentedButton(inside == (i == 1), { haptics.select(); inside = i == 1 }, SegmentedButtonDefaults.itemShape(i, 2)) { Text(stringResource(t)) } }
        }
        if (inside) return@Page Internal(screen.likes)
        r?.error?.let { Wrong(stringResource(R.string.nerd_load_failed, it)) }
        if (r == null || r.busy && r.all.isEmpty()) LinearProgressIndicator(Modifier.fillMaxWidth())
        SelectionContainer {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                for (s in r?.all.orEmpty()) Section(s.title) {
                    for ((what, how) in s.lines) Row(Modifier.semantics(mergeDescendants = true) {}, Arrangement.spacedBy(12.dp)) {
                        Text(what, Modifier.weight(.42f), MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                        Text(how, Modifier.weight(.58f), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

private val swatches = listOf(0x4FD1C5 to R.string.internal_swatch_teal, 0x4D97EA to R.string.internal_swatch_blue, 0x5C6BC0 to R.string.internal_swatch_indigo, 0x9D7CD8 to R.string.internal_swatch_lavender,
    0xE0507C to R.string.internal_swatch_pink, 0xE2504A to R.string.internal_swatch_red, 0xF0954B to R.string.internal_swatch_orange, 0xE0B93A to R.string.internal_swatch_amber,
    0x5FC768 to R.string.internal_swatch_green, 0x7F9CB5 to R.string.internal_swatch_slate, 0x8D6E63 to R.string.internal_swatch_brown, 0x9E9E9E to R.string.internal_swatch_grey)
private val paletteNames = mapOf("tonalSpot" to R.string.internal_variant_tonal_spot, "vibrant" to R.string.internal_variant_vibrant, "expressive" to R.string.internal_variant_expressive, "content" to R.string.internal_variant_content,
    "fidelity" to R.string.internal_variant_fidelity, "rainbow" to R.string.internal_variant_rainbow, "fruitSalad" to R.string.internal_variant_fruit_salad, "neutral" to R.string.internal_variant_neutral, "monochrome" to R.string.internal_variant_monochrome)

/** Settings nobody needs, kept out of the way. */
@Composable
private fun Internal(likes: Likes) {
    val haptics = LocalHaptics.current
    val scheme = MaterialTheme.colorScheme
    var resetting by rememberSaveable { mutableStateOf(false) }
    Section(stringResource(R.string.internal_colours)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf(R.string.app_wallpaper, R.string.internal_colour_source_mine).forEachIndexed { i, t ->
                SegmentedButton((likes.colour != null) == (i == 1), { haptics.select(); Breeze.likes(likes.copy(colour = if (i == 0) null else likes.colour ?: swatches[0].first)) }, SegmentedButtonDefaults.itemShape(i, 2)) { Text(stringResource(t), maxLines = 1) }
            }
        }
        Text(stringResource(if (likes.colour == null) R.string.internal_colour_wallpaper_hint else R.string.internal_colour_mine_hint), color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        if (likes.colour != null) {
            FlowRow(Modifier.selectableGroup(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
                for ((c, name) in swatches) {
                    val now = likes.colour == c
                    val said = stringResource(name)
                    Box(Modifier.size(48.dp).clip(CircleShape).selectable(now, role = Role.RadioButton) { haptics.select(); Breeze.likes(likes.copy(colour = c)) }.clearAndSetSemantics { contentDescription = said }, Alignment.Center) {
                        Box(Modifier.size(if (now) 44.dp else 38.dp).background(Color(c or 0xFF000000.toInt()), CircleShape).border(if (now) 3.dp else 0.dp, if (now) scheme.onSurface else Color.Transparent, CircleShape), Alignment.Center) {
                            if (now) Icon(Icons.Rounded.Check, null, tint = Color.White)
                        }
                    }
                }
            }
            var hex by rememberSaveable(likes.colour) { mutableStateOf("#%06X".format(java.util.Locale.ROOT, likes.colour)) }
            val good = hex.trim().removePrefix("#").takeIf { it.length == 6 }?.toIntOrNull(16)
            OutlinedTextField(hex, { hex = it.take(7) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.internal_hex_label)) }, isError = good == null, supportingText = if (good == null) ({ Text(stringResource(R.string.internal_hex_error)) }) else null, singleLine = true, shape = RoundedCornerShape(18.dp),
                trailingIcon = { if (good != null && good != likes.colour) IconButton({ haptics.select(); Breeze.likes(likes.copy(colour = good)) }) { Icon(Icons.Rounded.Check, stringResource(R.string.internal_hex_use)) } },
                keyboardOptions = KeyboardOptions(KeyboardCapitalization.Characters, false, KeyboardType.Ascii, ImeAction.Done), keyboardActions = KeyboardActions { good?.let { Breeze.likes(likes.copy(colour = it)) } })
            var open by rememberSaveable { mutableStateOf(false) }
            ExposedDropdownMenuBox(open, { open = it }) {
                OutlinedTextField(stringResource(paletteNames[likes.palette] ?: R.string.internal_variant_tonal_spot), {}, Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable), readOnly = true, singleLine = true, label = { Text(stringResource(R.string.internal_colour_style)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(open) }, shape = RoundedCornerShape(18.dp))
                ExposedDropdownMenu(open, { open = false }) { for ((p, _) in palettes) DropdownMenuItem({ Text(stringResource(paletteNames.getValue(p))) }, { open = false; haptics.select(); Breeze.likes(likes.copy(palette = p)) }) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (c in listOf(scheme.primary, scheme.secondary, scheme.tertiary, scheme.primaryContainer, scheme.secondaryContainer, scheme.tertiaryContainer)) Box(Modifier.weight(1f).height(26.dp).background(c, CircleShape))
        }
    }
    Section(stringResource(R.string.internal_display), inside = PaddingValues(vertical = 16.dp)) {
        Choice(likes.addresses, Icons.Rounded.Lan, stringResource(R.string.internal_show_ip), stringResource(R.string.internal_show_ip_hint)) { Breeze.likes(likes.copy(addresses = it)) }
        Choice(likes.latency, Icons.Rounded.NetworkPing, stringResource(R.string.internal_show_latency), stringResource(R.string.app_latency_hint)) { Breeze.likes(likes.copy(latency = it)) }
        Choice(likes.haptics, Icons.Rounded.Vibration, stringResource(R.string.internal_vibration), stringResource(R.string.internal_vibration_hint)) { Breeze.likes(likes.copy(haptics = it)) }
    }
    Section(stringResource(R.string.internal_cat_facts)) {
        var text by rememberSaveable { mutableStateOf(likes.catFacts.joinToString("\n")) }
        val new = text.lines().map(String::trim).filter(String::isNotEmpty)
        Text(stringResource(R.string.internal_cat_facts_hint), color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().heightIn(min = 120.dp), placeholder = { Text(stringResource(R.string.internal_cat_facts_example)) }, shape = RoundedCornerShape(18.dp))
        Button({ haptics.success(); Breeze.likes(likes.copy(catFacts = new)) }, enabled = new != likes.catFacts) { Text(stringResource(R.string.internal_save_facts)) }
        Row(Modifier.fillMaxWidth().selectable(likes.usualCatFacts, role = Role.Switch) { haptics.select(); Breeze.likes(likes.copy(usualCatFacts = !likes.usualCatFacts)) }, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(stringResource(R.string.internal_keep_built_in)); Text(pluralStringResource(R.plurals.internal_keep_built_in_hint, 40, 40), color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
            androidx.compose.material3.Switch(likes.usualCatFacts, null)
        }
    }
    TextButton({ resetting = true }) { Text(stringResource(R.string.internal_reset)) }
    if (resetting) Sure(stringResource(R.string.internal_reset_title), stringResource(R.string.app_reset_body), stringResource(R.string.internal_reset_confirm), { resetting = false }) {
        Breeze.likes(Likes(theme = likes.theme, black = likes.black, fahrenheit = likes.fahrenheit, beep = likes.beep, language = likes.language))
    }
}
