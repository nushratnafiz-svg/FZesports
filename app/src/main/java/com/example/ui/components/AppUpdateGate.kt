package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.ApkDownloadState
import com.example.data.AppUpdateManager
import com.example.data.LocalAppStrings
import com.example.data.UpdatePromptState
import com.example.data.bi
import com.example.ui.theme.AlertRed
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.FZTabularStyle
import com.example.ui.theme.FZTheme
import com.example.ui.theme.LiveCyan
import com.example.ui.theme.MoltenGold
import java.util.Locale

private fun openOfficialUpdateUrl(
    context: android.content.Context,
    url: String,
    onError: (String) -> Unit,
    bn: Boolean
) {
    val clean = url.trim()
    if (clean.isBlank() || (!clean.startsWith("https://") && !clean.startsWith("http://"))) {
        onError(bi(bn, "সঠিক আপডেট লিংক সেট করা হয়নি।", "Update download link is not configured yet."))
        return
    }
    AppUpdateManager.openExternalUrl(context, clean).onFailure {
        onError(bi(bn, "আপডেট লিংক খোলা যায়নি।", "Could not open update link."))
    }
}

@Composable
fun AppUpdateGate(
    state: UpdatePromptState,
    downloadState: ApkDownloadState = ApkDownloadState.Idle,
    onStartDownload: (url: String, sha256: String, fileName: String) -> Unit = { _, _, _ -> },
    onInstallApk: () -> Unit = {},
    onDismissOptional: (Long) -> Unit,
    onError: (String) -> Unit
) {
    when (state) {
        UpdatePromptState.None -> Unit
        is UpdatePromptState.Optional -> OptionalUpdateDialog(
            state = state,
            downloadState = downloadState,
            onStartDownload = { onStartDownload(state.downloadUrl, state.sha256, state.fileName) },
            onInstallApk = onInstallApk,
            onDismiss = { onDismissOptional(state.versionCode) },
            onError = onError
        )
        is UpdatePromptState.Mandatory -> MandatoryUpdateScreen(
            state = state,
            downloadState = downloadState,
            onStartDownload = { onStartDownload(state.downloadUrl, state.sha256, state.fileName) },
            onInstallApk = onInstallApk,
            onError = onError
        )
    }
}

