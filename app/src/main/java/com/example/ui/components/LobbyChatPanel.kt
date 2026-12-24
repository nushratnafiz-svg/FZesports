package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LobbyChatMessage
import com.example.data.LocalAppStrings
import com.example.data.QUICK_CALLOUTS_BN
import com.example.data.QUICK_CALLOUTS_EN
import com.example.data.bi
import com.example.ui.theme.AlertRed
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LobbyChatPanel(
    canAccess: Boolean,
    messages: List<LobbyChatMessage>,
    currentUserId: String,
    isStaff: Boolean,
    onSend: (text: String, isQuickCallout: Boolean) -> Unit,
    onTogglePin: (LobbyChatMessage, Boolean) -> Unit,
    onDelete: (LobbyChatMessage) -> Unit,
    modifier: Modifier = Modifier
) {
    val bn = LocalAppStrings.current.isBangla
    var draft by remember { mutableStateOf("") }
    val quickCallouts = if (bn) QUICK_CALLOUTS_BN else QUICK_CALLOUTS_EN
    val pinned = remember(messages) { messages.filter { it.isPinned }.lastOrNull() }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.US) }

    FZCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = if (canAccess) LiveCyan.copy(alpha = 0.45f) else SlateBorder
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Forum, null, tint = LiveCyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    bi(bn, "লাইভ ম্যাচ লবি চ্যাট", "LIVE MATCH LOBBY CHAT"),
                    style = MaterialTheme.typography.titleMedium,
                    color = CreamWhite
                )
            }
            if (canAccess) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = EmeraldGreen.copy(alpha = 0.16f)
                ) {
                    Text(
                        "${messages.size}",
                        style = FZTabularStyle.copy(fontSize = 11.sp, color = EmeraldGreen),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        if (!canAccess) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SlateElevated)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Lock, null, tint = MoltenGold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    bi(
                        bn,
                        "এই লবি চ্যাট শুধু নিবন্ধিত প্লেয়ার ও হোস্টদের জন্য উন্মুক্ত। চ্যাট করতে আগে ম্যাচে জয়েন করুন।",
                        "Lobby chat is locked to confirmed players & match hosts. Join this match to coordinate with your squad."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedGray
                )
            }
            return@FZCard
        }

        // Pinned host message
        pinned?.let { pin ->
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MoltenGold.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, MoltenGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.PushPin, null, tint = MoltenGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${pin.senderIgn} • ${bi(bn, "পিনড", "PINNED")}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = MoltenGold)
                        )
                        Text(pin.text, style = MaterialTheme.typography.bodySmall, color = CreamWhite)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Message stream (bounded height for smooth scrolling inside MatchDetailScreen)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 90.dp, max = 260.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SlateSurface)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isEmpty()) {
                Text(
                    bi(
                        bn,
                        "এখনো কোনো মেসেজ নেই। নিচের কুইক কলআউট দিয়ে হাই বলুন!",
                        "No messages yet. Say hi or tap a quick callout below!"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedGray,
                    modifier = Modifier.padding(8.dp)
                )
            } else {
                messages.takeLast(8).forEach { msg ->
                    val mine = msg.senderUid == currentUserId
                    val timeStr = msg.createdAt?.toDate()?.let { timeFmt.format(it) }
                        ?: timeFmt.format(Date())
                    val bubbleBg = when {
                        msg.isStaffMessage -> MoltenGold.copy(alpha = 0.16f)
                        mine -> FlameOrange.copy(alpha = 0.18f)
                        else -> SlateElevated
                    }
                    val borderClr = when {
                        msg.isStaffMessage -> MoltenGold.copy(alpha = 0.5f)
                        mine -> FlameOrange.copy(alpha = 0.45f)
                        else -> SlateBorder
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bubbleBg,
                        border = BorderStroke(1.dp, borderClr),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        msg.senderIgn,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = if (msg.isStaffMessage) MoltenGold else if (mine) FlameOrange else LiveCyan
                                        )
                                    )
                                    if (msg.isStaffMessage) {
                                        Icon(Icons.Rounded.Verified, null, tint = MoltenGold, modifier = Modifier.size(12.dp))
                                        Text(
                                            bi(bn, "হোস্ট", "HOST"),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, color = MoltenGold, fontWeight = FontWeight.Bold)
                                        )
                                    }
                                    Text(timeStr, style = FZTabularStyle.copy(fontSize = 9.sp, color = MutedGray))
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(msg.text, style = MaterialTheme.typography.bodySmall, color = CreamWhite)
                            }
                            if (isStaff) {
                                Row {
                                    IconButton(onClick = { onTogglePin(msg, !msg.isPinned) }) {
                                        Icon(
                                            Icons.Rounded.PushPin,
                                            bi(bn, "পিন", "Pin"),
                                            tint = if (msg.isPinned) MoltenGold else MutedGray,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(onClick = { onDelete(msg) }) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            bi(bn, "মুছুন", "Delete"),
                                            tint = AlertRed.copy(alpha = 0.85f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Quick-Callout Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(quickCallouts) { callout ->
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SlateElevated,
                    border = BorderStroke(1.dp, LiveCyan.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onSend(callout, true) }
                        .testTag("callout_${callout.lowercase().replace(" ", "_")}")
                ) {
                    Text(
                        callout,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = LiveCyan,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Composer Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(220) },
                placeholder = { Text(bi(bn, "মেসেজ লিখুন…", "Message squad lobby…"), color = MutedGray) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LiveCyan,
                    unfocusedBorderColor = SlateBorder,
                    focusedTextColor = CreamWhite,
                    unfocusedTextColor = CreamWhite,
                    focusedContainerColor = SlateElevated,
                    unfocusedContainerColor = SlateElevated
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("lobby_chat_input")
            )
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (draft.isNotBlank()) FlameOrange else SlateElevated)
                    .clickable(enabled = draft.isNotBlank()) {
                        val txt = draft.trim()
                        if (txt.isNotEmpty()) {
                            onSend(txt, false)
                            draft = ""
                        }
                    }
                    .testTag("lobby_chat_send"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Send,
                    contentDescription = bi(bn, "পাঠান", "Send"),
                    tint = if (draft.isNotBlank()) CreamWhite else MutedGray,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
