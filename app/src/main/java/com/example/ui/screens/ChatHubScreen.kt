package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.LocalAppStrings
import com.example.data.PlayerDirectoryEntry
import com.example.data.Tournament
import com.example.data.bi
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FZCard
import com.example.ui.components.FZGradientButton
import com.example.ui.components.LanguageTogglePill
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.FZTabularStyle
import com.example.ui.theme.FZTheme
import com.example.ui.theme.LiveCyan
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MutedGray
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatHubScreen(
    currentUserId: String,
    e2eeReady: Boolean,
    threads: List<ChatThread>,
    directory: List<PlayerDirectoryEntry>,
    tournaments: List<Tournament>,
    initialThreadId: String? = null,
    isBusy: Boolean,
    isSending: Boolean = false,
    sendError: String? = null,
    onClearSendError: () -> Unit = {},
    observeMessages: (String) -> Flow<List<ChatMessage>>,
    decryptText: (ChatThread, ChatMessage) -> String,
    decryptMedia: (ChatThread, ChatMessage) -> ByteArray?,
    onOpenDm: (PlayerDirectoryEntry, (String) -> Unit) -> Unit,
    onOpenSupport: ((String) -> Unit) -> Unit,
    onCreateGroup: (String, List<PlayerDirectoryEntry>, (String) -> Unit) -> Unit,
    onSendMessage: (ChatThread, String, String, ByteArray?, Long, String, String, String, () -> Unit) -> Unit,
    onDeleteMessage: (String, ChatMessage) -> Unit = { _, _ -> },
    onToggleReaction: (String, ChatMessage, String) -> Unit,
    onMarkRead: (ChatThread, List<ChatMessage>) -> Unit,
    onSetDisappearingHours: (String, Long) -> Unit,
    onSetTyping: (ChatThread, Boolean) -> Unit,
    onAddGroupMember: (ChatThread, PlayerDirectoryEntry) -> Unit,
    onOpenMatch: (String) -> Unit,
    onShowToast: (String, Boolean) -> Unit,
    onToggleLanguage: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val palette = FZTheme.palette
    val bn = LocalAppStrings.current.isBangla
    var activeThreadId by remember(initialThreadId) { mutableStateOf(initialThreadId) }
    var searchQuery by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf("ALL") } // ALL, DM, GROUP
    var showCreateGroupDialog by remember { mutableStateOf(false) }

    val activeThread = remember(threads, activeThreadId) {
        threads.firstOrNull { it.id == activeThreadId }
    }

    if (activeThread != null) {
        val msgFlow = remember(activeThread.id) { observeMessages(activeThread.id) }
        val messages by msgFlow.collectAsStateWithLifecycle(initialValue = emptyList())
        LaunchedEffect(activeThread.id, messages.size) {
            onMarkRead(activeThread, messages)
        }
        ChatThreadScreen(
            thread = activeThread,
            currentUserId = currentUserId,
            directory = directory,
            tournaments = tournaments,
            messages = messages,
            e2eeReady = e2eeReady,
            isSending = isSending,
            sendError = sendError,
            onClearSendError = onClearSendError,
            decryptText = { msg -> decryptText(activeThread, msg) },
            decryptMedia = { msg -> decryptMedia(activeThread, msg) },
            onSendMessage = { type, text, bytes, dur, tourId, replyId, replyPrev, done ->
                onSendMessage(activeThread, type, text, bytes, dur, tourId, replyId, replyPrev, done)
            },
            onDeleteMessage = { msg -> onDeleteMessage(activeThread.id, msg) },
            onToggleReaction = { msg, emoji -> onToggleReaction(activeThread.id, msg, emoji) },
            onSetDisappearingHours = { hrs -> onSetDisappearingHours(activeThread.id, hrs) },
            onSetTyping = { typing -> onSetTyping(activeThread, typing) },
            onAddGroupMember = { peer -> onAddGroupMember(activeThread, peer) },
            onOpenMatch = onOpenMatch,
            onShowToast = onShowToast,
            onBack = {
                onClearSendError()
                activeThreadId = null
            }
        )
        return
    }

    BackHandler { onBack() }

    val searchMatches = remember(directory, searchQuery, currentUserId) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        if (q.isBlank()) emptyList()
        else directory.filter { entry ->
            val uid = entry.userId.ifBlank { entry.id }
            uid != currentUserId && (
                entry.ignLower.contains(q) ||
                    entry.ign.lowercase(Locale.ROOT).contains(q) ||
                    entry.ffUid.contains(q)
                )
        }.take(10)
    }

    val supportThread = remember(threads) { threads.firstOrNull { it.type == "SUPPORT" } }
    val filteredThreads = remember(threads, filterTab, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        threads.filter { t ->
            t.type != "SUPPORT" &&
                (filterTab == "ALL" || t.type == filterTab) &&
                (q.isBlank() || t.title.lowercase(Locale.ROOT).contains(q) || t.lastSenderIgn.lowercase(Locale.ROOT).contains(q))
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(palette.obsidian)) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("chat_hub_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = bi(bn, "ফিরুন", "Back"), tint = palette.textPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    bi(bn, "এনক্রিপ্টেড চ্যাট হাব", "Encrypted Chat Hub"),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = if (e2eeReady) EmeraldGreen else MoltenGold, modifier = Modifier.size(12.dp))
                    Text(
                        if (e2eeReady) bi(bn, "E2EE কী সিঙ্ক সম্পন্ন", "E2EE Keys Synced Across Devices")
                        else bi(bn, "E2EE কী প্রস্তুত হচ্ছে...", "Initializing E2EE Keys..."),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (e2eeReady) EmeraldGreen else MoltenGold
                    )
                }
            }
            LanguageTogglePill(isBangla = bn, onToggle = onToggleLanguage)
            IconButton(
                onClick = { showCreateGroupDialog = true },
                modifier = Modifier.testTag("chat_new_group_button")
            ) {
                Icon(Icons.Rounded.GroupAdd, contentDescription = bi(bn, "নতুন গ্রুপ", "New Group"), tint = palette.primary)
            }
        }

        // Search Player by UID / IGN
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            singleLine = true,
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = LiveCyan) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = bi(bn, "মুছুন", "Clear"), tint = MutedGray)
                    }
                }
            },
            placeholder = {
                Text(
                    bi(bn, "প্লেয়ার খুঁজুন (Free Fire UID বা নাম)...", "Search player by FF UID or username..."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedGray
                )
            },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = LiveCyan,
                unfocusedBorderColor = palette.border,
                focusedContainerColor = palette.surfaceElevated,
                unfocusedContainerColor = palette.surfaceElevated,
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("chat_player_search_input")
        )
        Spacer(Modifier.height(10.dp))

        // Filter Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "ALL" to bi(bn, "সব চ্যাট", "All Chats"),
                "DM" to bi(bn, "ডাইরেক্ট", "Direct"),
                "GROUP" to bi(bn, "গ্রুপ", "Groups")
            ).forEach { (key, label) ->
                val selected = filterTab == key
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) palette.primary.copy(alpha = 0.22f) else palette.surfaceElevated,
                    border = BorderStroke(1.dp, if (selected) palette.primary else palette.border),
                    modifier = Modifier
                        .height(48.dp)
                        .clickable { filterTab = key }
                ) {
                    Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) palette.textPrimary else MutedGray
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Pinned Official FZ Support Thread — Open to EVERY player
            item {
                val supUnread = (supportThread?.unreadCounts?.get(currentUserId) ?: 0L).toInt()
                FZCard(
                    borderColor = LiveCyan.copy(alpha = 0.7f),
                    containerColor = Color(0xFF0E1B24),
                    onClick = {
                        if (supportThread != null) {
                            activeThreadId = supportThread.id
                        } else {
                            onOpenSupport { newId -> activeThreadId = newId }
                        }
                    },
                    modifier = Modifier.testTag("chat_pinned_support_card")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(LiveCyan.copy(alpha = 0.18f))
                                .border(1.5.dp, LiveCyan, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = LiveCyan, modifier = Modifier.size(25.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.PushPin, contentDescription = null, tint = MoltenGold, modifier = Modifier.size(13.dp))
                                Text(
                                    bi(bn, "FZ অফিশিয়াল অ্যাডমিন সাপোর্ট", "FZ Official Admin Support"),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = EmeraldGreen.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        bi(bn, "লাইভ", "LIVE"),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = EmeraldGreen
                                        ),
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                supportThread?.lastMessagePreview?.ifBlank {
                                    bi(bn, "সব প্লেয়ার সরাসরি অ্যাডমিনের সাথে চ্যাট করতে পারবেন", "Live support open to every player • Tap to chat")
                                } ?: bi(bn, "সব প্লেয়ার সরাসরি অ্যাডমিনের সাথে চ্যাট করতে পারবেন", "Live support open to every player • Tap to chat"),
                                style = MaterialTheme.typography.bodySmall,
                                color = LiveCyan.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (supUnread > 0) {
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier.size(24.dp).clip(CircleShape).background(palette.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(supUnread.toString(), style = FZTabularStyle.copy(fontSize = 11.sp, color = Color.White))
                            }
                        }
                    }
                }
            }

            // Live Player Search Results
            if (searchQuery.isNotBlank()) {
                item {
                    Text(
                        bi(bn, "প্লেয়ার সার্চ ফলাফল (${searchMatches.size})", "Player Search Results (${searchMatches.size})"),
                        style = MaterialTheme.typography.labelLarge,
                        color = LiveCyan
                    )
                }
                if (searchMatches.isEmpty()) {
                    item {
                        Text(
                            bi(bn, "এই নাম বা FF UID দিয়ে কোনো প্লেয়ার পাওয়া যায়নি।", "No players found matching that name or FF UID."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedGray
                        )
                    }
                } else {
                    items(searchMatches, key = { "dir_${it.userId.ifBlank { it.id }}" }) { peer ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surface,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isBusy) {
                                    onOpenDm(peer) { openedId ->
                                        searchQuery = ""
                                        activeThreadId = openedId
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(palette.primary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Person, contentDescription = null, tint = palette.primary)
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(peer.ign, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                        if (peer.online) {
                                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(EmeraldGreen))
                                        }
                                    }
                                    Text("FF UID: ${peer.ffUid}", style = FZTabularStyle.copy(fontSize = 11.sp, color = LiveCyan))
                                }
                                Surface(shape = RoundedCornerShape(8.dp), color = palette.primary.copy(alpha = 0.2f)) {
                                    Text(
                                        bi(bn, "চ্যাট করুন", "Message"),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recent DM & Group Threads
            if (filteredThreads.isEmpty() && searchQuery.isBlank()) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EmptyStateView(
                            title = bi(bn, "কোনো প্লেয়ার বা গ্রুপ চ্যাট নেই", "No Player or Group Chats Yet"),
                            subtitle = bi(bn, "উপরে প্লেয়ারের নাম বা Free Fire UID সার্চ করে মেসেজ পাঠান অথবা স্কোয়াড গ্রুপ তৈরি করুন!", "Search any player by name or FF UID above, or create an E2EE squad group!"),
                            icon = Icons.Rounded.Groups
                        )
                        FZGradientButton(
                            text = bi(bn, "গ্রুপ তৈরি করুন", "Create Squad Group"),
                            leadingIcon = Icons.Rounded.GroupAdd,
                            onClick = { showCreateGroupDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                items(filteredThreads, key = { it.id }) { thread ->
                    val peerUid = thread.memberUids.firstOrNull { it != currentUserId }
                    val peerEntry = remember(directory, peerUid) {
                        directory.firstOrNull { it.userId == peerUid || it.id == peerUid }
                    }
                    val displayTitle = when (thread.type) {
                        "GROUP" -> thread.title.ifBlank { bi(bn, "স্কোয়াড গ্রুপ", "Squad Group") }
                        else -> peerEntry?.ign?.ifBlank { thread.lastSenderIgn } ?: bi(bn, "প্লেয়ার চ্যাট", "Player Chat")
                    }
                    val unread = (thread.unreadCounts[currentUserId] ?: 0L).toInt()
                    val isTyping = thread.typingUids.any { it != currentUserId }
                    val timeLabel = remember(thread.updatedAt) {
                        thread.updatedAt?.toDate()?.let {
                            SimpleDateFormat("HH:mm", Locale.US).format(it)
                        }.orEmpty()
                    }
                    FZCard(
                        borderColor = if (unread > 0) palette.primary.copy(alpha = 0.6f) else palette.border,
                        onClick = { activeThreadId = thread.id }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(if (thread.type == "GROUP") MoltenGold.copy(alpha = 0.16f) else palette.primary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (thread.type == "GROUP") Icons.Rounded.Groups else Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = if (thread.type == "GROUP") MoltenGold else palette.primary
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        displayTitle,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (thread.disappearingHours > 0L) {
                                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = LiveCyan, modifier = Modifier.size(13.dp))
                                    }
                                }
                                Text(
                                    if (isTyping) bi(bn, "টাইপ করছে...", "typing...") else thread.lastMessagePreview.ifBlank { "E2EE Chat" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isTyping) EmeraldGreen else MutedGray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                if (timeLabel.isNotBlank()) {
                                    Text(timeLabel, style = FZTabularStyle.copy(fontSize = 11.sp, color = MutedGray))
                                }
                                Spacer(Modifier.height(4.dp))
                                if (unread > 0) {
                                    Box(
                                        modifier = Modifier.size(22.dp).clip(CircleShape).background(palette.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(unread.coerceAtMost(99).toString(), style = FZTabularStyle.copy(fontSize = 10.sp, color = Color.White))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Create Squad Group Dialog
    if (showCreateGroupDialog) {
        var groupTitle by remember { mutableStateOf("") }
        var memberFilter by remember { mutableStateOf("") }
        val selectedMembers = remember { mutableStateListOf<PlayerDirectoryEntry>() }
        val candidates = remember(directory, memberFilter, currentUserId) {
            val q = memberFilter.trim().lowercase(Locale.ROOT)
            directory.filter { entry ->
                val uid = entry.userId.ifBlank { entry.id }
                uid != currentUserId &&
                    (q.isBlank() || entry.ignLower.contains(q) || entry.ffUid.contains(q))
            }.take(25)
        }

        AlertDialog(
            onDismissRequest = { showCreateGroupDialog = false },
            containerColor = palette.surface,
            title = {
                Text(bi(bn, "নতুন E2EE গ্রুপ তৈরি করুন", "Create E2EE Squad Group"), color = palette.textPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = groupTitle,
                        onValueChange = { groupTitle = it },
                        singleLine = true,
                        label = { Text(bi(bn, "গ্রুপের নাম", "Group Name")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = memberFilter,
                        onValueChange = { memberFilter = it },
                        singleLine = true,
                        label = { Text(bi(bn, "সদস্য খুঁজুন (IGN / UID)", "Filter members (IGN / UID)")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(modifier = Modifier.height(210.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(candidates, key = { it.userId.ifBlank { it.id } }) { peer ->
                            val peerUid = peer.userId.ifBlank { peer.id }
                            val checked = selectedMembers.any { it.userId.ifBlank { it.id } == peerUid }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        if (checked) selectedMembers.removeAll { it.userId.ifBlank { it.id } == peerUid }
                                        else selectedMembers.add(peer)
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = checked, onCheckedChange = {
                                    if (checked) selectedMembers.removeAll { it.userId.ifBlank { it.id } == peerUid }
                                    else selectedMembers.add(peer)
                                })
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(peer.ign, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                    Text("UID: ${peer.ffUid}", style = FZTabularStyle.copy(fontSize = 11.sp, color = LiveCyan))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                FZGradientButton(
                    text = bi(bn, "গ্রুপ খুলুন", "Create"),
                    enabled = groupTitle.trim().length >= 2 && selectedMembers.isNotEmpty() && !isBusy,
                    onClick = {
                        onCreateGroup(groupTitle, selectedMembers.toList()) { createdId ->
                            showCreateGroupDialog = false
                            activeThreadId = createdId
                        }
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showCreateGroupDialog = false }) {
                    Text(bi(bn, "বাতিল", "Cancel"), color = MutedGray)
                }
            }
        )
    }
}
