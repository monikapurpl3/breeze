package app.breeze.breeze.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.breeze.breeze.Breeze
import app.breeze.breeze.Kind
import app.breeze.breeze.Point
import app.breeze.breeze.ProgramRow
import app.breeze.breeze.R
import app.breeze.breeze.Screen
import app.breeze.breeze.minutes
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

fun Kind.icon(): ImageVector = when (this) {
    Kind.FAVOURITE -> Icons.Rounded.Star
    Kind.SCHEDULE -> Icons.Rounded.CalendarMonth
    Kind.CURVE -> Icons.AutoMirrored.Rounded.ShowChart
}

@Composable
fun ProgramsPage(screen: Screen) {
    val way = LocalWay.current
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    val all = screen.programs
    Page(stringResource(R.string.programs_title), screen, button = {
        ExtendedFloatingActionButton({ Text(stringResource(R.string.programs_new)) }, { Icon(Icons.Rounded.Add, null) }, { way.to("program/") })
    }) {
        if (all.isEmpty()) None { way.to("program/") }
        for ((kind, title) in listOf(Kind.FAVOURITE to R.string.programs_group_favourites, Kind.SCHEDULE to R.string.programs_group_schedules, Kind.CURVE to R.string.programs_group_curves)) {
            val some = all.filter { it.program.kind == kind }
            if (some.isEmpty()) continue
            Heading(stringResource(title), Modifier.padding(start = 6.dp, end = 6.dp, top = 8.dp), "${some.size}")
            for (p in some) OneProgram(p, { way.to("program/${p.program.id}") }) { deleting = p.program.id }
        }
    }
    all.find { it.program.id == deleting }?.let { p ->
        Sure(stringResource(R.string.programs_delete_title, p.program.name), stringResource(R.string.programs_delete_body), stringResource(R.string.action_delete), { deleting = null }, bad = true) { Breeze.act("delete_program", "id" to p.program.id) }
    }
}

@Composable
private fun OneProgram(row: ProgramRow, onOpen: () -> Unit, onDelete: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHaptics.current
    val p = row.program
    val tone = toneOf(p.tone)
    val runs = p.kind != Kind.FAVOURITE
    val fade = if (runs && !p.enabled) .55f else 1f
    var menu by remember { mutableStateOf(false) }
    fun apply() { haptics.toggle(); Breeze.act("apply_program", "id" to p.id) }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(scheme.surfaceContainerLow).clickable(onClick = onOpen).padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 4.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        Box(Modifier.alpha(fade)) { Badge(p.kind.icon(), tone) }
        Column(Modifier.weight(1f).alpha(fade), Arrangement.spacedBy(3.dp)) {
            Text(p.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (p.kind == Kind.CURVE && p.points.isNotEmpty()) CurvePicture(p.points, tone, Modifier.padding(vertical = 3.dp).width(130.dp).height(24.dp), false)
            Text(row.what, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, maxLines = 4, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Home, null, Modifier.size(15.dp), scheme.onSurfaceVariant)
                Text(row.units, Modifier.padding(start = 5.dp), scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (runs) {
            val name = stringResource(R.string.programs_running_label, p.name)
            Switch(p.enabled, { haptics.select(); Breeze.act("run_program", "id" to p.id, "on" to it) }, Modifier.semantics { contentDescription = name })
        } else FilledTonalIconButton(::apply) { Icon(Icons.Rounded.PlayArrow, stringResource(R.string.programs_apply_now_tooltip, p.name)) }
        Box {
            IconButton({ menu = true }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.programs_more_options, p.name)) }
            DropdownMenu(menu, { menu = false }, shape = RoundedCornerShape(20.dp)) {
                if (p.kind == Kind.CURVE) DropdownMenuItem({ Text(stringResource(R.string.programs_apply_now)) }, { menu = false; apply() })
                DropdownMenuItem({ Text(stringResource(R.string.action_edit)) }, { menu = false; onOpen() })
                DropdownMenuItem({ Text(stringResource(R.string.action_delete)) }, { menu = false; onDelete() })
            }
        }
    }
}

