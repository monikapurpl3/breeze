@file:OptIn(ExperimentalMaterial3Api::class)

package app.breeze.breeze.ui

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.breeze.breeze.Note
import app.breeze.breeze.R
import app.breeze.breeze.Screen
import kotlinx.coroutines.CancellationException

/** Which page there is, and what is under it: `programs`, `program/<id>`. */
class Way(val pages: SnapshotStateList<String>) {
    fun to(page: String) { if (pages.last() != page) pages.add(page) }
    fun back() { if (pages.size > 1) pages.removeAt(pages.lastIndex) }
    fun home() { while (pages.size > 1) pages.removeAt(pages.lastIndex) }
}

val LocalWay = compositionLocalOf<Way> { error("nowhere to go") }

@Composable
fun rememberWay(): Way = rememberSaveable(saver = listSaver({ it.pages.toList() }, { Way(mutableStateListOf(*it.toTypedArray())) })) { Way(mutableStateListOf("home")) }

/** The page on top. Going back follows the finger, and what is under it is as it was left. */
@Composable
fun Pages(way: Way, page: @Composable (String) -> Unit) {
    val states = rememberSaveableStateHolder()
    val seek = remember { SeekableTransitionState(way.pages.last()) }
    val now = way.pages.last()
    LaunchedEffect(now) { if (seek.currentState != now) seek.animateTo(now, give()) }
    PredictiveBackHandler(way.pages.size > 1) { progress ->
        val under = way.pages[way.pages.size - 2]
        try {
            progress.collect { seek.seekTo(it.progress * .6f, under) }
            way.back()
        } catch (e: CancellationException) {
            seek.animateTo(now, give())
            throw e
        }
    }
    val depth = remember { HashMap<String, Int>() }
    way.pages.forEachIndexed { i, p -> depth[p] = i }
    rememberTransition(seek, "page").AnimatedContent(Modifier.background(MaterialTheme.colorScheme.surface), transitionSpec = {
        if ((depth[targetState] ?: 0) >= (depth[initialState] ?: 0)) (slideInHorizontally(give()) { it / 5 } + fadeIn(give())) togetherWith (scaleOut(give(), .96f) + fadeOut(give()))
        else (scaleIn(give(), .96f) + fadeIn(give())) togetherWith (slideOutHorizontally(give()) { it / 5 } + fadeOut(give()))
    }) { p -> states.SaveableStateProvider(p) { page(p) } }
}

// ---- what pages are made of ------------------------------------------------------------------

/** What the core has to say, said once, also after the phone was turned. */
@Composable
fun rememberNotes(note: Note?): SnackbarHostState {
    val haptics = LocalHaptics.current
    val snack = remember { SnackbarHostState() }
    var said by rememberSaveable { mutableStateOf(note?.n ?: 0L) }
    LaunchedEffect(note) {
        val n = note?.takeIf { it.n > said } ?: return@LaunchedEffect
        said = n.n
        if (n.bad) haptics.failure()
        snack.currentSnackbarData?.dismiss()
        snack.showSnackbar(n.text, withDismissAction = true, duration = if (n.bad) SnackbarDuration.Long else SnackbarDuration.Short)
    }
    return snack
}

/** It lies over what is at the bottom, so it can be wiped away, to either side, or closed. */
@Composable
fun Notes(snack: SnackbarHostState) = SnackbarHost(snack) { note ->
    key(note) {
        SwipeToDismissBox(rememberSwipeToDismissBoxState(), {}, onDismiss = { note.dismiss() }) { Snackbar(note, shape = RoundedCornerShape(22.dp)) }
    }
}

/** A page with a title and a way back, as long as it needs to be. */
@Composable
fun Page(title: String, screen: Screen, actions: @Composable RowScope.() -> Unit = {}, button: @Composable () -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    val way = LocalWay.current
    val snack = rememberNotes(screen.note)
    Scaffold(topBar = {
        TopAppBar({ Text(title, maxLines = 1) }, navigationIcon = { IconButton(way::back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.app_back)) } }, actions = actions)
    }, floatingActionButton = button, snackbarHost = { Notes(snack) }) { edges ->
        Box(Modifier.fillMaxSize().padding(edges), Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 640.dp).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp), Arrangement.spacedBy(12.dp), content = content)
        }
    }
}

@Composable
fun Heading(text: String, modifier: Modifier = Modifier, more: String? = null) = Row(modifier.fillMaxWidth().semantics { heading() }, verticalAlignment = Alignment.CenterVertically) {
    Text(text, Modifier.weight(1f), MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    if (more != null) Text(more, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
}

/** Things that belong together, on ground of their own. */
@Composable
fun Section(title: String? = null, more: String? = null, inside: PaddingValues = PaddingValues(18.dp), content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(inside), Arrangement.spacedBy(12.dp)) {
        // Where the lines go to the edges, only the heading has to be moved in.
        if (title != null) Heading(title, Modifier.padding(horizontal = if (inside.calculateLeftPadding(LayoutDirection.Ltr) == 0.dp) 18.dp else 0.dp), more)
        content()
    }

/** One line of settings: what it is, how it is, and what changes it. */
@Composable
fun Line(icon: ImageVector, title: String, hint: String? = null, modifier: Modifier = Modifier, ink: Color = Color.Unspecified, onClick: (() -> Unit)? = null, end: @Composable () -> Unit = {}) {
    val scheme = MaterialTheme.colorScheme
    Row((if (onClick != null) modifier.clickable(onClick = onClick) else modifier).fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 18.dp, vertical = 10.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(24.dp), if (ink == Color.Unspecified) scheme.onSurfaceVariant else ink)
        Column(Modifier.weight(1f)) {
            Text(title, color = if (ink == Color.Unspecified) scheme.onSurface else ink, style = MaterialTheme.typography.bodyLarge)
            if (hint != null) Text(hint, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        end()
    }
}

/** An icon on a round ground of its colour. */
@Composable
fun Badge(icon: ImageVector, tone: Color, size: Int = 46) {
    val scheme = MaterialTheme.colorScheme
    Box(Modifier.size(size.dp).background(tone.copy(alpha = .18f), CircleShape), Alignment.Center) { Icon(icon, null, Modifier.size((size * .52f).dp), tone.readable(scheme.surfaceContainerLow)) }
}

/** To be sure that it is meant. */
@Composable
fun Sure(title: String, text: String, yes: String, onClose: () -> Unit, bad: Boolean = false, onYes: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    AlertDialog(onClose, {
        Button({ onClose(); onYes() }, colors = if (bad) ButtonDefaults.buttonColors(scheme.error, scheme.onError) else ButtonDefaults.buttonColors()) { Text(yes) }
    }, dismissButton = { TextButton(onClose) { Text(stringResource(R.string.action_cancel)) } }, title = { Text(title) }, text = { Text(text) })
}
