package app.breeze.breeze

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

/* breeze_api::Program, to be filled in and sent back. */

enum class Kind { FAVOURITE, SCHEDULE, CURVE }

/** Everything a unit is told at once. */
@Immutable data class Scene(
    val power: Boolean = true, val mode: Mode = Mode.COOL, val target: Double = 22.0, val fan: Int = 102,
    val vertical: Boolean = false, val horizontal: Boolean = false, val eco: Boolean = false, val turbo: Boolean = false,
) {
    fun json(): JSONObject = JSONObject().put("power_state", power).put("operational_mode", mode.name).put("target_temperature", target)
        .put("fan_speed", fan).put("swing_mode", swing(vertical, horizontal)).put("eco", eco).put("turbo", turbo)
}

/** `days`: 0 is Monday, and none at all is every day. */
@Immutable data class Entry(val days: List<Int>, val time: String, val scene: Scene)
@Immutable data class Point(val time: String, val t: Double)

@Immutable data class Program(
    val id: String = "", val name: String = "", val enabled: Boolean = true, val units: List<String> = emptyList(), val kind: Kind = Kind.FAVOURITE,
    val scene: Scene = Scene(), val schedule: List<Entry> = emptyList(),
    val mode: Mode = Mode.COOL, val fan: Int = 102, val points: List<Point> = listOf(Point("08:00", 24.0), Point("22:00", 20.0)),
) {
    /** The mode that gives it its colour. */
    val tone get() = when (kind) {
        Kind.FAVOURITE -> scene.mode
        Kind.CURVE -> mode
        Kind.SCHEDULE -> schedule.find { it.scene.power }?.scene?.mode ?: Mode.COOL
    }

    /** `all` also with what belongs to another kind: for what is still being filled in. */
    fun json(all: Boolean = false): JSONObject = JSONObject().put("id", id).put("name", name).put("enabled", enabled).put("unit_ids", JSONArray(units)).put("kind", kind.name.lowercase()).apply {
        if (all || kind == Kind.FAVOURITE) put("favourite", scene.json())
        if (all || kind == Kind.SCHEDULE) put("schedule", JSONArray(schedule.map { JSONObject().put("days", JSONArray(it.days)).put("time", it.time).put("settings", it.scene.json()) }))
        if (all || kind == Kind.CURVE) put("curve", JSONObject().put("operational_mode", mode.name).put("fan_speed", fan)
            .put("points", JSONArray(points.map { JSONObject().put("time", it.time).put("temperature", it.t) })))
    }
}

@Immutable data class ProgramRow(val program: Program, val what: String, val units: String)

fun swing(vertical: Boolean, horizontal: Boolean) = when {
    vertical && horizontal -> "BOTH"
    vertical -> "VERTICAL"
    horizontal -> "HORIZONTAL"
    else -> "OFF"
}

fun minutes(time: String) = time.substringBefore(':').toInt() * 60 + time.substringAfter(':').toInt()

private fun scene(o: JSONObject): Scene {
    val n = Scene()
    val swing = o.optString("swing_mode")
    // One that somebody else made may leave things out.
    return Scene(o.optBoolean("power_state", true), mode(o.optString("operational_mode")).let { if (it == Mode.UNKNOWN) n.mode else it }, o.optDouble("target_temperature", n.target),
        o.optInt("fan_speed", n.fan), swing == "VERTICAL" || swing == "BOTH", swing == "HORIZONTAL" || swing == "BOTH", o.optBoolean("eco"), o.optBoolean("turbo"))
}

fun readProgram(o: JSONObject): Program {
    val n = Program()
    val c = o.optJSONObject("curve")
    return Program(
        o.getString("id"), o.getString("name"), o.getBoolean("enabled"), o.getJSONArray("unit_ids").let { a -> List(a.length()) { a.getString(it) } },
        Kind.entries.find { it.name.lowercase() == o.getString("kind") } ?: n.kind,
        o.optJSONObject("favourite")?.let(::scene) ?: n.scene,
        o.optJSONArray("schedule")?.each { e -> Entry(e.getJSONArray("days").let { d -> List(d.length()) { d.getInt(it) } }, e.getString("time"), scene(e.getJSONObject("settings"))) } ?: n.schedule,
        c?.let { mode(it.getString("operational_mode")) } ?: n.mode, c?.getInt("fan_speed") ?: n.fan,
        c?.getJSONArray("points")?.each { Point(it.getString("time"), it.getDouble("temperature")) } ?: n.points,
    )
}
