package com.example.deepseekwidget.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.deepseekwidget.BuildConfig
import com.example.deepseekwidget.R
import com.example.deepseekwidget.data.LocaleHelper
import com.example.deepseekwidget.data.UpdateCheckState
import com.example.deepseekwidget.data.UpdateInfo
import com.example.deepseekwidget.ui.components.AboutDisclaimerDialog
import com.example.deepseekwidget.ui.components.ConfettiBurstOverlay
import com.example.deepseekwidget.ui.components.LinenFloatingTabBar
import com.example.deepseekwidget.ui.components.RemoveKeyDialog
import com.example.deepseekwidget.ui.components.UpdateDialog
import com.example.deepseekwidget.ui.haptics.LocalLinenHaptics
import com.example.deepseekwidget.ui.haptics.rememberLinenHapticController
import com.example.deepseekwidget.ui.screens.BalanceScreen
import com.example.deepseekwidget.ui.screens.SettingsScreen
import com.example.deepseekwidget.ui.theme.DeepSeekTheme
import com.example.deepseekwidget.ui.theme.LinenCobaltTypography
import com.example.deepseekwidget.ui.theme.LinenMotion
import com.example.deepseekwidget.ui.theme.LinenUiFont
import com.example.deepseekwidget.ui.theme.LocalLinenColors
import com.example.deepseekwidget.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val DEEPSEEK_USAGE_URL = "https://platform.deepseek.com/usage"
private const val DEEPSEEK_API_KEYS_URL = "https://platform.deepseek.com/api_keys"
private const val DEEPSEEK_TOP_UP_URL = "https://platform.deepseek.com/top_up"
private const val GITHUB_REPO_URL = "https://github.com/FloppyPuff/DeepSeek-Balance-Widget-Android"

