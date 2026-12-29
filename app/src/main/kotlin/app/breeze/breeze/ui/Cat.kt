package app.breeze.breeze.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.breeze.breeze.R
import kotlinx.coroutines.delay

/** The forty of them, in the app's language. All bundled: nothing is fetched to pass the time. */
private val facts = intArrayOf(
    R.string.cat_fact1, R.string.cat_fact2, R.string.cat_fact3, R.string.cat_fact4, R.string.cat_fact5,
    R.string.cat_fact6, R.string.cat_fact7, R.string.cat_fact8, R.string.cat_fact9, R.string.cat_fact10,
    R.string.cat_fact11, R.string.cat_fact12, R.string.cat_fact13, R.string.cat_fact14, R.string.cat_fact15,
    R.string.cat_fact16, R.string.cat_fact17, R.string.cat_fact18, R.string.cat_fact19, R.string.cat_fact20,
    R.string.cat_fact21, R.string.cat_fact22, R.string.cat_fact23, R.string.cat_fact24, R.string.cat_fact25,
    R.string.cat_fact26, R.string.cat_fact27, R.string.cat_fact28, R.string.cat_fact29, R.string.cat_fact30,
    R.string.cat_fact31, R.string.cat_fact32, R.string.cat_fact33, R.string.cat_fact34, R.string.cat_fact35,
    R.string.cat_fact36, R.string.cat_fact37, R.string.cat_fact38, R.string.cat_fact39, R.string.cat_fact40,
)

/** What the cat may say: its owner's facts, the usual ones, or both, and never nothing. */
@Composable
private fun known(): List<String> {
    val likes = LocalLikes.current
    val own = likes.catFacts.filter { it.isNotBlank() }
    return if (own.isEmpty() || likes.usualCatFacts) own + facts.map { stringResource(it) } else own
}

/** Waiting, with a cat for company. */
@Composable
fun LoadingCat(what: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val all = known()
    var fact by remember(all.size) { mutableStateOf(all.random()) }
    LaunchedEffect(all.size) {
        // Never the same one again: that would look as if the app had stopped.
        while (true) { delay(7_000); fact = all.filter { it != fact }.ifEmpty { all }.random() }
    }
    Column(modifier.fillMaxSize().padding(horizontal = 36.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        CircularProgressIndicator(Modifier.size(52.dp), strokeWidth = 5.dp)
        Text(what, Modifier.padding(top = 22.dp).semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        Row(Modifier.padding(top = 30.dp, bottom = 8.dp), Arrangement.spacedBy(7.dp), Alignment.CenterVertically) {
            Icon(Icons.Rounded.Pets, null, Modifier.size(16.dp), scheme.primary)
            Text(stringResource(R.string.cat_while_you_wait), color = scheme.primary, style = MaterialTheme.typography.labelMedium)
        }
        Crossfade(fact, Modifier.heightIn(min = 72.dp), label = "fact") { Text(it, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center) }
    }
}
