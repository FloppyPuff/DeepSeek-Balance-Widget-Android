package com.example.deepseekwidget.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.InsertChartOutlined
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.deepseekwidget.R
import com.example.deepseekwidget.ui.MainUiState
import com.example.deepseekwidget.ui.components.KeyOutlineGlyph
import com.example.deepseekwidget.ui.components.LinenCollapsingTopBar
import com.example.deepseekwidget.ui.components.LinenExpandableRow
import com.example.deepseekwidget.ui.components.LinenFullDivider
import com.example.deepseekwidget.ui.components.LinenGroupedCard
import com.example.deepseekwidget.ui.components.LinenInsetDivider
import com.example.deepseekwidget.ui.components.LinenListRow
import com.example.deepseekwidget.ui.components.LinenPill
import com.example.deepseekwidget.ui.components.LinenRuledSectionHead
import com.example.deepseekwidget.ui.components.LinenStaggeredItem
import com.example.deepseekwidget.ui.components.LinenStatusBadge
import com.example.deepseekwidget.ui.components.LinenSyncPill
import com.example.deepseekwidget.ui.components.SyncPillOutcome
import com.example.deepseekwidget.ui.components.WidgetPreviewCard
import com.example.deepseekwidget.ui.components.linenEdgeArrivalHaptics
import com.example.deepseekwidget.ui.haptics.LocalLinenHaptics
import com.example.deepseekwidget.ui.theme.LinenCobaltRadius
import com.example.deepseekwidget.ui.theme.LinenCobaltSpacing
import com.example.deepseekwidget.ui.theme.LinenCobaltTypography
import com.example.deepseekwidget.ui.theme.LinenMonoFont
import com.example.deepseekwidget.ui.theme.LinenMotion
import com.example.deepseekwidget.ui.theme.LocalLinenColors
import com.example.deepseekwidget.ui.theme.appStr
import com.example.deepseekwidget.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BalanceScreen(
    uiState: MainUiState,
    editingKey: Boolean,
    keyVisible: Boolean,
    keyDraft: String,
    localErrorText: String?,
    keyFocusRequester: FocusRequester,
    onSync: () -> Unit,
    onTogglePreviewSize: () -> Unit,
    onAddWidget: () -> Unit,
    onToggleMask: () -> Unit,
    onKeyDraftChange: (String) -> Unit,
    onToggleVisibility: () -> Unit,
    onToggleEditKey: () -> Unit,
    onCancelEdit: () -> Unit,
    onPasteKey: () -> Unit,
    onSubmitKey: () -> Unit,
    onOpenUsage: () -> Unit,
    onOpenApiKeys: () -> Unit,
    onOpenTopUp: () -> Unit,
    syncCompletions: Flow<Boolean>,
    scrollState: ScrollState = rememberScrollState(),
    suppressTopTitle: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = LocalLinenColors.current
    val haptics = LocalLinenHaptics.current
    val reducedMotion = rememberReducedMotion()
    var platformExpanded by rememberSaveable { mutableStateOf(false) }
    val pullState = rememberPullToRefreshState()
    var wasPullThresholdReached by remember { mutableStateOf(false) }
    val pullThresholdReached by remember(pullState) {
        derivedStateOf { pullState.distanceFraction >= 1f }
    }

    // 顶部胶囊的结果阶段：同步结束后短暂显示对勾/叹号再收起
    var pillOutcome by remember { mutableStateOf<SyncPillOutcome?>(null) }
    var outcomeToken by remember { mutableIntStateOf(0) }
    LaunchedEffect(syncCompletions) {
        syncCompletions.collect { success ->
            pillOutcome = if (success) SyncPillOutcome.Success else SyncPillOutcome.Failure
            outcomeToken++
        }
    }
    LaunchedEffect(outcomeToken) {
        if (outcomeToken > 0) {
            delay(900L)
            pillOutcome = null
        }
    }

    LaunchedEffect(pullThresholdReached, uiState.isLoading, uiState.isConfigured) {
        if (uiState.isConfigured && !uiState.isLoading && pullThresholdReached && !wasPullThresholdReached) {
            haptics.click()
        }
        wasPullThresholdReached = pullThresholdReached
    }

    BackHandler(enabled = platformExpanded && !editingKey) {
        platformExpanded = false
    }
    BackHandler(enabled = editingKey) {
        onCancelEdit()
    }

    Box(
        modifier = modifier.fillMaxSize(),
    ) {
        PullToRefreshBox(
            isRefreshing = uiState.isLoading && uiState.isConfigured,
            onRefresh = { if (uiState.isConfigured) onSync() },
            state = pullState,
            indicator = {
                // 一体化形态变换胶囊：拉动（进度圆环）→ 刷新中（展开为「同步中…」）
                // → 完成（收束为对勾 / 叹号）→ 收起。取代默认 Material 圆形指示器
                LinenSyncPill(
                    pullState = pullState,
                    isRefreshing = uiState.isLoading && uiState.isConfigured,
                    outcome = pillOutcome,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 6.dp),
                )
            },
            modifier = Modifier.fillMaxSize(),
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
                    // 1. 余额概览区
                LinenRuledSectionHead(
                    title = appStr(R.string.balance_overview_title),
                    leadingBadge = {
                        LinenPill(
                            text = if (uiState.previewIs2x2) "2 × 2" else "2 × 1",
                            onClick = {
                                haptics.tick()
                                onTogglePreviewSize()
                            },
                        )
                    },
                    trailingContent = {
                        Row(
                            modifier = Modifier
                                .clip(LinenCobaltRadius.FieldShape)
                                .clickable(role = Role.Button, onClick = onAddWidget)
                                .padding(horizontal = 5.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = colors.cobalt,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = appStr(R.string.action_add_widget),
                                color = colors.cobalt,
                                style = LinenCobaltTypography.action.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                            )
                        }
                    },
                )

                WidgetPreviewCard(
                    isConfigured = uiState.isConfigured,
                    balanceData = uiState.balanceData,
                    isLoading = uiState.isLoading,
                    errorMessage = uiState.errorMessage,
                    is2x2 = uiState.previewIs2x2,
                    lowBalanceThreshold = uiState.lowBalanceThreshold,
                    onRefresh = onSync,
                    isMasked = uiState.isPrivacyModeEnabled,
                    useEnglishLabels = uiState.useEnglishWidgetLabels,
                    lastUpdatedAt = uiState.lastUpdatedAt,
                    onToggleMask = onToggleMask,
                )

                if (uiState.errorMessage != null && uiState.isConfigured) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(LinenCobaltRadius.FieldShape)
                            .background(colors.dangerSoft)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = uiState.errorMessage,
                            color = colors.danger,
                            style = LinenCobaltTypography.rowSub,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = appStr(R.string.action_retry),
                            color = colors.danger,
                            style = LinenCobaltTypography.action,
                            modifier = Modifier
                                .clip(LinenCobaltRadius.FieldShape)
                                .clickable(enabled = !uiState.isLoading, role = Role.Button, onClick = onSync)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                Spacer(Modifier.height(LinenCobaltSpacing.sectionGap))

                // 2. API 密钥区（渐进式披露：默认单行，点击展开输入）
                LinenRuledSectionHead(
                    title = appStr(R.string.key_section_title),
                    trailingContent = {
                        LinenStatusBadge(
                            text = appStr(
                                if (uiState.isConfigured) R.string.key_configured else R.string.key_not_configured,
                            ),
                            isSuccess = uiState.isConfigured,
                        )
                    },
                )

                LinenGroupedCard {
                    val chevronRotation by animateFloatAsState(
                        targetValue = if (editingKey) 180f else 0f,
                        animationSpec = tween(
                            durationMillis = if (reducedMotion) 0 else if (editingKey) LinenMotion.PANEL_EXPAND_MS else LinenMotion.PANEL_COLLAPSE_MS,
                            easing = LinenMotion.EmphasizedEasing,
                        ),
                        label = "keyChevron",
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 54.dp)
                            .clickable(role = Role.Button) {
                                haptics.tick()
                                onToggleEditKey()
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(LinenCobaltSpacing.iconSlot),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (uiState.isConfigured) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = colors.secondary,
                                    modifier = Modifier.size(20.dp),
                                )
                            } else {
                                KeyOutlineGlyph(
                                    tint = colors.secondary,
                                    size = 20.dp,
                                )
                            }
                        }
                        Spacer(Modifier.width(LinenCobaltSpacing.iconTextGap))
                        if (uiState.isConfigured) {
                            val rawMask = uiState.maskedKey ?: "••••••"
                            val styledMask = buildAnnotatedString {
                                val firstBullet = rawMask.indexOf('•')
                                val lastBullet = rawMask.lastIndexOf('•')
                                if (firstBullet in 0..lastBullet) {
                                    val prefix = rawMask.substring(0, firstBullet)
                                    val suffix = rawMask.substring(lastBullet + 1)
                                    withStyle(SpanStyle(color = colors.text)) {
                                        append(prefix)
                                    }
                                    withStyle(SpanStyle(color = colors.tertiary, letterSpacing = 1.sp)) {
                                        append("••••••")
                                    }
                                    withStyle(SpanStyle(color = colors.text)) {
                                        append(suffix)
                                    }
                                } else {
                                    withStyle(SpanStyle(color = colors.secondary)) {
                                        append(rawMask)
                                    }
                                }
                            }
                            Text(
                                text = styledMask,
                                style = LinenCobaltTypography.mono,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Text(
                                text = appStr(R.string.key_configure_title),
                                color = colors.ink,
                                style = LinenCobaltTypography.rowLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        if (uiState.isConfigured || editingKey) {
                            val pillBg = if (editingKey) colors.well else colors.cobaltSoft
                            val pillFg = if (editingKey) colors.secondary else colors.cobalt
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(pillBg)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = appStr(if (editingKey) R.string.key_collapse else R.string.key_change),
                                    color = pillFg,
                                    style = LinenCobaltTypography.action.copy(fontSize = 13.sp),
                                )
                            }
                        } else {
                            Text(
                                text = appStr(R.string.key_enter),
                                color = colors.cobalt,
                                style = LinenCobaltTypography.action,
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = colors.tertiary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(chevronRotation),
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = editingKey,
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
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(LinenCobaltSpacing.cardPadding),
                            ) {
                                LinenStaggeredItem(visible = editingKey, index = 0) {
                                    WellKeyField(
                                        value = keyDraft,
                                        onValueChange = onKeyDraftChange,
                                        enabled = !uiState.isLoading,
                                        visible = keyVisible,
                                        onToggleVisibility = onToggleVisibility,
                                        onPaste = onPasteKey,
                                        onSubmit = onSubmitKey,
                                        focusRequester = keyFocusRequester,
                                    )
                                }

                                if (localErrorText != null) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = localErrorText,
                                        color = colors.danger,
                                        style = LinenCobaltTypography.rowSub,
                                    )
                                }

                                Spacer(Modifier.height(14.dp))

                                LinenStaggeredItem(visible = editingKey, index = 1) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Button(
                                            onClick = onSubmitKey,
                                            enabled = keyDraft.isNotBlank() && !uiState.isLoading,
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.cobaltFill,
                                                contentColor = colors.onCobalt,
                                                disabledContainerColor = colors.cobaltRest,
                                                disabledContentColor = colors.onCobalt.copy(alpha = 0.7f),
                                            ),
                                            contentPadding = PaddingValues(horizontal = 20.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp),
                                        ) {
                                            if (uiState.isLoading) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(15.dp),
                                                    color = colors.onCobalt,
                                                    strokeWidth = 1.8.dp,
                                                )
                                                Spacer(Modifier.width(8.dp))
                                            }
                                            Text(
                                                text = appStr(
                                                    when {
                                                        uiState.isLoading -> R.string.key_saving
                                                        uiState.isConfigured -> R.string.key_save
                                                        else -> R.string.key_save_sync
                                                    },
                                                ),
                                                style = LinenCobaltTypography.action,
                                                maxLines = 1,
                                            )
                                        }

                                        TextButton(
                                            onClick = onCancelEdit,
                                            enabled = !uiState.isLoading,
                                        ) {
                                            Text(
                                                text = appStr(R.string.key_cancel),
                                                color = colors.secondary,
                                                style = LinenCobaltTypography.action.copy(fontWeight = FontWeight.Medium),
                                            )
                                        }
                                    }
                                }
                            }

                            LinenFullDivider()

                            LinenStaggeredItem(visible = editingKey, index = 2) {
                                LinenListRow(
                                    icon = Icons.AutoMirrored.Outlined.OpenInNew,
                                    label = appStr(R.string.api_key_create_row),
                                    isExternalLink = true,
                                    onClick = onOpenApiKeys,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                // 3. 开放平台快捷入口（渐进式披露：默认单行胶囊，按需展开 3 项直达）
                LinenGroupedCard {
                    LinenExpandableRow(
                        icon = Icons.Outlined.Explore,
                        label = appStr(R.string.action_open_deepseek_platform),
                        trailingPillText = appStr(R.string.platform_links_count),
                        expanded = platformExpanded,
                        onToggle = { platformExpanded = !platformExpanded },
                    ) {
                        LinenStaggeredItem(visible = platformExpanded, index = 0) {
                            LinenListRow(
                                icon = Icons.Outlined.InsertChartOutlined,
                                label = appStr(R.string.platform_usage_billing),
                                isExternalLink = true,
                                onClick = onOpenUsage,
                            )
                        }
                        LinenInsetDivider()
                        LinenStaggeredItem(visible = platformExpanded, index = 1) {
                            LinenListRow(
                                leadingIcon = {
                                    KeyOutlineGlyph(tint = colors.secondary, size = 20.dp)
                                },
                                label = "API Keys",
                                isExternalLink = true,
                                onClick = onOpenApiKeys,
                            )
                        }
                        LinenInsetDivider()
                        LinenStaggeredItem(visible = platformExpanded, index = 2) {
                            LinenListRow(
                                icon = Icons.Outlined.CreditCard,
                                label = appStr(R.string.platform_top_up),
                                isExternalLink = true,
                                onClick = onOpenTopUp,
                            )
                        }
                    }
                }
            }
        }
        }

        LinenCollapsingTopBar(
            title = appStr(R.string.tab_balance),
            scrollState = scrollState,
            suppressTitle = suppressTopTitle,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
private fun WellKeyField(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    visible: Boolean,
    onToggleVisibility: () -> Unit,
    onPaste: () -> Unit,
    onSubmit: () -> Unit,
    focusRequester: FocusRequester,
) {
    val colors = LocalLinenColors.current
    val keyFieldDescription = appStr(R.string.key_section_title)
    val eyeDescription = appStr(
        if (visible) R.string.action_hide_key else R.string.action_show_key,
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(LinenCobaltRadius.FieldShape)
            .background(colors.well)
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KeyOutlineGlyph(
            tint = colors.secondary,
            size = 19.dp,
        )
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) {
                Text(
                    text = appStr(R.string.key_placeholder),
                    color = colors.tertiary,
                    fontFamily = LinenMonoFont,
                    fontSize = 14.sp,
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = true,
                textStyle = LinenCobaltTypography.mono.copy(
                    color = colors.ink,
                    fontSize = 15.sp,
                ),
                cursorBrush = SolidColor(colors.cobalt),
                visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .semantics { contentDescription = keyFieldDescription },
            )
        }
        if (value.isEmpty()) {
            Text(
                text = appStr(R.string.action_paste),
                color = colors.cobalt,
                style = LinenCobaltTypography.action.copy(fontSize = 14.sp),
                modifier = Modifier
                    .clip(LinenCobaltRadius.FieldShape)
                    .clickable(enabled = enabled, role = Role.Button, onClick = onPaste)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            )
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .clickable(enabled = enabled, role = Role.Button, onClick = onToggleVisibility)
                .semantics { contentDescription = eyeDescription },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                contentDescription = null,
                tint = colors.secondary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
