package com.example.deepseekwidget.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseIn
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.deepseekwidget.ui.theme.LinenCobaltRadius
import com.example.deepseekwidget.ui.theme.LinenCobaltSpacing
import com.example.deepseekwidget.ui.theme.LinenCobaltTypography
import com.example.deepseekwidget.ui.theme.LinenMonoFont
import com.example.deepseekwidget.ui.theme.LinenMotion
import com.example.deepseekwidget.ui.theme.LinenUiFont
import com.example.deepseekwidget.ui.theme.LocalLinenColors
import com.example.deepseekwidget.ui.theme.rememberReducedMotion
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import kotlin.math.max
import kotlin.math.min

private val BottomProgressiveEase = CubicBezierEasing(0.18f, 0.72f, 0.35f, 1.0f)

@Composable
private fun rememberProgressiveEdgeBlurStyle(
    blurRadius: Dp,
    tintAlpha: Float,
    easing: Easing,
    startIntensity: Float,
    endIntensity: Float,
): HazeBlurStyle {
    val colors = LocalLinenColors.current
    return remember(colors.paper, colors.isDark, blurRadius, tintAlpha, easing, startIntensity, endIntensity) {
        HazeBlurStyle {
            blurRadius(blurRadius)
            noiseFactor(if (colors.isDark) 0.04f else 0.02f)
            backgroundColor(colors.paper)
            colorEffects(
                listOf(
                    HazeColorEffect.tint(colors.paper.copy(alpha = tintAlpha)),
                ),
            )
            fallbackColorEffect(
                HazeColorEffect.tint(colors.paper.copy(alpha = 0.92f)),
            )
            progressive(
                HazeProgressive.verticalGradient(
                    easing = easing,
                    startIntensity = startIntensity,
                    endIntensity = endIntensity,
                ),
            )
        }
    }
}

