package com.example.deepseekwidget.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.deepseekwidget.BuildConfig
import com.example.deepseekwidget.R
import com.example.deepseekwidget.data.SecureKeyStore
import com.example.deepseekwidget.data.ThemeMode
import com.example.deepseekwidget.data.UpdateCheckState
import com.example.deepseekwidget.ui.MainUiState
import com.example.deepseekwidget.ui.components.LinenExpandableRow
import com.example.deepseekwidget.ui.components.LinenFormCaption
import com.example.deepseekwidget.ui.components.LinenGroupedCard
import com.example.deepseekwidget.ui.components.LinenInsetDivider
import com.example.deepseekwidget.ui.components.LinenListRow
import com.example.deepseekwidget.ui.components.LinenPill
import com.example.deepseekwidget.ui.components.LinenSegmentedPillRow
import com.example.deepseekwidget.ui.components.LinenStaggeredItem
import com.example.deepseekwidget.ui.components.LinenSwitchRow
import com.example.deepseekwidget.ui.theme.LinenCobaltRadius
import com.example.deepseekwidget.ui.theme.LinenCobaltSpacing
import com.example.deepseekwidget.ui.theme.LinenCobaltTypography
import com.example.deepseekwidget.ui.theme.LinenUiFont
import com.example.deepseekwidget.ui.theme.LocalLinenColors

@Composable
fun SettingsScreen(
    uiState: MainUiState,
    updateState: UpdateCheckState,
    onThemeModeChange: (ThemeMode) -> Unit,
    onUseEnglishLabelsChange: (Boolean) -> Unit,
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
    modifier: Modifier = Modifier,
) {
    val colors = LocalLinenColors.current
    val currencySymbol = uiState.balanceData?.currencySymbol ?: "¥"
    var expandedKey by rememberSaveable { mutableStateOf<String?>(null) }

    fun toggle(key: String) {
        expandedKey = if (expandedKey == key) null else key
    }

    BackHandler(enabled = expandedKey != null) {
        expandedKey = null
    }

    val themeLabel = when (uiState.themeMode) {
        ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
        ThemeMode.DARK -> stringResource(R.string.theme_dark)
    }

    val formattedThreshold = if (uiState.lowBalanceThreshold % 1f == 0f) {
        uiState.lowBalanceThreshold.toInt().toString()
    } else {
        uiState.lowBalanceThreshold.toString()
    }

    val manualIntervalLabel = stringResource(R.string.interval_manual)
    val intervalLabel = when (uiState.syncIntervalMinutes) {
        SecureKeyStore.SYNC_INTERVAL_MANUAL -> manualIntervalLabel
        15L -> "15m"
        30L -> "30m"
        60L -> "1h"
        120L -> "2h"
        else -> "${uiState.syncIntervalMinutes}m"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.paper)
            .imePadding()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(horizontal = LinenCobaltSpacing.margin)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 16.dp, bottom = 120.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                color = colors.ink,
                style = LinenCobaltTypography.largeTitle,
            )

            Spacer(Modifier.height(18.dp))

            // 1. 显示（外观 + 明细标签）
            LinenFormCaption(text = "显示")
            LinenGroupedCard {
                LinenExpandableRow(
                    icon = Icons.Outlined.Palette,
                    label = stringResource(R.string.theme_title),
                    trailingText = themeLabel,
                    expanded = expandedKey == "theme",
                    onToggle = { toggle("theme") },
                ) {
                    val themeModes = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)
                    val themeOptions = listOf(
                        stringResource(R.string.theme_system),
                        stringResource(R.string.theme_light),
                        stringResource(R.string.theme_dark),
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
                    icon = Icons.Outlined.Translate,
                    label = "小组件标签",
                    trailingText = if (uiState.useEnglishWidgetLabels) "English" else "中文",
                    expanded = expandedKey == "labels",
                    onToggle = { toggle("labels") },
                ) {
                    LinenStaggeredItem(visible = expandedKey == "labels", index = 0) {
                        LinenSegmentedPillRow(
                            options = listOf("中文", "English"),
                            selectedIndex = if (uiState.useEnglishWidgetLabels) 1 else 0,
                            onSelect = { idx -> onUseEnglishLabelsChange(idx == 1) },
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(LinenCobaltSpacing.formGroupGap))

            // 2. 监控（低余额警戒线 + 同步周期 + 通知 + 脱敏）
            LinenFormCaption(text = "监控")
            LinenGroupedCard {
                LinenExpandableRow(
                    icon = Icons.AutoMirrored.Outlined.TrendingDown,
                    label = stringResource(R.string.threshold_title),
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
                            text = "低于设定金额时，小组件指示灯变红并推送提醒",
                            color = colors.tertiary,
                            style = LinenCobaltTypography.rowSub.copy(fontSize = 12.sp),
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                    }
                }

                LinenInsetDivider()

                LinenExpandableRow(
                    icon = Icons.Outlined.Schedule,
                    label = stringResource(R.string.interval_title),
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
                                "约每 $intervalLabel 在系统联网空闲时静默同步"
                            } else {
                                "仅手动点击刷新，不消耗后台唤醒"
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
                    label = "低余额系统通知",
                    checked = uiState.isLowBalanceNotificationEnabled,
                    onCheckedChange = onLowBalanceNotificationChange,
                )

                LinenInsetDivider()

                LinenSwitchRow(
                    icon = Icons.Outlined.VisibilityOff,
                    label = "隐藏小组件金额",
                    checked = uiState.isPrivacyModeEnabled,
                    onCheckedChange = onPrivacyModeChange,
                )
            }

            // 3. 凭据（仅已配置时显示，收敛为克制的白卡红字风格）
            if (uiState.isConfigured) {
                Spacer(Modifier.height(LinenCobaltSpacing.formGroupGap))
                LinenFormCaption(text = "凭据")
                LinenGroupedCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .clickable(role = Role.Button, onClick = onRemoveKeyRequest)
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
                            text = stringResource(R.string.key_remove),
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
            LinenFormCaption(text = "关于")
            LinenGroupedCard {
                VersionUpdateRow(
                    updateState = updateState,
                    onCheckUpdate = onCheckUpdate,
                    onShowUpdateDialog = onShowUpdateDialog,
                )
                LinenInsetDivider()
                LinenSwitchRow(
                    icon = Icons.Outlined.SystemUpdate,
                    label = "自动检查更新",
                    checked = uiState.autoCheckUpdateEnabled,
                    onCheckedChange = onAutoCheckUpdateChange,
                )
                LinenInsetDivider()
                LinenListRow(
                    icon = Icons.Outlined.Code,
                    label = "GitHub 仓库",
                    trailingText = "FloppyPuff",
                    isExternalLink = true,
                    onClick = onOpenGitHub,
                )
                LinenInsetDivider()
                LinenListRow(
                    icon = Icons.Outlined.VerifiedUser,
                    label = "隐私与声明",
                    showChevron = true,
                    onClick = onShowAboutDialog,
                )
            }
        }
    }
}