// 成功提示胶囊展示时长：信息简短，读完即走；错误提示保留 Material 默认 4s
private const val SUCCESS_TOAST_MS = 1_900L

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LocaleHelper.syncFromPlatformLocale(this)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            DeepSeekTheme(
                themeMode = uiState.themeMode,
                appLanguage = uiState.appLanguage,
            ) {
                MainScreen(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // 桌面刚添加过小组件时，回到应用即播放一次庆祝动效（标记由 WidgetReceiver 置位）
        viewModel.consumePendingWidgetCelebration()
    }
}

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    val colors = LocalLinenColors.current
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val clipboard = LocalClipboard.current
    val snackbarHostState = remember { SnackbarHostState() }
    val reducedMotion = rememberReducedMotion()
    val haptics = rememberLinenHapticController(enabled = uiState.isHapticFeedbackEnabled)
    val currentHaptics by rememberUpdatedState(haptics)
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val balanceScrollState = rememberScrollState()
    val settingsScrollState = rememberScrollState()
    var snackbarIsError by remember { mutableStateOf(false) }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    var pillTriggeredTab by remember { mutableIntStateOf(-1) }
    var lastObservedPage by remember { mutableIntStateOf(pagerState.currentPage) }
    // 每次刷新成功自增一次，驱动彩带叠加层重播
    var celebrationTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page ->
                if (page != lastObservedPage) {
                    if (page == 1) keyboard?.hide()
                    if (pillTriggeredTab == page) {
                        pillTriggeredTab = -1
                    } else {
                        currentHaptics.tick()
                    }
                    lastObservedPage = page
                }
            }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling ->
                if (!scrolling) {
                    pillTriggeredTab = -1
                }
            }
    }
    var showRemoveDialog by rememberSaveable { mutableStateOf(false) }
    var showUpdateDialog by rememberSaveable { mutableStateOf(false) }
    var showAboutDialog by rememberSaveable { mutableStateOf(false) }
    var editingKey by rememberSaveable { mutableStateOf(false) }
    var keyVisible by rememberSaveable { mutableStateOf(false) }
    var keyDraft by remember { mutableStateOf("") }
    var localErrorText by remember { mutableStateOf<String?>(null) }
    val keyFocusRequester = remember { FocusRequester() }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    fun checkAndRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(uiState.isConfigured) {
        if (uiState.isConfigured) {
            checkAndRequestNotificationPermission()
        }
    }

    LaunchedEffect(Unit) {
        if (uiState.autoCheckUpdateEnabled) {
            viewModel.checkForUpdates(BuildConfig.VERSION_NAME, isAuto = true)
        }
    }

    LaunchedEffect(updateState) {
        if (updateState is UpdateCheckState.HasUpdate) {
            showUpdateDialog = true
        }
    }

    LaunchedEffect(editingKey) {
        if (editingKey) {
            delay(150)
            runCatching { keyFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarIsError = false
            // 成功文案信息量小，1.9s 足够读完；超时取消 showSnackbar 会一并收起胶囊。
            // 错误提示仍走默认 4s，便于用户看清原因
            withTimeoutOrNull(SUCCESS_TOAST_MS) {
                snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Indefinite)
            }
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarIsError = true
            snackbarHostState.showSnackbar(it)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.hapticEvents.collect { type ->
            currentHaptics.perform(type)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.celebrationEvents.collect {
            celebrationTick++
        }
    }

    LaunchedEffect(showRemoveDialog, showUpdateDialog, showAboutDialog) {
        if (showRemoveDialog || showUpdateDialog || showAboutDialog) {
            snackbarHostState.currentSnackbarData?.dismiss()
        }
    }

    fun submitKey() {
        if (uiState.isLoading) return
        val trimmed = keyDraft.trim()
        val lCtx = LocaleHelper.localizedContext(context, uiState.appLanguage)
        when {
            trimmed.isEmpty() -> {
                haptics.reject()
                localErrorText = lCtx.getString(R.string.error_key_empty)
            }
            trimmed.length < 12 -> {
                haptics.reject()
                localErrorText = lCtx.getString(R.string.error_key_short)
            }
            else -> {
                localErrorText = null
                keyboard?.hide()
                viewModel.onApiKeyChanged(trimmed)
                viewModel.saveKeyAndSyncWidgets()
                editingKey = false
                keyDraft = ""
                keyVisible = false
                checkAndRequestNotificationPermission()
            }
        }
    }

    fun closeKeyEditor() {
        editingKey = false
        keyDraft = ""
        keyVisible = false
        localErrorText = null
        keyboard?.hide()
    }

    fun addWidgetToHome() {
        val lCtx = LocaleHelper.localizedContext(context, uiState.appLanguage)
        val pinned = viewModel.requestPinWidget(context)
        Toast.makeText(
            context,
            lCtx.getString(if (pinned) R.string.toast_widget_pin_prompt else R.string.toast_widget_pin_unavailable),
            Toast.LENGTH_SHORT,
        ).show()
    }

    BackHandler(enabled = pagerState.currentPage == 1 && !showRemoveDialog && !showUpdateDialog && !showAboutDialog) {
        keyboard?.hide()
        pillTriggeredTab = 0
        currentHaptics.tick()
        scope.launch {
            if (reducedMotion) {
                pagerState.scrollToPage(0)
            } else {
                pagerState.animateScrollToPage(
                    page = 0,
                    animationSpec = tween(
                        durationMillis = LinenMotion.TAB_CAPSULE_MS,
                        easing = LinenMotion.EmphasizedEasing,
                    ),
                )
            }
        }
    }

    var cachedUpdateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    if (updateState is UpdateCheckState.HasUpdate) {
        cachedUpdateInfo = (updateState as UpdateCheckState.HasUpdate).updateInfo
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(
            LocalLinenHaptics provides haptics,
            LocalOverscrollFactory provides null,
        ) {
        // 弹窗直接叠在当前页面上（仅弹窗自带遮罩），页面本身不再缩放后退，
        // 避免打开弹窗时露出四周黑边、产生「跳到新页面」的错觉
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.paper),
        ) {
            var lastSnackbarData by remember { mutableStateOf<SnackbarData?>(null) }
            var lastSnackbarIsError by remember { mutableStateOf(false) }
            val currentSnackbarData = snackbarHostState.currentSnackbarData
            if (currentSnackbarData != null) {
                lastSnackbarData = currentSnackbarData
                lastSnackbarIsError = snackbarIsError
            }
            val toastVisible = currentSnackbarData != null
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 0,
                modifier = Modifier.fillMaxSize(),
            ) { tabIndex ->
            if (tabIndex == 0) {
                BalanceScreen(
                    uiState = uiState,
                    scrollState = balanceScrollState,
                    editingKey = editingKey,
                    keyVisible = keyVisible,
                    keyDraft = keyDraft,
                    localErrorText = localErrorText,
                    keyFocusRequester = keyFocusRequester,
                    onSync = { viewModel.syncAllWidgets() },
                    onTogglePreviewSize = { viewModel.togglePreviewSize() },
                    onAddWidget = ::addWidgetToHome,
                    onToggleMask = { viewModel.setPrivacyModeEnabled(!uiState.isPrivacyModeEnabled) },
                    onKeyDraftChange = {
                        keyDraft = it
                        localErrorText = null
                    },
                    onToggleVisibility = { keyVisible = !keyVisible },
                    onToggleEditKey = {
                        if (editingKey) {
                            closeKeyEditor()
                        } else {
                            editingKey = true
                            keyDraft = ""
                            keyVisible = false
                            localErrorText = null
                        }
                    },
                    onCancelEdit = ::closeKeyEditor,
                    onPasteKey = {
                        // LocalClipboardManager 已弃用：改用挂起式 LocalClipboard。
                        // 读取失败（剪贴板为空/被系统拒绝）时静默忽略，不打断输入
                        scope.launch {
                            val entry = runCatching { clipboard.getClipEntry() }.getOrNull()
                            val pasted = entry?.clipData
                                ?.takeIf { it.itemCount > 0 }
                                ?.getItemAt(0)
                                ?.coerceToText(context)
                                ?.toString()
                            pasted?.takeIf { it.isNotBlank() }?.let {
                                keyDraft = it.trim()
                                localErrorText = null
                            }
                        }
                    },
                    onSubmitKey = ::submitKey,
                    onOpenUsage = { openExternalUrl(context, DEEPSEEK_USAGE_URL) },
                    onOpenApiKeys = { openExternalUrl(context, DEEPSEEK_API_KEYS_URL) },
                    onOpenTopUp = { openExternalUrl(context, DEEPSEEK_TOP_UP_URL) },
                    syncCompletions = viewModel.syncCompletions,
                )
            } else {
                SettingsScreen(
                    uiState = uiState,
                    updateState = updateState,
                    scrollState = settingsScrollState,
                    onThemeModeChange = { viewModel.setThemeMode(it) },
                    onAppLanguageChange = { viewModel.setAppLanguage(it) },
                    onWidgetLabelModeChange = { viewModel.setWidgetLabelMode(it) },
                    onHapticFeedbackChange = { viewModel.setHapticFeedbackEnabled(it) },
                    onThresholdSelected = { viewModel.setThreshold(it) },
                    onCustomThresholdChanged = { viewModel.onCustomThresholdInputChanged(it) },
                    onLowBalanceNotificationChange = {
                        viewModel.setLowBalanceNotificationEnabled(it)
                        if (it) checkAndRequestNotificationPermission()
                    },
                    onIntervalSelected = { viewModel.setInterval(it) },
                    onPrivacyModeChange = { viewModel.setPrivacyModeEnabled(it) },
                    onRemoveKeyRequest = { showRemoveDialog = true },
                    onCheckUpdate = { viewModel.checkForUpdates(BuildConfig.VERSION_NAME) },
                    onShowUpdateDialog = { showUpdateDialog = true },
                    onAutoCheckUpdateChange = { viewModel.setAutoCheckUpdateEnabled(it) },
                    onOpenGitHub = { openExternalUrl(context, GITHUB_REPO_URL) },
                    onShowAboutDialog = { showAboutDialog = true },
                )
            }
        }

        // 悬浮胶囊双 Tab 底栏（毛玻璃质感 + 滑动位置实时同步）
        LinenFloatingTabBar(
            selectedIndex = pagerState.targetPage,
            onSelect = { target ->
                keyboard?.hide()
                if (target != pagerState.currentPage || target != pagerState.targetPage) {
                    pillTriggeredTab = target
                    scope.launch {
                        if (reducedMotion) {
                            pagerState.scrollToPage(target)
                        } else {
                            pagerState.animateScrollToPage(
                                page = target,
                                animationSpec = tween(
                                    durationMillis = LinenMotion.TAB_CAPSULE_MS,
                                    easing = LinenMotion.EmphasizedEasing,
                                ),
                            )
                        }
                    }
                }
            },
            swipePositionProvider = {
                (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
            },
            isSwipeActive = pagerState.isScrollInProgress && pillTriggeredTab == -1,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        // 顶部居中高不透明度纯色提示微胶囊（避免外层常驻 hazeSource 抓取整页）
        val toastBg = (if (colors.isDark) colors.floatingBar else Color.White).copy(
            alpha = if (colors.isDark) 0.96f else 0.97f,
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.size(0.dp),
        ) { }

        val displaySnackbar = lastSnackbarData
        if (displaySnackbar != null) {
            AnimatedVisibility(
                visible = toastVisible,
                // 底部悬浮：避开顶栏大标题与下拉刷新指示器，落在内容 120dp 底部留白内
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 84.dp),
                enter = if (reducedMotion) {
                    fadeIn(tween(LinenMotion.REDUCED_MOTION_FADE_MS))
                } else {
                    fadeIn(tween(durationMillis = 190, easing = LinenMotion.EmphasizedEasing)) +
                        scaleIn(
                            initialScale = 0.92f,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                        ) +
                        slideInVertically(
                            animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
                        ) { with(density) { 10.dp.roundToPx() } }
                },
                exit = if (reducedMotion) {
                    fadeOut(tween(LinenMotion.REDUCED_MOTION_FADE_MS))
                } else {
                    fadeOut(tween(durationMillis = 160, easing = LinenMotion.EmphasizedEasing)) +
                        scaleOut(
                            targetScale = 0.95f,
                            animationSpec = tween(durationMillis = 160, easing = LinenMotion.EmphasizedEasing),
                        ) +
                        slideOutVertically(
                            animationSpec = tween(durationMillis = 160, easing = LinenMotion.EmphasizedEasing),
                        ) { with(density) { 8.dp.roundToPx() } }
                },
            ) {
                val toastInk = if (colors.isDark) Color(0xFFF8FAFC) else Color(0xFF1E293B)
                val toastBorder = if (colors.isDark) Color.White.copy(alpha = 0.14f) else Color(0x14000000)
                val badgeColor = when {
                    lastSnackbarIsError -> colors.danger
                    else -> Color(0xFF10B981)
                }
                val toastShadow = if (!colors.isDark) {
                    Modifier.dropShadow(
                        shape = CircleShape,
                        shadow = Shadow(
                            radius = 12.dp,
                            color = Color(0xFF0F1115),
                            offset = DpOffset(0.dp, 4.dp),
                            alpha = 0.10f,
                        ),
                    )
                } else {
                    Modifier.dropShadow(
                        shape = CircleShape,
                        shadow = Shadow(
                            radius = 12.dp,
                            color = Color.Black,
                            offset = DpOffset(0.dp, 4.dp),
                            alpha = 0.28f,
                        ),
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 310.dp)
                            .defaultMinSize(minHeight = 36.dp)
                            .then(toastShadow)
                            .background(toastBg, CircleShape)
                            .border(1.dp, toastBorder, CircleShape)
                            .padding(horizontal = 13.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .background(badgeColor, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (lastSnackbarIsError) Icons.Rounded.Close else Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = displaySnackbar.visuals.message,
                            color = toastInk,
                            style = LinenCobaltTypography.rowSub.copy(
                                fontFamily = LinenUiFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        }

        // 刷新成功彩带：全屏叠加层，位于内容与底栏之上、对话框之下
        ConfettiBurstOverlay(
            trigger = celebrationTick,
            modifier = Modifier.fillMaxSize(),
        )

        RemoveKeyDialog(
            visible = showRemoveDialog,
            onConfirm = {
                showRemoveDialog = false
                viewModel.clearKey()
            },
            onDismiss = { showRemoveDialog = false },
        )

        AboutDisclaimerDialog(
            visible = showAboutDialog,
            onDismiss = { showAboutDialog = false },
        )

        UpdateDialog(
            visible = showUpdateDialog && updateState is UpdateCheckState.HasUpdate,
            updateInfo = cachedUpdateInfo,
            onDismiss = { showUpdateDialog = false },
        )
        }
    }
}

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }.onFailure {
        val lCtx = LocaleHelper.localizedContext(context)
        Toast.makeText(context, lCtx.getString(R.string.toast_browser_unavailable), Toast.LENGTH_SHORT).show()
    }
}
