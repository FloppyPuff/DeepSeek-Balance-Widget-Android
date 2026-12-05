package com.example.deepseekwidget.ui.theme

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

val LocalReducedMotion = staticCompositionLocalOf { false }

/**
 * 连续性动画统一运动令牌
 * - 展开/收起及胶囊移动采用快起慢收曲线 cubic-bezier(0.32, 0.72, 0, 1)
 * - 减弱动态效果（ANIMATOR_DURATION_SCALE == 0f）统一降级为约 150ms 淡入淡出
 */
object LinenMotion {
    val EmphasizedEasing: Easing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)
    val StandardEasing: Easing = FastOutSlowInEasing

    const val TAB_CAPSULE_LEAD_MS = 300
    const val TAB_CAPSULE_MS = 420
    const val CARD_MORPH_MS = 400
    const val PANEL_EXPAND_MS = 380
    const val PANEL_COLLAPSE_MS = 320
    const val DATA_TRANSITION_MS = 260
    const val DIALOG_OPEN_MS = 380
    const val DIALOG_CLOSE_MS = 300
    const val STAGGER_STEP_MS = 25
    const val REDUCED_MOTION_FADE_MS = 150

    /** 余额刷新成功后的单色彩带撒花时长（减弱动态效果时整体跳过） */
    const val CONFETTI_MS = 1500

    /** 预览卡刷新完成时的克制回弹：下压段时长，回弹段用弹簧收尾 */
    const val CARD_CONFIRM_IN_MS = 90

    /** 预览卡刷新完成时斜向扫光走过一遍的时长 */
    const val CARD_SHIMMER_MS = 620
}

@Composable
@ReadOnlyComposable
fun rememberReducedMotion(): Boolean = LocalReducedMotion.current

@Composable
internal fun observeReducedMotionState(): Boolean {
    val context = LocalContext.current

    fun readReduced(): Boolean = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }.getOrDefault(false)

    var reduced by remember(context) { mutableStateOf(readReduced()) }

    DisposableEffect(context) {
        val resolver = context.contentResolver
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduced = readReduced()
            }
        }
        runCatching { resolver.registerContentObserver(uri, false, observer) }
        onDispose { runCatching { resolver.unregisterContentObserver(observer) } }
    }

    return reduced
}