@Composable
fun LinenTopStatusScrim(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
) {
    val colors = LocalLinenColors.current
    val blurStyle = rememberProgressiveEdgeBlurStyle(
        blurRadius = 18.dp,
        tintAlpha = if (colors.isDark) 0.62f else 0.66f,
        easing = EaseIn,
        startIntensity = 1f,
        endIntensity = 0f,
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .hazeBlur(
                input = HazeInput.Sources(hazeState),
                style = blurStyle,
            )
            .statusBarsPadding()
            .height(22.dp),
    )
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
                LinenPill(text = countText, urgent = urgentPill)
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
                radius = 6.dp,
                color = colors.ink,
                offset = DpOffset(0.dp, 2.dp),
                alpha = 0.025f,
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
                color = colors.hairline.copy(alpha = if (colors.isDark) 0.65f else 0.55f),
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

@Composable
fun LinenPill(
    text: String,
    modifier: Modifier = Modifier,
    urgent: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalLinenColors.current
    val bg = if (urgent) colors.cobaltSoft else colors.well
    val fg = if (urgent) colors.cobalt else colors.secondary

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
                tint = colors.tertiary,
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
    icon: ImageVector,
    label: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    trailingText: String? = null,
    trailingMono: Boolean = false,
    trailingPillText: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalLinenColors.current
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
                .clickable(role = Role.Button, onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 12.dp),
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
                    .background(colors.paper.copy(alpha = if (colors.isDark) 0.45f else 0.55f)),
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
) {
    val colors = LocalLinenColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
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
        targetValue = if (checked) colors.cobalt else colors.well,
        animationSpec = tween(durationMillis = animMs, easing = LinenMotion.EmphasizedEasing),
        label = "switchTrackColor",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) colors.cobalt else colors.hairline,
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

    val wellColor = colors.well
    val activeColor = colors.cobalt

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .drawBehind {
                val count = options.size
                val gapPx = 8.dp.toPx()
                val slotWidth = (size.width - gapPx * (count - 1)) / count
                val slotStep = slotWidth + gapPx
                val baseRadius = size.height / 2f

                for (i in 0 until count) {
                    drawRoundRect(
                        color = wellColor,
                        topLeft = Offset(i * slotStep, 0f),
                        size = Size(slotWidth, size.height),
                        cornerRadius = CornerRadius(baseRadius, baseRadius),
                    )
                }

                if (!reducedMotion && highlightAlpha > 0.005f) {
                    val minEdge = min(leftProgress, rightProgress)
                    val maxEdge = max(leftProgress, rightProgress)
                    val spread = (maxEdge - minEdge).coerceIn(0f, max(1f, count - 1f))
                    val stretchFactor = (spread / 0.35f).coerceIn(0f, 1f)
                    val pillHeight = size.height * (1f - 0.12f * stretchFactor)
                    val pillTop = (size.height - pillHeight) / 2f
                    val pillLeft = minEdge * slotStep
                    val pillRight = maxEdge * slotStep + slotWidth
                    val radius = pillHeight / 2f

                    drawRoundRect(
                        color = activeColor.copy(alpha = highlightAlpha),
                        topLeft = Offset(pillLeft, pillTop),
                        size = Size((pillRight - pillLeft).coerceAtLeast(pillHeight), pillHeight),
                        cornerRadius = CornerRadius(radius, radius),
                    )
                }
            },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val fgColor by animateColorAsState(
                targetValue = if (selected) colors.onCobalt else colors.text,
                animationSpec = tween(
                    durationMillis = if (reducedMotion) LinenMotion.REDUCED_MOTION_FADE_MS else 220,
                    easing = LinenMotion.EmphasizedEasing,
                ),
                label = "segTextColor$index",
            )
            val reducedBgColor by animateColorAsState(
                targetValue = if (selected && reducedMotion) colors.cobalt else Color.Transparent,
                animationSpec = tween(LinenMotion.REDUCED_MOTION_FADE_MS),
                label = "segReducedBg$index",
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(LinenCobaltRadius.PillShape)
                    .background(reducedBgColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.RadioButton,
                    ) { onSelect(index) }
                    .padding(horizontal = if (options.size >= 5) 4.dp else 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = fgColor,
                    fontFamily = LinenUiFont,
                    fontSize = if (options.size >= 5) 13.5.sp else 14.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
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
) {
    val colors = LocalLinenColors.current
    val reducedMotion = rememberReducedMotion()
    val tabs = listOf(
        "余额" to Icons.Outlined.AccountBalanceWallet,
        "设置" to Icons.Outlined.Settings,
    )
    val bottomBlurStyle = rememberProgressiveEdgeBlurStyle(
        blurRadius = 20.dp,
        tintAlpha = if (colors.isDark) 0.66f else 0.68f,
        easing = BottomProgressiveEase,
        startIntensity = 0f,
        endIntensity = 1f,
    )
    val pillBlurStyle = remember(colors.floatingBar, colors.isDark) {
        HazeBlurStyle {
            blurRadius(24.dp)
            noiseFactor(if (colors.isDark) 0.05f else 0.03f)
            backgroundColor(colors.floatingBar)
            colorEffects(
                listOf(
                    HazeColorEffect.tint(
                        colors.floatingBar.copy(alpha = if (colors.isDark) 0.72f else 0.76f),
                    ),
                ),
            )
            fallbackColorEffect(
                HazeColorEffect.tint(
                    colors.floatingBar.copy(alpha = 0.96f),
                ),
            )
        }
    }

    var previousIndex by remember { mutableIntStateOf(selectedIndex) }
    var movingRight by remember { mutableStateOf(true) }
    if (selectedIndex != previousIndex) {
        movingRight = selectedIndex > previousIndex
        previousIndex = selectedIndex
    }

    val targetPos = selectedIndex.toFloat()
    val leadSpec = tween<Float>(
        durationMillis = if (reducedMotion) 0 else LinenMotion.TAB_CAPSULE_LEAD_MS,
        easing = LinenMotion.EmphasizedEasing,
    )
    val trailSpec = tween<Float>(
        durationMillis = if (reducedMotion) 0 else LinenMotion.TAB_CAPSULE_MS,
        easing = LinenMotion.EmphasizedEasing,
    )

    // 前缘先走、后缘跟进：向右切换时右缘领先、左缘跟进；向左切换时左缘领先、右缘跟进
    val leftProgress by animateFloatAsState(
        targetValue = targetPos,
        animationSpec = if (movingRight) trailSpec else leadSpec,
        label = "tabPillLeft",
    )
    val rightProgress by animateFloatAsState(
        targetValue = targetPos,
        animationSpec = if (movingRight) leadSpec else trailSpec,
        label = "tabPillRight",
    )
    val pillColor = colors.cobaltSoft

    Box(
        modifier = modifier
            .fillMaxWidth()
            .hazeBlur(
                input = HazeInput.Sources(hazeState),
                style = bottomBlurStyle,
            )
            .navigationBarsPadding()
            .padding(start = LinenCobaltSpacing.margin, end = LinenCobaltSpacing.margin, top = 36.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(200.dp)
                .height(52.dp)
                .shadow(
                    elevation = if (colors.isDark) 0.dp else 10.dp,
                    shape = CircleShape,
                    ambientColor = Color(0x180F1115),
                    spotColor = Color(0x180F1115),
                )
                .clip(CircleShape)
                .hazeBlur(
                    input = HazeInput.Sources(hazeState),
                    style = pillBlurStyle,
                )
                .border(1.dp, colors.hairline.copy(alpha = 0.85f), CircleShape)
                .padding(5.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        if (!reducedMotion) {
                            val gapPx = 6.dp.toPx()
                            val slotWidth = (size.width - gapPx) / 2f
                            val slotStep = slotWidth + gapPx
                            val minEdge = min(leftProgress, rightProgress)
                            val maxEdge = max(leftProgress, rightProgress)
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
                    val selected = index == selectedIndex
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
                            ) { onSelect(index) },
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
