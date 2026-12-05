package com.example.deepseekwidget.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import com.example.deepseekwidget.data.AppLanguage
import com.example.deepseekwidget.data.BalanceData
import com.example.deepseekwidget.data.LocaleHelper
import com.example.deepseekwidget.ui.haptics.LocalLinenHaptics
import com.example.deepseekwidget.ui.model.BalanceStatusKind
import com.example.deepseekwidget.ui.model.BalanceVisualStateResolver
import com.example.deepseekwidget.ui.render.BalanceTypographyRenderer
import com.example.deepseekwidget.ui.theme.DisplayFontFamily
import com.example.deepseekwidget.ui.theme.LinenCobaltRadius
import com.example.deepseekwidget.ui.theme.LinenCobaltTypography
import com.example.deepseekwidget.ui.theme.LinenMotion
import com.example.deepseekwidget.ui.theme.LinenUiFont
import com.example.deepseekwidget.ui.theme.LocalLinenColors
import com.example.deepseekwidget.ui.theme.appStr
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
    val haptics = LocalLinenHaptics.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val refreshDescription = appStr(R.string.action_refresh)
    // 预览卡模拟的是桌面小组件，文案跟随 WidgetLabelMode 而非应用语言；
    // 因此取对应语言的资源上下文读取 strings.xml，而不是直接用 appStr / 应用语言上下文
    val labelContext = remember(context, useEnglishLabels) {
        LocaleHelper.localizedContext(
            context,
            if (useEnglishLabels) AppLanguage.EN else AppLanguage.ZH,
        )
    }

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

    val visualState = BalanceVisualStateResolver.resolve(
        isConfigured = isConfigured,
        hasData = hasData,
        totalBalance = balanceData?.totalBalanceNumber,
        lowBalanceThreshold = lowBalanceThreshold,
        isAvailable = balanceData?.isAvailable ?: true,
        hasError = errorMessage != null && isConfigured,
        isMasked = isMasked,
    )

    val statusLabel = when (visualState.status) {
        // 与桌面小组件使用同一套角标文案（widget_badge_*），且跟随 WidgetLabelMode 而非应用语言；
        // 此前用 appStr(widget_status_*) 导致「小组件英文、预览卡仍显示中文低余额」的双轨问题
        BalanceStatusKind.ERROR -> labelContext.getString(R.string.widget_badge_err)
        BalanceStatusKind.UNAVAILABLE -> labelContext.getString(R.string.widget_badge_off)
        BalanceStatusKind.LOW_BALANCE -> labelContext.getString(R.string.widget_badge_low)
        BalanceStatusKind.SAMPLE -> labelContext.getString(R.string.widget_status_sample)
        BalanceStatusKind.NORMAL -> null
    }

    val reducedMotion = rememberReducedMotion()

    // 刷新完成瞬间的克制回弹：1.0 → 0.99 → 1.0，只在加载结束的边沿触发一次。
    // 缩放值在 graphicsLayer 中读取，连续动画不触发重组
    val confirmScale = remember { Animatable(1f) }
    // 与回弹同帧起跑的扫光进度：0→1 走完一次横掠，同样只在绘制阶段读取
    val shimmer = remember { Animatable(0f) }
    var wasLoading by remember { mutableStateOf(isLoading) }
    LaunchedEffect(isLoading) {
        if (wasLoading && !isLoading && !reducedMotion) {
            confirmScale.animateTo(
                targetValue = 0.99f,
                animationSpec = tween(durationMillis = LinenMotion.CARD_CONFIRM_IN_MS),
            )
            confirmScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
            )
        }
        wasLoading = isLoading
    }
    LaunchedEffect(isLoading) {
        if (wasLoading && !isLoading && !reducedMotion) {
            shimmer.snapTo(0f)
            shimmer.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = LinenMotion.CARD_SHIMMER_MS,
                    easing = LinearEasing,
                ),
            )
        }
    }
    val transition = updateTransition(targetState = is2x2, label = "widgetPreviewMode")
    val morphDuration = if (reducedMotion) 0 else LinenMotion.CARD_MORPH_MS

    val cardHeight by transition.animateDp(
        transitionSpec = { tween(durationMillis = morphDuration, easing = LinenMotion.EmphasizedEasing) },
        label = "cardHeight",
    ) { expanded ->
        if (expanded) 188.dp else 118.dp
    }
    val verticalPadding by transition.animateDp(
        transitionSpec = { tween(durationMillis = morphDuration, easing = LinenMotion.EmphasizedEasing) },
        label = "verticalPadding",
    ) { expanded ->
        if (expanded) 14.dp else 12.dp
    }
    val heroTopGap by transition.animateDp(
        transitionSpec = { tween(durationMillis = morphDuration, easing = LinenMotion.EmphasizedEasing) },
        label = "heroTopGap",
    ) { expanded ->
        if (expanded) 6.dp else 6.dp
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
        Modifier.dropShadow(
            shape = LinenCobaltRadius.CardShape,
            shadow = Shadow(
                radius = 12.dp,
                color = colors.ink,
                offset = DpOffset(0.dp, 4.dp),
                alpha = 0.055f,
            ),
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(cardHeight)
            .graphicsLayer {
                scaleX = confirmScale.value
                scaleY = confirmScale.value
            }
            .then(previewCardShadowModifier)
            .clip(LinenCobaltRadius.CardShape)
            .background(colors.card)
            .border(
                width = if (colors.isDark) 1.dp else 0.75.dp,
                brush = if (colors.isDark) {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x1AFFFFFF),
                            Color(0x0AFFFFFF),
                        ),
                    )
                } else {
                    SolidColor(colors.hairline)
                },
                shape = LinenCobaltRadius.CardShape,
            )
            // 刷新完成的扫光：斜向高光带横向掠过整张卡片。必须在 padding 之前：
            // 加在 padding 之后时绘制作用域只剩内边距以内的内容区，光带会被裁成内层矩形
            .drawWithContent {
                drawContent()
                val p = shimmer.value
                if (p > 0f && p < 1f) {
                    val band = size.width * 0.42f
                    val travel = size.width + band * 2f
                    val x = -band + travel * p
                    // 浅色卡片是白底，白色高光不可见，改用低透明度品牌蓝；深色卡片用白色
                    val sweep = if (colors.isDark) {
                        Color.White.copy(alpha = 0.12f)
                    } else {
                        colors.cobalt.copy(alpha = 0.09f)
                    }
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, sweep, Color.Transparent),
                            start = Offset(x, 0f),
                            end = Offset(x + band, size.height),
                        ),
                    )
                }
            }
            .padding(horizontal = 16.dp, vertical = verticalPadding),
    ) {
        val maskedDotsColor = if (colors.isDark) Color(0xFFCBD5E1) else Color(0xFF334155)
        val primaryColorInt = when {
            visualState.isHeroAmountDanger -> colors.danger.toArgb()
            isMasked && (hasData || isSample) -> maskedDotsColor.toArgb()
            hasData || isSample -> colors.ink.toArgb()
            else -> colors.secondary.copy(alpha = 0.55f).toArgb()
        }
        val secondaryColorInt = when {
            visualState.isHeroAmountDanger -> colors.danger.copy(alpha = 0.67f).toArgb()
            hasData || isSample -> {
                if (isMasked) colors.secondary.copy(alpha = 0.72f).toArgb() else colors.secondary.toArgb()
            }
            else -> colors.tertiary.toArgb()
        }

        // 始终以 2×2 高清尺寸渲染同一份主余额位图，切换 2×1 时仅通过 graphicsLayer 缩放定位
        val bitmap = remember(
            displayTotal,
            symbol,
            colors.isDark,
            primaryColorInt,
            secondaryColorInt,
            isMasked,
            density.density,
            density.fontScale,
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
                val dangerSoftHalo = colors.dangerSoft
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .drawBehind {
                            if (visualState.isStatusDanger) {
                                drawCircle(
                                    color = dangerSoftHalo,
                                    radius = 6.dp.toPx(),
                                )
                            }
                        }
                        .background(
                            if (visualState.isStatusDanger) colors.danger else colors.cobalt,
                            CircleShape,
                        ),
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
                                onClick = {
                                    onToggleMask?.let { toggle ->
                                        haptics.tick()
                                        toggle()
                                    }
                                },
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
                        tone = if (visualState.isStatusDanger) LinenPillTone.DANGER else LinenPillTone.NEUTRAL,
                    )
                }
                Spacer(Modifier.weight(1f))
                if (!isSample) {
                    // 加载中文案由顶部形态胶囊统一承担（「同步中…」），卡片这里只保留时间戳，
                    // 避免同一时刻出现两处「同步中」；刷新进行中的即时反馈由右侧旋转图标提供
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
                    RefreshCircle(
                        enabled = !isLoading,
                        isLoading = isLoading,
                        reducedMotion = reducedMotion,
                        onClick = {
                            haptics.click()
                            onRefresh()
                        },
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
                                onClick = {
                                    haptics.tick()
                                    onToggleMask()
                                },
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
                    val cdText = if (displayTotal != null) {
                        if (isSample) {
                            appStr(R.string.hero_balance_sample_cd, symbol, displayTotal)
                        } else {
                            appStr(R.string.hero_balance_cd, symbol, displayTotal)
                        }
                    } else {
                        appStr(R.string.hero_balance_unsynced_cd)
                    }
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = cdText,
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
                                        onClick = {
                                            haptics.tick()
                                            onToggleMask()
                                        },
                                    )
                                } else {
                                    Modifier
                                }
                            ),
                    ) {
                        Text(
                            text = labelContext.getString(R.string.widget_label_available),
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
                            val updatedText = if (lastUpdatedAt != null) {
                                labelContext.getString(R.string.widget_updated_at, lastUpdatedAt)
                            } else {
                                "—:—"
                            }
                            Text(
                                text = updatedText,
                                color = colors.tertiary,
                                style = LinenCobaltTypography.monoSmall.copy(fontFamily = LinenUiFont),
                            )
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    val grantedLabel = labelContext.getString(R.string.widget_label_granted)
                    val toppedUpLabel = labelContext.getString(R.string.widget_label_topped_up)
                    val trayShape = RoundedCornerShape(12.dp)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(trayShape)
                            .background(colors.drawer)
                            .border(
                                width = if (colors.isDark) 1.dp else 0.6.dp,
                                color = if (colors.isDark) Color(0x0CFFFFFF) else colors.hairline.copy(alpha = 0.72f),
                                shape = trayShape,
                            )
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            DetailLabel(
                                label = grantedLabel,
                                value = if (displayGranted != null) "$symbol$displayGranted" else "—",
                                muted = displayGranted == null,
                                isMasked = isMasked,
                                reducedMotion = reducedMotion,
                                currencySymbol = symbol,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 10.dp)
                                .width(0.8.dp)
                                .height(28.dp)
                                .background(
                                    if (colors.isDark) Color(0x14FFFFFF) else Color(0xFFDCE2EC),
                                ),
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            DetailLabel(
                                label = toppedUpLabel,
                                value = if (displayToppedUp != null) "$symbol$displayToppedUp" else "—",
                                muted = displayToppedUp == null,
                                isMasked = isMasked,
                                reducedMotion = reducedMotion,
                                currencySymbol = symbol,
                            )
                        }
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
                        val smallDotTint = if (colors.isDark) Color(0xFFCBD5E1) else Color(0xFF334155)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            repeat(4) {
                                Box(
                                    modifier = Modifier
                                        .size(4.2.dp)
                                        .background(smallDotTint, CircleShape),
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
