package app.breeze.breeze

import android.app.Activity
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.RemoteViews
import android.widget.TextView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/*
 * One unit on the home screen. The app's core is in this process as soon as
 * anything of the app is, so a button here does what one in the app does.
 */

/** Which widget is which unit's: as 2.x kept it, so that they stay what they were. */
private fun choices(c: Context) = c.getSharedPreferences("HomeWidgetPreferences", Context.MODE_PRIVATE)

/** Be at the server until `done`, but not for longer than anybody lets us. */
private suspend fun visit(done: (Screen) -> Boolean) {
    Breeze.shown(1)
    withTimeoutOrNull(8_500) { Breeze.screen.first(done) }
    Breeze.shown(-1)
}

class BreezeUnitWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) = ids.forEach { draw(c, m, it, Breeze.screen.value) }
    override fun onEnabled(c: Context) = Refresh.begin(c)
    override fun onDisabled(c: Context) = Refresh.end(c)
    override fun onDeleted(c: Context, ids: IntArray) = choices(c).edit().apply { ids.forEach { remove("widget.$it") } }.apply()

    override fun onReceive(c: Context, i: Intent) {
        val unit = i.getStringExtra("unit")
        if (i.action != DO || unit == null) return super.onReceive(c, i)
        // Not "the other way round" but what the button said: twice is once.
        when {
            i.hasExtra("power") -> Breeze.control(unit, "power_state" to i.getBooleanExtra("power", false))
            i.hasExtra("target") -> Breeze.control(unit, "target_temperature" to i.getDoubleExtra("target", 22.0))
        }
        val held = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            visit { s -> !s.stale && s.units.none { it.id == unit && it.busy } }
            held.finish()
        }
    }

    companion object {
        private const val DO = "app.breeze.breeze.DO"
        private var drawn: Any? = null

        /** Every widget there is, if anything on it is different now. */
        fun follow(c: Context, s: Screen) {
            val m = AppWidgetManager.getInstance(c) ?: return
            val ids = m.getAppWidgetIds(ComponentName(c, BreezeUnitWidgetProvider::class.java))
            val now = listOf(ids.toList(), s.stage, s.likes.fahrenheit, s.units.map { listOf(it.id, it.name, it.online, it.known, it.power, it.mode, it.target) })
            if (now == drawn) return
            drawn = now
            ids.forEach { draw(c, m, it, s) }
        }

        fun draw(c: Context, m: AppWidgetManager, id: Int, s: Screen) {
            val v = RemoteViews(c.packageName, R.layout.breeze_widget)
            val unit = choices(c).getString("widget.$id", null)
            val card = s.units.find { it.id == unit }
            val on = card != null && card.power && card.online
            v.setTextViewText(R.id.widget_name, card?.name ?: c.getString(R.string.widget_label))
            v.setTextViewText(R.id.widget_temp, if (card?.known == true) degrees(c, card.target, s.likes.fahrenheit) else c.getString(R.string.widget_dash))
            v.setTextViewText(R.id.widget_mode, c.getString(when {
                unit == null -> R.string.widget_not_configured
                card == null -> R.string.widget_open_app
                else -> words[card.mode] ?: R.string.widget_dash
            }))
            for (b in intArrayOf(R.id.widget_btn_power, R.id.widget_btn_minus, R.id.widget_btn_plus, R.id.widget_btn_refresh)) v.setViewVisibility(b, if (card != null) View.VISIBLE else View.GONE)
            v.setViewVisibility(R.id.widget_status, if (card != null) View.VISIBLE else View.GONE)
            if (card != null) {
                v.setTextViewText(R.id.widget_status, c.getString(if (!card.online) R.string.widget_state_offline else if (on) R.string.widget_state_on else R.string.widget_state_off))
                v.setOnClickPendingIntent(R.id.widget_btn_power, act(c, card.id, "power") { putExtra("power", !card.power) })
                v.setOnClickPendingIntent(R.id.widget_btn_minus, act(c, card.id, "less") { putExtra("target", (card.target - .5).coerceAtLeast(16.0)) })
                v.setOnClickPendingIntent(R.id.widget_btn_plus, act(c, card.id, "more") { putExtra("target", (card.target + .5).coerceAtMost(30.0)) })
                v.setOnClickPendingIntent(R.id.widget_btn_refresh, act(c, card.id, "look") {})
            }
            val to = if (unit == null) Intent(c, UnitConfigActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id).setData(Uri.parse("breeze://configure/$id"))
                else Intent(c, MainActivity::class.java).putExtra("unit", unit).setData(Uri.parse("breeze://unit/$unit")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            v.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(c, id, to, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            applySkin(c, v, on)
            m.updateAppWidget(id, v)
        }

        private fun act(c: Context, unit: String, what: String, extra: Intent.() -> Unit) = PendingIntent.getBroadcast(c, 0,
            Intent(c, BreezeUnitWidgetProvider::class.java).setAction(DO).setData(Uri.parse("breeze://do/$unit/$what")).putExtra("unit", unit).apply(extra).addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        private fun degrees(c: Context, celsius: Double, fahrenheit: Boolean) =
            String.format(c.resources.configuration.locales[0], "%.1f°", if (fahrenheit) celsius * 9 / 5 + 32 else celsius)

        private val words = mapOf(Mode.AUTO to R.string.widget_mode_auto, Mode.COOL to R.string.widget_mode_cool, Mode.DRY to R.string.widget_mode_dry, Mode.HEAT to R.string.widget_mode_heat, Mode.FAN_ONLY to R.string.widget_mode_fan)

        /** Colourful while the unit runs, colourless when it is off or not there: to be told apart from across the room. */
        private fun applySkin(context: Context, views: RemoteViews, on: Boolean) {
            views.setInt(
                R.id.widget_root, "setBackgroundResource",
                if (on) R.drawable.breeze_widget_bg_on else R.drawable.breeze_widget_bg_off,
            )
            views.setInt(
                R.id.widget_status, "setBackgroundResource",
                if (on) R.drawable.breeze_widget_status_on else R.drawable.breeze_widget_status_off,
            )
            views.setTextColor(
                R.id.widget_status,
                context.getColor(
                    if (on) R.color.widget_status_on_text else R.color.widget_status_off_text,
                ),
            )

            // Full contrast while running; muted when there's nothing to control.
            val primary =
                context.getColor(if (on) R.color.widget_text_primary else R.color.widget_text_muted)
            views.setTextColor(R.id.widget_name, primary)
            views.setTextColor(R.id.widget_temp, primary)
            views.setTextColor(
                R.id.widget_mode,
                context.getColor(if (on) R.color.widget_text_secondary else R.color.widget_text_muted),
            )

            // The power button doubles as a state light: filled accent vs flat neutral.
            views.setInt(
                R.id.widget_btn_power, "setBackgroundResource",
                if (on) R.drawable.breeze_widget_btn_power_on else R.drawable.breeze_widget_btn_bg,
            )
            views.setInt(
                R.id.widget_btn_power, "setColorFilter",
                context.getColor(if (on) R.color.widget_status_on_text else R.color.widget_icon),
            )
        }

        private fun setControlsVisible(views: RemoteViews, visible: Boolean) {
            val v = if (visible) android.view.View.VISIBLE else android.view.View.GONE
            views.setViewVisibility(R.id.widget_btn_power, v)
            views.setViewVisibility(R.id.widget_btn_minus, v)
            views.setViewVisibility(R.id.widget_btn_plus, v)
            views.setViewVisibility(R.id.widget_btn_refresh, v)
        }
    }
}

/** Looks after the widgets while the app is closed, as often as Android lets anybody. */
class Refresh : JobService() {
    private var job: Job? = null

    override fun onStartJob(p: JobParameters): Boolean {
        job = CoroutineScope(Dispatchers.Default).launch { visit { !it.stale }; jobFinished(p, false) }
        return true
    }

    override fun onStopJob(p: JobParameters): Boolean { job?.cancel(); return false }

    companion object {
        private const val ID = 1
        fun begin(c: Context) {
            val jobs = c.getSystemService(JobScheduler::class.java)
            if (jobs.allPendingJobs.none { it.id == ID }) jobs.schedule(JobInfo.Builder(ID, ComponentName(c, Refresh::class.java)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(15 * 60_000L).build())
        }
        fun end(c: Context) = c.getSystemService(JobScheduler::class.java).cancel(ID)
    }
}

/** Which unit a new widget is for. */
class UnitConfigActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        // Whoever goes back has not placed one.
        setResult(RESULT_CANCELED)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return finish()
        setContentView(R.layout.breeze_widget_config)
        val units = Breeze.screen.value.units
        findViewById<TextView>(R.id.config_empty).visibility = if (units.isEmpty()) View.VISIBLE else View.GONE
        findViewById<ListView>(R.id.config_list).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_list_item_1, units.map { it.name })
            setOnItemClickListener { _, _, at, _ ->
                choices(context).edit().putString("widget.$id", units[at].id).apply()
                BreezeUnitWidgetProvider.draw(context, AppWidgetManager.getInstance(context), id, Breeze.screen.value)
                Refresh.begin(context)
                setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
                finish()
            }
        }
    }
}
