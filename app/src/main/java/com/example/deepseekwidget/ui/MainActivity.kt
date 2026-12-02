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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.deepseekwidget.BuildConfig
import com.example.deepseekwidget.R
import com.example.deepseekwidget.data.UpdateCheckState
import com.example.deepseekwidget.data.UpdateInfo
import com.example.deepseekwidget.ui.components.AboutDisclaimerDialog
import com.example.deepseekwidget.ui.components.LinenFloatingTabBar
import com.example.deepseekwidget.ui.components.LinenTopStatusScrim
import com.example.deepseekwidget.ui.components.RemoveKeyDialog
import com.example.deepseekwidget.ui.components.UpdateDialog
import com.example.deepseekwidget.ui.screens.BalanceScreen
import com.example.deepseekwidget.ui.screens.SettingsScreen
import com.example.deepseekwidget.ui.theme.DeepSeekTheme
import com.example.deepseekwidget.ui.theme.LinenCobaltRadius
import com.example.deepseekwidget.ui.theme.LinenCobaltTypography
import com.example.deepseekwidget.ui.theme.LinenMotion
import com.example.deepseekwidget.ui.theme.LocalLinenColors
import com.example.deepseekwidget.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay

private const val DEEPSEEK_USAGE_URL = "https://platform.deepseek.com/usage"
private const val DEEPSEEK_API_KEYS_URL = "https://platform.deepseek.com/api_keys"
private const val DEEPSEEK_TOP_UP_URL = "https://platform.deepseek.com/top_up"
private const val GITHUB_REPO_URL = "https://github.com/FloppyPuff/DeepSeek-Balance-Widget-Android"

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            DeepSeekTheme(themeMode = uiState.themeMode) {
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
    val reducedMotion = rememberReducedMotion()
    val tabSlideOffsetPx = with(LocalDensity.current) { 24.dp.roundToPx() }
    var snackbarIsError by remember { mutableStateOf(false) }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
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

    LaunchedEffect(showRemoveDialog, showUpdateDialog, showAboutDialog) {
        if (showRemoveDialog || showUpdateDialog || showAboutDialog) {
            snackbarHostState.currentSnackbarData?.dismiss()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (uiState.isConfigured && !uiState.isLoading) {
                    viewModel.syncAllWidgets()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun submitKey() {
        if (uiState.isLoading) return
        val trimmed = keyDraft.trim()
        when {
            trimmed.isEmpty() -> localErrorText = "请输入有效的 DeepSeek API 密钥"
            trimmed.length < 12 -> localErrorText = "密钥长度过短 (少于 12 位)"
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
        val pinned = viewModel.requestPinWidget(context)
        Toast.makeText(
            context,
            if (pinned) R.string.toast_widget_pin_prompt else R.string.toast_widget_pin_unavailable,
            Toast.LENGTH_SHORT,
        ).show()
    }

    BackHandler(enabled = selectedTab == 1 && !showRemoveDialog && !showUpdateDialog && !showAboutDialog) {
        keyboard?.hide()
        selectedTab = 0
    }

    val hasOpenDialog = showRemoveDialog || showUpdateDialog || showAboutDialog
    val backdropScale by animateFloatAsState(
        targetValue = if (hasOpenDialog && !reducedMotion) 0.96f else 1f,
        animationSpec = tween(
            durationMillis = when {
                reducedMotion -> 0
                hasOpenDialog -> LinenMotion.DIALOG_OPEN_MS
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
            AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(tween(LinenMotion.REDUCED_MOTION_FADE_MS)) togetherWith
                        fadeOut(tween(LinenMotion.REDUCED_MOTION_FADE_MS))
                } else {
                    val forward = targetState > initialState
                    val enter = slideInHorizontally(
                        animationSpec = tween(
                            durationMillis = LinenMotion.TAB_CAPSULE_MS,
                            easing = LinenMotion.EmphasizedEasing,
                        ),
                    ) { if (forward) tabSlideOffsetPx else -tabSlideOffsetPx } + fadeIn(
                        animationSpec = tween(
                            durationMillis = 230,
                            delayMillis = 190,
                            easing = LinenMotion.EmphasizedEasing,
                        ),
                    )
                    val exit = slideOutHorizontally(
                        animationSpec = tween(
                            durationMillis = LinenMotion.TAB_CAPSULE_MS,
                            easing = LinenMotion.EmphasizedEasing,
                        ),
                    ) { if (forward) -tabSlideOffsetPx else tabSlideOffsetPx } + fadeOut(
                        animationSpec = tween(
                            durationMillis = 126,
                            easing = LinenMotion.EmphasizedEasing,
                        ),
                    )
                    (enter togetherWith exit).using(SizeTransform(clip = false))
                }
            },
            label = "mainTabContent",
        ) { tabIndex ->
            if (tabIndex == 0) {
                BalanceScreen(
                    uiState = uiState,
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
                    onThemeModeChange = { viewModel.setThemeMode(it) },
                    onUseEnglishLabelsChange = { viewModel.setUseEnglishWidgetLabels(it) },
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

        // 顶部状态栏渐隐遮罩（避免滚动内容在状态栏下沿硬裁切）
        LinenTopStatusScrim(
            modifier = Modifier.align(Alignment.TopCenter),
        )

        // 悬浮胶囊双 Tab 底栏
        LinenFloatingTabBar(
            selectedIndex = selectedTab,
            onSelect = {
                keyboard?.hide()
                selectedTab = it
            },
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        // 居中紧凑高对比 Toast 胶囊（位于悬浮底栏上方，深浅双色均有强反差区分）
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 78.dp),
        ) { data ->
            val containerBg = if (colors.isDark) Color(0xFFEEF1F6) else Color(0xFF181B22)
            val contentInk = if (colors.isDark) Color(0xFF0F1115) else Color(0xFFF5F7FA)
            val statusTint = when {
                snackbarIsError -> if (colors.isDark) Color(0xFFDC2626) else Color(0xFFF87171)
                else -> if (colors.isDark) Color(0xFF059669) else Color(0xFF34D399)
            }
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 340.dp)
                        .shadow(
                            elevation = 8.dp,
                            shape = CircleShape,
                            ambientColor = Color(0x28000000),
                            spotColor = Color(0x28000000),
                        )
                        .clip(CircleShape)
                        .background(containerBg)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (snackbarIsError) Icons.Outlined.ErrorOutline else Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = statusTint,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = data.visuals.message,
                        color = contentInk,
                        style = LinenCobaltTypography.rowSub.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        maxLines = 2,
                    )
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

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "无法启动浏览器打开链接", Toast.LENGTH_SHORT).show()
    }
}
