package com.example.deepseekwidget.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.deepseekwidget.R
import com.example.deepseekwidget.ui.haptics.LocalLinenHaptics
import com.example.deepseekwidget.ui.theme.LinenCobaltRadius
import com.example.deepseekwidget.ui.theme.LinenCobaltSpacing
import com.example.deepseekwidget.ui.theme.LinenCobaltTypography
import com.example.deepseekwidget.ui.theme.LinenMotion
import com.example.deepseekwidget.ui.theme.LinenUiFont
import com.example.deepseekwidget.ui.theme.LocalLinenColors
import com.example.deepseekwidget.ui.theme.appStr
import com.example.deepseekwidget.ui.theme.rememberReducedMotion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val COLLAPSED_BAR_HEIGHT = 44.dp
private val TOP_BAR_BACKDROP_HEIGHT = 48.dp
private val HEADER_COLLAPSE_DISTANCE = 44.dp
// 停在顶栏折叠距离的这两个比例之间时，滚动结束后自动吸附到 0 或折叠位
private const val HEADER_SNAP_LOWER_FRACTION = 0.05f
private const val HEADER_SNAP_UPPER_FRACTION = 0.95f
// 触底判定范围：滚动位置进入「最大值 - 该距离」即视为到达底部
private val BOTTOM_ARRIVAL_ZONE = 8.dp

/**
 * 页面被滚动（拖拽或惯性）撞到顶部/底部的那一刻各给一次轻触感。
 *
 * 两端共用同一个嵌套滚动连接，避免出现「只有到顶有反馈」这类半截实现。
 * 只认「滚动消费把位置带进边界范围」的那一帧，所以以下情况保持静默：
 * - 页面起始就在顶部/底部、手指继续下拉/上推；
 * - 内容高度变化（折叠展开行、切换 2×1 ↔ 2×2）把位置夹到边界 —— 不经过滚动消费，不会有回调；
 * - 内容不足一屏（maxValue = 0）—— 没有可滚动的边界可言。
 *
 * 顶部范围取吸附下界，与 [LinenCollapsingTopBar] 的回弹衔接：停在范围之上的由吸附动画
 * 落回顶部时给触感，两段之间不留空档。
 *
 * 必须写在 verticalScroll 之前，作为滚动容器的嵌套滚动父节点才能收到回调。
 */
@Composable
fun Modifier.linenEdgeArrivalHaptics(scrollState: ScrollState): Modifier {
    val haptics = LocalLinenHaptics.current
    val density = LocalDensity.current
    val topZonePx = with(density) {
        (HEADER_COLLAPSE_DISTANCE * HEADER_SNAP_LOWER_FRACTION).toPx()
    }
    val bottomZonePx = with(density) { BOTTOM_ARRIVAL_ZONE.toPx() }

    val connection = remember(scrollState, haptics, topZonePx, bottomZonePx) {
        object : NestedScrollConnection {
            // 本轮嵌套滚动开始前的位置，用来判断这一帧是否恰好跨进边界
            private var valueBeforeScroll = 0

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                valueBeforeScroll = scrollState.value
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val current = scrollState.value

                // 到顶：向下数值方向跨过顶部范围（手指下滑）
                if (valueBeforeScroll >= topZonePx && current < topZonePx) {
                    haptics.tick()
                    return Offset.Zero
                }

                // 到底：滚动位置向上跨过「最大值 - 触底范围」。
                // 要求 maxValue 明显大于两端判定范围，避免极短内容里底部条件长期成立而误触
                val maxValue = scrollState.maxValue
                val bottomZoneStart = maxValue - bottomZonePx
                if (maxValue > 2 * bottomZonePx && bottomZoneStart > topZonePx &&
                    valueBeforeScroll < bottomZoneStart && current >= bottomZoneStart
                ) {
                    haptics.tick()
                }
                return Offset.Zero
            }
        }
    }
    return this.nestedScroll(connection)
}

