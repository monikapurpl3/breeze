@file:OptIn(ExperimentalMaterial3Api::class)

package app.breeze.breeze.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.breeze.breeze.Breeze
import app.breeze.breeze.Card
import app.breeze.breeze.R
import app.breeze.breeze.Screen
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

@Composable
fun Home(screen: Screen) {
    val haptics = LocalHaptics.current
    val snack = remember { SnackbarHostState() }
    var timing by rememberSaveable { mutableStateOf<String?>(null) }
    var naming by rememberSaveable { mutableStateOf<String?>(null) }
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    // Every note is said once, also after the phone was turned.
    var said by rememberSaveable { mutableStateOf(screen.note?.n ?: 0L) }
    LaunchedEffect(screen.note) {
        val n = screen.note?.takeIf { it.n > said } ?: return@LaunchedEffect
        said = n.n
        if (n.bad) haptics.failure()
        snack.currentSnackbarData?.dismiss()
        snack.showSnackbar(n.text, duration = if (n.bad) SnackbarDuration.Long else SnackbarDuration.Short)
    }
    Scaffold(
        topBar = { TopAppBar({ Text("Breeze") }) },
        snackbarHost = { SnackbarHost(snack) },
    ) { edges ->
        Column(Modifier.fillMaxSize().padding(edges)) {
            Lost(screen.lost)
            // What was last time, for the moment until it is known what is;
            // if that lasts, it fades, so that nobody takes it for now.
            val fade by animateFloatAsState(if (screen.stale) .55f else 1f, tween(500, if (screen.stale) 900 else 0), label = "stale")
            Box(Modifier.weight(1f).alpha(fade)) {
                if (screen.units.isEmpty()) Nothing(screen.stale)
                else Pager(screen, { timing = it.id }, { naming = it.id }, { removing = it.id })
            }
        }
    }
    fun of(id: String?) = screen.units.find { it.id == id }
    of(timing)?.let { TimerSheet(it) { timing = null } }
    of(naming)?.let { Rename(it) { naming = null } }
    of(removing)?.let { c ->
        AlertDialog({ removing = null }, {
            Button({ Breeze.act("remove", "unit" to c.id); removing = null }) { Text(stringResource(R.string.action_remove)) }
        }, dismissButton = { TextButton({ removing = null }) { Text(stringResource(R.string.action_cancel)) } },
            title = { Text(stringResource(R.string.home_remove_title)) }, text = { Text(stringResource(R.string.home_remove_body, c.name)) })
    }
}

@Composable
private fun Lost(why: String?) {
    val scheme = MaterialTheme.colorScheme
    // It goes on saying the last one while it folds away.
    var text by remember { mutableStateOf("") }
    if (why != null) text = why
    AnimatedVisibility(why != null) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).background(scheme.errorContainer, RoundedCornerShape(20.dp)).padding(start = 16.dp, end = 4.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Icon(Icons.Rounded.CloudOff, null, Modifier.size(20.dp), scheme.onErrorContainer)
            Text(text, Modifier.weight(1f).padding(vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Polite }, scheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium)
            TextButton({ Breeze.act("again") }) { Text(stringResource(R.string.action_retry), color = scheme.onErrorContainer) }
        }
    }
}

@Composable
private fun Nothing(stale: Boolean) = Column(Modifier.fillMaxSize().padding(32.dp), Arrangement.spacedBy(16.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
    Text(stringResource(if (stale) R.string.home_reaching_server else R.string.home_no_units), style = MaterialTheme.typography.bodyLarge)
}

@Composable
private fun Pager(screen: Screen, onTimer: (Card) -> Unit, onRename: (Card) -> Unit, onRemove: (Card) -> Unit) {
    val haptics = LocalHaptics.current
    val units = screen.units
    val first = units.indexOfFirst { it.id == screen.seen }.coerceAtLeast(0)
    val pager = rememberPagerState(first) { units.size }
    val ids by androidx.compose.runtime.rememberUpdatedState(units.map { it.id })
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.distinctUntilChanged().drop(1).collect { ids.getOrNull(it)?.let { id -> Breeze.act("seen", "unit" to id) } }
    }
    LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.distinctUntilChanged().drop(1).collect { haptics.tick() } }
    Column(Modifier.fillMaxSize()) {
        HorizontalPager(pager, Modifier.weight(1f), beyondViewportPageCount = 1, key = { units[it].id }) { i ->
            val c = units[i]
            if (c.known) UnitPage(c, { onTimer(c) }, { onRename(c) }, { onRemove(c) })
            else Unknown(c, onRename, onRemove)
        }
        if (units.size > 1) Dots(pager, units)
    }
}

/** One that has never said anything. */
@Composable
private fun Unknown(c: Card, onRename: (Card) -> Unit, onRemove: (Card) -> Unit) = Column(Modifier.fillMaxSize().padding(32.dp), Arrangement.spacedBy(12.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
    Text(c.name, style = MaterialTheme.typography.headlineSmall)
    Text(stringResource(if (c.online) R.string.home_tile_connecting else R.string.state_offline), color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row {
        TextButton({ onRename(c) }) { Text(stringResource(R.string.action_rename)) }
        TextButton({ onRemove(c) }) { Text(stringResource(R.string.action_remove)) }
    }
}

@Composable
private fun Dots(pager: PagerState, units: List<Card>) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val at = pager.currentPage.coerceIn(units.indices)
    val said = stringResource(R.string.home_unit_position, units.size, at + 1, units[at].name)
    Row(Modifier.fillMaxWidth().padding(bottom = 2.dp), Arrangement.Center, Alignment.CenterVertically) {
        IconButton({ scope.launch { pager.animateScrollToPage(at - 1) } }, enabled = at > 0) { Icon(Icons.Rounded.ChevronLeft, stringResource(R.string.home_previous_unit)) }
        Row(Modifier.clearAndSetSemantics { contentDescription = said; liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(6.dp)) {
            units.indices.forEach { i ->
                val wide by animateDpAsState(if (i == at) 24.dp else 8.dp, give(), label = "dot")
                Box(Modifier.width(wide.coerceAtLeast(6.dp)).height(8.dp).background(if (i == at) scheme.primary else scheme.outlineVariant, CircleShape))
            }
        }
        IconButton({ scope.launch { pager.animateScrollToPage(at + 1) } }, enabled = at < units.lastIndex) { Icon(Icons.Rounded.ChevronRight, stringResource(R.string.home_next_unit)) }
    }
}

@Composable
private fun Rename(c: Card, onClose: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(c.name) }
    AlertDialog(onClose, {
        Button({ Breeze.act("rename", "unit" to c.id, "name" to name.trim()); onClose() }, enabled = name.isNotBlank() && name.trim() != c.name) { Text(stringResource(R.string.action_save)) }
    }, dismissButton = { TextButton(onClose) { Text(stringResource(R.string.action_cancel)) } },
        title = { Text(stringResource(R.string.home_rename_title)) },
        text = { OutlinedTextField(name, { if (it.length <= 64) name = it }, label = { Text(stringResource(R.string.home_name_field)) }, singleLine = true, shape = RoundedCornerShape(16.dp)) })
}
