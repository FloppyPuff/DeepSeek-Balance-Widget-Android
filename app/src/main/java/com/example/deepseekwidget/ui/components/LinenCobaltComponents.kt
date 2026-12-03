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
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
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
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.deepseekwidget.R
import com.example.deepseekwidget.ui.haptics.LocalLinenHaptics
import com.example.deepseekwidget.ui.theme.LinenCobaltRadius
import com.example.deepseekwidget.ui.theme.LinenCobaltSpacing
import com.example.deepseekwidget.ui.theme.LinenCobaltTypography
import com.example.deepseekwidget.ui.theme.LinenMonoFont
import com.example.deepseekwidget.ui.theme.LinenMotion
import com.example.deepseekwidget.ui.theme.LinenUiFont
import com.example.deepseekwidget.ui.theme.LocalLinenColors
import com.example.deepseekwidget.ui.theme.appStr
import com.example.deepseekwidget.ui.theme.rememberReducedMotion
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val COLLAPSED_BAR_HEIGHT = 44.dp
private val TOP_BAR_BLUR_HEIGHT = 48.dp
private val HEADER_COLLAPSE_DISTANCE = 44.dp

@Composable
fun rememberFrostedGlassBlurStyle(
    blurRadius: Dp = 24.dp,
    lightTintAlpha: Float = 0.76f,
    darkTintAlpha: Float = 0.72f,
    fallbackAlpha: Float = 0.96f,
    backgroundBase: Color = LocalLinenColors.current.floatingBar,
): HazeBlurStyle {
    val colors = LocalLinenColors.current
    return remember(
        colors.floatingBar,
        backgroundBase,
        colors.isDark,
        blurRadius,
        lightTintAlpha,
        darkTintAlpha,
        fallbackAlpha,
    ) {
        HazeBlurStyle {
            blurRadius(blurRadius)
            noiseFactor(if (colors.isDark) 0.03f else 0.015f)
            backgroundColor(backgroundBase)
            colorEffects(
                listOf(
                    HazeColorEffect.tint(
                        backgroundBase.copy(
                            alpha = if (colors.isDark) darkTintAlpha else lightTintAlpha,
                        ),
                    ),
                ),
            )
            fallbackColorEffect(
                HazeColorEffect.tint(
                    backgroundBase.copy(alpha = fallbackAlpha),
                ),
            )
        }
    }
}