@Composable
private fun None(onNew: () -> Unit) = Section(inside = androidx.compose.foundation.layout.PaddingValues(24.dp)) {
    val scheme = MaterialTheme.colorScheme
    Text(stringResource(R.string.programs_empty_title), style = MaterialTheme.typography.headlineSmall)
    for ((kind, text) in listOf(Kind.FAVOURITE to R.string.programs_empty_favourite, Kind.SCHEDULE to R.string.programs_empty_schedule, Kind.CURVE to R.string.programs_empty_curve))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) { Badge(kind.icon(), scheme.primary, 42); Text(stringResource(text), Modifier.weight(1f)) }
    Button(onNew, Modifier.fillMaxWidth().height(52.dp)) { Icon(Icons.Rounded.Add, null); Text(stringResource(R.string.program_new), Modifier.padding(start = 8.dp)) }
}

// ---- a curve, to look at -------------------------------------------------------------------------

/** What a curve asks for at a minute of the day, through midnight and round again, as the server counts it. */
fun curveAt(points: List<Point>, minute: Int): Double {
    val all = points.map { minutes(it.time) to it.t }.sortedBy { it.first }
    if (all.isEmpty()) return 23.0
    val next = all.indexOfFirst { it.first > minute }.coerceAtLeast(0)
    val (b, to) = all[next]
    val (a, from) = all[(next + all.size - 1) % all.size]
    val span = (b - a).mod(1440).let { if (it == 0) 1440 else it }
    return from + (to - from) * (minute - a).mod(1440) / span
}

/** The day of it; `whole` with hours, degrees and its points. */
@Composable
fun CurvePicture(points: List<Point>, tone: Color, modifier: Modifier = Modifier, whole: Boolean = true) {
    val scheme = MaterialTheme.colorScheme
    val pen = rememberTextMeasurer()
    val fahrenheit = LocalLikes.current.fahrenheit
    val low = points.minOfOrNull { it.t } ?: 16.0
    val high = points.maxOfOrNull { it.t } ?: 30.0
    val said = if (points.isEmpty()) stringResource(R.string.curve_chart_empty) else pluralStringResource(R.plurals.curve_chart_summary, points.size, points.size, degrees(high).dropLast(1), degrees(low).dropLast(1))
    val style = TextStyle(scheme.onSurfaceVariant, MaterialTheme.typography.labelSmall.fontSize)
    Canvas(modifier.semantics { contentDescription = said }) {
        // Never less than four degrees: a flat one should not look like a cliff.
        val air = maxOf(1.0, (4 - (high - low)) / 2)
        val (lo, hi) = floor(low - air) to ceil(high + air)
        val (left, under, top) = if (whole) Triple(34.dp.toPx(), 20.dp.toPx(), 8.dp.toPx()) else Triple(0f, 2.dp.toPx(), 2.dp.toPx())
        val (w, h) = size.width - left to size.height - under - top
        fun x(m: Int) = left + w * m / 1440
        fun y(t: Double) = top + h * (1 - (t - lo) / (hi - lo)).toFloat()
        if (whole) {
            for (t in listOf(lo, (lo + hi) / 2, hi)) {
                drawLine(scheme.outlineVariant.copy(alpha = .6f), Offset(left, y(t)), Offset(size.width, y(t)))
                val text = pen.measure("${(if (fahrenheit) t * 9 / 5 + 32 else t).roundToInt()}°", style)
                drawText(text, topLeft = Offset(0f, y(t) - text.size.height / 2))
            }
            for (hour in 0..24 step 6) {
                val text = pen.measure("%02d".format(java.util.Locale.ROOT, hour), style)
                drawText(text, topLeft = Offset((x(hour * 60) - text.size.width / 2).coerceIn(left, size.width - text.size.width), size.height - text.size.height))
            }
        }
        if (points.isEmpty()) return@Canvas
        val line = Path().apply { for (m in 0..1440 step 10) { val p = Offset(x(m), y(curveAt(points, m % 1440))); if (m == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
        val ground = Path().apply { addPath(line); lineTo(x(1440), top + h); lineTo(x(0), top + h); close() }
        drawPath(ground, Brush.verticalGradient(listOf(tone.copy(alpha = .35f), tone.copy(alpha = .03f)), top, top + h))
        drawPath(line, tone, style = Stroke((if (whole) 3.dp else 2.dp).toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        if (whole) for (p in points) { val at = Offset(x(minutes(p.time)), y(p.t)); drawCircle(scheme.surfaceContainerLow, 7.dp.toPx(), at); drawCircle(tone, 5.dp.toPx(), at) }
    }
}