@Composable
private fun UpdateVersionBadge(
    targetVersionName: String,
    targetVersionCode: Long,
    fileName: String,
    sizeBytes: Long,
    sha256: String,
    sourceLabel: String,
    bn: Boolean
) {
    val p = FZTheme.palette
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = p.surfaceElevated,
        border = BorderStroke(1.dp, p.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(bi(bn, "বর্তমান ভার্সন", "Current"), style = MaterialTheme.typography.labelSmall, color = p.textMuted)
                    Text("v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", style = FZTabularStyle.copy(fontSize = 13.sp, color = p.textMuted))
                }
                Icon(Icons.Rounded.NewReleases, null, tint = EmeraldGreen, modifier = Modifier.size(18.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(bi(bn, "নতুন ভার্সন", "Latest"), style = MaterialTheme.typography.labelSmall, color = EmeraldGreen)
                    Text("v$targetVersionName ($targetVersionCode)", style = FZTabularStyle.copy(fontSize = 14.sp, color = EmeraldGreen))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.InstallMobile, null, tint = LiveCyan, modifier = Modifier.size(14.dp))
                    Text(
                        text = buildString {
                            append(fileName)
                            if (sizeBytes > 0L) append(" • ${AppUpdateManager.formatBytes(sizeBytes)}")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(color = LiveCyan, fontWeight = FontWeight.SemiBold)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (sha256.length == 64) EmeraldGreen.copy(alpha = 0.16f) else p.primary.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            if (sha256.length == 64) Icons.Rounded.VerifiedUser else Icons.Rounded.Security,
                            contentDescription = null,
                            tint = if (sha256.length == 64) EmeraldGreen else p.primary,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = if (sha256.length == 64) bi(bn, "SHA-256 যাচাই", "SHA-256") else sourceLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                color = if (sha256.length == 64) EmeraldGreen else p.primary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadProgressBlock(downloadState: ApkDownloadState, bn: Boolean) {
    val p = FZTheme.palette
    AnimatedVisibility(visible = downloadState !is ApkDownloadState.Idle) {
        when (downloadState) {
            is ApkDownloadState.Downloading -> {
                val pct = downloadState.progressPercent.coerceIn(0, 100)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = p.surfaceElevated,
                    border = BorderStroke(1.dp, LiveCyan.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                bi(bn, "ডাউনলোড হচ্ছে...", "Downloading fzesports.apk..."),
                                style = MaterialTheme.typography.labelMedium.copy(color = LiveCyan, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                String.format(Locale.US, "%d%%", pct),
                                style = FZTabularStyle.copy(fontSize = 13.sp, color = p.textPrimary)
                            )
                        }
                        LinearProgressIndicator(
                            progress = { pct / 100f },
                            color = LiveCyan,
                            trackColor = p.border,
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                        )
                        val sizeLine = if (downloadState.totalBytes > 0L) {
                            "${AppUpdateManager.formatBytes(downloadState.downloadedBytes)} / ${AppUpdateManager.formatBytes(downloadState.totalBytes)}"
                        } else {
                            AppUpdateManager.formatBytes(downloadState.downloadedBytes)
                        }
                        Text(sizeLine, style = MaterialTheme.typography.labelSmall, color = p.textMuted)
                    }
                }
            }
            ApkDownloadState.Verifying -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = p.surfaceElevated,
                    border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            bi(bn, "APK নিরাপত্তা যাচাই হচ্ছে...", "Verifying APK integrity..."),
                            style = MaterialTheme.typography.labelMedium.copy(color = EmeraldGreen, fontWeight = FontWeight.Bold)
                        )
                        LinearProgressIndicator(
                            color = EmeraldGreen,
                            trackColor = p.border,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }
            is ApkDownloadState.ReadyToInstall -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldGreen.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldGreen, modifier = Modifier.size(20.dp))
                        Text(
                            bi(bn, "ডাউনলোড সম্পূর্ণ! ইনস্টল করতে নিচের বাটনে ট্যাপ করুন।", "Ready to install! Tap Install Now below."),
                            style = MaterialTheme.typography.bodySmall.copy(color = p.textPrimary, fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
            is ApkDownloadState.PermissionRequired -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MoltenGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, MoltenGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Security, null, tint = MoltenGold, modifier = Modifier.size(20.dp))
                        Text(
                            bi(bn, "প্রথমে 'Unknown Apps' ইনস্টল অনুমতি চালু করুন, তারপর ফিরে এসে ইনস্টল করুন।", "Allow 'Install unknown apps' for FZ Esports, then return and tap Install Now."),
                            style = MaterialTheme.typography.bodySmall.copy(color = p.textPrimary)
                        )
                    }
                }
            }
            is ApkDownloadState.Error -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AlertRed.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = downloadState.message,
                        style = MaterialTheme.typography.bodySmall.copy(color = AlertRed),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            ApkDownloadState.Idle -> Unit
        }
    }
}

@Composable
private fun PlayProtectSafetyGuide(bn: Boolean) {
    val p = FZTheme.palette
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = EmeraldGreen.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint = EmeraldGreen,
                modifier = Modifier.padding(top = 2.dp).size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    bi(bn, "Play Protect সতর্কতা দেখলে?", "See a Play Protect notice?"),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = EmeraldGreen,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    bi(
                        bn,
                        "Play Store-এর বাইরে নতুন অফিশিয়াল APK হলে Google প্রথমবার এই সতর্কতা দেখায়। FZ Esports SHA-256 যাচাইকৃত ও নিরাপদ — সরাসরি \"Install anyway\" চাপুন।",
                        "Google shows this once for new official APKs outside Play Store. This build is verified — simply tap \"Install anyway\"."
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(color = p.textMuted, lineHeight = 16.sp)
                )
            }
        }
    }
}