@Composable
fun LinenCollapsingTopBar(
    title: String,
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    suppressTitle: Boolean = false,
) {
    val colors = LocalLinenColors.current
    val haptics = LocalLinenHaptics.current
    val reducedMotion = rememberReducedMotion()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val titleToastAlphaState = animateFloatAsState(
        targetValue = if (suppressTitle) 0f else 1f,
        animationSpec = if (reducedMotion) {
            tween(durationMillis = LinenMotion.REDUCED_MOTION_FADE_MS)
        } else {
            tween(
                durationMillis = if (suppressTitle) 150 else 220,
                delayMillis = if (suppressTitle) 0 else 55,
                easing = LinenMotion.EmphasizedEasing,
            )
        },
        label = "topBarTitleToastAlpha",
    )
    val titleToastScaleState = animateFloatAsState(
        targetValue = if (suppressTitle && !reducedMotion) 0.96f else 1f,
        animationSpec = if (reducedMotion) {
            tween(0)
        } else {
            tween(
                durationMillis = if (suppressTitle) 150 else 220,
                delayMillis = if (suppressTitle) 0 else 55,
                easing = LinenMotion.EmphasizedEasing,
            )
        },
        label = "topBarTitleToastScale",
    )
    val titleToastOffsetPxState = animateFloatAsState(
        targetValue = if (suppressTitle && !reducedMotion) with(density) { (-4).dp.toPx() } else 0f,
        animationSpec = if (reducedMotion) {
            tween(0)
        } else {
            tween(
                durationMillis = if (suppressTitle) 150 else 220,
                delayMillis = if (suppressTitle) 0 else 55,
                easing = LinenMotion.EmphasizedEasing,
            )
        },
        label = "topBarTitleToastOffsetY",
    )
    val topBarSurfaceColor = colors.paper
    val collapsePx = with(density) { HEADER_COLLAPSE_DISTANCE.toPx() }
    val expandedTopPx = with(density) { 16.dp.toPx() }
    val collapsedTopPx = with(density) { 10.5.dp.toPx() }

    LaunchedEffect(scrollState, collapsePx, reducedMotion, haptics) {
        snapshotFlow { scrollState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { inProgress ->
                if (!inProgress && !reducedMotion && scrollState.maxValue >= collapsePx) {
                    val fraction = scrollState.value / collapsePx
                    if (fraction in HEADER_SNAP_LOWER_FRACTION..HEADER_SNAP_UPPER_FRACTION) {
                        val target = if (fraction >= 0.5f) collapsePx.roundToInt() else 0
                        try {
                            scrollState.animateScrollTo(
                                value = target,
                                animationSpec = tween(
                                    durationMillis = 200,
                                    easing = LinenMotion.EmphasizedEasing,
                                ),
                            )
                        } catch (e: CancellationException) {
                            // 用户触摸打断吸附时，mutate 以 CancellationException 子类结束
                            // （本版本的 MutationInterruptedException 是 internal，不能直接引用）。
                            // ensureActive 区分两种情况：真实协程取消 → 重新抛出让 LaunchedEffect
                            // 正常终止；仅被打断 → 吞掉并继续监听，下一次手势仍可吸附。
                            currentCoroutineContext().ensureActive()
                            return@collect
                        }
                        // 回弹落回顶部才算「滑到顶」；吸到折叠位不给触感
                        if (target == 0) {
                            haptics.tick()
                        }
                    }
                }
            }
    }

    val compactReached by remember(scrollState, collapsePx) {
        derivedStateOf { scrollState.value >= collapsePx }
    }
    val reducedCompactAlphaState = animateFloatAsState(
        targetValue = if (compactReached) 1f else 0f,
        animationSpec = tween(durationMillis = LinenMotion.REDUCED_MOTION_FADE_MS),
        label = "reducedHeaderAlpha",
    )
    val showBackdrop by remember(scrollState, collapsePx, reducedMotion) {
        derivedStateOf {
            if (reducedMotion) {
                compactReached || reducedCompactAlphaState.value > 0.01f
            } else {
                scrollState.value > collapsePx * 0.14f
            }
        }
    }
    val canTapToTop by remember(scrollState, collapsePx, reducedMotion) {
        derivedStateOf {
            if (reducedMotion) {
                scrollState.value >= collapsePx
            } else {
                scrollState.value >= collapsePx * 0.45f
            }
        }
    }
    val onBarClick: () -> Unit = remember(haptics, scope, reducedMotion, scrollState) {
        {
            haptics.tick()
            scope.launch {
                if (reducedMotion) {
                    scrollState.scrollTo(0)
                } else {
                    scrollState.animateScrollTo(
                        value = 0,
                        animationSpec = tween(
                            durationMillis = 280,
                            easing = LinenMotion.EmphasizedEasing,
                        ),
                    )
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxWidth()) {
        if (showBackdrop) {
            val topHairlineColor = if (colors.isDark) Color(0x12FFFFFF) else Color(0x0D000000)
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        val currentAlpha = if (reducedMotion) {
                            reducedCompactAlphaState.value
                        } else {
                            val p = (scrollState.value / collapsePx).coerceIn(0f, 1f)
                            ((p - 0.14f) / 0.86f).coerceIn(0f, 1f)
                        }
                        if (currentAlpha > 0.005f) {
                            drawRect(topBarSurfaceColor.copy(alpha = topBarSurfaceColor.alpha * currentAlpha))
                            val hairlineHeight = 0.5.dp.toPx()
                            drawRect(
                                color = topHairlineColor.copy(alpha = topHairlineColor.alpha * currentAlpha),
                                topLeft = Offset(0f, size.height - hairlineHeight),
                                size = Size(size.width, hairlineHeight),
                            )
                        }
                    }
                    .statusBarsPadding()
                    .height(TOP_BAR_BACKDROP_HEIGHT),
            )
            if (canTapToTop) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(TOP_BAR_BACKDROP_HEIGHT)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onBarClick,
                        ),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .padding(horizontal = LinenCobaltSpacing.margin),
            ) {
                if (reducedMotion) {
                    if (!compactReached) {
                        Text(
                            text = title,
                            color = colors.ink,
                            style = LinenCobaltTypography.largeTitle,
                            maxLines = 1,
                            modifier = Modifier.graphicsLayer {
                                translationY = expandedTopPx - scrollState.value.toFloat()
                                alpha = titleToastAlphaState.value
                            },
                        )
                    }
                    if (showBackdrop) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(COLLAPSED_BAR_HEIGHT)
                                .graphicsLayer {
                                    alpha = reducedCompactAlphaState.value * titleToastAlphaState.value
                                },
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = title,
                                color = colors.ink,
                                style = LinenCobaltTypography.largeTitle.copy(
                                    fontSize = 19.sp,
                                    lineHeight = 23.sp,
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                } else {
                    Text(
                        text = title,
                        color = colors.ink,
                        style = LinenCobaltTypography.largeTitle,
                        maxLines = 1,
                        modifier = Modifier.graphicsLayer {
                            val p = (scrollState.value / collapsePx).coerceIn(0f, 1f)
                            val titleScale = lerp(1f, 19f / 29f, p)
                            transformOrigin = TransformOrigin(0f, 0f)
                            scaleX = titleScale * titleToastScaleState.value
                            scaleY = titleScale * titleToastScaleState.value
                            translationY = lerp(expandedTopPx, collapsedTopPx, p) + titleToastOffsetPxState.value
                            alpha = titleToastAlphaState.value
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun LinenRuledSectionHead(
    title: String,
    modifier: Modifier = Modifier,
    leadingBadge: (@Composable () -> Unit)? = null,
    countText: String? = null,
    urgentPill: Boolean = false,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = LocalLinenColors.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                color = colors.secondary,
                style = LinenCobaltTypography.caption,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 4.dp),
            )
            if (leadingBadge != null) {
                Spacer(Modifier.width(8.dp))
                leadingBadge()
            }
            Spacer(Modifier.weight(1f))
            if (countText != null) {
                LinenPill(
                    text = countText,
                    tone = if (urgentPill) LinenPillTone.COBALT else LinenPillTone.NEUTRAL,
                )
            }
            if (trailingContent != null) {
                if (countText != null) {
                    Spacer(Modifier.width(10.dp))
                }
                trailingContent()
            }
        }
        Spacer(Modifier.height(9.dp))
    }
}

@Composable
fun LinenFormCaption(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalLinenColors.current
    Text(
        text = text,
        color = colors.secondary,
        style = LinenCobaltTypography.caption,
        modifier = modifier.padding(start = 4.dp, bottom = 8.dp),
    )
}

@Composable
fun LinenGroupedCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalLinenColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(LinenCobaltRadius.CardShape)
            .background(colors.card)
            .border(
                width = if (colors.isDark) 1.dp else 0.75.dp,
                color = if (colors.isDark) colors.hairline.copy(alpha = 0.65f) else colors.hairline,
                shape = LinenCobaltRadius.CardShape,
            ),
        content = content,
    )
}

@Composable
fun LinenInsetDivider(modifier: Modifier = Modifier) {
    val dividerColor = LocalLinenColors.current.hairline.copy(alpha = 0.72f)
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(0.6.dp)
            .drawBehind {
                val startX = LinenCobaltSpacing.insetDividerStart.toPx()
                val width = (size.width - startX).coerceAtLeast(0f)
                if (width > 0f) {
                    drawRect(
                        color = dividerColor,
                        topLeft = Offset(startX, 0f),
                        size = Size(width, size.height),
                    )
                }
            },
    )
}

@Composable
fun LinenFullDivider(modifier: Modifier = Modifier) {
    val dividerColor = LocalLinenColors.current.hairline.copy(alpha = 0.72f)
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(0.6.dp)
            .drawBehind { drawRect(dividerColor) },
    )
}

