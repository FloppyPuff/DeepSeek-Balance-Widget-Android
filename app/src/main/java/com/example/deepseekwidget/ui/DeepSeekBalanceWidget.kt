package com.example.deepseekwidget.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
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
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.deepseekwidget.R
import com.example.deepseekwidget.data.BalanceCache
import com.example.deepseekwidget.data.LocaleHelper
import com.example.deepseekwidget.data.SecureKeyStore
import com.example.deepseekwidget.ui.model.BalanceStatusKind
import com.example.deepseekwidget.ui.model.BalanceVisualState
import com.example.deepseekwidget.ui.model.BalanceVisualStateResolver
import com.example.deepseekwidget.ui.render.BalanceTypographyRenderer
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * DeepSeek 余额监控桌面小组件（Jetpack Glance — Linen Cobalt 风格）
 *
 * 使用暖亚麻纸底 (#FBF4EC) / 深炭纸底 (#1A1815)、16dp 圆角、
 * 深炭墨数字与单色钴蓝交互元素（零红绿橙）。
 */
class DeepSeekBalanceWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val hasKey = SecureKeyStore.isConfigured(context)
        val localizedContext = LocaleHelper.localizedContext(context)

        provideContent {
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
                val isLoading = prefs[WidgetPrefsKeys.IS_LOADING] ?: false
                val hasError = prefs[WidgetPrefsKeys.HAS_ERROR] ?: cached.hasError
                val isAvailable = prefs[WidgetPrefsKeys.IS_AVAILABLE] ?: cached.data?.isAvailable ?: true
                val threshold = SecureKeyStore.getLowBalanceThreshold(context)
                val parsedBalance = rawBalance?.toDoubleOrNull() ?: cached.data?.totalBalanceNumber
                val defaultPrivacy = SecureKeyStore.isPrivacyModeEnabled(context)
                val isMasked = prefs[WidgetPrefsKeys.IS_MASKED] ?: defaultPrivacy
                val useEnglishLabels = SecureKeyStore.resolveWidgetUseEnglish(context)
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
                    useEnglishLabels = useEnglishLabels,
                )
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
        useEnglishLabels: Boolean,
    ) {
        val context = LocalContext.current
        val density = context.resources.displayMetrics.density

        val displayBalance = if (isMasked) "••••" else balance
        val displayGranted = if (isMasked) (if (granted != null) "••••" else null) else granted
        val displayToppedUp = if (isMasked) (if (toppedUp != null) "••••" else null) else toppedUp
        val availableLabel = if (useEnglishLabels) "Available" else "可用余额"
        val grantedLabel = if (useEnglishLabels) "Granted" else "赠送"
        val toppedUpLabel = if (useEnglishLabels) "Top-up" else "充值"
        val syncingLabel = if (useEnglishLabels) "Syncing…" else "同步中…"
        val updatedFooterLabel = if (useEnglishLabels) "Updated $updatedAt" else "更新于 $updatedAt"

        val compactHeight = size.height < 100.dp
        val isVeryTall = size.height >= 200.dp
        val isNarrow = size.width < 180.dp
        val isMediumWidth = size.width in 180.dp..249.dp
        val isWide = size.width >= 250.dp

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
            isVeryTall -> if (isNarrow) 40f else 50f
            else -> if (isNarrow) 36f else 44f
        }

        val widthBudgetDp = (size.width - horizontalPadding * 2).coerceAtLeast(60.dp)
        val heightBudgetDp = when {
            compactHeight -> (size.height - headerHeight - verticalPadding * 2 - 2.dp).coerceAtLeast(18.dp)
            isVeryTall -> (size.height * 0.30f).coerceAtLeast(44.dp)
            isNarrow -> (size.height - 66.dp - verticalPadding * 2).coerceIn(26.dp, 44.dp)
            else -> (size.height - 68.dp - verticalPadding * 2).coerceAtLeast(28.dp)
        }

        val maxWidthPx = (widthBudgetDp.value * density).roundToInt().coerceAtLeast(1)
        val maxHeightPx = (heightBudgetDp.value * density).roundToInt().coerceAtLeast(1)

        val balanceBitmap = BalanceTypographyRenderer.renderAdaptiveBalanceBitmap(
            context = context,
            currencySymbol = symbol,
            balanceStr = displayBalance,
            baseSizeSp = baseSizeSp,
            maxWidthPx = maxWidthPx,
            maxHeightPx = maxHeightPx,
        )

        val heroWidthDp = max(1f, balanceBitmap.width / density).dp
        val heroHeightDp = max(1f, balanceBitmap.height / density).dp

        val statusLabel = when (visualState.status) {
            BalanceStatusKind.ERROR -> "ERR"
            BalanceStatusKind.UNAVAILABLE -> if (useEnglishLabels) "OFF" else "停用"
            BalanceStatusKind.LOW_BALANCE -> "LOW"
            BalanceStatusKind.SAMPLE, BalanceStatusKind.NORMAL -> null
        }
        val statusColor = ColorProvider(
            if (visualState.isStatusDanger) R.color.status_warning else R.color.accent_deepseek
        )
        val balanceInkColor = ColorProvider(
            if (visualState.isHeroAmountDanger) R.color.status_warning else R.color.primary_ink
        )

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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "● ",
                        style = TextStyle(
                            color = statusColor,
                            fontSize = if (compactHeight) 8.sp else 10.sp,
                        ),
                    )
                    Text(
                        text = "DEEPSEEK",
                        style = TextStyle(
                            color = ColorProvider(R.color.secondary_ink),
                            fontSize = if (compactHeight) 9.sp else 11.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                    if (statusLabel != null) {
                        Spacer(modifier = GlanceModifier.width(5.dp))
                        Box(
                            modifier = GlanceModifier
                                .background(ColorProvider(R.color.status_warning_soft))
                                .cornerRadius(10.dp)
                                .padding(
                                    horizontal = if (isNarrow) 4.dp else 5.dp,
                                    vertical = if (compactHeight) 1.dp else 1.5.dp,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = statusLabel,
                                style = TextStyle(
                                    color = statusColor,
                                    fontSize = if (compactHeight) 8.sp else 9.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                    }
                    if (compactHeight) {
                        Spacer(modifier = GlanceModifier.width(6.dp))
                        Image(
                            provider = ImageProvider(if (isMasked) R.drawable.ic_eye_closed else R.drawable.ic_eye_open),
                            contentDescription = if (isMasked) "Reveal Balance" else "Mask Balance",
                            colorFilter = ColorFilter.tint(ColorProvider(R.color.muted_ink)),
                            modifier = GlanceModifier
                                .size(12.dp)
                                .clickable(
                                    onClick = actionRunCallback<ToggleMaskAction>(),
                                    rippleOverride = R.drawable.transparent_ripple,
                                ),
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.defaultWeight())

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (compactHeight && isWide && !displayGranted.isNullOrBlank() && !displayToppedUp.isNullOrBlank()) {
                        val maskSep = if (isMasked) " " else ""
                        Text(
                            text = "$grantedLabel $symbol$maskSep$displayGranted · $toppedUpLabel $symbol$maskSep$displayToppedUp",
                            style = TextStyle(
                                color = ColorProvider(R.color.muted_ink),
                                fontSize = 9.sp,
                            ),
                            modifier = GlanceModifier.padding(end = 6.dp),
                        )
                    } else if (isVeryTall) {
                        Text(
                            text = if (isLoading) syncingLabel else updatedAt,
                            style = TextStyle(
                                color = if (isLoading) ColorProvider(R.color.accent_deepseek) else ColorProvider(R.color.muted_ink),
                                fontSize = if (isNarrow) 9.sp else 10.sp,
                            ),
                            modifier = GlanceModifier.padding(end = 6.dp),
                        )
                    }

                    RefreshButton(
                        size = if (compactHeight) 22.dp else 23.dp,
                        iconSize = if (compactHeight) 11.dp else 12.dp,
                    )
                }
            }

            when {
                compactHeight -> {
                    Spacer(modifier = GlanceModifier.defaultWeight())

                    Image(
                        provider = ImageProvider(balanceBitmap),
                        contentDescription = "Balance $symbol$balance",
                        colorFilter = ColorFilter.tint(balanceInkColor),
                        modifier = GlanceModifier
                            .size(width = heroWidthDp, height = heroHeightDp)
                            .clickable(
                                onClick = actionRunCallback<ToggleMaskAction>(),
                                rippleOverride = R.drawable.transparent_ripple,
                            ),
                    )

                    Spacer(modifier = GlanceModifier.defaultWeight())
                }

                isVeryTall -> {
                    Spacer(modifier = GlanceModifier.defaultWeight())

                    Column(
                        modifier = GlanceModifier.clickable(
                            onClick = actionRunCallback<ToggleMaskAction>(),
                            rippleOverride = R.drawable.transparent_ripple,
                        ),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = availableLabel,
                                style = TextStyle(
                                    color = ColorProvider(R.color.secondary_ink),
                                    fontSize = if (isNarrow) 10.sp else 11.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                            )
                            Spacer(modifier = GlanceModifier.width(5.dp))
                            Image(
                                provider = ImageProvider(if (isMasked) R.drawable.ic_eye_closed else R.drawable.ic_eye_open),
                                contentDescription = if (isMasked) "Reveal Balance" else "Mask Balance",
                                colorFilter = ColorFilter.tint(ColorProvider(R.color.muted_ink)),
                                modifier = GlanceModifier.size(10.dp),
                            )
                        }
                        Spacer(modifier = GlanceModifier.height(if (isNarrow) 4.dp else 6.dp))

                        Image(
                            provider = ImageProvider(balanceBitmap),
                            contentDescription = "Balance $symbol$balance",
                            colorFilter = ColorFilter.tint(balanceInkColor),
                            modifier = GlanceModifier.size(width = heroWidthDp, height = heroHeightDp),
                        )
                    }

                    Spacer(modifier = GlanceModifier.defaultWeight())

                    Box(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(ColorProvider(R.color.hairline_border)),
                    ) {}

                    Spacer(modifier = GlanceModifier.height(if (isNarrow) 8.dp else 10.dp))

                    val twoColumnMaxWidthPx = (((widthBudgetDp.value - 8f) / 2f).coerceAtLeast(36f) * density).roundToInt()

                    if (isNarrow) {
                        Column(modifier = GlanceModifier.fillMaxWidth()) {
                            Text(
                                text = grantedLabel,
                                style = TextStyle(
                                    color = ColorProvider(R.color.secondary_ink),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                            )
                            Spacer(modifier = GlanceModifier.height(2.dp))
                            BreakdownAmountImage(
                                symbol = symbol,
                                amount = displayGranted ?: "--",
                                label = grantedLabel,
                                sizeSp = 13.5f,
                                maxWidthPx = maxWidthPx,
                            )
                            Spacer(modifier = GlanceModifier.height(8.dp))
                            Text(
                                text = toppedUpLabel,
                                style = TextStyle(
                                    color = ColorProvider(R.color.secondary_ink),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                            )
                            Spacer(modifier = GlanceModifier.height(2.dp))
                            BreakdownAmountImage(
                                symbol = symbol,
                                amount = displayToppedUp ?: "--",
                                label = toppedUpLabel,
                                sizeSp = 13.5f,
                                maxWidthPx = maxWidthPx,
                            )
                        }
                    } else {
                        val twoColumnTrayMaxWidthPx = (((widthBudgetDp.value - 39f).coerceAtLeast(60f) / 2f) * density).roundToInt()
                        BreakdownTrayRow(
                            symbol = symbol,
                            grantedLabel = grantedLabel,
                            displayGranted = displayGranted ?: "--",
                            toppedUpLabel = toppedUpLabel,
                            displayToppedUp = displayToppedUp ?: "--",
                            labelSizeSp = 10f,
                            amountSizeSp = 15f,
                            maxColumnWidthPx = twoColumnTrayMaxWidthPx,
                            horizontalPadding = 10.dp,
                            verticalPadding = 8.dp,
                        )
                    }

                    Spacer(modifier = GlanceModifier.defaultWeight())

                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isLoading) syncingLabel else updatedFooterLabel,
                            style = TextStyle(
                                color = if (isLoading) ColorProvider(R.color.accent_deepseek) else ColorProvider(R.color.muted_ink),
                                fontSize = 9.sp,
                            ),
                        )
                    }
                }

                else -> {
                    Spacer(modifier = GlanceModifier.height(if (isNarrow) 4.dp else 6.dp))

                    Column(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .clickable(
                                onClick = actionRunCallback<ToggleMaskAction>(),
                                rippleOverride = R.drawable.transparent_ripple,
                            ),
                    ) {
                        Image(
                            provider = ImageProvider(balanceBitmap),
                            contentDescription = "Balance $symbol$balance",
                            colorFilter = ColorFilter.tint(balanceInkColor),
                            modifier = GlanceModifier.size(width = heroWidthDp, height = heroHeightDp),
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .padding(top = 1.dp),
                        ) {
                            Text(
                                text = availableLabel,
                                style = TextStyle(
                                    color = ColorProvider(R.color.secondary_ink),
                                    fontSize = if (isNarrow) 9.5.sp else 10.5.sp,
                                    fontWeight = FontWeight.Normal,
                                ),
                            )
                            Spacer(modifier = GlanceModifier.width(4.dp))
                            Image(
                                provider = ImageProvider(if (isMasked) R.drawable.ic_eye_closed else R.drawable.ic_eye_open),
                                contentDescription = if (isMasked) "Reveal Balance" else "Mask Balance",
                                colorFilter = ColorFilter.tint(ColorProvider(R.color.muted_ink)),
                                modifier = GlanceModifier.size(10.dp),
                            )
                            Spacer(modifier = GlanceModifier.defaultWeight())
                            Text(
                                text = if (isLoading) syncingLabel else updatedAt,
                                style = TextStyle(
                                    color = if (isLoading) ColorProvider(R.color.accent_deepseek) else ColorProvider(R.color.muted_ink),
                                    fontSize = if (isNarrow) 9.sp else 9.5.sp,
                                ),
                            )
                        }
                    }

                    Spacer(modifier = GlanceModifier.defaultWeight())

                    if (!displayGranted.isNullOrBlank() || !displayToppedUp.isNullOrBlank()) {
                        val twoColumnMaxWidthPx = (((widthBudgetDp.value - 39f).coerceAtLeast(60f) / 2f) * density).roundToInt()
                        val smallSizeSp = if (isNarrow) 13.5f else 15f
                        BreakdownTrayRow(
                            symbol = symbol,
                            grantedLabel = grantedLabel,
                            displayGranted = displayGranted,
                            toppedUpLabel = toppedUpLabel,
                            displayToppedUp = displayToppedUp,
                            labelSizeSp = 9.5f,
                            amountSizeSp = smallSizeSp,
                            maxColumnWidthPx = twoColumnMaxWidthPx,
                            horizontalPadding = if (isNarrow) 8.dp else 10.dp,
                            verticalPadding = 6.dp,
                        )
                    }
                }
            }
        }
    }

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
    ) {
        val showGranted = !displayGranted.isNullOrBlank()
        val showToppedUp = !displayToppedUp.isNullOrBlank()
        if (!showGranted && !showToppedUp) return

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(ImageProvider(R.drawable.widget_tray_bg))
                .cornerRadius(12.dp)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showGranted) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = grantedLabel,
                        style = TextStyle(
                            color = ColorProvider(R.color.secondary_ink),
                            fontSize = labelSizeSp.sp,
                        ),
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
                        .height(24.dp)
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
                            fontSize = labelSizeSp.sp,
                        ),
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

    @Composable
    private fun BreakdownAmountImage(
        symbol: String,
        amount: String,
        label: String,
        sizeSp: Float,
        maxWidthPx: Int,
    ) {
        val context = LocalContext.current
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
            contentDescription = "$label $symbol$amount",
            colorFilter = ColorFilter.tint(ColorProvider(R.color.primary_ink)),
            modifier = GlanceModifier.size(width = widthDp, height = heightDp),
        )
    }

    @Composable
    private fun RefreshButton(
        size: Dp = 26.dp,
        iconSize: Dp = 13.dp,
    ) {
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
            Image(
                provider = ImageProvider(R.drawable.ic_refresh_minimal),
                contentDescription = "Refresh Balance",
                colorFilter = ColorFilter.tint(ColorProvider(R.color.accent_deepseek)),
                modifier = GlanceModifier.size(iconSize),
            )
        }
    }
}
