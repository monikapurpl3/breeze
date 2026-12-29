package app.breeze.breeze.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * What a control feels like, by what it means and not by how strong it is.
 *
 * From the vibrator itself: Android's own touch feedback does nothing, and
 * says it did, on every phone whose "touch vibration" is switched off.
 */
class Haptics(app: Context) {
    private val vibrator: Vibrator? = when {
        Build.VERSION.SDK_INT >= 31 -> (app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        else -> @Suppress("DEPRECATION") (app.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
    }?.takeIf { it.hasVibrator() }

    /** Not everybody wants to be told this way. */
    var on = true

    /** One notch: a degree, the next unit. */
    fun tick() = buzz(if (Build.VERSION.SDK_INT >= 29) VibrationEffect.EFFECT_TICK else 0, 8, 70)
    /** Something was chosen. */
    fun select() = buzz(if (Build.VERSION.SDK_INT >= 29) VibrationEffect.EFFECT_CLICK else 0, 12, 140)
    /** On or off: the one with a consequence across the room. */
    fun toggle() = buzz(if (Build.VERSION.SDK_INT >= 29) VibrationEffect.EFFECT_HEAVY_CLICK else 0, 25, 255)
    fun success() = toggle()
    /** Two beats, to be told from the others without looking. */
    fun failure() = buzz(if (Build.VERSION.SDK_INT >= 29) VibrationEffect.EFFECT_DOUBLE_CLICK else 0, 60, 255)

    private fun buzz(effect: Int, ms: Long, strength: Int) {
        val v = vibrator?.takeIf { on } ?: return
        when {
            Build.VERSION.SDK_INT >= 29 -> v.vibrate(VibrationEffect.createPredefined(effect))
            Build.VERSION.SDK_INT >= 26 -> v.vibrate(VibrationEffect.createOneShot(ms, strength))
            else -> @Suppress("DEPRECATION") v.vibrate(ms)
        }
    }
}
