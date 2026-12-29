@file:OptIn(ExperimentalMaterial3Api::class)

package app.breeze.breeze.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Troubleshoot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import app.breeze.breeze.Breeze
import app.breeze.breeze.Card
import app.breeze.breeze.R
import app.breeze.breeze.Screen
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

@Composable
fun Home(screen: Screen) {
    val snack = rememberNotes(screen.note)
    var timing by rememberSaveable { mutableStateOf<String?>(null) }
    var naming by rememberSaveable { mutableStateOf<String?>(null) }
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    // Decided by the space there is, never by the kind of device.
    val window = LocalWindowInfo.current.containerDpSize
    val low = window.height < 480.dp
    Scaffold(
        // Held sideways, a phone has no height to spare for a title: its
        // buttons are beside the dots then.
        topBar = { if (!low) TopAppBar({ Title(screen) }, actions = { Ways() }) },
        snackbarHost = { SnackbarHost(snack) },
    ) { edges ->
        Column(Modifier.fillMaxSize().padding(edges)) {
            Lost(screen.lost)
            // What was last time, for the moment until it is known what is;
            // if that lasts, it fades, so that nobody takes it for now.
            val fade by animateFloatAsState(if (screen.stale && screen.units.isNotEmpty()) .55f else 1f, tween(500, if (screen.stale) 3_000 else 0), label = "stale")
            BoxWithConstraints(Modifier.weight(1f).alpha(fade)) {
                @Composable
                fun page(c: Card) = if (c.known) UnitPage(c, { timing = c.id }, { naming = c.id }, { removing = c.id }) else Unknown(c, { naming = it.id }) { removing = it.id }
                when {
                    screen.units.isEmpty() -> if (screen.stale) LoadingCat(stringResource(R.string.home_reaching_server)) else Nothing()
                    maxWidth >= 720.dp && maxHeight >= 440.dp -> Beside(screen, (maxWidth * .32f).coerceIn(280.dp, 360.dp)) { page(it) }
                    else -> Pager(screen, low) { page(it) }
                }
            }
            if (low && screen.units.size < 2) Row(Modifier.fillMaxWidth(), Arrangement.End) { Ways() }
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
private fun Nothing() = Column(Modifier.fillMaxSize().padding(32.dp), Arrangement.spacedBy(16.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
    val way = LocalWay.current
    Text(stringResource(R.string.home_no_units), style = MaterialTheme.typography.bodyLarge)
    Button({ way.to("add") }) { Icon(Icons.Rounded.Add, null); Text(stringResource(R.string.home_add_a_unit), Modifier.padding(start = 8.dp)) }
}

@Composable
private fun Title(screen: Screen) = Column {
    Text("Breeze")
    screen.took?.let { Text("$it ms", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall) }
}

/** To the other pages. */
@Composable
private fun Ways() {
    val way = LocalWay.current
    IconButton({ way.to("add") }) { Icon(Icons.Rounded.Add, stringResource(R.string.home_add_a_unit)) }
    IconButton({ way.to("programs") }) { Icon(Icons.Rounded.Schedule, stringResource(R.string.programs_title)) }
    IconButton({ way.to("checks") }) { Icon(Icons.Rounded.Troubleshoot, stringResource(R.string.diag_title)) }
    IconButton({ way.to("settings") }) { Icon(Icons.Rounded.Settings, stringResource(R.string.settings_title)) }
}

/** Somebody came here by a widget, for its unit. */
@Composable
private fun Wanted(go: suspend (String) -> Unit) {
    val wanted by Breeze.wanted.collectAsState()
    LaunchedEffect(wanted) { wanted?.let { go(it); Breeze.wanted.value = null } }
}

@Composable
private fun Pager(screen: Screen, low: Boolean, page: @Composable (Card) -> Unit) {
    val haptics = LocalHaptics.current
    val units = screen.units
    val pager = rememberPagerState(units.indexOfFirst { it.id == screen.seen }.coerceAtLeast(0)) { units.size }
    val ids by rememberUpdatedState(units.map { it.id })
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.distinctUntilChanged().drop(1).collect { ids.getOrNull(it)?.let { id -> Breeze.act("seen", "unit" to id) } }
    }
    Wanted { id -> pager.scrollToPage(units.indexOfFirst { it.id == id }.coerceAtLeast(0)) }
    LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.distinctUntilChanged().drop(1).collect { haptics.tick() } }
    // The neighbours are made ready once this one is on the screen.
    var more by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { delay(600); more = 1 }
    Column(Modifier.fillMaxSize()) {
        HorizontalPager(pager, Modifier.weight(1f), beyondViewportPageCount = more, key = { units[it].id }) { page(units[it]) }
        if (units.size > 1) Box(Modifier.fillMaxWidth()) {
            Dots(pager, units)
            if (low) Row(Modifier.align(Alignment.CenterEnd)) { Ways() }
        }
    }
}

/** The units listed beside the one that was chosen; on a phone that folds like a book, one on each side of the fold. */
@Composable
private fun Beside(screen: Screen, wide: Dp, page: @Composable (Card) -> Unit) {
    val haptics = LocalHaptics.current
    val units = screen.units
    var chosen by rememberSaveable { mutableStateOf(screen.seen) }
    val now = units.find { it.id == chosen } ?: units.first()
    Wanted { chosen = it }
    val fold = rememberFold()
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.width(fold?.first ?: wide).fillMaxHeight().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp).selectableGroup(), Arrangement.spacedBy(6.dp)) {
            for (c in units) UnitTile(c, c == now) { if (c != now) { haptics.tick(); chosen = c.id; Breeze.act("seen", "unit" to c.id) } }
        }
        Spacer(Modifier.width(fold?.second ?: 0.dp))
        Box(Modifier.weight(1f)) { AnimatedContent(now.id, transitionSpec = { fadeIn(give()) togetherWith fadeOut(give()) }, label = "unit") { id -> page(units.find { it.id == id } ?: now) } }
    }
}

