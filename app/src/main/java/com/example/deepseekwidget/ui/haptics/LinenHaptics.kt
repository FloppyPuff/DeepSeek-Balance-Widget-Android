package com.example.deepseekwidget.ui.haptics

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.example.deepseekwidget.data.SecureKeyStore

enum class LinenHapticType {
    TICK,
    CLICK,
    CONFIRM,
    REJECT,
}

@Immutable
class LinenHapticController internal constructor(
    private val context: Context?,
    private val enabled: Boolean,
) {
    fun perform(type: LinenHapticType) {
        if (enabled && context != null) {
            LinenHaptics.trigger(context, type)
        }
    }

    fun tick() = perform(LinenHapticType.TICK)
    fun click() = perform(LinenHapticType.CLICK)
    fun confirm() = perform(LinenHapticType.CONFIRM)
    fun reject() = perform(LinenHapticType.REJECT)
}

val LocalLinenHaptics = staticCompositionLocalOf {
    LinenHapticController(context = null, enabled = false)
}

@Composable
fun rememberLinenHapticController(enabled: Boolean): LinenHapticController {
    val appContext = LocalContext.current.applicationContext
    return remember(appContext, enabled) {
        LinenHapticController(context = appContext, enabled = enabled)
    }
}

/**
 * 全局三档触感引擎（Tick / Click / Confirm & Reject）
 * 同时兼容应用内 Compose 交互与桌面小组件 BroadcastReceiver 场景，
 * 遵守应用内总开关、系统触摸振动设置与省电模式约束。
 */
object LinenHaptics {

    fun perform(context: Context, type: LinenHapticType) {
        if (!SecureKeyStore.isHapticFeedbackEnabled(context)) return
        trigger(context, type)
    }

    fun trigger(context: Context, type: LinenHapticType) {
        val appContext = context.applicationContext ?: context
        if (!isSystemTouchHapticAllowed(appContext)) return
        val vibrator = resolveVibrator(appContext) ?: return
        if (!vibrator.hasVibrator()) return

        val effect = buildEffect(vibrator, type)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_TOUCH)
                    .build()
                vibrator.vibrate(effect, attrs)
            } else {
                @Suppress("DEPRECATION")
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                @Suppress("DEPRECATION")
                vibrator.vibrate(effect, attrs)
            }
        }
    }

    private fun isSystemTouchHapticAllowed(context: Context): Boolean {
        val touchEnabled = runCatching {
            @Suppress("DEPRECATION")
            Settings.System.getInt(
                context.contentResolver,
                Settings.System.HAPTIC_FEEDBACK_ENABLED,
                1,
            ) != 0
        }.getOrDefault(true)
        if (!touchEnabled) return false

        val powerSave = runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isPowerSaveMode == true
        }.getOrDefault(false)
        return !powerSave
    }

    private fun resolveVibrator(context: Context): Vibrator? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
    }

    private fun buildEffect(vibrator: Vibrator, type: LinenHapticType): VibrationEffect {
        return when (type) {
            LinenHapticType.TICK -> buildTickEffect(vibrator)
            LinenHapticType.CLICK -> buildClickEffect(vibrator)
            LinenHapticType.CONFIRM -> buildConfirmEffect(vibrator)
            LinenHapticType.REJECT -> buildRejectEffect(vibrator)
        }
    }

    private fun buildTickEffect(vibrator: Vibrator): VibrationEffect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)
        ) {
            return VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.65f)
                .compose()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)
        ) {
            return VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.55f)
                .compose()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
        }
        return createOneShotSafe(vibrator, durationMs = 8L, amplitude = 60)
    }

    private fun buildClickEffect(vibrator: Vibrator): VibrationEffect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)
        ) {
            return VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.78f)
                .compose()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
        }
        return createOneShotSafe(vibrator, durationMs = 14L, amplitude = 110)
    }

    private fun buildConfirmEffect(vibrator: Vibrator): VibrationEffect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator.areAllPrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_TICK,
                VibrationEffect.Composition.PRIMITIVE_CLICK,
            )
        ) {
            return VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.55f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.85f, 55)
                .compose()
        }
        return createWaveformSafe(
            vibrator = vibrator,
            timings = longArrayOf(0L, 10L, 55L, 16L),
            amplitudes = intArrayOf(0, 75, 0, 150),
        )
    }

    private fun buildRejectEffect(vibrator: Vibrator): VibrationEffect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator.areAllPrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_CLICK,
                VibrationEffect.Composition.PRIMITIVE_TICK,
            )
        ) {
            return VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.90f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.95f, 45)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.75f, 45)
                .compose()
        }
        return createWaveformSafe(
            vibrator = vibrator,
            timings = longArrayOf(0L, 16L, 45L, 18L, 45L, 12L),
            amplitudes = intArrayOf(0, 165, 0, 185, 0, 120),
        )
    }

    private fun createOneShotSafe(
        vibrator: Vibrator,
        durationMs: Long,
        amplitude: Int,
    ): VibrationEffect {
        val safeAmp = if (vibrator.hasAmplitudeControl()) {
            amplitude
        } else {
            VibrationEffect.DEFAULT_AMPLITUDE
        }
        return VibrationEffect.createOneShot(durationMs, safeAmp)
    }

    private fun createWaveformSafe(
        vibrator: Vibrator,
        timings: LongArray,
        amplitudes: IntArray,
    ): VibrationEffect {
        return if (vibrator.hasAmplitudeControl()) {
            VibrationEffect.createWaveform(timings, amplitudes, -1)
        } else {
            VibrationEffect.createWaveform(timings, -1)
        }
    }
}
