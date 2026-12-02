package com.example.deepseekwidget.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.deepseekwidget.R
import com.example.deepseekwidget.data.BalanceData
import com.example.deepseekwidget.ui.render.BalanceTypographyRenderer
import com.example.deepseekwidget.ui.theme.DisplayFontFamily
import com.example.deepseekwidget.ui.theme.LinenCobaltRadius
import com.example.deepseekwidget.ui.theme.LinenCobaltTypography
import com.example.deepseekwidget.ui.theme.LinenMotion
import com.example.deepseekwidget.ui.theme.LinenUiFont
import com.example.deepseekwidget.ui.theme.LocalLinenColors
import com.example.deepseekwidget.ui.theme.rememberReducedMotion

private const val SAMPLE_TOTAL = "128.45"
private const val SAMPLE_GRANTED = "10.00"
private const val SAMPLE_TOP_UP = "118.45"

@Composable
fun WidgetPreviewCard(
    isConfigured: Boolean,
    balanceData: BalanceData?,
    isLoading: Boolean,
    errorMessage: String?,
    is2x2: Boolean,
    lowBalanceThreshold: Float,
    onRefresh: () -> Unit,
    isMasked: Boolean = false,
    useEnglishLabels: Boolean = false,
    lastUpdatedAt: String? = null,
    onToggleMask: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = LocalLinenColors.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val refreshDescription = stringResource(R.string.action_refresh)

    val isSample = !isConfigured
    val hasData = isConfigured && balanceData != null

    val total = when {
        hasData -> balanceData.totalBalance
        isSample -> SAMPLE_TOTAL
        else -> null
    }
    val granted = when {
        hasData -> balanceData.grantedBalance
        isSample -> SAMPLE_GRANTED
        else -> null
    }
    val toppedUp = when {
        hasData -> balanceData.toppedUpBalance
        isSample -> SAMPLE_TOP_UP
        else -> null
    }
    val symbol = balanceData?.currencySymbol ?: "¥"

    val displayTotal = if (isMasked) "••••" else total
    val displayGranted = if (isMasked) (if (granted != null) "••••" else null) else granted
    val displayToppedUp = if (isMasked) (if (toppedUp != null) "••••" else null) else toppedUp

    val totalNum = balanceData?.totalBalanceNumber ?: 0.0
    val isLowBalance = hasData && (totalNum < lowBalanceThreshold.toDouble())
    val isAvailable = balanceData?.isAvailable ?: true

    val statusLabel = when {
        errorMessage != null && isConfigured -> "异常"
        hasData && !isAvailable -> "不可用"
        isLowBalance -> "低余额"
        isSample -> "示例"
        else -> null
    }

    val reducedMotion = rememberReducedMotion()
    val transition = updateTransition(targetState = is2x2, label = "widgetPreviewMode")
    val morphDuration = if (reducedMotion) 0 else LinenMotion.CARD_MORPH_MS

    val cardHeight by transition.animateDp(
        transitionSpec = { tween(durationMillis = morphDuration, easing = LinenMotion.EmphasizedEasing) },
        label = "cardHeight",
    ) { expanded ->
        if (expanded) 176.dp else 118.dp
    }
    val verticalPadding by transition.animateDp(
        transitionSpec = { tween(durationMillis = morphDuration, easing = LinenMotion.EmphasizedEasing) },
        label = "verticalPadding",
    ) { expanded ->
        if (expanded) 15.dp else 12.dp
    }
    val heroTopGap by transition.animateDp(
        transitionSpec = { tween(durationMillis = morphDuration, easing = LinenMotion.EmphasizedEasing) },
        label = "heroTopGap",
    ) { expanded ->
        if (expanded) 8.dp else 6.dp
    }
    val heroScale by transition.animateFloat(
        transitionSpec = { tween(durationMillis = morphDuration, easing = LinenMotion.EmphasizedEasing) },
        label = "heroScale",
    ) { expanded ->
        if (expanded) 1f else 32f / 38f
    }
    val heroTranslateYPx by transition.animateFloat(
        transitionSpec = { tween(durationMillis = morphDuration, easing = LinenMotion.EmphasizedEasing) },
        label = "heroTranslateY",
    ) { expanded ->
        if (expanded || reducedMotion) 0f else with(density) { 4.dp.toPx() }
    }
    val detailsAlpha by transition.animateFloat(
        transitionSpec = {
            when {
                reducedMotion -> tween(durationMillis = LinenMotion.REDUCED_MOTION_FADE_MS)
                targetState -> tween(
                    durationMillis = 210,
                    delayMillis = 190,
                    easing = LinenMotion.EmphasizedEasing,
                )
                else -> tween(
                    durationMillis = 120,
                    easing = LinenMotion.EmphasizedEasing,
                )
            }
        },
        label = "detailsAlpha",
    ) { expanded ->
        if (expanded) 1f else 0f
    }
    val compactAlpha by transition.animateFloat(
        transitionSpec = {
            when {
                reducedMotion -> tween(durationMillis = LinenMotion.REDUCED_MOTION_FADE_MS)
                !targetState -> tween(
                    durationMillis = 210,
                    delayMillis = 190,
                    easing = LinenMotion.EmphasizedEasing,
                )
                else -> tween(
                    durationMillis = 120,
                    easing = LinenMotion.EmphasizedEasing,
                )
            }
        },
        label = "compactAlpha",
    ) { expanded ->
        if (expanded) 0f else 1f
    }

    val previewCardShadowModifier = if (!colors.isDark) {
        listOf(
            Shadow(
                radius = 16.dp,
                color = colors.ink,
                offset = DpOffset(0.dp, 6.dp),
                alpha = 0.055f,
            ),
            Shadow(
                radius = 3.dp,
                color = colors.ink,
                offset = DpOffset(0.dp, 1.dp),
                alpha = 0.03f,
            ),
        ).fold<Shadow, Modifier>(Modifier) { acc, shadowSpec ->
            acc.dropShadow(
                shape = LinenCobaltRadius.CardShape,
                shadow = shadowSpec,
            )
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(cardHeight)
            .then(previewCardShadowModifier)
            .clip(LinenCobaltRadius.CardShape)
            .background(colors.card)
            .border(
                width = if (colors.isDark) 1.dp else 0.6.dp,
                color = colors.hairline.copy(alpha = if (colors.isDark) 0.65f else 0.45f),
                shape = LinenCobaltRadius.CardShape,
            )
            .padding(horizontal = 16.dp, vertical = verticalPadding),
    ) {
        val primaryColorInt = if (hasData || isSample) {
            colors.ink.toArgb()
        } else {
            colors.secondary.copy(alpha = 0.55f).toArgb()
        }
        val secondaryColorInt = if (hasData || isSample) {
            if (isMasked) colors.secondary.copy(alpha = 0.72f).toArgb() else colors.secondary.toArgb()
        } else {
            colors.tertiary.toArgb()
        }

        // 始终以 2×2 高清尺寸渲染同一份主余额位图，切换 2×1 时仅通过 graphicsLayer 缩放定位
        val bitmap = remember(
            displayTotal,
            symbol,
            colors.isDark,
            primaryColorInt,
            secondaryColorInt,
            isMasked,
        ) {
            BalanceTypographyRenderer.renderBalanceBitmap(
                context = context,
                currencySymbol = symbol,
                balanceStr = displayTotal ?: "--.--",
                primaryColor = primaryColorInt,
                secondaryColor = secondaryColorInt,
                baseSizeSp = 38f,
            )
        }
        val heroWidth = with(density) { (bitmap.width / density.density).dp }
        val heroHeight = with(density) { (bitmap.height / density.density).dp }

        Column(modifier = Modifier.fillMaxSize()) {
            // 顶栏：钴蓝圆点 + DEEPSEEK + 状态胶囊 + 时间/刷新键
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(colors.cobalt, CircleShape),
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "DEEPSEEK",
                    color = colors.secondary,
                    style = LinenCobaltTypography.microBrand,
                )
                AnimatedVisibility(
                    visible = !is2x2 && onToggleMask != null,
                    enter = if (reducedMotion) {
                        fadeIn(tween(LinenMotion.REDUCED_MOTION_FADE_MS))
                    } else {
                        expandHorizontally(tween(morphDuration, easing = LinenMotion.EmphasizedEasing)) +
                            fadeIn(tween(210, delayMillis = 190, easing = LinenMotion.EmphasizedEasing))
                    },
                    exit = if (reducedMotion) {
                        fadeOut(tween(LinenMotion.REDUCED_MOTION_FADE_MS))
                    } else {
                        fadeOut(tween(120, easing = LinenMotion.EmphasizedEasing)) +
                            shrinkHorizontally(tween(morphDuration, easing = LinenMotion.EmphasizedEasing))
                    },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier.clickable(
                                enabled = !is2x2,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onToggleMask?.invoke() },
                            ),
                        ) {
                            EyeGlyph(
                                visible = !isMasked,
                                tint = colors.tertiary,
                                size = 13.dp,
                            )
                        }
                    }
                }
                if (statusLabel != null) {
                    Spacer(Modifier.width(8.dp))
                    LinenPill(
                        text = statusLabel,
                        urgent = !isSample,
                    )
                }
                Spacer(Modifier.weight(1f))
                if (!isSample) {
                    AnimatedVisibility(
                        visible = isLoading,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(150)),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (useEnglishLabels) "Syncing" else "同步中",
                                color = colors.cobalt,
                                style = LinenCobaltTypography.countPill.copy(fontSize = 11.5.sp),
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                    }
                    if (!isLoading && (!is2x2 || compactAlpha > 0.01f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.graphicsLayer { alpha = compactAlpha },
                        ) {
                            Text(
                                text = lastUpdatedAt ?: "—:—",
                                color = colors.tertiary,
                                style = LinenCobaltTypography.monoSmall,
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                    }
                    RefreshCircle(
                        enabled = !isLoading,
                        isLoading = isLoading,
                        reducedMotion = reducedMotion,
                        onClick = onRefresh,
                        refreshDescription = refreshDescription,
                    )
                }
            }

            Spacer(Modifier.height(heroTopGap))

            Box(
                modifier = Modifier
                    .height(heroHeight)
                    .graphicsLayer {
                        scaleX = heroScale
                        scaleY = heroScale
                        translationY = heroTranslateYPx
                        transformOrigin = TransformOrigin(0f, 0f)
                    }
                    .then(
                        if (onToggleMask != null) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onToggleMask,
                            )
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.CenterStart,
            ) {
                AnimatedContent(
                    targetState = isMasked,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(tween(LinenMotion.REDUCED_MOTION_FADE_MS)) togetherWith
                                fadeOut(tween(LinenMotion.REDUCED_MOTION_FADE_MS))
                        } else {
                            (fadeIn(tween(LinenMotion.DATA_TRANSITION_MS, easing = LinenMotion.StandardEasing)) +
                                scaleIn(
                                    initialScale = 0.96f,
                                    animationSpec = tween(LinenMotion.DATA_TRANSITION_MS, easing = LinenMotion.StandardEasing),
                                )) togetherWith
                                (fadeOut(tween(LinenMotion.DATA_TRANSITION_MS / 2, easing = LinenMotion.StandardEasing)) +
                                    scaleOut(
                                        targetScale = 0.96f,
                                        animationSpec = tween(LinenMotion.DATA_TRANSITION_MS / 2, easing = LinenMotion.StandardEasing),
                                    ))
                        }
                    },
                    label = "heroMaskTransition",
                ) { _ ->
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = if (displayTotal != null) {
                            "余额 ${symbol}${displayTotal}${if (isSample) "，示例" else ""}"
                        } else {
                            "余额尚未同步"
                        },
                        modifier = Modifier.size(width = heroWidth, height = heroHeight),
                    )
                }
            }

            if (is2x2 || detailsAlpha > 0.01f) {
                val detailOffsetPx = if (reducedMotion) 0f else with(density) { ((1f - detailsAlpha) * 8.dp.toPx()) }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = detailsAlpha
                            translationY = detailOffsetPx
                        },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 3.dp)
                            .then(
                                if (onToggleMask != null) {
                                    Modifier.clickable(
                                        enabled = is2x2,
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = onToggleMask,
                                    )
                                } else {
                                    Modifier
                                }
                            ),
                    ) {
                        Text(
                            text = if (useEnglishLabels) "Available" else "可用余额",
                            color = colors.secondary,
                            fontFamily = LinenUiFont,
                            fontSize = 11.sp,
                        )
                        Spacer(Modifier.width(5.dp))
                        EyeGlyph(
                            visible = !isMasked,
                            tint = colors.tertiary,
                            size = 13.dp,
                        )
                        Spacer(Modifier.weight(1f))
                        if (!isSample && !isLoading) {
                            Text(
                                text = lastUpdatedAt ?: "—:—",
                                color = colors.tertiary,
                                style = LinenCobaltTypography.monoSmall,
                            )
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    val grantedLabel = if (useEnglishLabels) "Granted" else "赠送"
                    val toppedUpLabel = if (useEnglishLabels) "Top-up" else "充值"

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        DetailLabel(
                            label = grantedLabel,
                            value = if (displayGranted != null) "$symbol$displayGranted" else "—",
                            muted = displayGranted == null,
                            isMasked = isMasked,
                            reducedMotion = reducedMotion,
                            currencySymbol = symbol,
                        )
                        DetailLabel(
                            label = toppedUpLabel,
                            value = if (displayToppedUp != null) "$symbol$displayToppedUp" else "—",
                            muted = displayToppedUp == null,
                            isMasked = isMasked,
                            reducedMotion = reducedMotion,
                            currencySymbol = symbol,
                            alignEnd = true,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailLabel(
    label: String,
    value: String,
    muted: Boolean,
    isMasked: Boolean = false,
    reducedMotion: Boolean = false,
    currencySymbol: String = "¥",
    alignEnd: Boolean = false,
) {
    val colors = LocalLinenColors.current
    Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Text(
            text = label,
            color = colors.secondary,
            fontFamily = LinenUiFont,
            fontSize = 11.sp,
        )
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier.height(20.dp),
            contentAlignment = if (alignEnd) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            AnimatedContent(
                targetState = isMasked && !muted,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(LinenMotion.REDUCED_MOTION_FADE_MS)) togetherWith
                            fadeOut(tween(LinenMotion.REDUCED_MOTION_FADE_MS))
                    } else {
                        (fadeIn(tween(LinenMotion.DATA_TRANSITION_MS, easing = LinenMotion.StandardEasing)) +
                            scaleIn(
                                initialScale = 0.96f,
                                animationSpec = tween(LinenMotion.DATA_TRANSITION_MS, easing = LinenMotion.StandardEasing),
                            )) togetherWith
                            (fadeOut(tween(LinenMotion.DATA_TRANSITION_MS / 2, easing = LinenMotion.StandardEasing)) +
                                scaleOut(
                                    targetScale = 0.96f,
                                    animationSpec = tween(LinenMotion.DATA_TRANSITION_MS / 2, easing = LinenMotion.StandardEasing),
                                ))
                    }
                },
                label = "detailMaskTransition",
            ) { showMaskedDots ->
                if (showMaskedDots) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = currencySymbol,
                            color = colors.secondary,
                            style = TextStyle(
                                fontFamily = DisplayFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            maxLines = 1,
                        )
                        Spacer(Modifier.width(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            repeat(4) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .background(colors.ink, CircleShape),
                                )
                            }
                        }
                    }
                } else if (!muted && value.startsWith(currencySymbol)) {
                    val amount = value.removePrefix(currencySymbol)
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontSize = 12.sp, color = colors.secondary)) {
                                append(currencySymbol)
                            }
                            append("\u2009")
                            withStyle(SpanStyle(fontSize = 14.5.sp, color = colors.ink)) {
                                append(amount)
                            }
                        },
                        style = TextStyle(
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = (-0.2).sp,
                            fontFeatureSettings = "tnum",
                        ),
                        maxLines = 1,
                    )
                } else {
                    Text(
                        text = value,
                        color = if (muted) colors.tertiary else colors.ink,
                        style = TextStyle(
                            fontFamily = DisplayFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = (-0.2).sp,
                            fontFeatureSettings = "tnum",
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun RefreshCircle(
    enabled: Boolean,
    isLoading: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    refreshDescription: String,
) {
    val colors = LocalLinenColors.current
    val spinRotation = if (isLoading && !reducedMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "refreshSpin")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "refreshAngle",
        ).value
    } else {
        0f
    }

    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(colors.well)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .semantics { contentDescription = refreshDescription },
        contentAlignment = Alignment.Center,
    ) {
        RefreshGlyph(
            tint = if (enabled) colors.cobalt else colors.tertiary,
            size = 13.dp,
            modifier = Modifier.graphicsLayer { rotationZ = spinRotation },
        )
    }
}