enum class LinenPillTone {
    NEUTRAL,
    COBALT,
    DANGER,
}

@Composable
fun LinenPill(
    text: String,
    modifier: Modifier = Modifier,
    tone: LinenPillTone = LinenPillTone.NEUTRAL,
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalLinenColors.current
    val (bg, fg) = when (tone) {
        LinenPillTone.DANGER -> colors.dangerSoft to colors.danger
        LinenPillTone.COBALT -> colors.cobaltSoft to colors.cobalt
        LinenPillTone.NEUTRAL -> colors.well to colors.secondary
    }

    Box(
        modifier = modifier
            .clip(LinenCobaltRadius.PillShape)
            .background(bg)
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 8.5.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = fg,
            style = LinenCobaltTypography.countPill.copy(fontSize = 12.sp),
            maxLines = 1,
        )
    }
}

@Composable
fun LinenStatusBadge(
    text: String,
    isSuccess: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalLinenColors.current
    val bg = if (isSuccess) colors.successSoft else colors.cobaltSoft
    val fg = if (isSuccess) colors.success else colors.cobalt

    Row(
        modifier = modifier
            .background(bg, LinenCobaltRadius.PillShape)
            .padding(horizontal = 9.dp, vertical = 3.5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isSuccess) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .background(fg, CircleShape),
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = text,
            color = fg,
            style = LinenCobaltTypography.countPill.copy(fontFamily = LinenUiFont, fontSize = 12.sp),
            maxLines = 1,
        )
    }
}

