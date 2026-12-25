package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.ImageCompressor
import com.example.data.LocalAppStrings
import com.example.data.PlayerDirectoryEntry
import com.example.data.Tournament
import com.example.data.VoiceNoteController
import com.example.data.bi
import com.example.ui.theme.AlertRed
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.FZTabularStyle
import com.example.ui.theme.FZTheme
import com.example.ui.theme.LiveCyan
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MutedGray
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

private val QUICK_REACTIONS = listOf("👍", "❤️", "🔥", "😂", "🎯", "👑")

@Composable
fun ChatThreadScreen(
    thread: ChatThread,
    currentUserId: String,
    directory: List<PlayerDirectoryEntry>,
    tournaments: List<Tournament>,
    messages: List<ChatMessage>,
    e2eeReady: Boolean = true,
    isSending: Boolean = false,
    sendError: String? = null,
    onClearSendError: () -> Unit = {},
    decryptText: (ChatMessage) -> String,
    decryptMedia: (ChatMessage) -> ByteArray?,
    onSendMessage: (
        msgType: String,
        plainText: String,
        mediaBytes: ByteArray?,
        mediaDurationMs: Long,
        sharedTournamentId: String,
        replyToMsgId: String,
        replyPreview: String,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteMessage: (ChatMessage) -> Unit = {},
    onToggleReaction: (ChatMessage, String) -> Unit,
    onSetDisappearingHours: (Long) -> Unit,
    onSetTyping: (Boolean) -> Unit,
    onAddGroupMember: (PlayerDirectoryEntry) -> Unit,
    onOpenMatch: (String) -> Unit,
    onShowToast: (String, Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val palette = FZTheme.palette
    val bn = LocalAppStrings.current.isBangla
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val voiceController = remember(context) { VoiceNoteController(context.applicationContext) }
    val isRecording by voiceController.isRecording.collectAsStateWithLifecycle()
    val playingMsgId by voiceController.playingMessageId.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        onDispose { voiceController.dispose() }
    }

    var inputText by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<Pair<ChatMessage, String>?>(null) }
    var actionTarget by remember { mutableStateOf<Pair<ChatMessage, String>?>(null) }
    var showTimerMenu by remember { mutableStateOf(false) }
    var showShareMatchDialog by remember { mutableStateOf(false) }
    var showMembersDialog by remember { mutableStateOf(false) }
    var fullscreenBytes by remember { mutableStateOf<ByteArray?>(null) }

    // Recording elapsed ticker
    var recordSeconds by remember { mutableStateOf(0) }
    LaunchedEffect(isRecording) {
        recordSeconds = 0
        while (isRecording) {
            delay(1000L)
            recordSeconds += 1
        }
    }

    // Typing indicator sync
    LaunchedEffect(inputText) {
        if (inputText.isNotBlank()) {
            onSetTyping(true)
            delay(2500L)
        }
        onSetTyping(false)
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceController.startRecording().onFailure {
                onShowToast(bi(bn, "ভয়েস রেকর্ড শুরু করা যায়নি।", "Could not start voice recording."), true)
            }
        } else {
            onShowToast(bi(bn, "ভয়েস নোট পাঠাতে মাইক্রোফোন অনুমতি প্রয়োজন।", "Microphone permission is needed to record voice clips."), true)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            ImageCompressor.compressUriToDataUri(context, uri, maxDimension = 840, targetBytes = 180_000)
                .onSuccess { compressed ->
                    val rawB64 = compressed.dataUri.substringAfter("base64,", "")
                    val bytes = if (rawB64.isNotBlank()) android.util.Base64.decode(rawB64, android.util.Base64.DEFAULT) else ByteArray(0)
                    val r = replyTarget
                    onSendMessage(
                        "IMAGE",
                        inputText.trim().ifBlank { bi(bn, "এনক্রিপ্টেড ছবি", "Encrypted Photo") },
                        bytes,
                        0L,
                        "",
                        r?.first?.id.orEmpty(),
                        r?.second.orEmpty()
                    ) {
                        inputText = ""
                        replyTarget = null
                    }
                }
                .onFailure {
                    onShowToast(bi(bn, "ছবি প্রসেস করা যায়নি।", "Could not process selected photo."), true)
                }
        }
    }

    val peerUid = remember(thread, currentUserId) {
        if (thread.type == "DM") thread.memberUids.firstOrNull { it != currentUserId } else null
    }
    val peerEntry = remember(directory, peerUid) {
        directory.firstOrNull { it.userId == peerUid || it.id == peerUid }
    }
    val headerTitle = when (thread.type) {
        "SUPPORT" -> thread.title.ifBlank { bi(bn, "FZ অফিশিয়াল সাপোর্ট", "FZ Official Support") }
        "GROUP" -> thread.title.ifBlank { bi(bn, "স্কোয়াড গ্রুপ", "Squad Group") }
        else -> peerEntry?.ign?.ifBlank { thread.lastSenderIgn } ?: bi(bn, "প্লেয়ার চ্যাট", "Player Chat")
    }
    val peerTyping = thread.typingUids.any { it != currentUserId }
    val statusSub = when {
        peerTyping -> bi(bn, "টাইপ করছে...", "typing...")
        thread.type == "SUPPORT" -> bi(bn, "ভেরিফায়েড অ্যাডমিন সাপোর্ট • E2EE", "Verified Admin Support • E2EE")
        thread.type == "GROUP" -> bi(bn, "${thread.memberUids.size} জন সদস্য • E2EE", "${thread.memberUids.size} members • E2EE")
        peerEntry?.online == true -> bi(bn, "অনলাইন • End-to-End Encrypted", "Online • End-to-End Encrypted")
        else -> "End-to-End Encrypted"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.obsidian)
            .imePadding()
    ) {
        // WhatsApp-style Header
        Surface(
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("chat_thread_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = bi(bn, "ফিরুন", "Back"), tint = palette.textPrimary)
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (thread.type == "SUPPORT") LiveCyan.copy(alpha = 0.2f) else palette.primary.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        when (thread.type) {
                            "SUPPORT" -> Icons.Rounded.SupportAgent
                            "GROUP" -> Icons.Rounded.Groups
                            else -> Icons.Rounded.Person
                        },
                        contentDescription = null,
                        tint = if (thread.type == "SUPPORT") LiveCyan else palette.primary
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            headerTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (thread.type == "SUPPORT") {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = LiveCyan, modifier = Modifier.size(14.dp))
                        }
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(13.dp))
                    }
                    Text(
                        statusSub,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (peerTyping) EmeraldGreen else MutedGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (thread.type == "GROUP") {
                    IconButton(onClick = { showMembersDialog = true }) {
                        Icon(Icons.Rounded.GroupAdd, contentDescription = bi(bn, "সদস্য", "Members"), tint = MoltenGold)
                    }
                }
                Box {
                    IconButton(onClick = { showTimerMenu = true }) {
                        Icon(
                            Icons.Rounded.Timer,
                            contentDescription = bi(bn, "ডিসঅ্যাপিয়ারিং টাইমার", "Disappearing timer"),
                            tint = if (thread.disappearingHours > 0L) LiveCyan else MutedGray
                        )
                    }
                    DropdownMenu(expanded = showTimerMenu, onDismissRequest = { showTimerMenu = false }) {
                        listOf(
                            0L to bi(bn, "টাইমার বন্ধ", "Disappearing Off"),
                            24L to bi(bn, "২৪ ঘণ্টা পর মুছবে", "Disappear after 24h"),
                            168L to bi(bn, "৭ দিন পর মুছবে", "Disappear after 7d")
                        ).forEach { (hrs, label) ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (thread.disappearingHours == hrs) "✓ $label" else label,
                                        color = if (thread.disappearingHours == hrs) palette.primary else palette.textPrimary
                                    )
                                },
                                onClick = {
                                    showTimerMenu = false
                                    onSetDisappearingHours(hrs)
                                }
                            )
                        }
                    }
                }
            }
        }

        // E2EE Banner Notice
        Surface(
            color = palette.surfaceElevated.copy(alpha = 0.7f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 6.dp)
                .align(Alignment.CenterHorizontally)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(12.dp))
                Text(
                    if (thread.disappearingHours > 0L) {
                        bi(bn, "এন্ড-টু-এন্ড এনক্রিপ্টেড • ${thread.disappearingHours}ঘণ্টা টাইমার চালু", "End-to-End Encrypted • ${thread.disappearingHours}h timer")
                    } else {
                        bi(bn, "এন্ড-টু-এন্ড এনক্রিপ্টেড চ্যাট", "Messages are End-to-End Encrypted")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedGray
                )
            }
        }

        // Message List
        val decryptKeyEpoch = remember(e2eeReady, directory.size, thread.wrappedGroupKeys.size) {
            Triple(e2eeReady, directory.size, thread.wrappedGroupKeys.size)
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(if (thread.type == "SUPPORT") LiveCyan.copy(alpha = 0.16f) else palette.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (thread.type == "SUPPORT") Icons.Rounded.SupportAgent else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (thread.type == "SUPPORT") LiveCyan else palette.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            if (thread.type == "SUPPORT") {
                                bi(bn, "FZ অ্যাডমিন সাপোর্ট প্রস্তুত!", "FZ Admin Support is Ready!")
                            } else {
                                bi(bn, "প্রথম মেসেজটি পাঠান", "Start the conversation")
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            if (thread.type == "SUPPORT") {
                                bi(bn, "ডিপোজিট, উইথড্র, রুম আইডি বা যেকোনো সমস্যায় নিচের কুইক বাটন অথবা মেসেজ লিখুন — সব প্লেয়ার সরাসরি অ্যাডমিনের সাথে চ্যাট করতে পারবেন।", "Tap a quick topic below or type your message — every player can chat directly with the FZ Admin team.")
                            } else {
                                bi(bn, "আপনার মেসেজ, ছবি এবং ভয়েস নোট সম্পূর্ণ এনক্রিপ্টেড থাকবে।", "Your messages, photos, and voice notes are encrypted.")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedGray
                        )
                    }
                }
            }
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderUid == currentUserId
                val plain = remember(msg.id, msg.ciphertext, decryptKeyEpoch) { decryptText(msg) }
                val mediaBytes = remember(msg.id, msg.mediaCiphertext, decryptKeyEpoch) { decryptMedia(msg) }
                val timeStr = remember(msg.createdAt) {
                    msg.createdAt?.toDate()?.let { SimpleDateFormat("HH:mm", Locale.US).format(it) }.orEmpty()
                }
                val isReadByPeer = msg.readBy.any { it != msg.senderUid }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isMine) 16.dp else 4.dp,
                            bottomEnd = if (isMine) 4.dp else 16.dp
                        ),
                        color = if (isMine) palette.primary.copy(alpha = 0.22f) else palette.surfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (isMine) palette.primary.copy(alpha = 0.55f) else palette.border
                        ),
                        modifier = Modifier
                            .widthIn(max = 290.dp)
                            .clickable { actionTarget = msg to plain }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            if (!isMine && (thread.type == "GROUP" || thread.type == "SUPPORT")) {
                                Text(
                                    msg.senderIgn + if (msg.senderRole in listOf("super_admin", "match_host")) " ✓" else "",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (msg.senderRole in listOf("super_admin", "match_host")) LiveCyan else MoltenGold
                                )
                                Spacer(Modifier.height(2.dp))
                            }

                            if (msg.replyPreview.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = palette.obsidian.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, LiveCyan.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 5.dp)
                                ) {
                                    Text(
                                        msg.replyPreview,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedGray,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            // Encrypted Image attachment
                            if (msg.msgType == "IMAGE" && mediaBytes != null) {
                                val bmp = remember(msg.id) {
                                    BitmapFactory.decodeByteArray(mediaBytes, 0, mediaBytes.size)?.asImageBitmap()
                                }
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = bi(bn, "এনক্রিপ্টেড ছবি", "Encrypted photo"),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(170.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { fullscreenBytes = mediaBytes }
                                    )
                                    Spacer(Modifier.height(5.dp))
                                }
                            }

                            // Encrypted Voice Clip player
                            if (msg.msgType == "VOICE" && mediaBytes != null) {
                                val isPlaying = playingMsgId == msg.id
                                val secs = (msg.mediaDurationMs / 1000L).coerceAtLeast(1L)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.obsidian.copy(alpha = 0.45f))
                                        .clickable { voiceController.togglePlay(msg.id, mediaBytes) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(34.dp).clip(CircleShape).background(palette.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = bi(bn, "ভয়েস চালান", "Play voice note"),
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            if (isPlaying) bi(bn, "চলছে...", "Playing voice note...") else bi(bn, "ভয়েস ক্লিপ", "Encrypted Voice Clip"),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            String.format(Locale.US, "0:%02d • AAC E2EE", secs),
                                            style = FZTabularStyle.copy(fontSize = 11.sp, color = LiveCyan)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                            }

                            // Shared Tournament Match Card
                            if (msg.msgType == "MATCH_CARD" && msg.sharedTournamentId.isNotBlank()) {
                                val sharedMatch = remember(tournaments, msg.sharedTournamentId) {
                                    tournaments.firstOrNull { it.id == msg.sharedTournamentId }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.obsidian.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, MoltenGold.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = sharedMatch != null) {
                                            sharedMatch?.let { onOpenMatch(it.id) }
                                        }
                                        .padding(bottom = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MoltenGold, modifier = Modifier.size(24.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                sharedMatch?.title ?: plain,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (sharedMatch != null) {
                                                Text(
                                                    "${sharedMatch.mapName} • Prize ৳${sharedMatch.prizePool} • Entry ৳${sharedMatch.entryFee}",
                                                    style = FZTabularStyle.copy(fontSize = 11.sp, color = EmeraldGreen)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (msg.msgType != "VOICE" || plain != "Voice Clip") {
                                Text(
                                    plain,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary
                                )
                            }

                            Row(
                                modifier = Modifier.align(Alignment.End).padding(top = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(timeStr, style = FZTabularStyle.copy(fontSize = 10.sp, color = MutedGray))
                                if (isMine) {
                                    Icon(
                                        Icons.Rounded.DoneAll,
                                        contentDescription = if (isReadByPeer) "Read" else "Sent",
                                        tint = if (isReadByPeer) LiveCyan else MutedGray,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Emoji reaction chips
                    if (msg.reactions.isNotEmpty()) {
                        val grouped = msg.reactions.values.groupingBy { it }.eachCount()
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
                        ) {
                            grouped.forEach { (emoji, count) ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.surfaceElevated,
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier.clickable { onToggleReaction(msg, emoji) }
                                ) {
                                    Text(
                                        if (count > 1) "$emoji $count" else emoji,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Support Quick-Reply Chips
        if (thread.type == "SUPPORT" && !isRecording) {
            val quickPrompts = remember(bn) {
                listOf(
                    bi(bn, "ডিপোজিট সমস্যা", "Deposit issue"),
                    bi(bn, "উইথড্র হেল্প", "Withdraw help"),
                    bi(bn, "রুম আইডি পাইনি", "Missing room ID"),
                    bi(bn, "বাগ রিপোর্ট", "Report a bug")
                )
            }
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(quickPrompts) { prompt ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = LiveCyan.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, LiveCyan.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(enabled = !isSending) {
                                inputText = if (inputText.isBlank()) prompt else "$inputText $prompt"
                            }
                            .testTag("support_quick_chip_${prompt.hashCode()}")
                    ) {
                        Text(
                            prompt,
                            style = MaterialTheme.typography.labelMedium.copy(color = LiveCyan, fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Inline Send Error Banner
        if (!sendError.isNullOrBlank()) {
            Surface(
                color = AlertRed.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = AlertRed, modifier = Modifier.size(18.dp))
                    Text(
                        sendError,
                        style = MaterialTheme.typography.bodySmall.copy(color = palette.textPrimary),
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(onClick = onClearSendError) {
                        Icon(Icons.Rounded.Close, contentDescription = bi(bn, "বন্ধ", "Dismiss"), tint = MutedGray)
                    }
                }
            }
        }

        // Reply Preview Strip
        val activeReply = replyTarget
        if (activeReply != null) {
            Surface(
                color = palette.surfaceElevated,
                border = BorderStroke(1.dp, LiveCyan.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null, tint = LiveCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(activeReply.first.senderIgn, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = LiveCyan)
                        Text(activeReply.second, style = MaterialTheme.typography.labelSmall, color = MutedGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { replyTarget = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = bi(bn, "বাতিল", "Cancel"), tint = MutedGray)
                    }
                }
            }
        }

        // Composer Bar
        Surface(
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border)
        ) {
            if (isRecording) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(AlertRed))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        bi(bn, "রেকর্ড হচ্ছে... 0:${recordSeconds.toString().padStart(2, '0')}", "Recording voice... 0:${recordSeconds.toString().padStart(2, '0')}"),
                        style = FZTabularStyle.copy(color = AlertRed, fontWeight = FontWeight.Bold),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { voiceController.cancelRecording() }) {
                        Text(bi(bn, "বাতিল", "Cancel"), color = MutedGray)
                    }
                    IconButton(
                        onClick = {
                            val clip = voiceController.stopAndRead()
                            if (clip != null) {
                                val r = replyTarget
                                onSendMessage(
                                    "VOICE",
                                    "Voice Clip",
                                    clip.audioBytes,
                                    clip.durationMs,
                                    "",
                                    r?.first?.id.orEmpty(),
                                    r?.second.orEmpty()
                                ) {
                                    replyTarget = null
                                }
                            } else {
                                onShowToast(bi(bn, "ভয়েস ক্লিপ খুব ছোট।", "Voice clip too short."), true)
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = bi(bn, "পাঠান", "Send voice"), tint = EmeraldGreen)
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.testTag("chat_attach_photo_button")
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = bi(bn, "ছবি পাঠান", "Send photo"), tint = LiveCyan)
                    }
                    IconButton(
                        onClick = { showShareMatchDialog = true },
                        modifier = Modifier.testTag("chat_share_match_button")
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = bi(bn, "ম্যাচ শেয়ার", "Share match"), tint = MoltenGold)
                    }
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        maxLines = 3,
                        placeholder = {
                            Text(bi(bn, "মেসেজ লিখুন...", "Type encrypted message..."), style = MaterialTheme.typography.bodySmall, color = MutedGray)
                        },
                        shape = RoundedCornerShape(22.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.primary,
                            unfocusedBorderColor = palette.border,
                            focusedContainerColor = palette.surfaceElevated,
                            unfocusedContainerColor = palette.surfaceElevated,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier.weight(1f).testTag("chat_message_input")
                    )
                    Spacer(Modifier.width(4.dp))
                    if (inputText.isNotBlank() || isSending) {
                        IconButton(
                            enabled = !isSending && inputText.isNotBlank(),
                            onClick = {
                                val txt = inputText.trim()
                                val r = replyTarget
                                onSendMessage("TEXT", txt, null, 0L, "", r?.first?.id.orEmpty(), r?.second.orEmpty()) {
                                    inputText = ""
                                    replyTarget = null
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(palette.primary)
                                .testTag("chat_send_button")
                        ) {
                            if (isSending) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = bi(bn, "পাঠান", "Send"), tint = Color.White)
                            }
                        }
                    } else {
                        IconButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    voiceController.startRecording().onFailure {
                                        onShowToast(bi(bn, "ভয়েস রেকর্ড শুরু করা যায়নি।", "Unable to start recorder."), true)
                                    }
                                } else {
                                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceElevated)
                                .testTag("chat_voice_button")
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = bi(bn, "ভয়েস নোট", "Voice note"), tint = palette.primary)
                        }
                    }
                }
            }
        }
    }

    // Message Reaction + Reply + Copy + Delete Dialog
    val target = actionTarget
    if (target != null) {
        val isOwnMsg = target.first.senderUid == currentUserId
        AlertDialog(
            onDismissRequest = { actionTarget = null },
            containerColor = palette.surface,
            title = { Text(target.first.senderIgn, color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(target.second, style = MaterialTheme.typography.bodySmall, color = MutedGray, maxLines = 4, overflow = TextOverflow.Ellipsis)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        QUICK_REACTIONS.forEach { emoji ->
                            Surface(
                                shape = CircleShape,
                                color = palette.surfaceElevated,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(40.dp)
                                    .clickable {
                                        onToggleReaction(target.first, emoji)
                                        actionTarget = null
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) { Text(emoji, fontSize = 18.sp) }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(target.second))
                                onShowToast(bi(bn, "মেসেজ কপি করা হয়েছে!", "Message copied!"), false)
                                actionTarget = null
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = LiveCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(bi(bn, "কপি", "Copy"), color = LiveCyan)
                        }
                        if (isOwnMsg) {
                            TextButton(
                                onClick = {
                                    onDeleteMessage(target.first)
                                    actionTarget = null
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = AlertRed, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(bi(bn, "মুছুন", "Delete"), color = AlertRed)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        replyTarget = target
                        actionTarget = null
                    },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(bi(bn, "রিপ্লাই দিন", "Reply"), color = LiveCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { actionTarget = null }, modifier = Modifier.height(48.dp)) {
                    Text(bi(bn, "বন্ধ", "Close"), color = MutedGray)
                }
            }
        )
    }

    // Share Tournament Card Dialog
    if (showShareMatchDialog) {
        val shareable = remember(tournaments) { tournaments.filter { !it.isAutoArchived }.take(15) }
        AlertDialog(
            onDismissRequest = { showShareMatchDialog = false },
            containerColor = palette.surface,
            title = { Text(bi(bn, "টুর্নামেন্ট কার্ড শেয়ার করুন", "Share Tournament Card"), color = palette.textPrimary) },
            text = {
                LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(shareable, key = { it.id }) { t ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val r = replyTarget
                                    onSendMessage(
                                        "MATCH_CARD",
                                        "${t.title} (#${t.matchCode})",
                                        null,
                                        0L,
                                        t.id,
                                        r?.first?.id.orEmpty(),
                                        r?.second.orEmpty()
                                    ) {
                                        showShareMatchDialog = false
                                        replyTarget = null
                                    }
                                }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(t.title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Text("${t.mapName} • Prize ৳${t.prizePool} • Entry ৳${t.entryFee}", style = FZTabularStyle.copy(fontSize = 11.sp, color = MoltenGold))
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showShareMatchDialog = false }) {
                    Text(bi(bn, "বন্ধ", "Close"), color = MutedGray)
                }
            }
        )
    }

    // Group Members & Add Member Dialog
    if (showMembersDialog && thread.type == "GROUP") {
        val nonMembers = remember(directory, thread.memberUids) {
            directory.filter { it.userId.ifBlank { it.id } !in thread.memberUids }.take(20)
        }
        AlertDialog(
            onDismissRequest = { showMembersDialog = false },
            containerColor = palette.surface,
            title = { Text(bi(bn, "গ্রুপ সদস্য (${thread.memberUids.size})", "Group Members (${thread.memberUids.size})"), color = palette.textPrimary) },
            text = {
                LazyColumn(modifier = Modifier.height(250.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(thread.memberUids) { uid ->
                        val entry = directory.firstOrNull { it.userId == uid || it.id == uid }
                        Text("• ${entry?.ign ?: uid.take(8)} (${entry?.ffUid ?: "-"})", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                    }
                    if (nonMembers.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(6.dp))
                            Text(bi(bn, "নতুন সদস্য যুক্ত করুন:", "Add player to group:"), style = MaterialTheme.typography.labelLarge, color = LiveCyan)
                        }
                        items(nonMembers, key = { it.userId.ifBlank { it.id } }) { peer ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = palette.surfaceElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAddGroupMember(peer)
                                        showMembersDialog = false
                                    }
                            ) {
                                Text("+ ${peer.ign} (UID ${peer.ffUid})", style = MaterialTheme.typography.bodySmall, color = EmeraldGreen, modifier = Modifier.padding(8.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMembersDialog = false }) {
                    Text(bi(bn, "ঠিক আছে", "Done"), color = palette.primary)
                }
            }
        )
    }

    // Fullscreen Encrypted Photo Dialog
    val fsBytes = fullscreenBytes
    if (fsBytes != null) {
        val bmp = remember(fsBytes) { BitmapFactory.decodeByteArray(fsBytes, 0, fsBytes.size)?.asImageBitmap() }
        AlertDialog(
            onDismissRequest = { fullscreenBytes = null },
            containerColor = palette.obsidian,
            text = {
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = bi(bn, "পূর্ণ ছবি", "Full photo"),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(340.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { fullscreenBytes = null }) {
                    Text(bi(bn, "বন্ধ", "Close"), color = palette.primary)
                }
            }
        )
    }
}
