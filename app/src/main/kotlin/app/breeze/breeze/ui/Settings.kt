package app.breeze.breeze.ui

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.breeze.breeze.Breeze
import app.breeze.breeze.Look
import app.breeze.breeze.R
import app.breeze.breeze.Screen
import app.breeze.breeze.ServerRow

/** The languages Breeze speaks, each by its own name. */
private val languages = listOf("en" to "English", "fr" to "Français", "hr" to "Hrvatski", "it" to "Italiano", "sl" to "Slovenščina", "sr" to "Српски", "zh" to "中文（简体）")

/** The one chosen for the app: Android's to remember from 13 on, and ours before. */
private fun chosen(context: Context, own: String?): String? =
    if (Build.VERSION.SDK_INT >= 33) context.getSystemService(LocaleManager::class.java).applicationLocales.let { if (it.isEmpty) null else it[0].language } else own

@Composable
fun Choice(on: Boolean, icon: ImageVector, title: String, hint: String, onChange: (Boolean) -> Unit) {
    val haptics = LocalHaptics.current
    Line(icon, title, hint, Modifier.toggleable(on, role = Role.Switch) { haptics.select(); onChange(it) }) { Switch(on, null) }
}

@Composable
fun SettingsPage(screen: Screen) {
    val way = LocalWay.current
    val haptics = LocalHaptics.current
    val context = LocalContext.current
    val activity = LocalActivity.current
    val likes = screen.likes
    val here = screen.servers.find { it.active }
    var language by rememberSaveable { mutableStateOf(false) }
    var asking by rememberSaveable { mutableStateOf<String?>(null) }
    val now = chosen(context, likes.language)
    val none = PaddingValues(vertical = 8.dp)
    Page(stringResource(R.string.settings_title), screen) {
        Section(inside = none) {
            val more = if (screen.servers.size > 1) "\n" + pluralStringResource(R.plurals.settings_servers_saved, screen.servers.size, screen.servers.size) else ""
            Line(Icons.Rounded.Dns, stringResource(R.string.settings_server), (here?.let { if (it.name in it.url) it.url else "${it.name}\n${it.url}" } ?: "–") + more, onClick = { way.to("servers") }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null) }
            Line(Icons.Rounded.Smartphone, stringResource(R.string.settings_this_device), here?.label)
            Line(Icons.Rounded.Devices, stringResource(R.string.app_devices), stringResource(R.string.app_devices_hint), onClick = { way.to("devices") }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null) }
        }
        Heading(stringResource(R.string.settings_display), Modifier.padding(start = 6.dp, top = 8.dp))
        Section(inside = none) {
            Line(Icons.Rounded.Translate, stringResource(R.string.language), languages.find { it.first == now }?.second ?: stringResource(R.string.language_system), onClick = { language = true })
            Line(Icons.Rounded.Brightness6, stringResource(R.string.settings_theme), stringResource(R.string.settings_theme_hint))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                Look.entries.forEachIndexed { i, l ->
                    SegmentedButton(likes.theme == l, { haptics.select(); Breeze.likes(likes.copy(theme = l)) }, SegmentedButtonDefaults.itemShape(i, 3)) {
                        Text(stringResource(when (l) { Look.System -> R.string.settings_theme_system; Look.Light -> R.string.settings_theme_light; Look.Dark -> R.string.settings_theme_dark }), maxLines = 1)
                    }
                }
            }
            Choice(likes.black, Icons.Rounded.Contrast, stringResource(R.string.settings_pure_black), stringResource(R.string.settings_pure_black_hint)) { Breeze.likes(likes.copy(black = it)) }
            Line(Icons.Rounded.Thermostat, stringResource(R.string.settings_temp_unit), stringResource(R.string.settings_temp_unit_hint)) {
                SingleChoiceSegmentedButtonRow {
                    listOf(false to "°C", true to "°F").forEachIndexed { i, (f, name) -> SegmentedButton(likes.fahrenheit == f, { haptics.select(); Breeze.likes(likes.copy(fahrenheit = f)) }, SegmentedButtonDefaults.itemShape(i, 2), icon = {}) { Text(name) } }
                }
            }
        }
        Heading(stringResource(R.string.settings_behaviour), Modifier.padding(start = 6.dp, top = 8.dp))
        Section(inside = none) {
            Choice(likes.beep, Icons.AutoMirrored.Rounded.VolumeUp, stringResource(R.string.settings_beep), stringResource(R.string.settings_beep_hint)) { Breeze.likes(likes.copy(beep = it)) }
        }
        Section(inside = none) {
            Line(Icons.Rounded.Refresh, stringResource(R.string.settings_repair), stringResource(R.string.settings_repair_hint), onClick = { asking = "pair" })
            Line(Icons.Rounded.SwapHoriz, stringResource(R.string.settings_forget_server), stringResource(R.string.settings_forget_server_hint), ink = MaterialTheme.colorScheme.error, onClick = { asking = "forget" })
        }
        Section(inside = none) {
            Seven({ way.to("nerd") }) { onTap -> Line(Icons.Rounded.Info, "Breeze", app.breeze.breeze.version(context), onClick = onTap) }
            Line(Icons.Rounded.Description, stringResource(R.string.settings_licences), stringResource(R.string.settings_licences_hint), onClick = { way.to("licences") })
        }
    }
    if (language) AlertDialog({ language = false }, {}, title = { Text(stringResource(R.string.language)) }, text = {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            for ((tag, name) in listOf<Pair<String?, String>>(null to stringResource(R.string.language_system)) + languages) {
                Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).selectable(tag == now, role = Role.RadioButton) {
                    haptics.select(); language = false
                    if (Build.VERSION.SDK_INT >= 33) context.getSystemService(LocaleManager::class.java).applicationLocales = if (tag == null) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
                    else { Breeze.likes(likes.copy(language = tag)); activity?.recreate() }
                }, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { RadioButton(tag == now, null); Text(name, style = MaterialTheme.typography.bodyLarge) }
            }
        }
    })
    when (asking) {
        "pair" -> Sure(stringResource(R.string.settings_repair_title), stringResource(R.string.app_repair_body), stringResource(R.string.settings_confirm), { asking = null }) { way.home(); Breeze.act("re_pair") }
        "forget" -> Sure(stringResource(R.string.settings_forget_server_title), stringResource(R.string.settings_forget_server_body), stringResource(R.string.settings_confirm), { asking = null }, bad = true) { way.home(); here?.let { Breeze.act("forget_server", "id" to it.id) } }
    }
}