@Composable
fun LinenListRow(
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingText: String? = null,
    trailingMono: Boolean = false,
    showChevron: Boolean = true,
    isExternalLink: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalLinenColors.current
    val haptics = LocalLinenHaptics.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button) {
                        // 可点击行统一在组件内给轻触感：此前只有部分行（展开行/开关）有反馈，
                        // 列表行全部静默，导致同类交互手感不一致
                        haptics.tick()
                        onClick()
                    }
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(LinenCobaltSpacing.iconSlot),
            contentAlignment = Alignment.Center,
        ) {
            when {
                leadingIcon != null -> leadingIcon()
                icon != null -> Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.secondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.width(LinenCobaltSpacing.iconTextGap))
        Text(
            text = label,
            color = colors.ink,
            style = LinenCobaltTypography.rowLabel,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (trailingText != null) {
            Spacer(Modifier.width(10.dp))
            Text(
                text = trailingText,
                color = colors.tertiary,
                style = if (trailingMono) {
                    LinenCobaltTypography.mono.copy(fontSize = 13.sp)
                } else {
                    LinenCobaltTypography.rowSub.copy(fontSize = 13.sp)
                },
                maxLines = 1,
            )
        }
        if (isExternalLink) {
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                tint = colors.tertiary.copy(alpha = 0.75f),
                modifier = Modifier.size(16.dp),
            )
        } else if (showChevron) {
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.tertiary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun LinenExpandableRow(
    label: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingText: String? = null,
    trailingMono: Boolean = false,
    trailingPillText: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalLinenColors.current
    val haptics = LocalLinenHaptics.current
    val reducedMotion = rememberReducedMotion()
    val colorDuration = if (reducedMotion) LinenMotion.REDUCED_MOTION_FADE_MS else 220
    val rotationState = animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else if (expanded) LinenMotion.PANEL_EXPAND_MS else LinenMotion.PANEL_COLLAPSE_MS,
            easing = LinenMotion.EmphasizedEasing,
        ),
        label = "expandChevron",
    )
    val capsuleBgState = animateColorAsState(
        targetValue = if (expanded) colors.cobaltSoft else colors.well,
        animationSpec = tween(durationMillis = colorDuration, easing = LinenMotion.EmphasizedEasing),
        label = "expandPillBg",
    )
    val capsuleFg by animateColorAsState(
        targetValue = if (expanded) colors.cobalt else colors.text,
        animationSpec = tween(durationMillis = colorDuration, easing = LinenMotion.EmphasizedEasing),
        label = "expandPillFg",
    )
    val arrowTint by animateColorAsState(
        targetValue = if (expanded) colors.cobalt else colors.secondary,
        animationSpec = tween(durationMillis = colorDuration, easing = LinenMotion.EmphasizedEasing),
        label = "expandArrowTint",
    )
    val capsuleValue = trailingPillText ?: trailingText

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                ) {
                    haptics.tick()
                    onToggle()
                }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(LinenCobaltSpacing.iconSlot),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    leadingIcon != null -> leadingIcon()
                    icon != null -> Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colors.secondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.width(LinenCobaltSpacing.iconTextGap))
            Text(
                text = label,
                color = colors.ink,
                style = LinenCobaltTypography.rowLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            Row(
                modifier = Modifier
                    .drawBehind {
                        val r = size.height / 2f
                        drawRoundRect(
                            color = capsuleBgState.value,
                            cornerRadius = CornerRadius(r, r),
                        )
                    }
                    .padding(
                        start = if (capsuleValue != null) 10.dp else 7.dp,
                        end = 7.dp,
                        top = 4.dp,
                        bottom = 4.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (capsuleValue != null) {
                    Text(
                        text = capsuleValue,
                        color = capsuleFg,
                        style = if (trailingMono) {
                            LinenCobaltTypography.mono.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        } else {
                            LinenCobaltTypography.rowSub.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                        },
                        maxLines = 1,
                    )
                    Spacer(Modifier.width(3.dp))
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = arrowTint,
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { rotationZ = rotationState.value },
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = if (reducedMotion) {
                fadeIn(tween(LinenMotion.REDUCED_MOTION_FADE_MS))
            } else {
                expandVertically(tween(LinenMotion.PANEL_EXPAND_MS, easing = LinenMotion.EmphasizedEasing)) +
                    fadeIn(tween(200, delayMillis = 120, easing = LinenMotion.EmphasizedEasing))
            },
            exit = if (reducedMotion) {
                fadeOut(tween(LinenMotion.REDUCED_MOTION_FADE_MS))
            } else {
                fadeOut(tween(100, easing = LinenMotion.EmphasizedEasing)) +
                    shrinkVertically(tween(LinenMotion.PANEL_COLLAPSE_MS, easing = LinenMotion.EmphasizedEasing))
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.drawer),
            ) {
                LinenFullDivider()
                content()
            }
        }
    }
}

@Composable
fun LinenStaggeredItem(
    visible: Boolean,
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reducedMotion = rememberReducedMotion()
    val density = LocalDensity.current
    val enterOffsetPx = with(density) { 8.dp.toPx() }

    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = when {
            reducedMotion -> tween(LinenMotion.REDUCED_MOTION_FADE_MS)
            visible -> tween(
                durationMillis = 180,
                delayMillis = 140 + index * LinenMotion.STAGGER_STEP_MS,
                easing = LinenMotion.EmphasizedEasing,
            )
            else -> tween(
                durationMillis = 95,
                easing = LinenMotion.EmphasizedEasing,
            )
        },
        label = "staggerAlpha$index",
    )
    val translationY by animateFloatAsState(
        targetValue = if (visible || reducedMotion) 0f else enterOffsetPx,
        animationSpec = when {
            reducedMotion -> tween(0)
            visible -> tween(
                durationMillis = 200,
                delayMillis = 140 + index * LinenMotion.STAGGER_STEP_MS,
                easing = LinenMotion.EmphasizedEasing,
            )
            else -> tween(
                durationMillis = 95,
                easing = LinenMotion.EmphasizedEasing,
            )
        },
        label = "staggerOffset$index",
    )

    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            this.translationY = translationY
        },
    ) {
        content()
    }
}

