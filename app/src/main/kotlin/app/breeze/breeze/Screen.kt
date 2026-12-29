package app.breeze.breeze

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

/*
 * What there is to show, as the core says it: breeze_app::Screen, name for
 * name. Nothing is decided here, and nothing on the screens.
 */

enum class Stage { Starting, Welcome, Pairing, Home }
enum class Mode { AUTO, COOL, DRY, HEAT, FAN_ONLY, UNKNOWN }
enum class Look { System, Light, Dark }

@Immutable data class Welcome(val url: String = "", val label: String = "", val busy: Boolean = false, val error: String? = null, val adding: Boolean = false)
@Immutable data class Code(val code: String, val seconds: Long, val old: Boolean)
@Immutable data class Note(val n: Long, val text: String, val bad: Boolean)
@Immutable data class ServerRow(val id: String, val name: String, val url: String, val urls: List<String>, val label: String, val login: Int, val active: Boolean)
@Immutable data class Likes(
    val theme: Look = Look.System, val black: Boolean = false, val fahrenheit: Boolean = false, val beep: Boolean = false, val haptics: Boolean = true,
    val language: String? = null, val colour: Int? = null, val palette: String = "tonalSpot", val addresses: Boolean = false, val latency: Boolean = false,
    val catFacts: List<String> = emptyList(), val usualCatFacts: Boolean = true,
) {
    fun json(): JSONObject = JSONObject().put("theme", theme.name.lowercase()).put("black", black).put("fahrenheit", fahrenheit).put("beep", beep)
        .put("haptics", haptics).put("language", language ?: JSONObject.NULL).put("colour", colour ?: JSONObject.NULL).put("palette", palette)
        .put("addresses", addresses).put("latency", latency).put("cat_facts", JSONArray(catFacts)).put("usual_cat_facts", usualCatFacts)
}
@Immutable data class PendingTimer(val id: String, val short: String, val at: String)

@Immutable data class Card(
    val id: String, val name: String, val ip: String, val online: Boolean, val known: Boolean, val busy: Boolean,
    val power: Boolean, val mode: Mode, val target: Double, val indoor: Double?, val outdoor: Double?, val fan: Int,
    val vertical: Boolean, val horizontal: Boolean, val eco: Boolean, val turbo: Boolean,
    val modes: List<Mode>, val hasEco: Boolean, val hasTurbo: Boolean, val hasVertical: Boolean, val hasHorizontal: Boolean,
    val off: PendingTimer?, val on: PendingTimer?,
)

/* What is only asked for when somebody looks: breeze_app::Asked. */

@Immutable data class Found(val ip: String, val ssid: String, val known: Boolean, val needsKey: Boolean)
@Immutable data class Scan(val busy: Boolean, val found: List<Found>, val error: String?, val adding: Boolean)
@Immutable data class DeviceRow(val id: String, val label: String, val login: Int, val seen: Long?, val me: Boolean)
@Immutable data class Devices(val busy: Boolean, val all: List<DeviceRow>, val error: String?)
@Immutable data class Facts(val title: String, val lines: List<Pair<String, String>>)
@Immutable data class Report(val busy: Boolean, val all: List<Facts>, val raw: String, val error: String?)
enum class Level { HEADING, PASSED, WARNING, FAILED, NOTE }
@Immutable data class Check(val level: Level, val what: String, val how: String)
@Immutable data class Checks(val busy: Boolean, val all: List<Check>)
@Immutable data class Asked(val scan: Scan? = null, val devices: Devices? = null, val report: Report? = null, val checks: Checks? = null)

@Immutable data class Screen(
    val stage: Stage = Stage.Starting, val welcome: Welcome = Welcome(), val code: Code? = null, val server: String = "",
    val stale: Boolean = true, val lost: String? = null, val units: List<Card> = emptyList(), val seen: String? = null,
    val note: Note? = null, val programs: List<ProgramRow> = emptyList(), val saved: Long = 0, val servers: List<ServerRow> = emptyList(), val asked: Asked = Asked(), val took: Long? = null, val likes: Likes = Likes(),
)

