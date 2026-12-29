package app.breeze.breeze.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import app.breeze.breeze.Likes
import app.breeze.breeze.Look
import app.breeze.breeze.Mode
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme
import java.util.Locale

val LocalHaptics = staticCompositionLocalOf<Haptics> { error("no haptics") }
val LocalLikes = staticCompositionLocalOf { Likes() }

/** The teal Breeze always was, where the phone has no colours of its own. */
private val teal = Color(0xFF4FD1C5)
private val light = lightColorScheme(
    primary = Color(0xFF006A63), onPrimary = Color.White, primaryContainer = Color(0xFF9CF2E8), onPrimaryContainer = Color(0xFF00201D),
    secondary = Color(0xFF4A6360), secondaryContainer = Color(0xFFCCE8E4), onSecondaryContainer = Color(0xFF05201D),
    background = Color(0xFFF4FBF9), surface = Color(0xFFF4FBF9), onSurface = Color(0xFF161D1C), onSurfaceVariant = Color(0xFF3F4947),
    surfaceContainerLow = Color(0xFFEFF5F3), surfaceContainer = Color(0xFFE9EFED), surfaceContainerHigh = Color(0xFFE3EAE7), surfaceContainerHighest = Color(0xFFDDE4E2),
)
private val dark = darkColorScheme(
    primary = Color(0xFF80D5CB), onPrimary = Color(0xFF003733), primaryContainer = Color(0xFF00504A), onPrimaryContainer = Color(0xFF9CF2E8),
    secondary = Color(0xFFB1CCC8), secondaryContainer = Color(0xFF324B48), onSecondaryContainer = Color(0xFFCCE8E4),
    background = Color(0xFF0E1514), surface = Color(0xFF0E1514), onSurface = Color(0xFFDDE4E2), onSurfaceVariant = Color(0xFFBEC9C6),
    surfaceContainerLow = Color(0xFF161D1C), surfaceContainer = Color(0xFF1A2120), surfaceContainerHigh = Color(0xFF252B2A), surfaceContainerHighest = Color(0xFF2F3635),
)

/** Dark, on nothing at all; what lies on it is lifted by a breath of the palette's colour. */
private fun ColorScheme.onBlack(): ColorScheme {
    fun lift(a: Float) = surfaceTint.copy(alpha = a).compositeOver(Color.Black)
    return copy(background = Color.Black, surface = Color.Black, surfaceDim = Color.Black, surfaceContainerLowest = Color.Black,
        surfaceContainerLow = lift(.05f), surfaceContainer = lift(.07f), surfaceContainerHigh = lift(.10f), surfaceContainerHighest = lift(.14f), surfaceBright = lift(.16f))
}

@Composable
fun BreezeTheme(likes: Likes, content: @Composable () -> Unit) {
    val isDark = when (likes.theme) { Look.System -> isSystemInDarkTheme(); Look.Light -> false; Look.Dark -> true }
    val context = LocalContext.current
    val haptics = remember { Haptics(context.applicationContext) }.also { it.on = likes.haptics }
    val own = likes.colour?.let { c -> remember(c, likes.palette, isDark) { dynamicColorScheme(Color(c or 0xFF000000.toInt()), isDark, style = paletteOf(likes.palette)) } }
    val scheme = when {
        own != null -> own
        Build.VERSION.SDK_INT >= 31 -> if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        else -> if (isDark) dark else light
    }.let { if (isDark && likes.black) it.onBlack() else it }
    MaterialTheme(scheme) { CompositionLocalProvider(LocalHaptics provides haptics, LocalLikes provides likes, content = content) }
}

/** Material's ways to make a palette of a colour, by the names 2.x kept them under. */
val palettes = listOf("tonalSpot" to PaletteStyle.TonalSpot, "vibrant" to PaletteStyle.Vibrant, "expressive" to PaletteStyle.Expressive, "content" to PaletteStyle.Content, "fidelity" to PaletteStyle.Fidelity,
    "rainbow" to PaletteStyle.Rainbow, "fruitSalad" to PaletteStyle.FruitSalad, "neutral" to PaletteStyle.Neutral, "monochrome" to PaletteStyle.Monochrome)
private fun paletteOf(name: String) = palettes.find { it.first == name }?.second ?: PaletteStyle.TonalSpot

val ColorScheme.isDark get() = surface.luminance() < .5f

/** The colour a unit wears: cooling is the phone's own, the others keep what they stand for, a little nearer to it. */
@Composable @ReadOnlyComposable
fun toneOf(mode: Mode): Color {
    val own = MaterialTheme.colorScheme.primary
    val c = when (mode) {
        Mode.HEAT -> Color(0xFFF0954B)
        Mode.DRY -> Color(0xFFE0B93A)
        Mode.FAN_ONLY -> Color(0xFF7F9CB5)
        Mode.AUTO -> Color(0xFF9D7CD8)
        else -> return own
    }
    return lerp(c, own, .12f)
}

private fun contrast(a: Color, b: Color): Float {
    val (x, y) = a.luminance() + .05f to b.luminance() + .05f
    return if (x > y) x / y else y / x
}

/** `this`, light or dark enough to be read on `on`. */
fun Color.readable(on: Color): Color {
    val to = if (on.luminance() > .4f) Color.Black else Color.White
    var c = this
    var i = 0
    while (contrast(c, on) < 4.7f && i++ < 24) c = lerp(c, to, .08f)
    return c
}

/** `23,5°`, as its owner writes and measures it. */
@Composable @ReadOnlyComposable
fun degrees(celsius: Double): String {
    val t = if (LocalLikes.current.fahrenheit) celsius * 9 / 5 + 32 else celsius
    return String.format(LocalConfiguration.current.locales[0] ?: Locale.getDefault(), "%.1f°", t)
}
