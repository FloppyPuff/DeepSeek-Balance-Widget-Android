package com.example.deepseekwidget.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.deepseekwidget.R
import com.example.deepseekwidget.ui.theme.LinenCobaltTypography
import com.example.deepseekwidget.ui.theme.LocalLinenColors
import com.example.deepseekwidget.ui.theme.appStr
import com.example.deepseekwidget.ui.theme.rememberReducedMotion

/** 同步结果：驱动胶囊把「同步中…」收束为对勾 / 叹号 */
enum class SyncPillOutcome { Success, Failure }

// 与应用内成功提示胶囊的绿色保持一致（MainActivity 的成功徽标同色）
private val SuccessGreen = Color(0xFF10B981)

private val PILL_HEIGHT = 34.dp
private val ICON_SIZE = 18.dp

/**
 * 顶部形态变换胶囊（Morphing Pill）
 *
 * 一个控件贯穿下拉刷新的整条链路，替代默认的 Material 圆形指示器：
 * 1. **拉动阶段**：小圆形，内圈按 `distanceFraction` 画出进度弧，随拉动轻微上移；
 * 2. **刷新中**：圆形横向展开为胶囊，内容为转圈 + 「同步中…」；
 * 3. **完成**：内容收束为对勾 / 叹号图标（保留约 0.9s），随后整体淡出收起。
 *
 * 宽度变化交给 [animateContentSize]，避免手写尺寸插值；进度弧只在绘制阶段读取，
 * 不触发重组。减弱动态效果时去掉缩放与位移动画，仅保留淡入淡出。
 */
@Composable
fun LinenSyncPill(
    pullState: PullToRefreshState,
    isRefreshing: Boolean,
    outcome: SyncPillOutcome?,
    modifier: Modifier = Modifier,
) {
    val colors = LocalLinenColors.current
    val reducedMotion = rememberReducedMotion()
    val syncingLabel = appStr(R.string.syncing)

    // 只在「是否可见」这一次布尔翻转时读状态，避免拉动手势每帧重组
    val pulling by remember(pullState) {
        derivedStateOf { pullState.distanceFraction > 0.01f }
    }
    val progress = remember(pullState) {
        derivedStateOf { pullState.distanceFraction.coerceIn(0f, 1f) }
    }
    val settled = isRefreshing || outcome != null
    val visible = pulling || settled

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (reducedMotion) {
            fadeIn(tween(120))
        } else {
            fadeIn(tween(140)) + scaleIn(initialScale = 0.84f, animationSpec = tween(180))
        },
        exit = if (reducedMotion) {
            fadeOut(tween(120))
        } else {
            fadeOut(tween(180)) + scaleOut(targetScale = 0.9f, animationSpec = tween(180))
        },
    ) {
        Row(
            modifier = Modifier
                .graphicsLayer {
                    // 拉动阶段随进度淡入并轻微上移；刷新/结果阶段固定到位
                    val p = progress.value
                    translationY = if (settled) 0f else -(1f - p) * 10.dp.toPx()
                }
                .clip(CircleShape)
                .background(colors.card, CircleShape)
                .border(0.75.dp, colors.tertiary.copy(alpha = 0.18f), CircleShape)
                .animateContentSize()
                .heightIn(min = PILL_HEIGHT)
                .padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            when {
                outcome != null -> ResultIcon(outcome)
                isRefreshing -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(ICON_SIZE),
                        strokeWidth = 2.dp,
                        color = colors.cobalt,
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = syncingLabel,
                        color = colors.cobalt,
                        style = LinenCobaltTypography.countPill.copy(fontSize = 12.5.sp),
                    )
                }
                else -> PullRing(progressValue = progress.value, color = colors.cobalt)
            }
        }
    }
}

/** 拉动阶段：按进度画弧，进度只在绘制阶段读取 */
@Composable
private fun PullRing(progressValue: Float, color: Color) {
    Canvas(modifier = Modifier.size(ICON_SIZE)) {
        val stroke = 2.dp.toPx()
        val inset = stroke / 2f
        drawArc(
            color = color.copy(alpha = 0.22f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(size.width - stroke, size.height - stroke),
            style = Stroke(width = stroke),
        )
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * progressValue.coerceIn(0f, 1f),
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(size.width - stroke, size.height - stroke),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun ResultIcon(outcome: SyncPillOutcome) {
    val colors = LocalLinenColors.current
    val isSuccess = outcome == SyncPillOutcome.Success
    Box(
        modifier = Modifier
            .size(ICON_SIZE)
            .background(if (isSuccess) SuccessGreen else colors.danger, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isSuccess) Icons.Rounded.Check else Icons.Rounded.Close,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(12.dp),
        )
    }
}
