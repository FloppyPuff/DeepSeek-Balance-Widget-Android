package com.example.deepseekwidget.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.deepseekwidget.R
import com.example.deepseekwidget.data.DownloadProgress
import com.example.deepseekwidget.data.UpdateDownloader
import com.example.deepseekwidget.data.UpdateInfo
import com.example.deepseekwidget.ui.theme.LinenCobaltRadius
import com.example.deepseekwidget.ui.theme.LinenCobaltTypography
import com.example.deepseekwidget.ui.theme.LinenMotion
import com.example.deepseekwidget.ui.theme.LocalLinenColors
import com.example.deepseekwidget.ui.theme.appStr
import com.example.deepseekwidget.ui.theme.rememberReducedMotion
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun LinenModalDialog(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    title: String,
    dismissOnBackAndOutside: Boolean = true,
    dismissButton: (@Composable () -> Unit)? = null,
    confirmButton: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = LocalLinenColors.current
    val reducedMotion = rememberReducedMotion()
    val transition = updateTransition(targetState = visible, label = "linenModalDialog")

    val scrimAlpha by transition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = when {
                    reducedMotion -> LinenMotion.REDUCED_MOTION_FADE_MS
                    targetState -> LinenMotion.DIALOG_OPEN_MS
                    else -> LinenMotion.DIALOG_CLOSE_MS
                },
                easing = LinenMotion.EmphasizedEasing,
            )
        },
        label = "dialogScrimAlpha",
    ) { shown -> if (shown) 1f else 0f }

    val cardScale by transition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = when {
                    reducedMotion -> 0
                    targetState -> LinenMotion.DIALOG_OPEN_MS
                    else -> LinenMotion.DIALOG_CLOSE_MS
                },
                easing = LinenMotion.EmphasizedEasing,
            )
        },
        label = "dialogCardScale",
    ) { shown -> if (shown || reducedMotion) 1f else 0.92f }

    val cardAlpha by transition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = if (reducedMotion) LinenMotion.REDUCED_MOTION_FADE_MS else 180,
                easing = LinenMotion.EmphasizedEasing,
            )
        },
        label = "dialogCardAlpha",
    ) { shown -> if (shown) 1f else 0f }

    val bodyAlpha by transition.animateFloat(
        transitionSpec = {
            when {
                reducedMotion -> tween(LinenMotion.REDUCED_MOTION_FADE_MS)
                targetState -> tween(
                    durationMillis = 190,
                    delayMillis = 130,
                    easing = LinenMotion.EmphasizedEasing,
                )
                else -> tween(
                    durationMillis = 100,
                    easing = LinenMotion.EmphasizedEasing,
                )
            }
        },
        label = "dialogBodyAlpha",
    ) { shown -> if (shown) 1f else 0f }

    if (!visible && scrimAlpha <= 0.005f) return

    val titleFocusRequester = remember { FocusRequester() }
    LaunchedEffect(visible) {
        if (visible) {
            runCatching { titleFocusRequester.requestFocus() }
        }
    }

    BackHandler(enabled = visible) {
        if (dismissOnBackAndOutside) {
            onDismissRequest()
        }
    }

    val maxScrimOpacity = if (colors.isDark) 0.52f else 0.30f

    val dialogContainerColor = if (colors.isDark) Color(0xFF1F232E) else colors.floatingBar
    val dialogBorderColor = if (colors.isDark) Color(0x14FFFFFF) else colors.hairline

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = maxScrimOpacity * scrimAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { if (dismissOnBackAndOutside) onDismissRequest() },
            )
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 280.dp, max = 340.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = cardScale
                    scaleY = cardScale
                    alpha = cardAlpha
                }
                .clip(LinenCobaltRadius.CardShape)
                .background(dialogContainerColor)
                .border(1.dp, dialogBorderColor, LinenCobaltRadius.CardShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .semantics { paneTitle = title }
                .padding(24.dp),
        ) {
            Text(
                text = title,
                color = colors.ink,
                style = LinenCobaltTypography.cardTitle,
                modifier = Modifier
                    .focusRequester(titleFocusRequester)
                    .focusable(),
            )
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = bodyAlpha },
            ) {
                content()
            }
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = bodyAlpha },
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (dismissButton != null) {
                    dismissButton()
                    Spacer(Modifier.width(8.dp))
                }
                confirmButton()
            }
        }
    }
}

