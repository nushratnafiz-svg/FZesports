package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LocalAppStrings
import com.example.data.NotificationItem
import com.example.data.Tournament
import com.example.data.bi
import com.example.data.localizedMapName
import com.example.ui.components.EmptyStateView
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
    notifications: List<NotificationItem>,
    onMarkRead: (NotificationItem) -> Unit,
    onOpenTournament: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = SlateSurface) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 28.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.notificationsTitle, style = MaterialTheme.typography.headlineMedium, color = CreamWhite)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, s.close, tint = MutedGray) }
            }
            Spacer(Modifier.height(8.dp))
            if (notifications.isEmpty()) {
                EmptyStateView(s.noNotificationsTitle, s.noNotificationsSub, Icons.Rounded.Notifications)
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(notifications, key = { it.id }) { n ->
                        val icon = when (n.type) {
                            "WALLET" -> Icons.Rounded.AccountBalanceWallet
                            "ROOM" -> Icons.Rounded.Key
                            "PROMO" -> Icons.Rounded.Whatshot
                            else -> Icons.Rounded.SportsEsports
                        }
                        val tint = when (n.type) {
                            "WALLET" -> EmeraldGreen
                            "ROOM" -> LiveCyan
                            "PROMO" -> MoltenGold
                            else -> FlameOrange
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (n.read) SlateElevated.copy(alpha = 0.6f) else SlateElevated,
                            border = BorderStroke(1.dp, if (n.read) SlateBorder else tint.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().clickable {
                                onMarkRead(n)
                                if (n.tournamentId.isNotBlank()) {
                                    onDismiss()
                                    onOpenTournament(n.tournamentId)
                                }
                            }
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                                Box(
                                    modifier = Modifier.size(36.dp).clip(CircleShape).background(tint.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(n.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = CreamWhite)
                                    Spacer(Modifier.height(2.dp))
                                    Text(n.body, style = MaterialTheme.typography.bodySmall, color = MutedGray)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchSheet(
    tournaments: List<Tournament>,
    onSelectMatch: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    var freeOnly by remember { mutableStateOf(false) }

    val results = remember(tournaments, query, freeOnly) {
        tournaments.filter { m ->
            val q = query.trim().lowercase().removePrefix("#")
            val matchesQ = q.isEmpty() ||
                m.matchCode.lowercase().contains(q) ||
                m.title.lowercase().contains(q) ||
                m.mapName.lowercase().contains(q) ||
                localizedMapName(m.mapName, true).lowercase().contains(q) ||
                m.parsedCategory.label.lowercase().contains(q) ||
                m.parsedCategory.bnLabel.lowercase().contains(q)
            val matchesFee = !freeOnly || m.entryFee == 0L
            matchesQ && matchesFee
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = SlateSurface) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 28.dp)) {
            Text(s.searchTitle, style = MaterialTheme.typography.headlineMedium, color = CreamWhite)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(s.searchHint) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = FlameOrange) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FlameOrange,
                    unfocusedBorderColor = SlateBorder,
                    focusedTextColor = CreamWhite,
                    unfocusedTextColor = CreamWhite,
                    focusedContainerColor = SlateElevated,
                    unfocusedContainerColor = SlateElevated
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (freeOnly) EmeraldGreen.copy(alpha = 0.2f) else SlateElevated,
                border = BorderStroke(1.dp, if (freeOnly) EmeraldGreen else SlateBorder),
                modifier = Modifier.clickable { freeOnly = !freeOnly }
            ) {
                Text(
                    s.freeEntryOnly,
                    style = MaterialTheme.typography.labelMedium.copy(color = if (freeOnly) EmeraldGreen else MutedGray),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            if (results.isEmpty()) {
                EmptyStateView(s.noMatchesFound, s.tryClearingFilters, Icons.Rounded.Search)
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(results, key = { it.id }) { m ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SlateElevated,
                            border = BorderStroke(1.dp, SlateBorder),
                            modifier = Modifier.fillMaxWidth().clickable { onDismiss(); onSelectMatch(m.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "#${m.matchCode} • ${localizedMapName(m.mapName, s.isBangla)}",
                                        style = FZTabularStyle.copy(fontSize = 11.sp, color = FlameOrange)
                                    )
                                    Text(m.title, style = MaterialTheme.typography.titleSmall, color = CreamWhite)
                                }
                                Text(
                                    if (m.entryFee == 0L) s.free else "৳${m.prizePool}",
                                    style = FZTabularStyle.copy(
                                        fontSize = 15.sp,
                                        color = if (m.entryFee == 0L) EmeraldGreen else MoltenGold
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
