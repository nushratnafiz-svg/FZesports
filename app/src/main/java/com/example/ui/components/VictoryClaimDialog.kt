package com.example.ui.components

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ImageCompressor
import com.example.data.LocalAppStrings
import com.example.data.bi
import com.example.ui.theme.CreamWhite
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.FZTabularStyle
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.LiveCyan
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MutedGray
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface
import kotlinx.coroutines.launch

/**
 * Shared bilingual dialog for submitting a Victory Prize Claim with Free Fire UID, IGN,
 * claimed placement (1..maxRank), kills, and a Victory Screenshot proof via Android Photo Picker.
 */
@Composable
fun VictoryClaimDialog(
    sourceTitle: String,
    defaultUid: String,
    defaultIgn: String,
    maxRank: Int = 5,
    isBusy: Boolean = false,
    onSubmit: (ffUid: String, ign: String, rank: Long, kills: Long, screenshotData: String) -> Unit,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val bn = s.isBangla
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val safeMaxRank = maxRank.coerceIn(1, 5)
    var uidInput by remember { mutableStateOf(defaultUid) }
    var ignInput by remember { mutableStateOf(defaultIgn) }
    var selectedRank by remember { mutableIntStateOf(1) }
    var killsInput by remember { mutableStateOf("0") }
    var screenshotData by remember { mutableStateOf("") }
    var sizeKb by remember { mutableIntStateOf(0) }
    var isProcessingSs by remember { mutableStateOf(false) }

    val previewBitmap = remember(screenshotData) {
        if (screenshotData.isNotBlank()) ImageCompressor.decodeDataUri(screenshotData) else null
    }

    fun handlePickedScreenshot(uri: Uri?) {
        if (uri == null) return
        isProcessingSs = true
        scope.launch {
            try {
                ImageCompressor.compressUriToDataUri(context, uri)
                    .onSuccess {
                        screenshotData = it.dataUri
                        sizeKb = it.sizeKb
                        onShowToast(bi(bn, "ভিক্টরি স্ক্রিনশট যুক্ত হয়েছে (${it.sizeKb} KB)", "Victory screenshot attached (${it.sizeKb} KB)"))
                    }
                    .onFailure { err ->
                        val reason = err.localizedMessage?.take(90).orEmpty()
                        onShowToast(
                            bi(
                                bn,
                                "স্ক্রিনশট পড়া যায়নি${if (reason.isNotBlank()) ": $reason" else "।"}",
                                "Could not read screenshot${if (reason.isNotBlank()) ": $reason" else "."}"
                            )
                        )
                    }
            } finally {
                isProcessingSs = false
            }
        }
    }

    val legacyPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        handlePickedScreenshot(uri)
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        handlePickedScreenshot(uri)
    }

    fun launchPicker() {
        if (isProcessingSs) return
        try {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (_: ActivityNotFoundException) {
            try {
                legacyPicker.launch("image/*")
            } catch (_: Exception) {
                onShowToast(bi(bn, "গ্যালারি খোলা যায়নি।", "Could not open image picker."))
            }
        } catch (_: Exception) {
            try {
                legacyPicker.launch("image/*")
            } catch (_: Exception) {
                onShowToast(bi(bn, "গ্যালারি খোলা যায়নি।", "Could not open image picker."))
            }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MoltenGold,
        unfocusedBorderColor = SlateBorder,
        focusedTextColor = CreamWhite,
        unfocusedTextColor = CreamWhite,
        focusedContainerColor = SlateElevated,
        unfocusedContainerColor = SlateElevated
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MoltenGold)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        bi(bn, "বিজয়ী পুরস্কার ক্লেইম করুন", "Claim Victory Prize"),
                        style = MaterialTheme.typography.titleLarge,
                        color = CreamWhite
                    )
                    Text(
                        sourceTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MoltenGold,
                        maxLines = 1
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldGreen.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.35f))
                ) {
                    Text(
                        bi(
                            bn,
                            "আপনার UID, গেম নাম এবং ভিক্টরি স্ক্রিনশট জমা দিন। অ্যাডমিন যাচাই করে সাথে সাথে আপনার FZ ওয়ালেটে পুরস্কার পাঠিয়ে দেবেন এবং লিডারবোর্ড অটো-আপডেট হবে।",
                            "Submit your UID, in-game name, and victory screenshot. Once Admin verifies, your prize is paid straight to your FZ Wallet and the leaderboard auto-updates."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = CreamWhite.copy(alpha = 0.9f),
                        modifier = Modifier.padding(10.dp)
                    )
                }

                OutlinedTextField(
                    value = uidInput,
                    onValueChange = { uidInput = it.filter(Char::isDigit).take(14) },
                    label = { Text(bi(bn, "Free Fire UID", "Free Fire UID")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("claim_uid_input")
                )

                OutlinedTextField(
                    value = ignInput,
                    onValueChange = { ignInput = it.take(30) },
                    label = { Text(bi(bn, "সঠিক গেম নাম (IGN)", "Exact In-Game Name (IGN)")) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("claim_ign_input")
                )

                Column {
                    Text(
                        bi(bn, "আপনার অবস্থান / পজিশন", "Claimed Placement / Rank"),
                        style = MaterialTheme.typography.labelMedium,
                        color = LiveCyan
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (1..safeMaxRank).forEach { r ->
                            val selected = selectedRank == r
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) MoltenGold else SlateElevated)
                                    .clickable { selectedRank = r }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "#$r",
                                    style = FZTabularStyle.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) SlateSurface else CreamWhite
                                    )
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = killsInput,
                    onValueChange = { killsInput = it.filter(Char::isDigit).take(2) },
                    label = { Text(bi(bn, "মোট কিল সংখ্যা", "Total Kills")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("claim_kills_input")
                )

                OutlinedButton(
                    onClick = { launchPicker() },
                    enabled = !isProcessingSs && !isBusy,
                    border = BorderStroke(1.dp, if (screenshotData.isNotBlank()) EmeraldGreen else FlameOrange),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("claim_upload_ss_button")
                ) {
                    if (isProcessingSs) {
                        CircularProgressIndicator(
                            color = FlameOrange,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            if (screenshotData.isNotBlank()) Icons.Rounded.CheckCircle else Icons.Rounded.Upload,
                            contentDescription = null,
                            tint = if (screenshotData.isNotBlank()) EmeraldGreen else FlameOrange,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            isProcessingSs -> bi(bn, "স্ক্রিনশট প্রসেস হচ্ছে…", "Processing screenshot…")
                            screenshotData.isNotBlank() -> bi(bn, "স্ক্রিনশট যুক্ত ($sizeKb KB) — বদলাতে ট্যাপ করুন", "Screenshot Attached ($sizeKb KB) — Tap to change")
                            else -> bi(bn, "ভিক্টরি স্ক্রিনশট আপলোড করুন", "Upload Victory Screenshot")
                        },
                        color = if (screenshotData.isNotBlank()) EmeraldGreen else FlameOrange,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = bi(bn, "ভিক্টরি স্ক্রিনশট প্রিভিউ", "Victory screenshot preview"),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
            }
        },
        confirmButton = {
            FZGradientButton(
                text = when {
                    isProcessingSs -> bi(bn, "প্রসেস হচ্ছে…", "PROCESSING…")
                    isBusy -> bi(bn, "জমা হচ্ছে…", "SUBMITTING…")
                    else -> bi(bn, "ক্লেইম জমা দিন", "SUBMIT CLAIM")
                },
                enabled = !isBusy && !isProcessingSs,
                height = 44.dp,
                tag = "claim_submit_button",
                onClick = {
                    val cleanUid = uidInput.trim()
                    val cleanIgn = ignInput.trim()
                    val kills = killsInput.toLongOrNull() ?: 0L
                    when {
                        cleanUid.length < 5 -> onShowToast(bi(bn, "সঠিক Free Fire UID দিন।", "Enter a valid Free Fire UID."))
                        cleanIgn.length < 2 -> onShowToast(bi(bn, "সঠিক গেম নাম (IGN) দিন।", "Enter your exact In-Game Name."))
                        screenshotData.isBlank() -> onShowToast(bi(bn, "ভিক্টরি স্ক্রিনশট অবশ্যই যুক্ত করতে হবে।", "Please attach a victory screenshot proof."))
                        else -> onSubmit(cleanUid, cleanIgn, selectedRank.toLong(), kills, screenshotData)
                    }
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel, color = MutedGray)
            }
        }
    )
}
