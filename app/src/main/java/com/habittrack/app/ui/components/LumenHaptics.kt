package com.habittrack.app.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.staticCompositionLocalOf
import com.habittrack.app.data.HapticStyle

/**
 * App-wide haptics. Every call reads the user's [HapticStyle] at the moment it fires, so a
 * change in Settings applies everywhere immediately.
 */
class LumenHaptics(context: Context, private val style: () -> HapticStyle) {
    private enum class Kind { TICK, TAP, SUCCESS, HEAVY }

    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }

    /** Date-strip detents, slider and picker steps. */
    fun tick() = play(Kind.TICK)
    /** Tabs, header icons, toggles, chips. */
    fun tap() = play(Kind.TAP)
    /** Habit achieved, habit created, Mark Done. */
    fun success() = play(Kind.SUCCESS)
    /** Long-press actions and deletes. */
    fun heavy() = play(Kind.HEAVY)

    /** Settings live preview: plays [preview] regardless of the stored choice. */
    fun preview(preview: HapticStyle) = play(Kind.SUCCESS, preview)

    private fun play(kind: Kind, s: HapticStyle = style()) {
        val v = vibrator?.takeIf { it.hasVibrator() } ?: return
        val effect = effectFor(s, kind, v.hasAmplitudeControl()) ?: return
        runCatching { v.vibrate(effect) }
    }

    private fun effectFor(s: HapticStyle, kind: Kind, amp: Boolean): VibrationEffect? {
        fun shot(ms: Long, a: Int) = VibrationEffect.createOneShot(ms, if (amp) a else VibrationEffect.DEFAULT_AMPLITUDE)
        fun wave(timings: LongArray, amps: IntArray) =
            if (amp) VibrationEffect.createWaveform(timings, amps, -1) else VibrationEffect.createWaveform(timings, -1)
        fun predefined(id: Int, ms: Long, a: Int) =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.createPredefined(id) else shot(ms, a)
        return when (s) {
            HapticStyle.OFF -> null
            HapticStyle.WHISPER -> when (kind) {
                Kind.TICK, Kind.TAP -> shot(10, 45)
                Kind.SUCCESS -> shot(18, 70)
                Kind.HEAVY -> shot(22, 90)
            }
            HapticStyle.CRISP -> when (kind) {
                Kind.TICK -> predefined(VibrationEffect.EFFECT_TICK, 10, 110)
                Kind.TAP -> predefined(VibrationEffect.EFFECT_CLICK, 16, 160)
                Kind.SUCCESS, Kind.HEAVY -> predefined(VibrationEffect.EFFECT_HEAVY_CLICK, 28, 230)
            }
            HapticStyle.PULSE -> when (kind) {
                Kind.TICK -> shot(10, 100)
                Kind.TAP -> wave(longArrayOf(0, 10, 30, 12), intArrayOf(0, 120, 0, 150))
                Kind.SUCCESS -> wave(longArrayOf(0, 14, 35, 18), intArrayOf(0, 180, 0, 220))
                Kind.HEAVY -> wave(longArrayOf(0, 20, 40, 28), intArrayOf(0, 200, 0, 255))
            }
            HapticStyle.STRONG -> when (kind) {
                Kind.TICK -> shot(28, 200)
                Kind.TAP -> shot(32, 230)
                Kind.SUCCESS, Kind.HEAVY -> shot(45, 255)
            }
        }
    }
}

val LocalLumenHaptics = staticCompositionLocalOf<LumenHaptics> { error("LumenHaptics not provided") }
