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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarData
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalClipboardManager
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
import com.example.deepseekwidget.ui.components.LinenFloatingTabBar
import com.example.deepseekwidget.ui.components.RemoveKeyDialog
import com.example.deepseekwidget.ui.components.UpdateDialog
import com.example.deepseekwidget.ui.components.rememberFrostedGlassBlurStyle
import com.example.deepseekwidget.ui.haptics.LocalLinenHaptics
import com.example.deepseekwidget.ui.haptics.rememberLinenHapticController
import com.example.deepseekwidget.ui.screens.BalanceScreen
import com.example.deepseekwidget.ui.screens.SettingsScreen
import com.example.deepseekwidget.ui.theme.DeepSeekTheme
import com.example.deepseekwidget.ui.theme.LinenCobaltRadius
import com.example.deepseekwidget.ui.theme.LinenCobaltTypography
import com.example.deepseekwidget.ui.theme.LinenMotion
import com.example.deepseekwidget.ui.theme.LinenUiFont
import com.example.deepseekwidget.ui.theme.LocalLinenColors
import com.example.deepseekwidget.ui.theme.rememberReducedMotion
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private const val DEEPSEEK_USAGE_URL = "https://platform.deepseek.com/usage"
private const val DEEPSEEK_API_KEYS_URL = "https://platform.deepseek.com/api_keys"
private const val DEEPSEEK_TOP_UP_URL = "https://platform.deepseek.com/top_up"
private const val GITHUB_REPO_URL = "https://github.com/FloppyPuff/DeepSeek-Balance-Widget-Android"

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
}

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    val colors = LocalLinenColors.current
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val clipboardManager = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val hazeState = rememberHazeState()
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
            snackbarHostState.showSnackbar(it)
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

    val shouldShrinkBackdrop = showRemoveDialog || showUpdateDialog
    val backdropScale by animateFloatAsState(
        targetValue = if (shouldShrinkBackdrop && !reducedMotion) 0.96f else 1f,
        animationSpec = tween(
            durationMillis = when {
                reducedMotion -> 0
                shouldShrinkBackdrop -> LinenMotion.DIALOG_OPEN_MS
                else -> LinenMotion.DIALOG_CLOSE_MS
            },
            easing = LinenMotion.EmphasizedEasing,
        ),
        label = "dialogBackdropScale",
    )
    var cachedUpdateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    if (updateState is UpdateCheckState.HasUpdate) {
        cachedUpdateInfo = (updateState as UpdateCheckState.HasUpdate).updateInfo
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        CompositionLocalProvider(LocalLinenHaptics provides haptics) {
        val backdropCornerDp = ((1f - backdropScale) / 0.04f * 24f).coerceIn(0f, 24f).dp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = backdropScale
                    scaleY = backdropScale
                    if (backdropCornerDp.value > 0.1f) {
                        shape = RoundedCornerShape(backdropCornerDp)
                        clip = true
                    }
                }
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
            val suppressTopTitle = toastVisible
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = hazeState),
            ) { tabIndex ->
            if (tabIndex == 0) {
                BalanceScreen(
                    uiState = uiState,
                    scrollState = balanceScrollState,
                    suppressTopTitle = suppressTopTitle,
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
                        clipboardManager.getText()?.text?.let {
                            keyDraft = it.trim()
                            localErrorText = null
                        }
                    },
                    onSubmitKey = ::submitKey,
                    onOpenUsage = { openExternalUrl(context, DEEPSEEK_USAGE_URL) },
                    onOpenApiKeys = { openExternalUrl(context, DEEPSEEK_API_KEYS_URL) },
                    onOpenTopUp = { openExternalUrl(context, DEEPSEEK_TOP_UP_URL) },
                )
            } else {
                SettingsScreen(
                    uiState = uiState,
                    updateState = updateState,
                    scrollState = settingsScrollState,
                    suppressTopTitle = suppressTopTitle,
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
            hazeState = hazeState,
            swipePositionProvider = {
                (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
            },
            isSwipeActive = pagerState.isScrollInProgress && pillTriggeredTab == -1,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        // 顶部居中轻量磨砂玻璃提示微胶囊（避开底部导航胶囊与展开面板）
        val toastBlurStyle = rememberFrostedGlassBlurStyle(
            blurRadius = 16.dp,
            lightTintAlpha = 0.92f,
            darkTintAlpha = 0.92f,
            fallbackAlpha = 0.97f,
            backgroundBase = if (colors.isDark) colors.floatingBar else Color.White,
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.size(0.dp),
        ) { }

        val displaySnackbar = lastSnackbarData
        if (displaySnackbar != null) {
            AnimatedVisibility(
                visible = toastVisible,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding(),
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
                        ) { -with(density) { 10.dp.roundToPx() } }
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
                        ) { -with(density) { 8.dp.roundToPx() } }
                },
            ) {
                val toastInk = if (colors.isDark) Color(0xFFF8FAFC) else Color(0xFF1E293B)
                val toastBorder = if (colors.isDark) Color.White.copy(alpha = 0.14f) else Color(0x14000000)
                val badgeColor = when {
                    lastSnackbarIsError -> colors.danger
                    else -> Color(0xFF10B981)
                }
                val toastShadow = if (!colors.isDark) {
                    listOf(
                        Shadow(
                            radius = 12.dp,
                            color = Color(0xFF0F1115),
                            offset = DpOffset(0.dp, 4.dp),
                            alpha = 0.10f,
                        ),
                        Shadow(
                            radius = 3.dp,
                            color = Color(0xFF0F1115),
                            offset = DpOffset(0.dp, 1.dp),
                            alpha = 0.045f,
                        ),
                    ).fold<Shadow, Modifier>(Modifier) { acc, spec ->
                        acc.dropShadow(shape = CircleShape, shadow = spec)
                    }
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
                            .clip(CircleShape)
                            .hazeBlur(
                                input = HazeInput.Sources(hazeState),
                                style = toastBlurStyle,
                            )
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