@Composable
fun LinenCollapsingTopBar(
    title: String,
    scrollState: ScrollState,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    suppressTitle: Boolean = false,
) {
    val colors = LocalLinenColors.current
    val haptics = LocalLinenHaptics.current
    val reducedMotion = rememberReducedMotion()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val titleToastAlpha by animateFloatAsState(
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
    val titleToastScale by animateFloatAsState(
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
    val titleToastOffsetPx by animateFloatAsState(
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
    val glassBlurStyle = rememberFrostedGlassBlurStyle(
        blurRadius = 28.dp,
        lightTintAlpha = 0.92f,
        darkTintAlpha = 0.93f,
        fallbackAlpha = 0.98f,
        backgroundBase = colors.paper,
    )
    val collapsePx = with(density) { HEADER_COLLAPSE_DISTANCE.toPx() }

    val progress by remember(scrollState, collapsePx) {
        derivedStateOf {
            (scrollState.value / collapsePx).coerceIn(0f, 1f)
        }
    }

    LaunchedEffect(scrollState, collapsePx, reducedMotion) {
        snapshotFlow { scrollState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { inProgress ->
                if (!inProgress && !reducedMotion && scrollState.maxValue >= collapsePx) {
                    val fraction = scrollState.value / collapsePx
                    if (fraction in 0.05f..0.95f) {
                        val target = if (fraction >= 0.5f) collapsePx.roundToInt() else 0
                        scrollState.animateScrollTo(
                            value = target,
                            animationSpec = tween(
                                durationMillis = 200,
                                easing = LinenMotion.EmphasizedEasing,
                            ),
                        )
                    }
                }
            }
    }

    val compactReached by remember(scrollState, collapsePx) {
        derivedStateOf { scrollState.value >= collapsePx }
    }
    val reducedCompactAlpha by animateFloatAsState(
        targetValue = if (compactReached) 1f else 0f,
        animationSpec = tween(durationMillis = LinenMotion.REDUCED_MOTION_FADE_MS),
        label = "reducedHeaderAlpha",
    )

    val backdropAlpha = if (reducedMotion) {
        reducedCompactAlpha
    } else {
        ((progress - 0.14f) / 0.86f).coerceIn(0f, 1f)
    }

    val canTapToTop = if (reducedMotion) compactReached else progress >= 0.45f
    val onBarClick: () -> Unit = {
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

    Box(modifier = modifier.fillMaxWidth()) {
        if (backdropAlpha > 0.01f) {
            val topHairlineColor = if (colors.isDark) Color(0x12FFFFFF) else Color(0x0D000000)
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = backdropAlpha }
                        .hazeBlur(
                            input = HazeInput.Sources(hazeState),
                            style = glassBlurStyle,
                        )
                        .statusBarsPadding()
                        .height(TOP_BAR_BLUR_HEIGHT),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .graphicsLayer { alpha = backdropAlpha }
                        .height(0.5.dp)
                        .background(topHairlineColor),
                )
            }
            if (canTapToTop) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(TOP_BAR_BLUR_HEIGHT)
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
                        val expandedTopPx = with(density) { 16.dp.toPx() }
                        Text(
                            text = title,
                            color = colors.ink,
                            style = LinenCobaltTypography.largeTitle,
                            maxLines = 1,
                            modifier = Modifier.graphicsLayer {
                                translationY = expandedTopPx - scrollState.value.toFloat()
                                alpha = titleToastAlpha
                            },
                        )
                    }
                    if (reducedCompactAlpha > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(COLLAPSED_BAR_HEIGHT)
                                .graphicsLayer { alpha = reducedCompactAlpha * titleToastAlpha },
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
                    val titleScale = lerp(1f, 19f / 29f, progress)
                    val titleTopPx = with(density) {
                        lerp(16f, 10.5f, progress).dp.toPx()
                    }
                    Text(
                        text = title,
                        color = colors.ink,
                        style = LinenCobaltTypography.largeTitle,
                        maxLines = 1,
                        modifier = Modifier.graphicsLayer {
                            transformOrigin = TransformOrigin(0f, 0f)
                            scaleX = titleScale * titleToastScale
                            scaleY = titleScale * titleToastScale
                            translationY = titleTopPx + titleToastOffsetPx
                            alpha = titleToastAlpha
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
    val cardShadow = if (!colors.isDark) {
        Modifier.dropShadow(
            shape = LinenCobaltRadius.CardShape,
            shadow = Shadow(
                radius = 5.dp,
                color = colors.ink,
                offset = DpOffset(0.dp, 1.5.dp),
                alpha = 0.02f,
            ),
        )
    } else {
        Modifier
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(cardShadow)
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
    val colors = LocalLinenColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = LinenCobaltSpacing.insetDividerStart)
            .height(0.6.dp)
            .background(colors.hairline.copy(alpha = 0.72f)),
    )
}

@Composable
fun LinenFullDivider(modifier: Modifier = Modifier) {
    val colors = LocalLinenColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(0.6.dp)
            .background(colors.hairline.copy(alpha = 0.72f)),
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
            .clip(LinenCobaltRadius.PillShape)
            .background(bg)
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
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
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
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else if (expanded) LinenMotion.PANEL_EXPAND_MS else LinenMotion.PANEL_COLLAPSE_MS,
            easing = LinenMotion.EmphasizedEasing,
        ),
        label = "expandChevron",
    )
    val capsuleBg by animateColorAsState(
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
                    .clip(CircleShape)
                    .background(capsuleBg)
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
                        .rotate(rotation),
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

    val thumbOffset by animateFloatAsState(
        targetValue = if (checked) 18f else 0f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else 220,
            easing = LinenMotion.EmphasizedEasing,
        ),
        label = "switchThumbX",
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.cobaltFill else colors.well,
        animationSpec = tween(durationMillis = animMs, easing = LinenMotion.EmphasizedEasing),
        label = "switchTrackColor",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) colors.cobaltFill else colors.hairline,
        animationSpec = tween(durationMillis = animMs, easing = LinenMotion.EmphasizedEasing),
        label = "switchBorderColor",
    )
    val thumbColor by animateColorAsState(
        targetValue = when {
            checked -> colors.onCobalt
            colors.isDark -> colors.secondary
            else -> Color.White
        },
        animationSpec = tween(durationMillis = animMs, easing = LinenMotion.EmphasizedEasing),
        label = "switchThumbColor",
    )

    Box(
        modifier = modifier
            .width(44.dp)
            .height(26.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.dp, borderColor, CircleShape)
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset.dp)
                .size(20.dp)
                .shadow(
                    elevation = if (colors.isDark) 0.dp else 2.dp,
                    shape = CircleShape,
                    ambientColor = Color(0x1F0F1115),
                    spotColor = Color(0x1F0F1115),
                )
                .clip(CircleShape)
                .background(thumbColor),
        )
    }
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
    val thumbBorder = if (colors.isDark) Color.White.copy(alpha = 0.08f) else colors.ink.copy(alpha = 0.06f)
    val trackBorder = if (colors.isDark) colors.hairline.copy(alpha = 0.5f) else colors.ink.copy(alpha = 0.04f)
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(CircleShape)
            .background(colors.well)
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
            val thumbShadow = if (!colors.isDark) {
                Modifier.dropShadow(
                    shape = CircleShape,
                    shadow = Shadow(
                        radius = 4.dp,
                        color = colors.ink,
                        offset = DpOffset(0.dp, 1.dp),
                        alpha = 0.08f * highlightAlpha,
                    ),
                )
            } else {
                Modifier
            }
            Box(
                modifier = Modifier
                    .offset { IntOffset(thumbLeftPx.roundToInt(), 0) }
                    .width(thumbWidthDp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleY = 1f - 0.10f * stretchFactor
                        alpha = highlightAlpha
                    }
                    .then(thumbShadow)
                    .clip(CircleShape)
                    .background(thumbBg)
                    .border(0.5.dp, thumbBorder, CircleShape),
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
                        .clip(CircleShape)
                        .background(thumbBg)
                        .border(0.5.dp, thumbBorder, CircleShape)
                } else {
                    Modifier
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(reducedThumbModifier)
                        .clip(LinenCobaltRadius.PillShape)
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
    hazeState: HazeState,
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
    val pillBlurStyle = rememberFrostedGlassBlurStyle()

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
        listOf(
            Shadow(
                radius = 12.dp,
                color = colors.ink,
                offset = DpOffset(0.dp, 4.dp),
                alpha = 0.08f,
            ),
            Shadow(
                radius = 2.5.dp,
                color = colors.ink,
                offset = DpOffset(0.dp, 1.dp),
                alpha = 0.035f,
            ),
        ).fold<Shadow, Modifier>(Modifier) { acc, shadowSpec ->
            acc.dropShadow(
                shape = CircleShape,
                shadow = shadowSpec,
            )
        }
    } else {
        Modifier
    }
    val pillRimColor = if (colors.isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.72f)

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.48f to colors.paper.copy(alpha = 0.56f),
                            0.72f to colors.paper,
                            1.0f to colors.paper,
                        ),
                    ),
            )
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.paper)
                    .navigationBarsPadding(),
            )
        }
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
                .clip(CircleShape)
                .hazeBlur(
                    input = HazeInput.Sources(hazeState),
                    style = pillBlurStyle,
                )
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
                            .clip(CircleShape)
                            .background(reducedBgColor)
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