/** One in the list: what it does, by colour, sign and word, and how warm it is there. */
@Composable
private fun UnitTile(c: Card, now: Boolean, onChoose: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val tone = if (!c.online) scheme.error else if (c.power) toneOf(c.mode) else scheme.outline
    val ground by animateColorAsState(if (now) scheme.secondaryContainer else scheme.secondaryContainer.copy(alpha = 0f), give(), label = "chosen")
    val ink = if (now) scheme.onSecondaryContainer else scheme.onSurface
    val what = when {
        !c.online -> stringResource(R.string.state_offline)
        !c.known -> stringResource(R.string.home_tile_connecting)
        c.power -> stringResource(R.string.home_tile_on, c.mode.text(), degrees(c.target))
        else -> stringResource(R.string.state_off)
    }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(ground).selectable(now, role = Role.Tab, onClick = onChoose).heightIn(min = 68.dp).padding(start = 12.dp, end = 18.dp, top = 8.dp, bottom = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        Badge(if (c.online) c.mode.icon() else Icons.Rounded.CloudOff, tone, 44)
        Column(Modifier.weight(1f)) {
            Text(c.name, color = ink, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(what, color = ink.copy(alpha = .8f), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        c.indoor?.let { Text(degrees(it), color = ink, style = MaterialTheme.typography.titleMedium) }
    }
}

/** Where the window has a hinge, or is bent, from top to bottom: how far that is from the left, and how wide. */
@Composable
private fun rememberFold(): Pair<Dp, Dp>? {
    val activity = LocalActivity.current ?: return null
    val density = LocalDensity.current
    val info by remember(activity) { WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity) }.collectAsState(null)
    val f = info?.displayFeatures?.filterIsInstance<FoldingFeature>()?.find { it.orientation == FoldingFeature.Orientation.VERTICAL && it.isSeparating } ?: return null
    return with(density) { f.bounds.left.toDp() to f.bounds.width().toDp() }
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