@Composable
fun LinenSwitchRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    hapticOnToggle: Boolean = true,
) {
    val colors = LocalLinenColors.current
    val haptics = LocalLinenHaptics.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable(role = Role.Switch) {
                if (hapticOnToggle) {
                    haptics.click()
                }
                onCheckedChange(!checked)
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(LinenCobaltSpacing.iconSlot),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.secondary,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(LinenCobaltSpacing.iconTextGap))
        Text(
            text = label,
            color = colors.ink,
            style = LinenCobaltTypography.rowLabel,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        LinenCompactSwitch(checked = checked)
    }
}

@Composable
private fun LinenCompactSwitch(
    checked: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalLinenColors.current
    val reducedMotion = rememberReducedMotion()
    val animMs = if (reducedMotion) LinenMotion.REDUCED_MOTION_FADE_MS else 220

    val thumbOffsetState = animateFloatAsState(
        targetValue = if (checked) 18f else 0f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else 220,
            easing = LinenMotion.EmphasizedEasing,
        ),
        label = "switchThumbX",
    )
    val trackColorState = animateColorAsState(
        targetValue = if (checked) colors.cobaltFill else colors.well,
        animationSpec = tween(durationMillis = animMs, easing = LinenMotion.EmphasizedEasing),
        label = "switchTrackColor",
    )
    val borderColorState = animateColorAsState(
        targetValue = if (checked) colors.cobaltFill else colors.hairline,
        animationSpec = tween(durationMillis = animMs, easing = LinenMotion.EmphasizedEasing),
        label = "switchBorderColor",
    )
    val thumbColorState = animateColorAsState(
        targetValue = when {
            checked -> colors.onCobalt
            colors.isDark -> colors.secondary
            else -> Color.White
        },
        animationSpec = tween(durationMillis = animMs, easing = LinenMotion.EmphasizedEasing),
        label = "switchThumbColor",
    )
    val drawUncheckedRim = !colors.isDark && !checked

    Spacer(
        modifier = modifier
            .size(width = 44.dp, height = 26.dp)
            .drawBehind {
                val trackRadius = size.height / 2f
                drawRoundRect(
                    color = trackColorState.value,
                    cornerRadius = CornerRadius(trackRadius, trackRadius),
                )
                val borderStroke = 1.dp.toPx()
                val halfBorder = borderStroke / 2f
                val innerRadius = (trackRadius - halfBorder).coerceAtLeast(0f)
                drawRoundRect(
                    color = borderColorState.value,
                    topLeft = Offset(halfBorder, halfBorder),
                    size = Size(size.width - borderStroke, size.height - borderStroke),
                    cornerRadius = CornerRadius(innerRadius, innerRadius),
                    style = Stroke(width = borderStroke),
                )

                val padPx = 3.dp.toPx()
                val thumbDiameter = 20.dp.toPx()
                val thumbRadius = thumbDiameter / 2f
                val thumbCenter = Offset(
                    x = padPx + thumbRadius + thumbOffsetState.value.dp.toPx(),
                    y = size.height / 2f,
                )
                drawCircle(
                    color = thumbColorState.value,
                    radius = thumbRadius,
                    center = thumbCenter,
                )
                if (drawUncheckedRim) {
                    val rimStroke = 0.5.dp.toPx()
                    drawCircle(
                        color = Color(0x180F1115),
                        radius = (thumbRadius - rimStroke / 2f).coerceAtLeast(0f),
                        center = thumbCenter,
                        style = Stroke(width = rimStroke),
                    )
                }
            },
    )
}

