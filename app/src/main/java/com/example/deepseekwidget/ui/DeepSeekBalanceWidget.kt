package com.example.deepseekwidget.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.CircularProgressIndicator
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.deepseekwidget.R
import com.example.deepseekwidget.data.AppLanguage
import com.example.deepseekwidget.data.BalanceCache
import com.example.deepseekwidget.data.LocaleHelper
import com.example.deepseekwidget.data.SecureKeyStore
import com.example.deepseekwidget.data.WidgetSyncRepository
import com.example.deepseekwidget.ui.model.AmountFormatter
import com.example.deepseekwidget.ui.model.BalanceStatusKind
import com.example.deepseekwidget.ui.model.BalanceVisualState
import com.example.deepseekwidget.ui.model.BalanceVisualStateResolver
import com.example.deepseekwidget.ui.render.BalanceTypographyRenderer
import com.example.deepseekwidget.ui.render.MAX_WIDGET_FONT_SCALE
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * DeepSeek 余额监控桌面小组件（Jetpack Glance — Linen Cobalt 风格）
 *
 * 使用暖亚麻纸底 (#FBF4EC) / 深炭纸底 (#1A1815)、16dp 圆角、
 * 深炭墨数字与单色钴蓝交互元素（零红绿橙）。
 *
 * 布局采用固定语义槽位：Header（品牌 + 右上角操作区）、Hero（可用余额 + 主金额）、
 * Breakdown（赠送 / 充值次级容器）。所有尺寸的操作热区统一在右上角，
 * 阅读顺序统一为「标签在上、金额在下」。
 */
/**
 * 小组件标签语言上下文（由 [DeepSeekBalanceWidget.provideGlance] 按 WidgetLabelMode 注入）。
 * 供各子组件读取 strings.xml，避免逐层透传参数。
 */
private val LocalLabelContext = staticCompositionLocalOf<Context?> { null }

/**
 * 窄尺寸（2×1 / 2×2 / 2×3）显示品牌圆点所需的最小宽度。
 *
 * 横向预算：`宽度 - 左右内边距 24dp - 右侧操作区约 48dp`。品牌名在 9sp 下约占 44dp，
 * 加上圆点 5dp + 间距 4dp 需要约 53dp，因此宽度低于此值时收起圆点，
 * 优先保证「DEEPSEEK」不被裁切。更窄的尺寸（<115dp）连品牌名本身都放不下，属既有行为。
 */
private val BRAND_DOT_MIN_WIDTH = 125.dp

/**
 * 窄尺寸下「品牌名 + 状态角标」同时显示所需的最小宽度。
 *
 * 两者并排约需 45dp（品牌名 9sp）+ 5dp（间距）+ 25dp（"LOW"/"ERR"/"OFF" 角标）= 75dp；
 * 窄尺寸品牌区可用宽度约为 `宽度 - 24dp 内边距 - 48dp 操作区`，即 156dp 宽时约 84dp。
 * 阈值取 156dp 而非更低值：2×2 常见宽度 143–155dp 只差几 dp，低于此会把角标挤成「…」。
 * 宽度不足时优先保留角标、收起品牌名，品牌语义改由按状态着色的圆点承载。
 */
private val BRAND_NAME_WITH_BADGE_MIN_WIDTH = 156.dp

class DeepSeekBalanceWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    /**
     * 把 dp 尺寸换算成「锁定像素」的 sp 值。
     *
     * Compose 的 TextUnit 只支持 sp / em，而 sp 会随系统字号缩放：1.15× 字号下品牌名与时间会膨胀，
     * 足以把 2×2 顶栏的右侧操作区挤出卡片。因此对空间敏感的装饰性文本（品牌点、品牌名、时间、状态角标）
     * 按 density / scaledDensity 换算，使其像素尺寸不随系统字号变化；默认字号下与原 sp 数值观感完全一致。
     * 语义标签（可用余额 / 赠送 / 充值）仍保留 sp，以支持无障碍缩放。
     */
    @Suppress("DEPRECATION")
    private fun lockedSp(context: Context, dp: Float): TextUnit {
        val metrics = context.resources.displayMetrics
        val scaled = metrics.scaledDensity.coerceAtLeast(1f)
        return (dp * metrics.density / scaled).sp
    }

    /**
     * 语义标签（可用余额 / 赠送 / 充值）字号：保留 sp 的无障碍缩放，但把系统 fontScale 钳制在
     * [MAX_WIDGET_FONT_SCALE] 以内，避免大字体把窄尺寸卡片撑破。
     */
    private fun clampedSp(context: Context, sp: Float): TextUnit {
        val fontScale = context.resources.configuration.fontScale
        val effective = if (fontScale > MAX_WIDGET_FONT_SCALE) {
            sp * MAX_WIDGET_FONT_SCALE / fontScale
        } else {
            sp
        }
        return effective.sp
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val hasKey = SecureKeyStore.isConfigured(context)
        val localizedContext = LocaleHelper.localizedContext(context)
        // 小组件标签语言由 WidgetLabelMode 决定（与应用语言无关），据此构造标签上下文读取 strings.xml
        val labelContext = LocaleHelper.localizedContext(
            context,
            if (SecureKeyStore.resolveWidgetUseEnglish(context)) AppLanguage.EN else AppLanguage.ZH,
        )

        provideContent {
            CompositionLocalProvider(LocalLabelContext provides labelContext) {
                val prefs = currentState<Preferences>()
                val size = LocalSize.current

                if (!hasKey) {
                    UnconfiguredCard(size = size, localizedContext = localizedContext)
                } else {
                    val cached = remember { BalanceCache.get(context) }
                    val rawBalance = prefs[WidgetPrefsKeys.TOTAL_BALANCE] ?: cached.data?.totalBalance
                    val balance = rawBalance ?: "--.--"
                    val hasData = rawBalance != null
                    val symbol = prefs[WidgetPrefsKeys.CURRENCY_SYMBOL] ?: cached.data?.currencySymbol ?: "¥"
                    val granted = prefs[WidgetPrefsKeys.GRANTED_BALANCE] ?: cached.data?.grantedBalance
                    val toppedUp = prefs[WidgetPrefsKeys.TOPPED_UP_BALANCE] ?: cached.data?.toppedUpBalance
                    val updatedAt = prefs[WidgetPrefsKeys.UPDATED_AT] ?: cached.updatedAt ?: "--:--"
                    // IS_LOADING 持久化在 DataStore：同步中途进程被杀会残留 true。超过失效阈值
                    // 即按非加载态渲染，避免永远「同步中」/永远转圈；刷新侧 RefreshBalanceAction
                    // 有同一口径的兜底，保证按钮不被残留态永久拦截
                    val isLoading = WidgetSyncRepository.isEffectiveLoading(
                        isLoading = prefs[WidgetPrefsKeys.IS_LOADING] ?: false,
                        loadingSinceMs = prefs[WidgetPrefsKeys.LAST_REFRESH_TIMESTAMP] ?: 0L,
                        nowMs = System.currentTimeMillis(),
                    )
                    val hasError = prefs[WidgetPrefsKeys.HAS_ERROR] ?: cached.hasError
                    val isAvailable = prefs[WidgetPrefsKeys.IS_AVAILABLE] ?: cached.data?.isAvailable ?: true
                    val threshold = SecureKeyStore.getLowBalanceThreshold(context)
                    val parsedBalance = rawBalance?.toDoubleOrNull() ?: cached.data?.totalBalanceNumber
                    val defaultPrivacy = SecureKeyStore.isPrivacyModeEnabled(context)
                    val isMasked = prefs[WidgetPrefsKeys.IS_MASKED] ?: defaultPrivacy
                    val visualState = BalanceVisualStateResolver.resolve(
                        isConfigured = true,
                        hasData = hasData,
                        totalBalance = parsedBalance,
                        lowBalanceThreshold = threshold,
                        isAvailable = isAvailable,
                        hasError = hasError,
                        isMasked = isMasked,
                    )

                    AdaptiveBalanceCard(
                        size = size,
                        symbol = symbol,
                        balance = balance,
                        granted = granted,
                        toppedUp = toppedUp,
                        updatedAt = updatedAt,
                        isLoading = isLoading,
                        visualState = visualState,
                        isMasked = isMasked,
                        labelContext = labelContext,
                    )
                }
            }
        }
    }

    @Composable
    private fun UnconfiguredCard(size: DpSize, localizedContext: Context) {
        val compactHeight = size.height < 100.dp
        val isVeryTall = size.height >= 200.dp
        val horizontalPadding = if (size.width < 180.dp) 12.dp else 16.dp
        val verticalPadding = if (compactHeight) 8.dp else if (isVeryTall) 16.dp else 12.dp

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(R.color.surface_bg))
                .cornerRadius(16.dp)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding)
                .clickable(
                    onClick = actionStartActivity<MainActivity>(),
                    rippleOverride = R.drawable.transparent_ripple,
                ),
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "● ",
                    style = TextStyle(
                        color = ColorProvider(R.color.accent_deepseek),
                        fontSize = if (compactHeight) 8.sp else 10.sp,
                    ),
                )
                Text(
                    text = "DEEPSEEK",
                    style = TextStyle(
                        color = ColorProvider(R.color.secondary_ink),
                        fontSize = if (compactHeight) 9.sp else 11.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }

            Spacer(modifier = GlanceModifier.defaultWeight())

            Text(
                text = localizedContext.getString(R.string.state_unconfigured),
                style = TextStyle(
                    color = ColorProvider(R.color.primary_ink),
                    fontSize = if (compactHeight) 13.sp else if (isVeryTall) 18.sp else 15.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            if (!compactHeight) {
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = localizedContext.getString(R.string.widget_tap_to_configure),
                    style = TextStyle(
                        color = ColorProvider(R.color.accent_deepseek),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                )
            }

            Spacer(modifier = GlanceModifier.defaultWeight())
        }
    }

    @Composable
    private fun AdaptiveBalanceCard(
        size: DpSize,
        symbol: String,
        balance: String,
        granted: String?,
        toppedUp: String?,
        updatedAt: String,
        isLoading: Boolean,
        visualState: BalanceVisualState,
        isMasked: Boolean,
        labelContext: Context,
    ) {
        val context = LocalContext.current
        val density = context.resources.displayMetrics.density

        val displayBalance = if (isMasked) "••••" else balance
        val displayGranted = if (isMasked) {
            if (granted != null) "••••" else null
        } else {
            AmountFormatter.formatBreakdown(granted)
        }
        val displayToppedUp = if (isMasked) {
            if (toppedUp != null) "••••" else null
        } else {
            AmountFormatter.formatBreakdown(toppedUp)
        }
        val availableLabel = labelContext.getString(R.string.widget_label_available)
        val grantedLabel = labelContext.getString(R.string.widget_label_granted)
        val toppedUpLabel = labelContext.getString(R.string.widget_label_topped_up)
        // 4×1 窄条内联明细：单字标签 + 紧凑金额，避免长文本挤压左列主金额
        val compactGrantedLabel = labelContext.getString(R.string.widget_label_granted_compact)
        val compactToppedUpLabel = labelContext.getString(R.string.widget_label_topped_up_compact)
        val compactGranted = if (isMasked) {
            if (granted != null) "••••" else null
        } else {
            AmountFormatter.formatCompact(granted)
        }
        val compactToppedUp = if (isMasked) {
            if (toppedUp != null) "••••" else null
        } else {
            AmountFormatter.formatCompact(toppedUp)
        }
        val compactBreakdownFontSize = lockedSp(context, 9f)
        val syncingLabel = labelContext.getString(R.string.syncing)
        val timeText = if (isLoading) syncingLabel else updatedAt
        // 异常态把时间戳染成警示色：窄宽度已隐藏品牌圆点，需要一个不新增色相的状态反馈
        val timeColor = ColorProvider(
            when {
                isLoading -> R.color.accent_deepseek
                visualState.status == BalanceStatusKind.ERROR -> R.color.status_warning
                else -> R.color.muted_ink
            }
        )

        val compactHeight = size.height < 100.dp
        val isVeryTall = size.height >= 200.dp
        val isNarrow = size.width < 180.dp
        // Expanded 档随高度连续放大：200dp 以上每 50dp 递增一档（主金额 +10sp、托盘同步放大），
        // 既让 4×4（约 250dp）不再空旷，又保证 4×3（≤ 200dp）完全不变。
        // 不依赖 maxResizeHeight —— 它仅 API 31+ 生效，且部分 launcher 不遵守。
        val tallBoost = if (isVeryTall && !isNarrow) {
            ((size.height.value - 200f) / 50f * 10f).coerceIn(0f, 40f)
        } else {
            0f
        }
        // 托盘参数必须封顶：分割线与内边距若随高度无上限放大，4×4 会把灰卡撑到占卡片近一半，
        // 且竖线远超两侧文字块高度。4×3 ≈ 14dp / 36dp，4×4 ≈ 18dp / 42dp。
        val trayBoost = tallBoost.coerceAtMost(10f)
        val trayVerticalPadding = (14f + trayBoost * 0.4f).dp
        val trayDividerHeight = (36f + trayBoost * 0.6f).dp
        // Hero 光学上移量（作为容器底部内边距，实际视觉上移约一半）
        val heroBiasDp = (12f + trayBoost * 0.6f).dp
        val isMediumWidth = size.width in 180.dp..249.dp
        val hasBreakdown = !displayGranted.isNullOrBlank() || !displayToppedUp.isNullOrBlank()

        // 千分位分组：仅空间充裕的尺寸（4×2 / 4×3 / 4×4）启用；2×2 与 4×1 保持无逗号紧凑格式
        val useGrouping = !compactHeight && !isNarrow
        val heroText = when {
            isMasked -> "••••"
            useGrouping -> AmountFormatter.withGrouping(balance) ?: balance
            else -> balance
        }
        val trayGranted = if (useGrouping && !isMasked) {
            AmountFormatter.withGrouping(displayGranted) ?: displayGranted
        } else {
            displayGranted
        }
        val trayToppedUp = if (useGrouping && !isMasked) {
            AmountFormatter.withGrouping(displayToppedUp) ?: displayToppedUp
        } else {
            displayToppedUp
        }

        val horizontalPadding = if (isNarrow) 12.dp else 16.dp
        val verticalPadding = when {
            compactHeight -> if (size.height < 70.dp) 6.dp else 8.dp
            isVeryTall -> 16.dp
            isNarrow -> 10.dp
            else -> 12.dp
        }

        val headerHeight = if (compactHeight) 24.dp else 26.dp

        val baseSizeSp: Float = when {
            compactHeight -> {
                val widthCap = when {
                    isNarrow -> 28f
                    isMediumWidth -> 34f
                    else -> 38f
                }
                val heightCap = when {
                    size.height < 68.dp -> 24f
                    size.height < 82.dp -> 28f
                    else -> 32f
                }
                minOf(widthCap, heightCap)
            }
            isVeryTall -> if (isNarrow) 40f else 50f + tallBoost
            else -> if (isNarrow) 36f else 44f
        }

        val widthBudgetDp = (size.width - horizontalPadding * 2).coerceAtLeast(60.dp)

        // Medium 宽尺寸采用左右分栏：左列给 Hero，右列给明细托盘，横向空间利用率最高
        val mediumSplit = !compactHeight && !isVeryTall && !isNarrow && hasBreakdown
        // 4 列宽幅（≈280dp）比 3 列（≈210dp）多出约 70dp：把托盘加宽并改为「标签左 / 金额右」的两行式，
        // 消化中部空洞；3 列仍沿用纵向托盘，保持原本更好的紧密度
        val isWideSplit = mediumSplit && size.width >= 240.dp
        val trayReserveDp = if (mediumSplit) {
            if (isWideSplit) 132.dp else 112.dp
        } else {
            0.dp
        }
        val splitGapDp = if (mediumSplit) 10.dp else 0.dp
        val heroWidthBudgetDp = if (mediumSplit) {
            (widthBudgetDp - trayReserveDp - splitGapDp).coerceAtLeast(72.dp)
        } else {
            widthBudgetDp
        }

        val heightBudgetDp = when {
            compactHeight -> (size.height - headerHeight - verticalPadding * 2 - 2.dp).coerceAtLeast(18.dp)
            isVeryTall -> (size.height * (0.30f + tallBoost / 10f * 0.02f)).coerceAtLeast(44.dp)
            isNarrow -> (size.height - 66.dp - verticalPadding * 2).coerceIn(26.dp, 44.dp)
            else -> (size.height - 68.dp - verticalPadding * 2).coerceAtLeast(28.dp)
        }

        val heroMaxWidthPx = (heroWidthBudgetDp.value * density).roundToInt().coerceAtLeast(1)
        // 明细托盘内部左右各有 10dp 内边距，位图预算需扣除
        val trayMaxWidthPx = ((trayReserveDp.value - 20f).coerceAtLeast(36f) * density)
            .roundToInt()
            .coerceAtLeast(1)
        val trayFullWidthPx = ((widthBudgetDp.value - 20f).coerceAtLeast(36f) * density)
            .roundToInt()
            .coerceAtLeast(1)
        val maxHeightPx = (heightBudgetDp.value * density).roundToInt().coerceAtLeast(1)

        val balanceBitmap = BalanceTypographyRenderer.renderAdaptiveBalanceBitmap(
            context = context,
            currencySymbol = symbol,
            balanceStr = heroText,
            baseSizeSp = baseSizeSp,
            maxWidthPx = heroMaxWidthPx,
            maxHeightPx = maxHeightPx,
        )

        val heroWidthDp = max(1f, balanceBitmap.width / density).dp
        val heroHeightDp = max(1f, balanceBitmap.height / density).dp

        val statusLabel = when (visualState.status) {
            BalanceStatusKind.ERROR -> labelContext.getString(R.string.widget_badge_err)
            BalanceStatusKind.UNAVAILABLE -> labelContext.getString(R.string.widget_badge_off)
            BalanceStatusKind.LOW_BALANCE -> labelContext.getString(R.string.widget_badge_low)
            BalanceStatusKind.SAMPLE, BalanceStatusKind.NORMAL -> null
        }
        val statusColor = ColorProvider(
            if (visualState.isStatusDanger) R.color.status_warning else R.color.accent_deepseek
        )
        val balanceInkColor = ColorProvider(
            if (visualState.isHeroAmountDanger) R.color.status_warning else R.color.primary_ink
        )
        // 品牌名与状态角标并排会超出窄尺寸的横向预算：宽度不足时收起品牌名，保住角标
        val showBrandName = !(isNarrow && statusLabel != null &&
            size.width < BRAND_NAME_WITH_BADGE_MIN_WIDTH)
        // 圆点：宽尺寸始终显示；窄尺寸在横向余量足够时显示。
        // 角标占用了本该给品牌名的空间时（品牌名已收起），圆点补位承担品牌语义
        val showBrandDot = !isNarrow ||
            (size.width >= BRAND_DOT_MIN_WIDTH && (!showBrandName || statusLabel == null))

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(R.color.surface_bg))
                .cornerRadius(16.dp)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding)
                .clickable(
                    onClick = actionStartActivity<MainActivity>(),
                    rippleOverride = R.drawable.transparent_ripple,
                ),
        ) {
            if (compactHeight) {
                // Compact（4×1 / 2×1）：顶行（品牌 + 操作区）+ 弹性 Spacer + 底行（主金额 + 明细），
                // 底行强制 Bottom 对齐，保证左下主金额与右下明细锁定同一条底边线
                Column(modifier = GlanceModifier.fillMaxSize()) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BrandRow(
                            statusLabel = statusLabel,
                            statusColor = statusColor,
                            compact = true,
                            isNarrow = isNarrow,
                            showDot = showBrandDot,
                            showName = showBrandName,
                            modifier = GlanceModifier.defaultWeight(),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MaskButton(size = 22.dp, iconSize = 11.dp, isMasked = isMasked)
                            Spacer(modifier = GlanceModifier.width(4.dp))
                            RefreshButton(size = 22.dp, iconSize = 11.dp, isLoading = isLoading)
                        }
                    }

                    Spacer(modifier = GlanceModifier.defaultWeight())

                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Image(
                            provider = ImageProvider(balanceBitmap),
                            contentDescription = labelContext.getString(
                                R.string.hero_balance_cd,
                                symbol,
                                displayBalance,
                            ),
                            colorFilter = ColorFilter.tint(balanceInkColor),
                            modifier = GlanceModifier
                                .size(width = heroWidthDp, height = heroHeightDp)
                                .clickable(
                                    onClick = actionRunCallback<ToggleMaskAction>(),
                                    rippleOverride = R.drawable.transparent_ripple,
                                ),
                        )
                        Spacer(modifier = GlanceModifier.defaultWeight())
                        val compactLine = if (!isNarrow) {
                            AmountFormatter.formatCompactBreakdownLine(
                                grantedLabel = compactGrantedLabel,
                                grantedAmount = compactGranted,
                                toppedUpLabel = compactToppedUpLabel,
                                toppedUpAmount = compactToppedUp,
                                symbol = symbol,
                                isMasked = isMasked,
                            )
                        } else {
                            null
                        }
                        if (compactLine != null) {
                            Text(
                                text = compactLine,
                                style = TextStyle(
                                    color = ColorProvider(R.color.muted_ink),
                                    fontSize = compactBreakdownFontSize,
                                    textAlign = TextAlign.End,
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                }
            } else {
                HeaderBar(
                    statusLabel = statusLabel,
                    statusColor = statusColor,
                    isNarrow = isNarrow,
                    timeText = timeText,
                    timeColor = timeColor,
                    isMasked = isMasked,
                    isLoading = isLoading,
                    showBrandDot = showBrandDot,
                    showBrandName = showBrandName,
                    timeInline = isWideSplit,
                )

                Spacer(modifier = GlanceModifier.height(if (isNarrow) 4.dp else 6.dp))

                if (isVeryTall) {
                    // Expanded（4×3 及以上）：Hero 居中 + 明细托盘；不再有底部重复时间戳与通栏分割线
                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .fillMaxWidth()
                            // 光学居中：Glance 的 defaultWeight() 无 float 重载，无法写 0.75f : 1.25f，
                            // 改为给 Hero 容器加底部内边距 —— 内容在缩减后的区域内居中，等效于整体上移
                            .padding(bottom = heroBiasDp),
                        contentAlignment = Alignment.Center,
                    ) {
                        HeroBlock(
                            availableLabel = availableLabel,
                            labelSizeSp = if (isNarrow) 10f else 11f,
                            labelSpacing = if (isNarrow) 4.dp else 6.dp,
                            balanceBitmap = balanceBitmap,
                            symbol = symbol,
                            balance = displayBalance,
                            balanceInkColor = balanceInkColor,
                            heroWidthDp = heroWidthDp,
                            heroHeightDp = heroHeightDp,
                            trailingText = if (isNarrow) timeText else null,
                            trailingColor = if (isNarrow) timeColor else null,
                        )
                    }

                    if (hasBreakdown) {
                        if (isNarrow) {
                            BreakdownTrayColumn(
                                symbol = symbol,
                                grantedLabel = grantedLabel,
                                displayGranted = trayGranted,
                                toppedUpLabel = toppedUpLabel,
                                displayToppedUp = trayToppedUp,
                                labelSizeSp = 9f + trayBoost * 0.1f,
                                amountSizeSp = 13.5f + trayBoost * 0.25f,
                                maxWidthPx = trayFullWidthPx,
                                horizontalPadding = 10.dp,
                                verticalPadding = trayVerticalPadding,
                            )
                        } else {
                            val twoColumnTrayMaxWidthPx =
                                (((widthBudgetDp.value - 39f).coerceAtLeast(60f) / 2f) * density).roundToInt()
                            BreakdownTrayRow(
                                symbol = symbol,
                                grantedLabel = grantedLabel,
                                displayGranted = trayGranted,
                                toppedUpLabel = toppedUpLabel,
                                displayToppedUp = trayToppedUp,
                                labelSizeSp = 10f + trayBoost * 0.1f,
                                amountSizeSp = 15f + trayBoost * 0.3f,
                                maxColumnWidthPx = twoColumnTrayMaxWidthPx,
                                horizontalPadding = 10.dp,
                                verticalPadding = trayVerticalPadding,
                                dividerHeight = trayDividerHeight,
                            )
                        }
                    }
                } else if (mediumSplit) {
                    // Medium 宽尺寸（3×2 / 4×2）：左右两列占满顶栏以下的全部高度。
                    // 此前 Row 是包裹高度 + 尾部 Spacer(defaultWeight)，内容整体沉底，
                    // 上半部留下大片空白；改为 Row 吃满剩余高度后，左列主余额垂直居中、
                    // 右列托盘纵向拉满，两块内容才真正平分这张卡片
                    Row(
                        modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                        verticalAlignment = Alignment.Vertical.CenterVertically,
                    ) {
                        Column(
                            modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                            verticalAlignment = Alignment.Vertical.CenterVertically,
                        ) {
                            HeroBlock(
                                availableLabel = availableLabel,
                                labelSizeSp = 10.5f,
                                labelSpacing = 6.dp,
                                balanceBitmap = balanceBitmap,
                                symbol = symbol,
                                balance = displayBalance,
                                balanceInkColor = balanceInkColor,
                                heroWidthDp = heroWidthDp,
                                heroHeightDp = heroHeightDp,
                            )
                        }
                        Spacer(modifier = GlanceModifier.width(splitGapDp))
                        if (isWideSplit) {
                            // 宽幅：两行「标签左 · 金额右」，卡片更宽更扁
                            BreakdownTrayRows(
                                symbol = symbol,
                                grantedLabel = grantedLabel,
                                displayGranted = trayGranted,
                                toppedUpLabel = toppedUpLabel,
                                displayToppedUp = trayToppedUp,
                                labelSizeSp = 9.5f,
                                amountSizeSp = 14f,
                                maxWidthPx = trayMaxWidthPx,
                                horizontalPadding = 10.dp,
                                verticalPadding = 6.dp,
                                rowGap = 6.dp,
                                stretchVertically = true,
                                modifier = GlanceModifier.width(trayReserveDp).fillMaxHeight(),
                            )
                        } else {
                            BreakdownTrayColumn(
                                symbol = symbol,
                                grantedLabel = grantedLabel,
                                displayGranted = trayGranted,
                                toppedUpLabel = toppedUpLabel,
                                displayToppedUp = trayToppedUp,
                                labelSizeSp = 9.5f,
                                amountSizeSp = 14f,
                                maxWidthPx = trayMaxWidthPx,
                                horizontalPadding = 10.dp,
                                verticalPadding = 8.dp,
                                stretchVertically = true,
                                modifier = GlanceModifier.width(trayReserveDp).fillMaxHeight(),
                            )
                        }
                    }
                } else {
                    // Medium 窄尺寸（2×2）：垂直堆叠
                    HeroBlock(
                        availableLabel = availableLabel,
                        labelSizeSp = 9.5f,
                        labelSpacing = 4.dp,
                        balanceBitmap = balanceBitmap,
                        symbol = symbol,
                        balance = displayBalance,
                        balanceInkColor = balanceInkColor,
                        heroWidthDp = heroWidthDp,
                        heroHeightDp = heroHeightDp,
                        trailingText = if (isNarrow) timeText else null,
                        trailingColor = if (isNarrow) timeColor else null,
                    )
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    if (hasBreakdown) {
                        val twoColumnMaxWidthPx =
                            (((widthBudgetDp.value - 39f).coerceAtLeast(60f) / 2f) * density).roundToInt()
                        BreakdownTrayRow(
                            symbol = symbol,
                            grantedLabel = grantedLabel,
                            displayGranted = trayGranted,
                            toppedUpLabel = toppedUpLabel,
                            displayToppedUp = trayToppedUp,
                            labelSizeSp = 9.5f,
                            amountSizeSp = 13.5f,
                            maxColumnWidthPx = twoColumnMaxWidthPx,
                            horizontalPadding = if (isNarrow) 8.dp else 10.dp,
                            verticalPadding = 6.dp,
                        )
                    }
                }
            }
        }
    }

    /**
     * 品牌槽位：● DEEPSEEK + 状态角标（低余额 / 停用 / 错误）
     */
    @Composable
    private fun BrandRow(
        statusLabel: String?,
        statusColor: ColorProvider,
        compact: Boolean,
        isNarrow: Boolean,
        showDot: Boolean,
        showName: Boolean,
        modifier: GlanceModifier = GlanceModifier,
    ) {
        val context = LocalContext.current
        // 圆点用绘制圆形而非 "● " 字形：字形自带字身与空格，约占 10dp；绘制圆点仅 5dp + 4dp 间距，
        // 是窄尺寸能放回圆点的前提，观感也与应用内预览卡（6dp 实心圆）一致
        val dotDp = if (compact) 5.dp else 6.dp
        val dotGapDp = if (compact) 4.dp else 5.dp
        val nameFontSize = lockedSp(context, if (compact) 9f else if (isNarrow) 10f else 11f)
        val badgeFontSize = lockedSp(context, if (compact) 8f else 9f)
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showDot) {
                Box(
                    modifier = GlanceModifier
                        .size(dotDp)
                        .background(statusColor)
                        .cornerRadius(dotDp / 2),
                ) {}
                Spacer(modifier = GlanceModifier.width(dotGapDp))
            }
            if (showName) {
                Text(
                    text = "DEEPSEEK",
                    style = TextStyle(
                        color = ColorProvider(R.color.secondary_ink),
                        fontSize = nameFontSize,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }
            if (statusLabel != null) {
                Spacer(modifier = GlanceModifier.width(5.dp))
                Box(
                    modifier = GlanceModifier
                        .background(ColorProvider(R.color.status_warning_soft))
                        .cornerRadius(10.dp)
                        .padding(
                            horizontal = if (isNarrow) 4.dp else 5.dp,
                            vertical = if (compact) 1.dp else 1.5.dp,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = statusLabel,
                        style = TextStyle(
                            color = statusColor,
                            fontSize = badgeFontSize,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }

    /**
     * 顶栏槽位：左侧品牌，右侧统一收拢「时间 + 隐私切换 + 手动刷新」，
     * 让所有尺寸的操作热区保持在同一方位。
     */
    @Composable
    private fun HeaderBar(
        statusLabel: String?,
        statusColor: ColorProvider,
        isNarrow: Boolean,
        timeText: String,
        timeColor: ColorProvider,
        isMasked: Boolean,
        isLoading: Boolean,
        showBrandDot: Boolean,
        showBrandName: Boolean,
        timeInline: Boolean,
    ) {
        val buttonSize = if (isNarrow) 21.dp else 23.dp
        val buttonIconSize = if (isNarrow) 11.dp else 12.dp
        val timeFontSize = lockedSp(LocalContext.current, 10f)
        // 宽幅把时间戳并入品牌行（• DEEPSEEK · 21:25）：它表达的是「数据何时更新」，
        // 与刷新按钮同属顶栏右端时反而离主金额最远；出现状态角标时退回右侧，避免品牌行拥挤
        val inlineTime = timeInline && statusLabel == null
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 品牌列可压缩：宽度不足时让品牌截断，而不是把右侧操作区挤出卡片
            BrandRow(
                statusLabel = statusLabel,
                statusColor = statusColor,
                compact = false,
                isNarrow = isNarrow,
                showDot = showBrandDot,
                showName = showBrandName,
                modifier = if (inlineTime) GlanceModifier else GlanceModifier.defaultWeight(),
            )
            if (inlineTime) {
                Spacer(modifier = GlanceModifier.width(5.dp))
                Text(
                    text = "· $timeText",
                    style = TextStyle(
                        color = timeColor,
                        fontSize = timeFontSize,
                    ),
                    maxLines = 1,
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                // 窄宽度（2×2 / 2×3）顶栏放不下时间，移至 Hero 标签行右侧显示
                if (!isNarrow && !inlineTime) {
                    Text(
                        text = timeText,
                        style = TextStyle(
                            color = timeColor,
                            fontSize = timeFontSize,
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.padding(end = 6.dp),
                    )
                }
                MaskButton(size = buttonSize, iconSize = buttonIconSize, isMasked = isMasked)
                Spacer(modifier = GlanceModifier.width(4.dp))
                RefreshButton(size = buttonSize, iconSize = buttonIconSize, isLoading = isLoading)
            }
        }
    }

    /**
     * Hero 槽位：统一阅读顺序为「可用余额（标签在上）→ 主金额（在下）」；
     * compact 尺寸省略标签（卡片语境已足够明确）。整块可点击切换隐私脱敏。
     */
    @Composable
    private fun HeroBlock(
        availableLabel: String?,
        labelSizeSp: Float,
        labelSpacing: Dp,
        balanceBitmap: Bitmap,
        symbol: String,
        balance: String,
        balanceInkColor: ColorProvider,
        heroWidthDp: Dp,
        heroHeightDp: Dp,
        trailingText: String? = null,
        trailingColor: ColorProvider? = null,
    ) {
        val context = LocalContext.current
        val labelContext = LocalLabelContext.current ?: context
        val trailingFontSize = lockedSp(context, 9f)
        Column(
            modifier = GlanceModifier.clickable(
                onClick = actionRunCallback<ToggleMaskAction>(),
                rippleOverride = R.drawable.transparent_ripple,
            ),
        ) {
            if (availableLabel != null || trailingText != null) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (availableLabel != null) {
                        Text(
                            text = availableLabel,
                            style = TextStyle(
                                color = ColorProvider(R.color.secondary_ink),
                                fontSize = clampedSp(context, labelSizeSp),
                                fontWeight = FontWeight.Medium,
                            ),
                            maxLines = 1,
                        )
                    }
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    if (trailingText != null) {
                        Text(
                            text = trailingText,
                            style = TextStyle(
                                color = trailingColor ?: ColorProvider(R.color.muted_ink),
                                fontSize = trailingFontSize,
                            ),
                            maxLines = 1,
                        )
                    }
                }
                Spacer(modifier = GlanceModifier.height(labelSpacing))
            }
            Image(
                provider = ImageProvider(balanceBitmap),
                contentDescription = labelContext.getString(R.string.hero_balance_cd, symbol, balance),
                colorFilter = ColorFilter.tint(balanceInkColor),
                modifier = GlanceModifier.size(width = heroWidthDp, height = heroHeightDp),
            )
        }
    }

    /**
     * 明细槽位（横向双列）：用于宽度充裕的 Expanded 与 Medium 窄尺寸
     */
    @Composable
    private fun BreakdownTrayRow(
        symbol: String,
        grantedLabel: String,
        displayGranted: String?,
        toppedUpLabel: String,
        displayToppedUp: String?,
        labelSizeSp: Float,
        amountSizeSp: Float,
        maxColumnWidthPx: Int,
        horizontalPadding: Dp = 10.dp,
        verticalPadding: Dp = 7.dp,
        dividerHeight: Dp = 24.dp,
    ) {
        val context = LocalContext.current
        val showGranted = !displayGranted.isNullOrBlank()
        val showToppedUp = !displayToppedUp.isNullOrBlank()
        if (!showGranted && !showToppedUp) return

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(ImageProvider(R.drawable.widget_tray_bg))
                .cornerRadius(8.dp)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showGranted) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = grantedLabel,
                        style = TextStyle(
                            color = ColorProvider(R.color.secondary_ink),
                            fontSize = clampedSp(context, labelSizeSp),
                        ),
                        maxLines = 1,
                    )
                    Spacer(modifier = GlanceModifier.height(2.dp))
                    BreakdownAmountImage(
                        symbol = symbol,
                        amount = displayGranted,
                        label = grantedLabel,
                        sizeSp = amountSizeSp,
                        maxWidthPx = maxColumnWidthPx,
                    )
                }
            }
            if (showGranted && showToppedUp) {
                Spacer(modifier = GlanceModifier.width(8.dp))
                Box(
                    modifier = GlanceModifier
                        .width(1.dp)
                        .height(dividerHeight)
                        .background(ColorProvider(R.color.widget_tray_divider)),
                ) {}
                Spacer(modifier = GlanceModifier.width(10.dp))
            }
            if (showToppedUp) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = toppedUpLabel,
                        style = TextStyle(
                            color = ColorProvider(R.color.secondary_ink),
                            fontSize = clampedSp(context, labelSizeSp),
                        ),
                        maxLines = 1,
                    )
                    Spacer(modifier = GlanceModifier.height(2.dp))
                    BreakdownAmountImage(
                        symbol = symbol,
                        amount = displayToppedUp,
                        label = toppedUpLabel,
                        sizeSp = amountSizeSp,
                        maxWidthPx = maxColumnWidthPx,
                    )
                }
            }
        }
    }

    /**
     * 明细槽位（纵向堆叠）：用于 Medium 宽尺寸的右列与 Expanded 窄尺寸
     */
    @Composable
    private fun BreakdownTrayColumn(
        symbol: String,
        grantedLabel: String,
        displayGranted: String?,
        toppedUpLabel: String,
        displayToppedUp: String?,
        labelSizeSp: Float,
        amountSizeSp: Float,
        maxWidthPx: Int,
        horizontalPadding: Dp = 10.dp,
        verticalPadding: Dp = 8.dp,
        // 托盘被拉到整列高度时，用上下弹性空白把内容垂直居中；包裹高度场景下为 0
        stretchVertically: Boolean = false,
        modifier: GlanceModifier = GlanceModifier,
    ) {
        val context = LocalContext.current
        val showGranted = !displayGranted.isNullOrBlank()
        val showToppedUp = !displayToppedUp.isNullOrBlank()
        if (!showGranted && !showToppedUp) return

        Column(
            modifier = modifier
                .background(ImageProvider(R.drawable.widget_tray_bg))
                .cornerRadius(8.dp)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        ) {
            if (stretchVertically) {
                Spacer(modifier = GlanceModifier.defaultWeight())
            }
            if (showGranted) {
                Text(
                    text = grantedLabel,
                    style = TextStyle(
                        color = ColorProvider(R.color.secondary_ink),
                        fontSize = clampedSp(context, labelSizeSp),
                    ),
                    maxLines = 1,
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                BreakdownAmountImage(
                    symbol = symbol,
                    amount = displayGranted,
                    label = grantedLabel,
                    sizeSp = amountSizeSp,
                    maxWidthPx = maxWidthPx,
                )
                if (showToppedUp) {
                    // 撑满高度时把固定间距换成弹性间距，让富余空间主要分给「行与行之间」，
                    // 而不是全部堆在灰块上下两端（否则两行会挤在中央）
                    if (stretchVertically) {
                        Spacer(modifier = GlanceModifier.defaultWeight())
                    } else {
                        Spacer(modifier = GlanceModifier.height(8.dp))
                    }
                    // 与横向托盘的竖分割线同一套设计语言（widget_tray_divider）
                    Box(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(ColorProvider(R.color.widget_tray_divider)),
                    ) {}
                    if (stretchVertically) {
                        Spacer(modifier = GlanceModifier.defaultWeight())
                    } else {
                        Spacer(modifier = GlanceModifier.height(8.dp))
                    }
                }
            }
            if (showToppedUp) {
                Text(
                    text = toppedUpLabel,
                    style = TextStyle(
                        color = ColorProvider(R.color.secondary_ink),
                        fontSize = clampedSp(context, labelSizeSp),
                    ),
                    maxLines = 1,
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                BreakdownAmountImage(
                    symbol = symbol,
                    amount = displayToppedUp,
                    label = toppedUpLabel,
                    sizeSp = amountSizeSp,
                    maxWidthPx = maxWidthPx,
                )
            }
            if (stretchVertically) {
                Spacer(modifier = GlanceModifier.defaultWeight())
            }
        }
    }

    @Composable
    private fun BreakdownTrayRows(
        symbol: String,
        grantedLabel: String,
        displayGranted: String?,
        toppedUpLabel: String,
        displayToppedUp: String?,
        labelSizeSp: Float,
        amountSizeSp: Float,
        maxWidthPx: Int,
        horizontalPadding: Dp = 10.dp,
        verticalPadding: Dp = 6.dp,
        rowGap: Dp = 6.dp,
        // 托盘被拉到整列高度时，用上下弹性空白把两行内容垂直居中；
        // 包裹高度场景下这两段空白为 0，不影响其他尺寸
        stretchVertically: Boolean = false,
        modifier: GlanceModifier = GlanceModifier,
    ) {
        val context = LocalContext.current
        val showGranted = !displayGranted.isNullOrBlank()
        val showToppedUp = !displayToppedUp.isNullOrBlank()
        if (!showGranted && !showToppedUp) return

        // 宽幅托盘：标签贴左、金额贴右，行高更矮，整体压扁拉宽
        Column(
            modifier = modifier
                .background(ImageProvider(R.drawable.widget_tray_bg))
                .cornerRadius(8.dp)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        ) {
            if (stretchVertically) {
                Spacer(modifier = GlanceModifier.defaultWeight())
            }
            if (showGranted) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = grantedLabel,
                        style = TextStyle(
                            color = ColorProvider(R.color.secondary_ink),
                            fontSize = clampedSp(context, labelSizeSp),
                        ),
                        maxLines = 1,
                    )
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    BreakdownAmountImage(
                        symbol = symbol,
                        amount = displayGranted,
                        label = grantedLabel,
                        sizeSp = amountSizeSp,
                        maxWidthPx = maxWidthPx,
                    )
                }
            }
            if (showGranted && showToppedUp) {
                if (stretchVertically) {
                    // 两份弹性间距 = 行间 2 份、上下各 1 份，富余高度落在两行之间
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    Spacer(modifier = GlanceModifier.defaultWeight())
                } else {
                    Spacer(modifier = GlanceModifier.height(rowGap))
                }
            }
            if (showToppedUp) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = toppedUpLabel,
                        style = TextStyle(
                            color = ColorProvider(R.color.secondary_ink),
                            fontSize = clampedSp(context, labelSizeSp),
                        ),
                        maxLines = 1,
                    )
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    BreakdownAmountImage(
                        symbol = symbol,
                        amount = displayToppedUp,
                        label = toppedUpLabel,
                        sizeSp = amountSizeSp,
                        maxWidthPx = maxWidthPx,
                    )
                }
            }
            if (stretchVertically) {
                Spacer(modifier = GlanceModifier.defaultWeight())
            }
        }
    }

    @Composable
    private fun BreakdownAmountImage(
        symbol: String,
        amount: String,
        label: String,
        sizeSp: Float,
        maxWidthPx: Int,
    ) {
        val context = LocalContext.current
        val labelContext = LocalLabelContext.current ?: context
        val density = context.resources.displayMetrics.density
        val bitmap = BalanceTypographyRenderer.renderAdaptiveSmallAmountBitmap(
            context = context,
            currencySymbol = symbol,
            amountStr = amount,
            sizeSp = sizeSp,
            maxWidthPx = maxWidthPx,
        )
        val widthDp = max(1f, bitmap.width / density).dp
        val heightDp = max(1f, bitmap.height / density).dp
        Image(
            provider = ImageProvider(bitmap),
            contentDescription = labelContext.getString(
                R.string.widget_cd_breakdown,
                label,
                symbol,
                amount,
            ),
            colorFilter = ColorFilter.tint(ColorProvider(R.color.primary_ink)),
            modifier = GlanceModifier.size(width = widthDp, height = heightDp),
        )
    }

    @Composable
    private fun MaskButton(
        size: Dp = 26.dp,
        iconSize: Dp = 13.dp,
        isMasked: Boolean,
    ) {
        val labelContext = LocalLabelContext.current ?: LocalContext.current
        Box(
            modifier = GlanceModifier
                .size(size)
                .cornerRadius(size / 2)
                .background(ColorProvider(R.color.widget_button_bg))
                .clickable(
                    onClick = actionRunCallback<ToggleMaskAction>(),
                    rippleOverride = R.drawable.transparent_ripple,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(if (isMasked) R.drawable.ic_eye_closed else R.drawable.ic_eye_open),
                contentDescription = labelContext.getString(
                    if (isMasked) R.string.widget_cd_reveal else R.string.widget_cd_mask
                ),
                colorFilter = ColorFilter.tint(ColorProvider(R.color.muted_ink)),
                modifier = GlanceModifier.size(iconSize),
            )
        }
    }

    @Composable
    private fun RefreshButton(
        size: Dp = 26.dp,
        iconSize: Dp = 13.dp,
        isLoading: Boolean,
    ) {
        val labelContext = LocalLabelContext.current ?: LocalContext.current
        Box(
            modifier = GlanceModifier
                .size(size)
                .cornerRadius(size / 2)
                .background(ColorProvider(R.color.widget_button_bg))
                .clickable(
                    onClick = actionRunCallback<RefreshBalanceAction>(),
                    rippleOverride = R.drawable.transparent_ripple,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isLoading) {
                // 加载中：Glance 内置不确定态进度圈。动画由 launcher 端原生 ProgressBar 播放，
                // 无需逐帧 update 小组件；样式为系统转圈，RemoteViews 无法让品牌图标自转
                CircularProgressIndicator(
                    modifier = GlanceModifier.size(iconSize),
                    color = ColorProvider(R.color.accent_deepseek),
                )
            } else {
                Image(
                    provider = ImageProvider(R.drawable.ic_refresh_minimal),
                    contentDescription = labelContext.getString(R.string.widget_cd_refresh),
                    colorFilter = ColorFilter.tint(ColorProvider(R.color.accent_deepseek)),
                    modifier = GlanceModifier.size(iconSize),
                )
            }
        }
    }
}