private fun JSONObject.text(k: String): String? = if (isNull(k)) null else getString(k)
private fun JSONObject.texts(k: String): List<String> = getJSONArray(k).let { a -> List(a.length()) { a.getString(it) } }
private fun JSONObject.number(k: String): Double? = if (isNull(k)) null else getDouble(k)
private fun <T> JSONObject.one(k: String, f: (JSONObject) -> T): T? = if (isNull(k)) null else f(getJSONObject(k))
internal fun <T> JSONArray.each(f: (JSONObject) -> T): List<T> = List(length()) { f(getJSONObject(it)) }
internal fun mode(s: String) = Mode.entries.find { it.name == s } ?: Mode.UNKNOWN
private fun timer(o: JSONObject) = PendingTimer(o.getString("id"), o.getString("short"), o.getString("at"))

private fun likes(o: JSONObject) = Likes(
    when (o.getString("theme")) { "light" -> Look.Light; "dark" -> Look.Dark; else -> Look.System },
    o.getBoolean("black"), o.getBoolean("fahrenheit"), o.getBoolean("beep"), o.getBoolean("haptics"),
    o.text("language"), if (o.isNull("colour")) null else o.getInt("colour"), o.getString("palette"), o.getBoolean("addresses"), o.getBoolean("latency"),
    o.texts("cat_facts"), o.getBoolean("usual_cat_facts"),
)

private fun card(o: JSONObject) = Card(
    o.getString("id"), o.getString("name"), o.getString("ip"), o.getBoolean("online"), o.getBoolean("known"), o.getBoolean("busy"),
    o.getBoolean("power"), mode(o.getString("mode")), o.getDouble("target"), o.number("indoor"), o.number("outdoor"), o.getInt("fan"),
    o.getBoolean("vertical"), o.getBoolean("horizontal"), o.getBoolean("eco"), o.getBoolean("turbo"),
    o.getJSONArray("modes").let { a -> List(a.length()) { mode(a.getString(it)) } },
    o.getBoolean("has_eco"), o.getBoolean("has_turbo"), o.getBoolean("has_vertical"), o.getBoolean("has_horizontal"),
    o.one("off_timer", ::timer), o.one("on_timer", ::timer),
)

private fun asked(o: JSONObject) = Asked(
    o.one("scan") { s -> Scan(s.getBoolean("busy"), s.getJSONArray("found").each { Found(it.getString("ip"), it.getString("ssid"), it.getBoolean("known"), it.getBoolean("needs_key")) }, s.text("error"), s.getBoolean("adding")) },
    o.one("devices") { d -> Devices(d.getBoolean("busy"), d.getJSONArray("all").each { DeviceRow(it.getString("id"), it.getString("label"), it.getInt("login"), if (it.isNull("seen")) null else it.getLong("seen"), it.getBoolean("me")) }, d.text("error")) },
    o.one("report") { r -> Report(r.getBoolean("busy"), r.getJSONArray("all").each { s -> Facts(s.getString("title"), s.getJSONArray("lines").each { it.getString("what") to it.getString("how") }) }, r.getString("raw"), r.text("error")) },
    o.one("checks") { c -> Checks(c.getBoolean("busy"), c.getJSONArray("all").each { Check(Level.valueOf(it.getString("level").uppercase()), it.getString("what"), it.getString("how")) }) },
)

fun readScreen(bytes: ByteArray): Screen {
    val o = JSONObject(String(bytes))
    return Screen(
        when (o.getString("stage")) { "welcome" -> Stage.Welcome; "pairing" -> Stage.Pairing; "home" -> Stage.Home; else -> Stage.Starting },
        o.getJSONObject("welcome").let { Welcome(it.getString("url"), it.getString("label"), it.getBoolean("busy"), it.text("error"), it.getBoolean("adding")) },
        o.one("code") { Code(it.getString("code"), it.getLong("seconds"), it.getBoolean("old")) },
        o.getString("server"), o.getBoolean("stale"), o.text("lost"),
        o.getJSONArray("units").each(::card), o.text("seen"),
        o.one("note") { Note(it.getLong("n"), it.getString("text"), it.getBoolean("bad")) },
        o.getJSONArray("programs").each { ProgramRow(readProgram(it.getJSONObject("program")), it.getString("what"), it.getString("units")) }, o.getLong("saved"),
        o.getJSONArray("servers").each { ServerRow(it.getString("id"), it.getString("name"), it.getString("url"), it.texts("urls"), it.getString("label"), it.getInt("login"), it.getBoolean("active")) },
        asked(o.getJSONObject("asked")), if (o.isNull("took")) null else o.getLong("took"),
        likes(o.getJSONObject("likes")),
    )
}
