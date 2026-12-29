package app.breeze.breeze

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.concurrent.thread

class BreezeApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Before any screen: the first one is ready when that is made.
        Breeze.start(this)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        Breeze.act("language", "wanted" to JSONArray(languages(newConfig)))
    }
}

private fun languages(c: Configuration): List<String> = List(c.locales.size()) { c.locales[it].toLanguageTag() }

fun version(app: Context): String = app.packageManager.getPackageInfo(app.packageName, 0).versionName ?: "?"

/** The app, for its screens: what there is to show, and a way to say what somebody did. */
object Breeze {
    private val now = MutableStateFlow(Screen())
    val screen: StateFlow<Screen> = now

    fun start(app: Context) {
        val dir = File(app.filesDir, "core").apply { mkdirs() }
        val vault = Vault(app, File(dir, "logins"))
        val shell = object : Core.Shell {
            override fun show(screen: ByteArray) {
                val s = readScreen(screen)
                now.value = s
                BreezeUnitWidgetProvider.follow(app, s)
            }
            override fun keep(secrets: ByteArray) = vault.keep(secrets)
        }
        now.value = readScreen(Core.start(dir.path, languages(app.resources.configuration).toTypedArray(), shell))
        // The phone takes a moment to unlock its keys. Nobody waits for it.
        thread(name = "vault") { vault.open().let { (kind, bytes) -> Core.unlocked(kind, bytes) } }
    }

    /** The unit whose widget was touched: the one to show. */
    val wanted = MutableStateFlow<String?>(null)

    private var screens = 0

    /**
     * One more that looks, or one less: a screen, a widget's button, a car.
     * They are counted, because of two that follow each other the new one
     * often starts before the old one stops.
     */
    @Synchronized
    fun shown(more: Int, soonAgain: Boolean = false) {
        screens += more
        if (!soonAgain) act("look", "on" to (screens > 0))
    }

    /** An action of breeze_app::Action, by its name and its fields. */
    fun act(name: String, vararg fields: Pair<String, Any?>) {
        val o = JSONObject().put("do", name)
        fields.forEach { (k, v) -> o.put(k, v) }
        Core.act(o.toString().toByteArray())
    }

    /** Tell a unit something: the names are breeze_api::Control's. */
    fun control(unit: String, vararg wish: Pair<String, Any>) =
        act("control", "unit" to unit, "control" to JSONObject(mapOf(*wish)))

    fun swing(unit: String, vertical: Boolean, horizontal: Boolean) = control(unit, "swing_mode" to app.breeze.breeze.swing(vertical, horizontal))

    fun offIn(unit: String, minutes: Int) = act("timer", "unit" to unit, "choice" to JSONObject().put("off", minutes))
    fun onAt(unit: String, days: Int, at: String) =
        act("timer", "unit" to unit, "choice" to JSONObject().put("on", JSONObject().put("days", days).put("at", at)))

    fun serverAt(id: String, urls: List<String>) = act("server_at", "id" to id, "urls" to JSONArray(urls))
    fun likes(l: Likes) = act("likes", "likes" to l.json())
}