@Composable
fun LinenSegmentedPillRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    val colors = LocalLinenColors.current
    val haptics = LocalLinenHaptics.current
    val reducedMotion = rememberReducedMotion()
    val hasValidSelection = selectedIndex in options.indices
    val maxIndex = (options.size - 1).coerceAtLeast(0)

    var lastValidIndex by remember(options.size) {
        mutableIntStateOf(selectedIndex.coerceIn(0, maxIndex))
    }
    var movingRight by remember(options.size) { mutableStateOf(true) }
    var snapPosition by remember(options.size) { mutableStateOf(false) }
    var wasUnselected by remember(options.size) { mutableStateOf(!hasValidSelection) }

    if (hasValidSelection) {
        if (wasUnselected) {
            snapPosition = true
            lastValidIndex = selectedIndex
        } else if (selectedIndex != lastValidIndex) {
            snapPosition = false
            movingRight = selectedIndex > lastValidIndex
            lastValidIndex = selectedIndex
        } else {
            snapPosition = false
        }
        wasUnselected = false
    } else {
        snapPosition = false
        wasUnselected = true
    }

    val targetPos = lastValidIndex.toFloat()
    val leadSpec = tween<Float>(
        durationMillis = if (reducedMotion || snapPosition) 0 else 280,
        easing = LinenMotion.EmphasizedEasing,
    )
    val trailSpec = tween<Float>(
        durationMillis = if (reducedMotion || snapPosition) 0 else 380,
        easing = LinenMotion.EmphasizedEasing,
    )

    val leftProgress by animateFloatAsState(
        targetValue = targetPos,
        animationSpec = if (movingRight) trailSpec else leadSpec,
        label = "segPillLeft",
    )
    val rightProgress by animateFloatAsState(
        targetValue = targetPos,
        animationSpec = if (movingRight) leadSpec else trailSpec,
        label = "segPillRight",
    )
    val highlightAlpha by animateFloatAsState(
        targetValue = if (hasValidSelection) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) LinenMotion.REDUCED_MOTION_FADE_MS else 180,
            easing = LinenMotion.EmphasizedEasing,
        ),
        label = "segPillAlpha",
    )

    val thumbBg = if (colors.isDark) Color(0xFF2E323D) else Color.White
    val thumbBorder = if (colors.isDark) Color.White.copy(alpha = 0.08f) else colors.ink.copy(alpha = 0.08f)
    val trackBorder = if (colors.isDark) colors.hairline.copy(alpha = 0.5f) else colors.ink.copy(alpha = 0.04f)
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .background(colors.well, CircleShape)
            .border(0.6.dp, trackBorder, CircleShape)
            .padding(3.dp),
    ) {
        val count = options.size
        val innerWidthPx = with(density) { maxWidth.toPx() }
        val slotWidthPx = innerWidthPx / count

        if (!reducedMotion && highlightAlpha > 0.005f && slotWidthPx > 0f) {
            val minEdge = min(leftProgress, rightProgress)
            val maxEdge = max(leftProgress, rightProgress)
            val spread = (maxEdge - minEdge).coerceIn(0f, max(1f, count - 1f))
            val stretchFactor = (spread / 0.35f).coerceIn(0f, 1f)
            val thumbLeftPx = minEdge * slotWidthPx
            val thumbWidthPx = (maxEdge - minEdge) * slotWidthPx + slotWidthPx
            val thumbWidthDp = with(density) { thumbWidthPx.toDp() }
            Box(
                modifier = Modifier
                    .offset { IntOffset(thumbLeftPx.roundToInt(), 0) }
                    .width(thumbWidthDp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleY = 1f - 0.10f * stretchFactor
                        alpha = highlightAlpha
                    }
                    .background(thumbBg, CircleShape)
                    .border(0.6.dp, thumbBorder, CircleShape),
            )
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                val fgColor by animateColorAsState(
                    targetValue = if (selected) colors.ink else colors.secondary,
                    animationSpec = tween(
                        durationMillis = if (reducedMotion) LinenMotion.REDUCED_MOTION_FADE_MS else 220,
                        easing = LinenMotion.EmphasizedEasing,
                    ),
                    label = "segTextColor$index",
                )
                val reducedThumbModifier = if (reducedMotion && selected) {
                    Modifier
                        .background(thumbBg, CircleShape)
                        .border(0.6.dp, thumbBorder, CircleShape)
                } else {
                    Modifier
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(reducedThumbModifier)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.RadioButton,
                        ) {
                            if (index != selectedIndex) {
                                haptics.tick()
                                onSelect(index)
                            }
                        }
                        .padding(horizontal = if (options.size >= 5) 2.dp else 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        color = fgColor,
                        fontFamily = LinenUiFont,
                        fontSize = if (options.size >= 5) 13.sp else 13.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun LinenFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    idleOnPaper: Boolean = false,
) {
    val colors = LocalLinenColors.current
    val bg = when {
        selected -> colors.cobalt
        idleOnPaper -> colors.card
        else -> colors.well
    }
    val fg = if (selected) colors.onCobalt else colors.text

    Box(
        modifier = modifier
            .height(34.dp)
            .clip(LinenCobaltRadius.PillShape)
            .background(bg)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = fg,
            fontFamily = LinenUiFont,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun LinenFloatingTabBar(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    swipePositionProvider: (() -> Float)? = null,
    isSwipeActive: Boolean = false,
) {
    val colors = LocalLinenColors.current
    val haptics = LocalLinenHaptics.current
    val reducedMotion = rememberReducedMotion()
    val tabs = listOf(
        appStr(R.string.tab_balance) to Icons.Outlined.AccountBalanceWallet,
        appStr(R.string.tab_settings) to Icons.Outlined.Settings,
    )

    val density = LocalDensity.current
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val currentOnSelect by rememberUpdatedState(onSelect)

    var previousIndex by remember { mutableIntStateOf(selectedIndex) }
    var movingRight by remember { mutableStateOf(true) }
    if (selectedIndex != previousIndex) {
        movingRight = selectedIndex > previousIndex
        previousIndex = selectedIndex
    }

    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var dragMovingRight by remember { mutableStateOf(true) }
    var rowWidthPx by remember { mutableFloatStateOf(with(density) { 190.dp.toPx() }) }

    val targetPos = if (isDragging) dragProgress else selectedIndex.toFloat()
    val activeMovingRight = if (isDragging) dragMovingRight else movingRight
    val leadSpec = tween<Float>(
        durationMillis = if (reducedMotion) 0 else LinenMotion.TAB_CAPSULE_LEAD_MS,
        easing = LinenMotion.EmphasizedEasing,
    )
    val trailSpec = tween<Float>(
        durationMillis = if (reducedMotion) 0 else LinenMotion.TAB_CAPSULE_MS,
        easing = LinenMotion.EmphasizedEasing,
    )
    val effectiveLeadSpec = when {
        reducedMotion -> tween<Float>(0)
        isDragging -> tween<Float>(durationMillis = 28)
        else -> leadSpec
    }
    val effectiveTrailSpec = when {
        reducedMotion -> tween<Float>(0)
        isDragging -> tween<Float>(durationMillis = 90)
        else -> trailSpec
    }

    // 前缘先走、后缘跟进：向右切换时右缘领先、左缘跟进；向左切换时左缘领先、右缘跟进；拖拽时保留柔韧跟手形变
    val leftProgress by animateFloatAsState(
        targetValue = targetPos,
        animationSpec = if (activeMovingRight) effectiveTrailSpec else effectiveLeadSpec,
        label = "tabPillLeft",
    )
    val rightProgress by animateFloatAsState(
        targetValue = targetPos,
        animationSpec = if (activeMovingRight) effectiveLeadSpec else effectiveTrailSpec,
        label = "tabPillRight",
    )
    val pillColor = colors.cobaltSoft

    val pillShadowModifier = if (!colors.isDark) {
        val shadowArgb = colors.ink.copy(alpha = 0.12f).toArgb()
        val cachedShadow = remember(density, shadowArgb) {
            val scale = 0.22f
            val pillW = with(density) { 200.dp.toPx() }
            val pillH = with(density) { 52.dp.toPx() }
            val blurRadius = with(density) { 8.dp.toPx() }
            val yOffset = with(density) { 2.0.dp.toPx() }
            val pad = ceil(blurRadius * 1.75f)
            val fullW = pillW + pad * 2f
            val fullH = pillH + pad * 2f
            val bmpW = ceil(fullW * scale).toInt().coerceAtLeast(1)
            val bmpH = ceil(fullH * scale).toInt().coerceAtLeast(1)
            val bmp = android.graphics.Bitmap.createBitmap(bmpW, bmpH, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = shadowArgb
                maskFilter = android.graphics.BlurMaskFilter(
                    (blurRadius * scale).coerceAtLeast(1f),
                    android.graphics.BlurMaskFilter.Blur.NORMAL,
                )
            }
            val sPad = pad * scale
            val sR = (pillH * scale) / 2f
            canvas.drawRoundRect(
                android.graphics.RectF(sPad, sPad, sPad + pillW * scale, sPad + pillH * scale),
                sR,
                sR,
                paint,
            )
            Pair(
                bmp.asImageBitmap(),
                floatArrayOf(-pad, -pad + yOffset, fullW, fullH),
            )
        }
        Modifier.drawBehind {
            val (shadowImage, metrics) = cachedShadow
            drawImage(
                image = shadowImage,
                dstOffset = IntOffset(metrics[0].roundToInt(), metrics[1].roundToInt()),
                dstSize = IntSize(metrics[2].roundToInt(), metrics[3].roundToInt()),
                filterQuality = FilterQuality.Low,
            )
        }
    } else {
        Modifier
    }
    val pillBgColor = colors.floatingBar.copy(
        alpha = if (colors.isDark) 0.96f else 0.97f,
    )
    val pillRimColor = if (colors.isDark) Color.White.copy(alpha = 0.14f) else colors.hairline.copy(alpha = 0.85f)
    val bottomPaper = colors.paper
    val bottomScrimFadeEndPx = with(density) { 27.dp.toPx() }
    val bottomScrimBrush = remember(bottomPaper, bottomScrimFadeEndPx) {
        Brush.verticalGradient(
            colors = listOf(Color.Transparent, bottomPaper),
            startY = 0f,
            endY = bottomScrimFadeEndPx,
        )
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val fadeH = bottomScrimFadeEndPx.coerceAtMost(size.height)
                    drawRect(
                        brush = bottomScrimBrush,
                        size = Size(size.width, fadeH),
                    )
                    if (size.height > fadeH) {
                        drawRect(
                            color = bottomPaper,
                            topLeft = Offset(0f, fadeH),
                            size = Size(size.width, size.height - fadeH),
                        )
                    }
                }
                .navigationBarsPadding()
                .height(38.dp),
        )
        Box(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(start = LinenCobaltSpacing.margin, end = LinenCobaltSpacing.margin, top = 8.dp, bottom = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
        Box(
            modifier = Modifier
                .width(200.dp)
                .height(52.dp)
                .then(pillShadowModifier)
                .background(pillBgColor, CircleShape)
                .border(1.dp, pillRimColor, CircleShape)
                .pointerInput(density, haptics) {
                    val touchSlop = viewConfiguration.touchSlop
                    val gapPx = with(density) { 6.dp.toPx() }
                    val quickFlingVelocityPx = with(density) { 280.dp.toPx() }

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val tracker = VelocityTracker()
                        tracker.addPosition(down.uptimeMillis, down.position)
                        var dragStarted = false
                        var activeProgress = currentSelectedIndex.toFloat()
                        var liveTargetIndex = currentSelectedIndex

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (change.changedToUpIgnoreConsumed()) {
                                    tracker.addPosition(change.uptimeMillis, change.position)
                                    if (dragStarted) {
                                        val velocityX = tracker.calculateVelocity().x
                                        val finalIndex = when {
                                            velocityX > quickFlingVelocityPx -> 1
                                            velocityX < -quickFlingVelocityPx -> 0
                                            activeProgress >= 0.5f -> 1
                                            else -> 0
                                        }
                                        if (finalIndex != currentSelectedIndex) {
                                            haptics.tick()
                                            currentOnSelect(finalIndex)
                                        }
                                    }
                                    break
                                }
                                if (!change.pressed) break

                                val totalDx = change.position.x - down.position.x
                                val totalDy = change.position.y - down.position.y
                                if (!dragStarted) {
                                    if (abs(totalDx) > touchSlop && abs(totalDx) > abs(totalDy)) {
                                        dragStarted = true
                                        isDragging = true
                                        dragProgress = currentSelectedIndex.toFloat()
                                        dragMovingRight = totalDx > 0f
                                        activeProgress = dragProgress
                                        liveTargetIndex = currentSelectedIndex
                                        change.consume()
                                        tracker.addPosition(change.uptimeMillis, change.position)
                                    } else if (abs(totalDy) > touchSlop) {
                                        break
                                    }
                                } else {
                                    val deltaX = change.positionChange().x
                                    change.consume()
                                    tracker.addPosition(change.uptimeMillis, change.position)
                                    val slotStepPx = ((rowWidthPx - gapPx) / 2f + gapPx).coerceAtLeast(1f)
                                    if (deltaX != 0f) {
                                        dragMovingRight = deltaX > 0f
                                    }
                                    activeProgress = (activeProgress + deltaX / slotStepPx).coerceIn(0f, 1f)
                                    dragProgress = activeProgress

                                    val crossedIndex = when {
                                        liveTargetIndex == 0 && activeProgress >= 0.55f -> 1
                                        liveTargetIndex == 1 && activeProgress <= 0.45f -> 0
                                        else -> liveTargetIndex
                                    }
                                    if (crossedIndex != liveTargetIndex) {
                                        liveTargetIndex = crossedIndex
                                        if (crossedIndex != currentSelectedIndex) {
                                            haptics.tick()
                                            currentOnSelect(crossedIndex)
                                        }
                                    }
                                }
                            }
                        } finally {
                            isDragging = false
                        }
                    }
                }
                .padding(5.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { size -> rowWidthPx = size.width.toFloat() }
                    .drawBehind {
                        if (!reducedMotion) {
                            val gapPx = 6.dp.toPx()
                            val slotWidth = (size.width - gapPx) / 2f
                            val slotStep = slotWidth + gapPx
                            val liveSwipe = if (isSwipeActive && !isDragging) {
                                swipePositionProvider?.invoke()?.coerceIn(0f, 1f)
                            } else {
                                null
                            }
                            val minEdge = liveSwipe ?: min(leftProgress, rightProgress)
                            val maxEdge = liveSwipe ?: max(leftProgress, rightProgress)
                            val spread = (maxEdge - minEdge).coerceIn(0f, 1f)
                            // 胶囊伸展至最长处时高度轻压约 15%，到达后恢复落位
                            val stretchFactor = (spread / 0.35f).coerceIn(0f, 1f)
                            val pillHeight = size.height * (1f - 0.15f * stretchFactor)
                            val pillTop = (size.height - pillHeight) / 2f
                            val pillLeft = minEdge * slotStep
                            val pillRight = maxEdge * slotStep + slotWidth
                            val radius = pillHeight / 2f

                            drawRoundRect(
                                color = pillColor,
                                topLeft = Offset(pillLeft, pillTop),
                                size = Size((pillRight - pillLeft).coerceAtLeast(pillHeight), pillHeight),
                                cornerRadius = CornerRadius(radius, radius),
                            )
                        }
                    },
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { index, (label, icon) ->
                    val visualSelectedIndex = if (isDragging) {
                        if (dragProgress >= 0.5f) 1 else 0
                    } else {
                        selectedIndex
                    }
                    val selected = index == visualSelectedIndex
                    val colorDuration = if (reducedMotion) LinenMotion.REDUCED_MOTION_FADE_MS else 260
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) colors.cobalt else colors.secondary,
                        animationSpec = tween(durationMillis = colorDuration, easing = LinenMotion.EmphasizedEasing),
                        label = "tabContentColor$index",
                    )
                    val reducedBgColor by animateColorAsState(
                        targetValue = if (selected && reducedMotion) colors.cobaltSoft else Color.Transparent,
                        animationSpec = tween(durationMillis = LinenMotion.REDUCED_MOTION_FADE_MS),
                        label = "tabReducedBg$index",
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .background(reducedBgColor, CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                            ) {
                                if (index != selectedIndex) {
                                    haptics.tick()
                                    onSelect(index)
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = label,
                            color = contentColor,
                            fontFamily = LinenUiFont,
                            fontSize = 10.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            lineHeight = 12.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        }
    }
}
