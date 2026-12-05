package com.example.deepseekwidget.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.deepseekwidget.BuildConfig
import com.example.deepseekwidget.R
import com.example.deepseekwidget.data.AppLanguage
import com.example.deepseekwidget.data.SecureKeyStore
import com.example.deepseekwidget.data.ThemeMode
import com.example.deepseekwidget.data.UpdateCheckState
import com.example.deepseekwidget.data.WidgetLabelMode
import com.example.deepseekwidget.ui.MainUiState
import com.example.deepseekwidget.ui.components.LinenCollapsingTopBar
import com.example.deepseekwidget.ui.components.LinenExpandableRow
import com.example.deepseekwidget.ui.components.LinenFormCaption
import com.example.deepseekwidget.ui.components.LinenGroupedCard
import com.example.deepseekwidget.ui.components.LinenInsetDivider
import com.example.deepseekwidget.ui.components.LinenListRow
import com.example.deepseekwidget.ui.components.LinenPill
import com.example.deepseekwidget.ui.components.LinenPillTone
import com.example.deepseekwidget.ui.components.LinenSegmentedPillRow
import com.example.deepseekwidget.ui.components.LinenStaggeredItem
import com.example.deepseekwidget.ui.components.LinenSwitchRow
import com.example.deepseekwidget.ui.components.linenEdgeArrivalHaptics
import com.example.deepseekwidget.ui.haptics.LocalLinenHaptics
import com.example.deepseekwidget.ui.theme.LinenCobaltRadius
import com.example.deepseekwidget.ui.theme.LinenCobaltSpacing
import com.example.deepseekwidget.ui.theme.LinenCobaltTypography
import com.example.deepseekwidget.ui.theme.LinenUiFont
import com.example.deepseekwidget.ui.theme.LocalLinenColors
import com.example.deepseekwidget.ui.theme.appStr

