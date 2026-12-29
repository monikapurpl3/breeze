package app.breeze.breeze.ui

import android.content.ClipData
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.breeze.breeze.Breeze
import app.breeze.breeze.R
import app.breeze.breeze.Screen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/** The wind on a soft ground: what the first two screens begin with. */
@Composable
private fun Page(content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to scheme.primaryContainer.copy(alpha = .55f), .45f to scheme.surface)), Alignment.TopCenter) {
        Column(Modifier.safeDrawingPadding().imePadding().widthIn(max = 480.dp).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 28.dp), Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally) {
            Box(Modifier.size(84.dp).background(scheme.primary.copy(alpha = .15f), CircleShape), Alignment.Center) { Icon(Icons.Rounded.Air, null, Modifier.size(44.dp), scheme.primary) }
            content()
        }
    }
}

@Composable
fun WelcomePage(screen: Screen) {
    val scheme = MaterialTheme.colorScheme
    val w = screen.welcome
    var url by rememberSaveable { mutableStateOf(w.url) }
    var key by rememberSaveable { mutableStateOf("") }
    var label by rememberSaveable { mutableStateOf(w.label) }
    var shown by rememberSaveable { mutableStateOf(false) }
    val ready = url.isNotBlank() && key.isNotBlank() && !w.busy
    fun go() { if (ready) Breeze.act("pair", "url" to url.trim(), "key" to key.trim(), "label" to label.trim()) }
    Page {
        Text(stringResource(R.string.onboarding_welcome), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Text(stringResource(R.string.onboarding_tagline), color = scheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Column(Modifier.fillMaxWidth().background(scheme.surfaceContainer, RoundedCornerShape(24.dp)).padding(18.dp), Arrangement.spacedBy(14.dp)) {
            listOf(R.string.onboarding_step1_title to R.string.onboarding_step1_body, R.string.onboarding_step2_title to R.string.onboarding_step2_body, R.string.onboarding_step3_title to R.string.onboarding_step3_body).forEachIndexed { i, (title, body) ->
                Row(Modifier.semantics(mergeDescendants = true) {}, Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(28.dp).background(scheme.primary, CircleShape), Alignment.Center) { Text("${i + 1}", color = scheme.onPrimary, style = MaterialTheme.typography.labelLarge) }
                    Column { Text(stringResource(title), style = MaterialTheme.typography.titleSmall); Text(stringResource(body), color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
        val round = RoundedCornerShape(18.dp)
        OutlinedTextField(url, { url = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.onboarding_server_address)) }, supportingText = { Text(stringResource(R.string.onboarding_server_address_helper)) }, leadingIcon = { Icon(Icons.Rounded.Dns, null) },
            singleLine = true, shape = round, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next, autoCorrectEnabled = false))
        OutlinedTextField(key, { key = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.onboarding_access_key)) }, supportingText = { Text(stringResource(R.string.app_key_helper)) }, leadingIcon = { Icon(Icons.Rounded.Key, null) },
            trailingIcon = { IconButton({ shown = !shown }) { Icon(if (shown) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, stringResource(if (shown) R.string.onboarding_hide_key else R.string.onboarding_show_key)) } },
            visualTransformation = if (shown) VisualTransformation.None else PasswordVisualTransformation(), singleLine = true, shape = round, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next))
        OutlinedTextField(label, { label = it.take(64) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.onboarding_device_name)) }, supportingText = { Text(stringResource(R.string.onboarding_device_name_helper)) }, leadingIcon = { Icon(Icons.Rounded.Smartphone, null) },
            trailingIcon = { IconButton({ label = label.substringBefore('-') + "-%07d".format(java.util.Locale.ROOT, Random.nextInt(10_000_000)) }) { Icon(Icons.Rounded.Casino, stringResource(R.string.onboarding_suggest_name)) } },
            singleLine = true, shape = round, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = androidx.compose.foundation.text.KeyboardActions { go() })
        w.error?.let { Text(it, Modifier.fillMaxWidth().background(scheme.errorContainer, RoundedCornerShape(18.dp)).padding(16.dp).semantics { liveRegion = LiveRegionMode.Assertive }, scheme.onErrorContainer) }
        Button(::go, Modifier.fillMaxWidth().height(56.dp), enabled = ready, shape = RoundedCornerShape(28.dp)) {
            if (w.busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.5.dp) else Text(stringResource(R.string.onboarding_continue), style = MaterialTheme.typography.titleMedium)
        }
        if (w.adding) TextButton({ Breeze.act("leave") }) { Text(stringResource(R.string.action_cancel)) }
        Row(Modifier.semantics(mergeDescendants = true) {}, Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.Lock, null, Modifier.size(18.dp), scheme.onSurfaceVariant)
            Text(stringResource(R.string.onboarding_privacy), color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun PairingPage(screen: Screen) {
    val scheme = MaterialTheme.colorScheme
    val code = screen.code ?: return
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var left by remember(code) { mutableLongStateOf(code.seconds) }
    LaunchedEffect(code) { while (left > 0) { delay(1_000); left-- } }
    val over = code.code.isEmpty() || left <= 0
    Page {
        Text(stringResource(if (over) R.string.pairing_code_expired else R.string.pairing_your_code), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.headlineSmall)
        AnimatedContent(over, label = "code") { gone ->
            if (gone) Button({ Breeze.act("pair_again") }, enabled = !screen.welcome.busy) { Text(stringResource(R.string.pairing_new_code)) }
            else Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                val spoken = stringResource(R.string.pairing_code_spoken, code.code.toCharArray().joinToString(" "))
                Text(code.code, Modifier.background(scheme.surfaceContainerHigh, RoundedCornerShape(28.dp)).padding(horizontal = 26.dp, vertical = 18.dp).semantics { contentDescription = spoken }, scheme.primary,
                    fontSize = 38.sp, letterSpacing = .06.em, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                TextButton({ scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("code", code.code))) } }) { Icon(Icons.Rounded.ContentCopy, null, Modifier.size(18.dp)); Text(stringResource(R.string.pairing_copy_code), Modifier.padding(start = 8.dp)) }
                LinearProgressIndicator({ left / code.seconds.coerceAtLeast(1).toFloat() }, Modifier.fillMaxWidth().height(8.dp), gapSize = 4.dp, drawStopIndicator = {}, color = scheme.primary, trackColor = scheme.primary.copy(alpha = .18f))
                Text(stringResource(R.string.pairing_expires_in, left), color = scheme.onSurfaceVariant)
            }
        }
        if (code.code.isNotEmpty()) Text(stringResource(if (code.old) R.string.app_approve_old else R.string.app_approve_how, "breeze-core approve ${code.code}"), color = scheme.onSurfaceVariant, textAlign = TextAlign.Center)
        TextButton({ Breeze.act("leave") }) { Text(stringResource(R.string.pairing_change_server)) }
    }
}