@Composable
fun RemoveKeyDialog(
    visible: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalLinenColors.current
    LinenModalDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = appStr(R.string.remove_dialog_title),
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = appStr(R.string.remove_cancel),
                    color = colors.secondary,
                    style = LinenCobaltTypography.action.copy(fontWeight = FontWeight.Medium),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.danger,
                    contentColor = colors.onCobalt,
                ),
                modifier = Modifier.height(36.dp),
            ) {
                Text(
                    text = appStr(R.string.remove_confirm),
                    style = LinenCobaltTypography.action.copy(fontSize = 14.sp),
                )
            }
        },
    ) {
        Text(
            text = appStr(R.string.remove_dialog_body),
            color = colors.secondary,
            style = LinenCobaltTypography.body.copy(fontSize = 14.5.sp, lineHeight = 21.sp),
        )
    }
}

@Composable
fun AboutDisclaimerDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
) {
    val colors = LocalLinenColors.current
    LinenModalDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = appStr(R.string.about_disclaimer_title),
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 0.dp),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp,
                ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.cobaltFill,
                    contentColor = colors.onCobalt,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
            ) {
                Text(
                    text = appStr(R.string.action_got_it),
                    style = LinenCobaltTypography.action.copy(fontSize = 14.5.sp),
                )
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DisclaimerSection(
                rawText = appStr(R.string.privacy_note),
                icon = Icons.Outlined.Shield,
                iconTint = colors.secondary,
            )
            DisclaimerSection(
                rawText = appStr(R.string.disclaimer_note),
                icon = Icons.Outlined.Code,
                iconTint = colors.secondary,
            )
        }
    }
}

@Composable
private fun DisclaimerSection(
    rawText: String,
    icon: ImageVector,
    iconTint: Color,
) {
    val colors = LocalLinenColors.current
    val parts = rawText.split(Regex("：|:\\s+"), limit = 2)
    val cardShape = RoundedCornerShape(14.dp)
    val sectionContainerColor = if (colors.isDark) Color(0xFF151821) else colors.well
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(sectionContainerColor)
            .then(
                if (colors.isDark) {
                    Modifier.border(1.dp, Color(0x0DFFFFFF), cardShape)
                } else {
                    Modifier
                }
            )
            .padding(14.dp),
    ) {
        if (parts.size == 2) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = parts[0],
                    color = colors.ink,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = parts[1],
                color = colors.secondary,
                fontSize = 13.sp,
                lineHeight = 19.5.sp,
            )
        } else {
            Text(
                text = rawText,
                color = colors.secondary,
                fontSize = 13.sp,
                lineHeight = 19.5.sp,
            )
        }
    }
}