@Composable
fun SettingsScreen(
    uiState: MainUiState,
    updateState: UpdateCheckState,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAppLanguageChange: (AppLanguage) -> Unit,
    onWidgetLabelModeChange: (WidgetLabelMode) -> Unit,
    onHapticFeedbackChange: (Boolean) -> Unit,
    onThresholdSelected: (Float) -> Unit,
    onCustomThresholdChanged: (String) -> Unit,
    onLowBalanceNotificationChange: (Boolean) -> Unit,
    onIntervalSelected: (Long) -> Unit,
    onPrivacyModeChange: (Boolean) -> Unit,
    onRemoveKeyRequest: () -> Unit,
    onCheckUpdate: () -> Unit,
    onShowUpdateDialog: () -> Unit,
    onAutoCheckUpdateChange: (Boolean) -> Unit,
    onOpenGitHub: () -> Unit,
    onShowAboutDialog: () -> Unit,
    scrollState: ScrollState = rememberScrollState(),
    suppressTopTitle: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = LocalLinenColors.current
    val haptics = LocalLinenHaptics.current
    val currencySymbol = uiState.balanceData?.currencySymbol ?: "¥"
    var expandedKey by rememberSaveable { mutableStateOf<String?>(null) }

    fun toggle(key: String) {
        expandedKey = if (expandedKey == key) null else key
    }

    BackHandler(enabled = expandedKey != null) {
        expandedKey = null
    }

    val themeLabel = when (uiState.themeMode) {
        ThemeMode.SYSTEM -> appStr(R.string.theme_system)
        ThemeMode.LIGHT -> appStr(R.string.theme_light)
        ThemeMode.DARK -> appStr(R.string.theme_dark)
    }

    val appLanguageLabel = when (uiState.appLanguage) {
        AppLanguage.SYSTEM -> appStr(R.string.language_system)
        AppLanguage.ZH -> "中文"
        AppLanguage.EN -> "English"
    }

    val widgetLabelModeText = when (uiState.widgetLabelMode) {
        WidgetLabelMode.FOLLOW_APP -> appStr(R.string.widget_labels_follow)
        WidgetLabelMode.ZH -> "中文"
        WidgetLabelMode.EN -> "English"
    }

    val formattedThreshold = if (uiState.lowBalanceThreshold % 1f == 0f) {
        uiState.lowBalanceThreshold.toInt().toString()
    } else {
        uiState.lowBalanceThreshold.toString()
    }

    val manualIntervalLabel = appStr(R.string.interval_manual)
    val intervalLabel = when (uiState.syncIntervalMinutes) {
        SecureKeyStore.SYNC_INTERVAL_MANUAL -> manualIntervalLabel
        15L -> "15m"
        30L -> "30m"
        60L -> "1h"
        120L -> "2h"
        else -> "${uiState.syncIntervalMinutes}m"
    }

    Box(
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .linenEdgeArrivalHaptics(scrollState)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .padding(horizontal = LinenCobaltSpacing.margin)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(top = 69.dp, bottom = 120.dp),
            ) {
                // 1. 显示（外观 + 应用语言 + 小组件标签 + 触感反馈）
            LinenFormCaption(text = appStr(R.string.settings_section_display))
            LinenGroupedCard {
                LinenExpandableRow(
                    icon = Icons.Outlined.Palette,
                    label = appStr(R.string.theme_title),
                    trailingText = themeLabel,
                    expanded = expandedKey == "theme",
                    onToggle = { toggle("theme") },
                ) {
                    val themeModes = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)
                    val themeOptions = listOf(
                        appStr(R.string.theme_system),
                        appStr(R.string.theme_light),
                        appStr(R.string.theme_dark),
                    )
                    LinenStaggeredItem(visible = expandedKey == "theme", index = 0) {
                        LinenSegmentedPillRow(
                            options = themeOptions,
                            selectedIndex = themeModes.indexOf(uiState.themeMode).coerceAtLeast(0),
                            onSelect = { idx -> onThemeModeChange(themeModes[idx]) },
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }

                LinenInsetDivider()

                LinenExpandableRow(
                    icon = Icons.Outlined.Language,
                    label = appStr(R.string.language_title),
                    trailingText = appLanguageLabel,
                    expanded = expandedKey == "language",
                    onToggle = { toggle("language") },
                ) {
                    val languages = listOf(AppLanguage.SYSTEM, AppLanguage.ZH, AppLanguage.EN)
                    val languageOptions = listOf(
                        appStr(R.string.language_system),
                        "中文",
                        "English",
                    )
                    LinenStaggeredItem(visible = expandedKey == "language", index = 0) {
                        LinenSegmentedPillRow(
                            options = languageOptions,
                            selectedIndex = languages.indexOf(uiState.appLanguage).coerceAtLeast(0),
                            onSelect = { idx -> onAppLanguageChange(languages[idx]) },
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }

                LinenInsetDivider()

                LinenExpandableRow(
                    icon = Icons.Outlined.Translate,
                    label = appStr(R.string.widget_labels_title),
                    trailingText = widgetLabelModeText,
                    expanded = expandedKey == "labels",
                    onToggle = { toggle("labels") },
                ) {
                    val labelModes = listOf(WidgetLabelMode.FOLLOW_APP, WidgetLabelMode.ZH, WidgetLabelMode.EN)
                    val labelOptions = listOf(
                        appStr(R.string.widget_labels_follow),
                        "中文",
                        "English",
                    )
                    LinenStaggeredItem(visible = expandedKey == "labels", index = 0) {
                        LinenSegmentedPillRow(
                            options = labelOptions,
                            selectedIndex = labelModes.indexOf(uiState.widgetLabelMode).coerceAtLeast(0),
                            onSelect = { idx -> onWidgetLabelModeChange(labelModes[idx]) },
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }

                LinenInsetDivider()

                LinenSwitchRow(
                    icon = Icons.Outlined.Vibration,
                    label = appStr(R.string.haptic_feedback_title),
                    checked = uiState.isHapticFeedbackEnabled,
                    onCheckedChange = onHapticFeedbackChange,
                    hapticOnToggle = false,
                )
            }

            Spacer(Modifier.height(LinenCobaltSpacing.formGroupGap))

            // 2. 监控（低余额警戒线 + 同步周期 + 通知 + 脱敏）
            LinenFormCaption(text = appStr(R.string.settings_section_monitoring))
            LinenGroupedCard {
                LinenExpandableRow(
                    leadingIcon = { ThresholdLineGlyph(tint = colors.secondary) },
                    label = appStr(R.string.threshold_title),
                    trailingPillText = "$currencySymbol$formattedThreshold",
                    trailingMono = true,
                    expanded = expandedKey == "threshold",
                    onToggle = { toggle("threshold") },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                    ) {
                        val thresholdValues = listOf(2.0f, 5.0f, 10.0f, 20.0f, 50.0f)
                        LinenStaggeredItem(visible = expandedKey == "threshold", index = 0) {
                            LinenSegmentedPillRow(
                                options = thresholdValues.map { "$currencySymbol${it.toInt()}" },
                                selectedIndex = thresholdValues.indexOfFirst { it == uiState.lowBalanceThreshold },
                                onSelect = { idx -> onThresholdSelected(thresholdValues[idx]) },
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        LinenStaggeredItem(visible = expandedKey == "threshold", index = 1) {
                            WellAmountField(
                                value = uiState.customThresholdInput,
                                currencySymbol = currencySymbol,
                                onValueChange = onCustomThresholdChanged,
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = appStr(R.string.threshold_desc),
                            color = colors.tertiary,
                            style = LinenCobaltTypography.rowSub.copy(fontSize = 12.sp),
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                    }
                }

                LinenInsetDivider()

                LinenExpandableRow(
                    icon = Icons.Outlined.Schedule,
                    label = appStr(R.string.interval_title),
                    trailingText = intervalLabel,
                    trailingMono = SecureKeyStore.isAutoSyncEnabled(uiState.syncIntervalMinutes),
                    expanded = expandedKey == "interval",
                    onToggle = { toggle("interval") },
                ) {
                    val intervalMinutes = listOf(
                        SecureKeyStore.SYNC_INTERVAL_MANUAL,
                        15L,
                        30L,
                        60L,
                        120L,
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        LinenStaggeredItem(visible = expandedKey == "interval", index = 0) {
                            LinenSegmentedPillRow(
                                options = listOf(manualIntervalLabel, "15m", "30m", "1h", "2h"),
                                selectedIndex = intervalMinutes.indexOf(uiState.syncIntervalMinutes),
                                onSelect = { idx -> onIntervalSelected(intervalMinutes[idx]) },
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = if (SecureKeyStore.isAutoSyncEnabled(uiState.syncIntervalMinutes)) {
                                appStr(R.string.interval_auto_desc, intervalLabel)
                            } else {
                                appStr(R.string.interval_manual_desc)
                            },
                            color = colors.tertiary,
                            style = LinenCobaltTypography.rowSub.copy(fontSize = 12.sp),
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                    }
                }

                LinenInsetDivider()

                LinenSwitchRow(
                    icon = Icons.Outlined.Notifications,
                    label = appStr(R.string.low_balance_notify_title),
                    checked = uiState.isLowBalanceNotificationEnabled,
                    onCheckedChange = onLowBalanceNotificationChange,
                )

                LinenInsetDivider()

                LinenSwitchRow(
                    icon = Icons.Outlined.VisibilityOff,
                    label = appStr(R.string.privacy_mode_title),
                    checked = uiState.isPrivacyModeEnabled,
                    onCheckedChange = onPrivacyModeChange,
                )
            }

            // 3. 凭据（仅已配置时显示，收敛为克制的白卡红字风格）
            if (uiState.isConfigured) {
                Spacer(Modifier.height(LinenCobaltSpacing.formGroupGap))
                LinenFormCaption(text = appStr(R.string.settings_section_credentials))
                LinenGroupedCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .clickable(role = Role.Button) {
                                // 裸 clickable 不走 LinenListRow 的统一触感，需显式补一次
                                haptics.tick()
                                onRemoveKeyRequest()
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(LinenCobaltSpacing.iconSlot),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = colors.danger,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(LinenCobaltSpacing.iconTextGap))
                        Text(
                            text = appStr(R.string.key_remove),
                            color = colors.danger,
                            style = LinenCobaltTypography.rowLabel.copy(fontWeight = FontWeight.Medium),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Spacer(Modifier.height(LinenCobaltSpacing.formGroupGap))

            // 4. 关于
            LinenFormCaption(text = appStr(R.string.settings_section_about))
            LinenGroupedCard {
                VersionUpdateRow(
                    updateState = updateState,
                    onCheckUpdate = onCheckUpdate,
                    onShowUpdateDialog = onShowUpdateDialog,
                )
                LinenInsetDivider()
                LinenSwitchRow(
                    icon = Icons.Outlined.CloudDownload,
                    label = appStr(R.string.auto_check_update_title),
                    checked = uiState.autoCheckUpdateEnabled,
                    onCheckedChange = onAutoCheckUpdateChange,
                )
                LinenInsetDivider()
                LinenListRow(
                    icon = Icons.Outlined.Code,
                    label = appStr(R.string.github_repo_title),
                    trailingText = "FloppyPuff",
                    isExternalLink = true,
                    onClick = onOpenGitHub,
                )
                LinenInsetDivider()
                LinenListRow(
                    icon = Icons.Outlined.VerifiedUser,
                    label = appStr(R.string.about_disclaimer_title),
                    showChevron = true,
                    onClick = onShowAboutDialog,
                )
            }
        }
        }

        LinenCollapsingTopBar(
            title = appStr(R.string.settings_title),
            scrollState = scrollState,
            suppressTitle = suppressTopTitle,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
private fun WellAmountField(
    value: String,
    currencySymbol: String,
    onValueChange: (String) -> Unit,
) {
    val colors = LocalLinenColors.current
    var isFocused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) colors.cobalt else colors.hairline,
        animationSpec = tween(durationMillis = 160),
        label = "thresholdFieldBorder",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(LinenCobaltRadius.FieldShape)
            .background(if (colors.isDark) colors.well else colors.card)
            .border(
                width = if (isFocused) 1.2.dp else 1.dp,
                color = borderColor,
                shape = LinenCobaltRadius.FieldShape,
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = currencySymbol,
            color = colors.cobalt,
            fontFamily = LinenUiFont,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) {
                Text(
                    text = appStr(R.string.threshold_input_hint),
                    color = colors.tertiary,
                    fontFamily = LinenUiFont,
                    fontSize = 15.sp,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = LinenCobaltTypography.countPill.copy(
                    color = colors.ink,
                    fontSize = 15.5.sp,
                ),
                cursorBrush = SolidColor(colors.cobalt),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused },
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = appStr(R.string.threshold_custom_tag),
            color = if (isFocused) colors.cobalt else colors.tertiary,
            style = LinenCobaltTypography.rowSub.copy(fontSize = 12.5.sp),
        )
    }
}

@Composable
private fun ThresholdLineGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(20.dp)) {
        val w = size.width
        val h = size.height

        val strokePx = 1.75.dp.toPx()
        val baseStroke = strokePx * 0.9f

        // 水平低余额警戒基线
        drawLine(
            color = tint.copy(alpha = 0.45f),
            start = Offset(w * 0.14f, h * 0.80f),
            end = Offset(w * 0.86f, h * 0.80f),
            strokeWidth = baseStroke,
            cap = StrokeCap.Round,
        )

        // 均衡线宽的跌破折线与箭头（直接线段绘制，零 Path 分配）
        val p0 = Offset(w * 0.16f, h * 0.28f)
        val p1 = Offset(w * 0.44f, h * 0.56f)
        val p2 = Offset(w * 0.58f, h * 0.42f)
        val p3 = Offset(w * 0.82f, h * 0.66f)
        drawLine(color = tint, start = p0, end = p1, strokeWidth = strokePx, cap = StrokeCap.Round)
        drawLine(color = tint, start = p1, end = p2, strokeWidth = strokePx, cap = StrokeCap.Round)
        drawLine(color = tint, start = p2, end = p3, strokeWidth = strokePx, cap = StrokeCap.Round)
        drawLine(color = tint, start = Offset(w * 0.65f, h * 0.66f), end = p3, strokeWidth = strokePx, cap = StrokeCap.Round)
        drawLine(color = tint, start = p3, end = Offset(w * 0.82f, h * 0.49f), strokeWidth = strokePx, cap = StrokeCap.Round)
    }
}

@Composable
private fun VersionUpdateRow(
    updateState: UpdateCheckState,
    onCheckUpdate: () -> Unit,
    onShowUpdateDialog: () -> Unit,
) {
    val colors = LocalLinenColors.current
    val haptics = LocalLinenHaptics.current
    val subtitle = when (updateState) {
        is UpdateCheckState.UpToDate -> appStr(R.string.version_up_to_date, BuildConfig.VERSION_NAME)
        is UpdateCheckState.Error -> appStr(R.string.version_check_failed, BuildConfig.VERSION_NAME)
        else -> "v${BuildConfig.VERSION_NAME}"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(LinenCobaltSpacing.iconSlot),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = colors.secondary,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(LinenCobaltSpacing.iconTextGap))
        Column(
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) {},
        ) {
            Text(
                text = appStr(R.string.version_row_title),
                color = colors.ink,
                style = LinenCobaltTypography.rowLabel,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = colors.secondary,
                style = LinenCobaltTypography.rowSub,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(12.dp))
        when (updateState) {
            is UpdateCheckState.Checking -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 1.6.dp,
                        color = colors.cobalt,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = appStr(R.string.version_checking),
                        color = colors.tertiary,
                        style = LinenCobaltTypography.rowSub,
                    )
                }
            }
            is UpdateCheckState.HasUpdate -> {
                LinenPill(
                    text = appStr(R.string.version_new_badge, updateState.updateInfo.latestVersion),
                    tone = LinenPillTone.COBALT,
                    onClick = onShowUpdateDialog,
                )
            }
            is UpdateCheckState.UpToDate, is UpdateCheckState.Error, UpdateCheckState.Idle -> {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.cobaltSoft)
                        .clickable(role = Role.Button) {
                            // 「检查更新」是裸 clickable，不走 LinenListRow 的统一触感，
                            // 需在此显式补一次轻触感
                            haptics.tick()
                            onCheckUpdate()
                        }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = appStr(R.string.action_check_update),
                        color = colors.cobalt,
                        style = LinenCobaltTypography.action.copy(fontSize = 13.sp),
                    )
                }
            }
        }
    }
}
