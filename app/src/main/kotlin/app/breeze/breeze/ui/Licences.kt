package app.breeze.breeze.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import app.breeze.breeze.R
import app.breeze.breeze.Screen
import app.breeze.breeze.each
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

/** What it is made of. Made by core/licences.py, from what is really in it. */
@Composable
fun LicencesPage(screen: Screen) {
    val context = LocalContext.current
    val all by produceState(emptyList<Pair<List<String>, String>>()) {
        value = withContext(Dispatchers.IO) {
            JSONArray(context.resources.openRawResource(R.raw.licences).use { String(it.readBytes()) }).each { o ->
                o.getJSONArray("names").let { n -> List(n.length()) { n.getString(it) } } to o.getString("text")
            }
        }
    }
    var open by rememberSaveable { mutableIntStateOf(-1) }
    val scheme = MaterialTheme.colorScheme
    Page(stringResource(R.string.settings_licences), screen) {
        Text(stringResource(R.string.app_legalese), Modifier.padding(6.dp), scheme.onSurfaceVariant)
        all.forEachIndexed { i, (names, text) ->
            Section {
                Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { open = if (open == i) -1 else i }.animateContentSize(give())) {
                    Text(names.joinToString("\n"), style = MaterialTheme.typography.bodyMedium)
                    if (open == i) Text(text, Modifier.padding(top = 14.dp), scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}