/** Seven taps, one soon after the other, and a word when it gets close. */
@Composable
private fun Seven(onDone: () -> Unit, line: @Composable (() -> Unit) -> Unit) {
    val haptics = LocalHaptics.current
    var n by remember { mutableIntStateOf(0) }
    var last by remember { mutableLongStateOf(0) }
    Column {
        line {
            val now = System.currentTimeMillis()
            n = if (now - last > 2_000) 1 else n + 1
            last = now
            if (n >= 7) { n = 0; haptics.success(); onDone() } else if (n >= 4) haptics.tick()
        }
        if (n >= 4) Text(if (n == 6) stringResource(R.string.settings_nerd_one_more_tap) else pluralStringResource(R.plurals.settings_nerd_taps_left, 7 - n, 7 - n),
            Modifier.padding(start = 58.dp, end = 18.dp, bottom = 10.dp).semantics { liveRegion = LiveRegionMode.Polite }, MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun ServersPage(screen: Screen) {
    val way = LocalWay.current
    val haptics = LocalHaptics.current
    var naming by rememberSaveable { mutableStateOf<String?>(null) }
    var forgetting by rememberSaveable { mutableStateOf<String?>(null) }
    var adding by rememberSaveable { mutableStateOf(false) }
    Page(stringResource(R.string.servers_title), screen) {
        Section(inside = PaddingValues(vertical = 8.dp)) {
            if (screen.servers.isEmpty()) Text(stringResource(R.string.servers_empty), Modifier.padding(18.dp))
            for (s in screen.servers) One(s, { if (!s.active) { haptics.select(); way.home(); Breeze.act("to_server", "id" to s.id) } }, { naming = s.id }) { forgetting = s.id }
        }
        Section(inside = PaddingValues(vertical = 8.dp)) {
            Line(Icons.Rounded.AddCircleOutline, stringResource(R.string.servers_add), stringResource(R.string.servers_add_hint), onClick = { way.home(); Breeze.act("add_server") })
        }
        screen.servers.find { it.active }?.let { s ->
            Section(stringResource(R.string.internal_connection), inside = PaddingValues(vertical = 14.dp)) {
                Line(Icons.Rounded.Dns, stringResource(R.string.internal_main_address), s.url)
                for (u in s.urls.drop(1)) Line(Icons.Rounded.Link, u) {
                    IconButton({ haptics.select(); Breeze.serverAt(s.id, s.urls - u) }) { Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.internal_fallback_remove, u)) }
                }
                Line(Icons.Rounded.AddLink, stringResource(R.string.internal_add_fallback), stringResource(R.string.app_addresses_hint), onClick = { adding = true })
            }
        }
    }
    screen.servers.find { it.active && adding }?.let { s ->
        var url by rememberSaveable { mutableStateOf("") }
        AlertDialog({ adding = false }, { Button({ Breeze.serverAt(s.id, s.urls + url.trim()); adding = false }, enabled = url.isNotBlank()) { Text(stringResource(R.string.action_add)) } },
            dismissButton = { TextButton({ adding = false }) { Text(stringResource(R.string.action_cancel)) } }, title = { Text(stringResource(R.string.internal_fallback_dialog_title)) },
            text = { OutlinedTextField(url, { url = it }, label = { Text(stringResource(R.string.internal_address_label)) }, supportingText = { Text(stringResource(R.string.internal_address_hint)) }, singleLine = true, shape = RoundedCornerShape(16.dp), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false)) })
    }
    screen.servers.find { it.id == naming }?.let { s ->
        var name by rememberSaveable(s.id) { mutableStateOf(s.name) }
        AlertDialog({ naming = null }, { Button({ Breeze.act("rename_server", "id" to s.id, "name" to name.trim()); naming = null }, enabled = name.isNotBlank()) { Text(stringResource(R.string.action_save)) } },
            dismissButton = { TextButton({ naming = null }) { Text(stringResource(R.string.action_cancel)) } }, title = { Text(stringResource(R.string.servers_rename_title)) },
            text = { OutlinedTextField(name, { name = it.take(64) }, label = { Text(stringResource(R.string.servers_name)) }, supportingText = { Text(stringResource(R.string.servers_name_helper)) }, singleLine = true, shape = RoundedCornerShape(16.dp)) })
    }
    screen.servers.find { it.id == forgetting }?.let { s ->
        Sure(stringResource(R.string.servers_forget_title, s.name), stringResource(R.string.servers_forget_body), stringResource(R.string.servers_forget), { forgetting = null }, bad = true) {
            if (s.active) way.home()
            Breeze.act("forget_server", "id" to s.id)
        }
    }
}

@Composable
private fun One(s: ServerRow, onGo: () -> Unit, onRename: () -> Unit, onForget: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    Line(if (s.active) Icons.Rounded.CheckCircle else Icons.Rounded.Dns, s.name, "${s.url}\n" + stringResource(R.string.servers_detail, s.label, stringResource(R.string.servers_paired), s.login), onClick = onGo) {
        IconButton({ menu = true }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.unit_more_options, s.name), tint = scheme.onSurfaceVariant) }
        DropdownMenu(menu, { menu = false }, shape = RoundedCornerShape(20.dp)) {
            DropdownMenuItem({ Text(stringResource(R.string.action_rename)) }, { menu = false; onRename() })
            DropdownMenuItem({ Text(stringResource(R.string.servers_forget)) }, { menu = false; onForget() })
        }
    }
}