@Composable
private fun OptionalUpdateDialog(
    state: UpdatePromptState.Optional,
    downloadState: ApkDownloadState,
    onStartDownload: () -> Unit,
    onInstallApk: () -> Unit,
    onDismiss: () -> Unit,
    onError: (String) -> Unit
) {
    val p = FZTheme.palette
    val bn = LocalAppStrings.current.isBangla
    val context = LocalContext.current
    val notes = (if (bn) state.notesBn.ifBlank { state.notesEn } else state.notesEn.ifBlank { state.notesBn }).trim()
    val isDownloading = downloadState is ApkDownloadState.Downloading || downloadState is ApkDownloadState.Verifying

    val primaryText = when (downloadState) {
        is ApkDownloadState.ReadyToInstall -> bi(bn, "ইনস্টল করুন", "Install Now")
        is ApkDownloadState.PermissionRequired -> bi(bn, "অনুমতি দিন", "Allow & Install")
        is ApkDownloadState.Downloading -> bi(bn, "ডাউনলোড হচ্ছে...", "Downloading...")
        ApkDownloadState.Verifying -> bi(bn, "যাচাই হচ্ছে...", "Verifying...")
        else -> bi(bn, "ডাউনলোড ও আপডেট", "Update Now")
    }

    AlertDialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        containerColor = p.surface,
        icon = {
            Surface(
                shape = CircleShape,
                color = LiveCyan.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, LiveCyan.copy(alpha = 0.5f))
            ) {
                Icon(
                    Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = LiveCyan,
                    modifier = Modifier.padding(10.dp).size(26.dp)
                )
            }
        },
        title = {
            Text(
                text = bi(bn, "নতুন আপডেট পাওয়া যাচ্ছে!", "New Update Available!"),
                style = MaterialTheme.typography.titleLarge,
                color = p.textPrimary,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                UpdateVersionBadge(
                    targetVersionName = state.versionName,
                    targetVersionCode = state.versionCode,
                    fileName = state.fileName,
                    sizeBytes = state.sizeBytes,
                    sha256 = state.sha256,
                    sourceLabel = state.sourceLabel,
                    bn = bn
                )
                if (notes.isNotBlank()) {
                    Text(notes, style = MaterialTheme.typography.bodyMedium, color = p.textPrimary)
                } else {
                    Text(
                        bi(bn, "নতুন ফিচার, পারফরম্যান্স উন্নতি এবং নিরাপত্তা ফিক্স যুক্ত করা হয়েছে।", "Includes new features, performance improvements, and bug fixes."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.textMuted
                    )
                }
                DownloadProgressBlock(downloadState = downloadState, bn = bn)
                PlayProtectSafetyGuide(bn = bn)
                if (state.downloadUrl.isNotBlank() && !isDownloading) {
                    TextButton(
                        onClick = { openOfficialUpdateUrl(context, state.downloadUrl, onError, bn) },
                        modifier = Modifier.height(48.dp).align(Alignment.End).testTag("optional_update_browser_button")
                    ) {
                        Icon(Icons.Rounded.OpenInBrowser, null, tint = p.textMuted, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(bi(bn, "ব্রাউজারে খুলুন", "Open in Browser"), color = p.textMuted, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        },
        confirmButton = {
            FZGradientButton(
                text = primaryText,
                leadingIcon = if (downloadState is ApkDownloadState.ReadyToInstall) Icons.Rounded.InstallMobile else Icons.Rounded.Download,
                enabled = !isDownloading,
                onClick = {
                    when (downloadState) {
                        is ApkDownloadState.ReadyToInstall,
                        is ApkDownloadState.PermissionRequired -> onInstallApk()
                        else -> if (state.downloadUrl.isNotBlank()) onStartDownload()
                        else openOfficialUpdateUrl(context, state.downloadUrl, onError, bn)
                    }
                },
                modifier = Modifier.testTag("optional_update_now_button")
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDownloading,
                modifier = Modifier.height(48.dp).testTag("optional_update_later_button")
            ) {
                Text(bi(bn, "পরে", "Later"), color = p.textMuted, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun MandatoryUpdateScreen(
    state: UpdatePromptState.Mandatory,
    downloadState: ApkDownloadState,
    onStartDownload: () -> Unit,
    onInstallApk: () -> Unit,
    onError: (String) -> Unit
) {
    // Block back navigation until user updates
    BackHandler {}
    val p = FZTheme.palette
    val bn = LocalAppStrings.current.isBangla
    val context = LocalContext.current
    val notes = (if (bn) state.notesBn.ifBlank { state.notesEn } else state.notesEn.ifBlank { state.notesBn }).trim()
    val isDownloading = downloadState is ApkDownloadState.Downloading || downloadState is ApkDownloadState.Verifying

    val primaryText = when (downloadState) {
        is ApkDownloadState.ReadyToInstall -> bi(bn, "এখনই ইনস্টল করুন", "INSTALL NOW")
        is ApkDownloadState.PermissionRequired -> bi(bn, "অনুমতি চালু ও ইনস্টল", "ALLOW & INSTALL")
        is ApkDownloadState.Downloading -> bi(bn, "ডাউনলোড হচ্ছে...", "DOWNLOADING...")
        ApkDownloadState.Verifying -> bi(bn, "যাচাই হচ্ছে...", "VERIFYING...")
        else -> bi(bn, "এখনই আপডেট করুন", "UPDATE NOW")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(p.obsidian, AlertRed.copy(alpha = 0.16f), p.obsidian)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = p.surface,
            border = BorderStroke(1.5.dp, p.primary.copy(alpha = 0.65f)),
            shadowElevation = 18.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = p.primary.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, p.primary.copy(alpha = 0.6f))
                ) {
                    Icon(
                        Icons.Rounded.SystemUpdate,
                        contentDescription = bi(bn, "বাধ্যতামূলক আপডেট", "Required update"),
                        tint = p.primary,
                        modifier = Modifier.padding(16.dp).size(40.dp)
                    )
                }

                Text(
                    text = bi(bn, "আপডেট বাধ্যতামূলক", "Update Required"),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = p.textPrimary,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = bi(
                        bn,
                        "ম্যাচে অংশ নিতে এবং নিরাপদ ওয়ালেট ব্যবহার করতে সর্বশেষ ভার্সন ইনস্টল করুন।",
                        "Please update to the latest version to continue joining matches and using your FZ Wallet safely."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.textMuted,
                    textAlign = TextAlign.Center
                )

                UpdateVersionBadge(
                    targetVersionName = state.versionName,
                    targetVersionCode = state.versionCode,
                    fileName = state.fileName,
                    sizeBytes = state.sizeBytes,
                    sha256 = state.sha256,
                    sourceLabel = state.sourceLabel,
                    bn = bn
                )

                if (notes.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = p.surfaceElevated.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                DownloadProgressBlock(downloadState = downloadState, bn = bn)
                PlayProtectSafetyGuide(bn = bn)

                FZGradientButton(
                    text = primaryText,
                    leadingIcon = if (downloadState is ApkDownloadState.ReadyToInstall) Icons.Rounded.InstallMobile else Icons.Rounded.Download,
                    enabled = !isDownloading,
                    onClick = {
                        when (downloadState) {
                            is ApkDownloadState.ReadyToInstall,
                            is ApkDownloadState.PermissionRequired -> onInstallApk()
                            else -> if (state.downloadUrl.isNotBlank()) onStartDownload()
                            else openOfficialUpdateUrl(context, state.downloadUrl, onError, bn)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("mandatory_update_now_button")
                )

                OutlinedButton(
                    onClick = { openOfficialUpdateUrl(context, state.downloadUrl, onError, bn) },
                    border = BorderStroke(1.dp, p.border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = p.textMuted),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("mandatory_update_browser_button")
                ) {
                    Icon(Icons.Rounded.OpenInBrowser, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(bi(bn, "ব্রাউজারে ডাউনলোড করুন", "Download in Browser"))
                }
            }
        }
    }
}