@Composable
fun UpdateDialog(
    visible: Boolean,
    updateInfo: UpdateInfo?,
    onDismiss: () -> Unit,
) {
    if (updateInfo == null) return
    val colors = LocalLinenColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var downloadProgress by remember { mutableStateOf<DownloadProgress>(DownloadProgress.Idle) }

    val formattedNotes = remember(updateInfo.releaseNotes, colors.ink) {
        formatMarkdownReleaseNotes(updateInfo.releaseNotes, colors.ink)
    }

    val isDownloading = downloadProgress is DownloadProgress.Downloading

    LinenModalDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        dismissOnBackAndOutside = !isDownloading,
        title = appStr(R.string.update_found_title, updateInfo.latestVersion),
        dismissButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(updateInfo.downloadUrl))
                            context.startActivity(intent)
                        }
                    },
                ) {
                    Text(
                        text = appStr(R.string.update_open_browser),
                        color = colors.cobalt,
                        style = LinenCobaltTypography.action.copy(fontSize = 14.sp),
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    enabled = !isDownloading,
                ) {
                    Text(
                        text = appStr(R.string.update_later),
                        color = colors.secondary,
                        style = LinenCobaltTypography.action.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when (val current = downloadProgress) {
                        is DownloadProgress.Completed -> {
                            UpdateDownloader.installApk(context, current.apkFile)
                        }
                        else -> {
                            scope.launch {
                                UpdateDownloader.downloadApk(
                                    context = context,
                                    downloadUrl = updateInfo.downloadUrl,
                                    version = updateInfo.latestVersion,
                                    onProgress = { downloadProgress = it },
                                )
                            }
                        }
                    }
                },
                enabled = !isDownloading,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.cobaltFill,
                    contentColor = colors.onCobalt,
                    disabledContainerColor = colors.cobaltRest,
                ),
                modifier = Modifier.height(36.dp),
            ) {
                Text(
                    text = when (downloadProgress) {
                        is DownloadProgress.Completed -> appStr(R.string.update_install_now)
                        is DownloadProgress.Downloading -> appStr(R.string.update_downloading)
                        is DownloadProgress.Failed -> appStr(R.string.update_retry_download)
                        DownloadProgress.Idle -> appStr(R.string.update_download_action)
                    },
                    style = LinenCobaltTypography.action.copy(fontSize = 14.sp),
                )
            }
        },
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (updateInfo.releaseNotes.isNotBlank()) {
                val notesContainerColor = if (colors.isDark) Color(0xFF151821) else colors.well
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                        .clip(LinenCobaltRadius.FieldShape)
                        .background(notesContainerColor)
                        .then(
                            if (colors.isDark) {
                                Modifier.border(1.dp, Color(0x0DFFFFFF), LinenCobaltRadius.FieldShape)
                            } else {
                                Modifier
                            }
                        )
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                ) {
                    Text(
                        text = formattedNotes,
                        color = colors.text,
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                    )
                }
            } else {
                Text(
                    text = appStr(R.string.update_default_notes),
                    color = colors.text,
                    style = LinenCobaltTypography.optionDesc,
                )
            }

            when (val progress = downloadProgress) {
                is DownloadProgress.Downloading -> {
                    val percent = (progress.progress * 100).toInt()
                    val downloadedMb = String.format(Locale.getDefault(), "%.1f", progress.downloadedBytes / (1024f * 1024f))
                    val totalMb = if (progress.totalBytes > 0) {
                        String.format(Locale.getDefault(), "%.1f MB", progress.totalBytes / (1024f * 1024f))
                    } else {
                        appStr(R.string.update_size_calculating)
                    }
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { progress.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = colors.cobalt,
                        trackColor = colors.well,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = appStr(R.string.update_downloading_percent, percent),
                            color = colors.cobalt,
                            style = LinenCobaltTypography.rowSub,
                        )
                        Text(
                            text = "$downloadedMb MB / $totalMb",
                            color = colors.tertiary,
                            style = LinenCobaltTypography.chartLabel,
                        )
                    }
                }
                is DownloadProgress.Completed -> {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = appStr(R.string.update_ready_install),
                        color = colors.cobalt,
                        style = LinenCobaltTypography.rowSub,
                    )
                }
                is DownloadProgress.Failed -> {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = appStr(R.string.update_failed_detail, progress.errorMessage),
                        color = colors.cobalt,
                        style = LinenCobaltTypography.rowSub,
                    )
                }
                DownloadProgress.Idle -> {}
            }
        }
    }
}

private fun formatMarkdownReleaseNotes(notes: String, inkColor: Color): AnnotatedString {
    return buildAnnotatedString {
        val lines = notes.lines()
        lines.forEachIndexed { index, rawLine ->
            val trimmed = rawLine.trim()
            when {
                trimmed.startsWith("### ") || trimmed.startsWith("## ") || trimmed.startsWith("# ") -> {
                    val heading = trimmed.removePrefix("### ").removePrefix("## ").removePrefix("# ").trim()
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = inkColor, fontSize = 14.sp)) {
                        append(heading)
                    }
                }
                else -> {
                    var i = 0
                    while (i < rawLine.length) {
                        val startBold = rawLine.indexOf("**", i)
                        if (startBold != -1) {
                            append(rawLine.substring(i, startBold))
                            val endBold = rawLine.indexOf("**", startBold + 2)
                            if (endBold != -1) {
                                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = inkColor)) {
                                    append(rawLine.substring(startBold + 2, endBold))
                                }
                                i = endBold + 2
                            } else {
                                append(rawLine.substring(startBold))
                                i = rawLine.length
                            }
                        } else {
                            append(rawLine.substring(i))
                            i = rawLine.length
                        }
                    }
                }
            }
            if (index < lines.size - 1) {
                append("\n")
            }
        }
    }
}