@Composable
private fun WellAmountField(
    value: String,
    currencySymbol: String,
    onValueChange: (String) -> Unit,
) {
    val colors = LocalLinenColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(LinenCobaltRadius.FieldShape)
            .background(colors.well)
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
                    text = "自定义金额",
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
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun VersionUpdateRow(
    updateState: UpdateCheckState,
    onCheckUpdate: () -> Unit,
    onShowUpdateDialog: () -> Unit,
) {
    val colors = LocalLinenColors.current
    val subtitle = when (updateState) {
        is UpdateCheckState.UpToDate -> "v${BuildConfig.VERSION_NAME} · 已是最新"
        is UpdateCheckState.Error -> "v${BuildConfig.VERSION_NAME} · 检查失败"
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
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "版本",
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
                        text = "检查中…",
                        color = colors.tertiary,
                        style = LinenCobaltTypography.rowSub,
                    )
                }
            }
            is UpdateCheckState.HasUpdate -> {
                LinenPill(
                    text = "新版 v${updateState.updateInfo.latestVersion}",
                    urgent = true,
                    onClick = onShowUpdateDialog,
                )
            }
            is UpdateCheckState.UpToDate, is UpdateCheckState.Error, UpdateCheckState.Idle -> {
                Text(
                    text = "检查更新",
                    color = colors.cobalt,
                    style = LinenCobaltTypography.action,
                    modifier = Modifier
                        .clip(LinenCobaltRadius.FieldShape)
                        .clickable(role = Role.Button, onClick = onCheckUpdate)
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                )
            }
        }
    }
}
