package com.example.deepseekwidget.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.deepseekwidget.ui.theme.LinenMotion
import com.example.deepseekwidget.ui.theme.LocalLinenColors
import com.example.deepseekwidget.ui.theme.rememberReducedMotion
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * 单色彩带撒花叠加层（余额刷新成功后播放）。
 *
 * 设计取舍：
 * - 配色只取品牌钴蓝的两个色调（cobalt / cobaltSoft），遵循项目「零红绿橙」的单色纪律，
 *   不使用彩色纸屑。
 * - 实现为单个 Canvas 叠加层，粒子参数在 remember 中一次性生成；动画进度只在绘制阶段读取，
 *   因此每秒的变化只触发重绘、不触发重组（符合「连续变化值延后到绘制阶段读取」的约束）。
 * - 动画期间不创建离屏图层、不做实时模糊，静止时整层不参与渲染。
 * - 减弱动态效果（ANIMATOR_DURATION_SCALE == 0）时整体跳过，不做降级淡入淡出——
 *   撒花本身是纯装饰，无障碍设置下应直接不出现。
 *
 * @param trigger 每次自增即播放一次；初始值 0 表示从未播放，不渲染任何内容。
 */
@Composable
fun ConfettiBurstOverlay(
    trigger: Int,
    modifier: Modifier = Modifier,
) {
    if (trigger <= 0) return

    val colors = LocalLinenColors.current
    val reducedMotion = rememberReducedMotion()
    val progress = remember { Animatable(0f) }
    // 仅在动画期间挂载 Canvas：避免常驻一个全屏绘制节点
    var active by remember { mutableStateOf(false) }

    val pieces = remember { buildConfettiPieces() }

    LaunchedEffect(trigger) {
        if (reducedMotion) return@LaunchedEffect
        active = true
        progress.snapTo(0f)
        try {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = LinenMotion.CONFETTI_MS,
                    easing = LinearEasing,
                ),
            )
        } finally {
            active = false
        }
    }

    if (!active) return

    val cobalt = colors.cobalt
    val cobaltSoft = colors.cobaltSoft

    Canvas(modifier = modifier) {
        // 在绘制阶段读取动画进度：只触发重绘，不触发重组
        val p = progress.value
        val w = size.width
        val h = size.height
        val originX = w * 0.5f
        val originY = h * 0.42f
        // 重力给足，让高抛的粒子也能回落出屏，形成完整抛物线
        val gravity = h * 1.90f

        pieces.forEach { piece ->
            // 每片错开起跑，避免整齐划一
            val local = ((p - piece.delay) / (1f - piece.delay)).coerceIn(0f, 1f)
            if (local <= 0f) return@forEach

            // 水平方向用 ease-out：起手迅速铺满全屏，随后减速，比线性更接近爆开的观感
            val spread = 1f - (1f - local) * (1f - local)
            val x = originX + piece.dx * w * spread
            val y = originY + piece.vy * h * local + 0.5f * gravity * local * local

            // 前 10% 淡入、后 28% 淡出
            val alpha = when {
                local < 0.10f -> local / 0.10f
                local > 0.72f -> ((1f - local) / 0.28f).coerceIn(0f, 1f)
                else -> 1f
            }
            if (alpha <= 0.01f) return@forEach

            val pieceW = piece.widthDp.dp.toPx()
            val pieceH = piece.heightDp.dp.toPx()
            rotate(degrees = piece.spin * local * 360f, pivot = Offset(x, y)) {
                drawRoundRect(
                    color = if (piece.soft) cobaltSoft else cobalt,
                    topLeft = Offset(x - pieceW / 2f, y - pieceH / 2f),
                    size = Size(pieceW, pieceH),
                    cornerRadius = CornerRadius(pieceW * 0.35f),
                    alpha = alpha,
                )
            }
        }
    }
}

private class ConfettiPiece(
    val dx: Float,
    val vy: Float,
    val spin: Float,
    val widthDp: Float,
    val heightDp: Float,
    val soft: Boolean,
    val delay: Float,
)

/**
 * 生成确定性的粒子参数（固定随机种子），保证每次撒花形态一致、可复现。
 *
 * 幅度标定：`dx` 是相对屏幕宽度的最大横向位移系数，`vy` 是相对屏幕高度的初始上升系数。
 * 两者按「横向铺满全屏、纵向高抛后回落出屏」取值，避免撒花只挤在卡片中央一小团。
 */
private fun buildConfettiPieces(): List<ConfettiPiece> {
    val random = Random(0x1C0BA17)
    return List(64) {
        // 角度：-168° ~ -12°（屏幕坐标系下指向上方，向左/右大幅散开）
        val angleDeg = random.nextFloat() * 156f - 168f
        val angleRad = Math.toRadians(angleDeg.toDouble())
        val speed = 0.55f + random.nextFloat() * 0.90f
        ConfettiPiece(
            // 0.50 系数：最快粒子约 0.71 屏宽，配合 ease-out 在中段即铺满屏幕
            dx = (cos(angleRad) * speed * 0.50f).toFloat(),
            // 0.62 系数：最快粒子上升约 0.90 屏高，再由重力带回屏幕下方
            vy = (sin(angleRad) * speed * 0.62f).toFloat(),
            spin = if (random.nextBoolean()) 1f + random.nextFloat() else -(1f + random.nextFloat()),
            widthDp = 3.0f + random.nextFloat() * 2.4f,
            heightDp = 4.2f + random.nextFloat() * 4.8f,
            soft = random.nextFloat() < 0.30f,
            delay = random.nextFloat() * 0.10f,
        )
    }
}
