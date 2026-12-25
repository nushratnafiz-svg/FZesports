package com.example.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale
import javax.crypto.SecretKey

class FZChatRepository(private val db: FirebaseFirestore) {

    @Volatile
    private var cachedPair: FZE2ECryptoEngine.IdentityKeyPair? = null

    fun currentIdentityPair(): FZE2ECryptoEngine.IdentityKeyPair? = cachedPair

    suspend fun ensureIdentityBootstrapped(
        uid: String,
        ign: String,
        ffUid: String,
        role: String,
        forceRefresh: Boolean = false
    ): Result<FZE2ECryptoEngine.IdentityKeyPair> = runCatching {
        val safeIgn = ign.trim().ifBlank { "FZ Player" }.take(40)
        val safeFfUid = ffUid.trim().ifBlank { "10000" }.take(20)
        val existing = cachedPair
        if (existing != null && !forceRefresh) {
            return@runCatching existing
        }

        val vaultRef = db.collection("chat_keys").document(uid)
        val snap = vaultRef.get().await()
        val pair = if (snap.exists()) {
            val vault = snap.toObject(ChatKeyVault::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (vault != null) {
                FZE2ECryptoEngine.decryptKeyPairFromVault(uid, vault)
            } else null
        } else null

        val resolved = pair ?: FZE2ECryptoEngine.generateIdentityKeyPair().also { created ->
            val backup = FZE2ECryptoEngine.encryptKeyPairForVault(uid, created)
            vaultRef.set(
                mapOf(
                    "userId" to uid,
                    "publicKeyB64" to backup.publicKeyB64,
                    "encryptedPrivateKey" to backup.encryptedPrivateKey,
                    "saltB64" to backup.saltB64,
                    "ivB64" to backup.ivB64,
                    "keyVersion" to 1L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        cachedPair = resolved
        upsertDirectoryEntry(uid, safeIgn, safeFfUid, role, resolved.publicKeyB64, online = true)
        resolved
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun upsertDirectoryEntry(
        uid: String,
        ign: String,
        ffUid: String,
        role: String,
        publicKeyB64: String? = cachedPair?.publicKeyB64,
        online: Boolean = true
    ) {
        if (uid.isBlank()) return
        val safeIgn = ign.trim().ifBlank { "FZ Player" }.take(40)
        val safeFfUid = ffUid.trim().ifBlank { "10000" }.take(20)
        runCatching {
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "ign" to safeIgn,
                "ignLower" to safeIgn.lowercase(Locale.ROOT).take(40),
                "ffUid" to safeFfUid,
                "role" to role.ifBlank { "player" },
                "online" to online,
                "lastSeenAt" to FieldValue.serverTimestamp()
            )
            if (!publicKeyB64.isNullOrBlank()) {
                payload["publicKeyB64"] = publicKeyB64
            }
            db.collection("player_directory").document(uid).set(payload, SetOptions.merge()).await()
        }
    }

    suspend fun fetchPeerDirectoryEntry(peerUid: String): PlayerDirectoryEntry? = runCatching {
        if (peerUid.isBlank()) return@runCatching null
        val snap = db.collection("player_directory").document(peerUid).get().await()
        snap.toObject(PlayerDirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }.getOrNull()

    suspend fun fetchChatThread(chatId: String): ChatThread? = runCatching {
        if (chatId.isBlank()) return@runCatching null
        val snap = db.collection("chats").document(chatId).get().await()
        snap.toObject(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }.getOrNull()

    fun observePlayerDirectory(): Flow<List<PlayerDirectoryEntry>> =
        db.collection("player_directory")
            .snapshots()
            .map { snap ->
                snap.toObjects(PlayerDirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.ignLower }
            }

    fun observeMyChats(uid: String): Flow<List<ChatThread>> =
        db.collection("chats")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareBy<ChatThread> { if (it.type == "SUPPORT") 0 else 1 }
                            .thenByDescending { it.updatedAt?.seconds ?: 0L }
                    )
            }

    fun observeSupportChatsForStaff(): Flow<List<ChatThread>> =
        db.collection("chats")
            .whereEqualTo("type", "SUPPORT")
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }

    fun observeMessages(chatId: String): Flow<List<ChatMessage>> =
        db.collection("chats").document(chatId)
            .collection("messages")
            .snapshots()
            .map { snap ->
                val now = System.currentTimeMillis()
                snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.expiresAtMillis == 0L || it.expiresAtMillis > now }
                    .sortedBy { it.createdAt?.seconds ?: (now / 1000L) }
            }

    suspend fun openOrCreateDm(
        myUid: String,
        myIgn: String,
        peer: PlayerDirectoryEntry
    ): Result<String> = runCatching {
        val peerUid = peer.userId.ifBlank { peer.id }
        require(peerUid.isNotBlank() && peerUid != myUid) { "Select another player to chat with." }
        val sorted = listOf(myUid, peerUid).sorted()
        val chatId = "dm_${sorted[0]}_${sorted[1]}".take(120)
        val ref = db.collection("chats").document(chatId)
        val snap = ref.get().await()
        if (!snap.exists()) {
            ref.set(
                mapOf(
                    "type" to "DM",
                    "title" to "",
                    "memberUids" to sorted,
                    "adminUids" to sorted,
                    "wrappedGroupKeys" to emptyMap<String, String>(),
                    "disappearingHours" to 0L,
                    "lastMessagePreview" to "E2EE chat started",
                    "lastSenderUid" to myUid,
                    "lastSenderIgn" to myIgn.take(40),
                    "lastMsgType" to "TEXT",
                    "unreadCounts" to mapOf(myUid to 0L, peerUid to 0L),
                    "typingUids" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        chatId
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun openOrCreateSupportChat(
        myUid: String,
        myIgn: String,
        myFfUid: String,
        myRole: String,
        directory: List<PlayerDirectoryEntry>
    ): Result<String> = runCatching {
        val safeIgn = myIgn.trim().ifBlank { "FZ Player" }.take(40)
        // Best-effort identity bootstrap — never block Support Chat creation if vault sync is slow
        runCatching { ensureIdentityBootstrapped(myUid, safeIgn, myFfUid, myRole) }
        val chatId = "support_$myUid".take(120)
        val ref = db.collection("chats").document(chatId)
        val snap = ref.get().await()
        val staffUids = directory
            .filter { it.role in listOf("super_admin", "match_host") }
            .map { it.userId.ifBlank { it.id } }
            .filter { it.isNotBlank() }
        if (!snap.exists()) {
            val members = (listOf(myUid) + staffUids).distinct().take(50)
            val safeTitle = "FZ Official Support • $safeIgn".take(80)
            ref.set(
                mapOf(
                    "type" to "SUPPORT",
                    "title" to safeTitle,
                    "memberUids" to members,
                    "adminUids" to listOf(myUid),
                    "wrappedGroupKeys" to emptyMap<String, String>(),
                    "supportOwnerUid" to myUid,
                    "disappearingHours" to 0L,
                    "lastMessagePreview" to "Official Support active • Tap to chat",
                    "lastSenderUid" to myUid,
                    "lastSenderIgn" to safeIgn,
                    "lastMsgType" to "TEXT",
                    "unreadCounts" to mapOf(myUid to 0L),
                    "typingUids" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            val existing = snap.toObject(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (existing != null && myUid !in existing.memberUids) {
                val updatedMembers = (existing.memberUids + myUid).distinct().take(50)
                ref.update(
                    mapOf(
                        "memberUids" to updatedMembers,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
        chatId
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun createGroupChat(
        myUid: String,
        myIgn: String,
        myFfUid: String,
        myRole: String,
        title: String,
        members: List<PlayerDirectoryEntry>
    ): Result<String> = runCatching {
        val cleanTitle = title.trim()
        require(cleanTitle.length in 2..80) { "Enter a group name (2–80 characters)." }
        require(members.isNotEmpty()) { "Select at least 1 squad member." }
        val safeIgn = myIgn.trim().ifBlank { "FZ Player" }.take(40)
        val pair = ensureIdentityBootstrapped(myUid, safeIgn, myFfUid, myRole).getOrThrow()

        val ref = db.collection("chats").document()
        val chatId = ref.id
        val allUids = (listOf(myUid) + members.map { it.userId.ifBlank { it.id } }).filter { it.isNotBlank() }.distinct().take(50)
        val roomKey = FZE2ECryptoEngine.generateRoomAesKey()
        val wrapped = mutableMapOf<String, String>()
        FZE2ECryptoEngine.wrapRoomKeyForMember(roomKey, pair, pair.publicKeyB64, chatId)?.let {
            wrapped[myUid] = it
        }
        members.forEach { m ->
            val mUid = m.userId.ifBlank { m.id }
            if (mUid.isNotBlank() && m.publicKeyB64.isNotBlank()) {
                FZE2ECryptoEngine.wrapRoomKeyForMember(roomKey, pair, m.publicKeyB64, chatId)?.let {
                    wrapped[mUid] = it
                }
            }
        }
        val unread = allUids.associateWith { if (it == myUid) 0L else 1L }
        ref.set(
            mapOf(
                "type" to "GROUP",
                "title" to cleanTitle.take(80),
                "memberUids" to allUids,
                "adminUids" to listOf(myUid),
                "wrappedGroupKeys" to wrapped,
                "disappearingHours" to 0L,
                "lastMessagePreview" to "$safeIgn created group".take(200),
                "lastSenderUid" to myUid,
                "lastSenderIgn" to safeIgn,
                "lastMsgType" to "TEXT",
                "unreadCounts" to unread,
                "typingUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        chatId
    }.onFailure { if (it is CancellationException) throw it }

    fun resolveChatAesKey(
        thread: ChatThread,
        myUid: String,
        directory: List<PlayerDirectoryEntry>
    ): SecretKey? {
        return when (thread.type) {
            "SUPPORT" -> {
                // Single unified per-thread encrypted channel key so EVERY player AND EVERY admin/host
                // (even newly promoted staff) can always send & read Official Support messages seamlessly.
                val owner = thread.supportOwnerUid.ifBlank {
                    if (thread.id.startsWith("support_")) thread.id.removePrefix("support_")
                    else thread.memberUids.firstOrNull().orEmpty()
                }
                if (owner.isNotBlank()) FZE2ECryptoEngine.deriveSupportBootstrapKey(owner, thread.id) else null
            }
            "DM" -> {
                val pair = cachedPair ?: return null
                val peerUid = thread.memberUids.firstOrNull { it != myUid } ?: myUid
                val peerPub = directory.firstOrNull { it.userId == peerUid || it.id == peerUid }?.publicKeyB64.orEmpty()
                if (peerPub.isBlank()) null
                else FZE2ECryptoEngine.deriveDmKey(pair.privateKeyB64, peerPub, thread.id)
            }
            "GROUP" -> {
                val pair = cachedPair ?: return null
                val wrapped = thread.wrappedGroupKeys[myUid].orEmpty()
                if (wrapped.isNotBlank()) FZE2ECryptoEngine.unwrapRoomKeyForSelf(wrapped, pair.privateKeyB64, thread.id)
                else null
            }
            else -> null
        }
    }

    /**
     * Returns candidate AES keys for decrypting messages (handles legacy SUPPORT wrapped keys
     * seamlessly alongside the unified Support channel key).
     */
    fun resolveCandidateDecryptKeys(
        thread: ChatThread,
        myUid: String,
        directory: List<PlayerDirectoryEntry>
    ): List<SecretKey> {
        val keys = mutableListOf<SecretKey>()
        resolveChatAesKey(thread, myUid, directory)?.let { keys.add(it) }
        if (thread.type == "SUPPORT") {
            val pair = cachedPair
            val wrapped = thread.wrappedGroupKeys[myUid].orEmpty()
            if (pair != null && wrapped.isNotBlank()) {
                FZE2ECryptoEngine.unwrapRoomKeyForSelf(wrapped, pair.privateKeyB64, thread.id)?.let {
                    keys.add(it)
                }
            }
        }
        return keys
    }

    suspend fun sendEncryptedMessage(
        thread: ChatThread,
        myUid: String,
        myIgn: String,
        myFfUid: String,
        myRole: String,
        directory: List<PlayerDirectoryEntry>,
        msgType: String,
        plainText: String,
        mediaBytes: ByteArray? = null,
        mediaDurationMs: Long = 0L,
        sharedTournamentId: String = "",
        replyToMsgId: String = "",
        replyPreview: String = ""
    ): Result<Unit> = runCatching {
        val safeIgn = myIgn.trim().ifBlank { "FZ Player" }.take(40)
        val safeRole = myRole.ifBlank { "player" }

        // Only bootstrap identity keys for DM/GROUP (SUPPORT uses unified per-thread channel key)
        if (thread.type != "SUPPORT" && cachedPair == null) {
            ensureIdentityBootstrapped(myUid, safeIgn, myFfUid, safeRole).getOrThrow()
        }

        // Resolve encryption key — with direct Firestore fallback for freshly synced DM/GROUP keys
        var activeThread = thread
        var key = resolveChatAesKey(activeThread, myUid, directory)
        if (key == null && activeThread.type == "DM") {
            val peerUid = activeThread.memberUids.firstOrNull { it != myUid }.orEmpty()
            val freshPeer = fetchPeerDirectoryEntry(peerUid)
            if (freshPeer != null && freshPeer.publicKeyB64.isNotBlank()) {
                val pair = cachedPair ?: ensureIdentityBootstrapped(myUid, safeIgn, myFfUid, safeRole).getOrThrow()
                key = FZE2ECryptoEngine.deriveDmKey(pair.privateKeyB64, freshPeer.publicKeyB64, activeThread.id)
            }
        } else if (key == null && activeThread.type == "GROUP") {
            val freshThread = fetchChatThread(activeThread.id)
            if (freshThread != null) {
                activeThread = freshThread
                key = resolveChatAesKey(activeThread, myUid, directory)
            }
        }

        if (key == null) {
            throw IllegalStateException(
                if (activeThread.type == "DM") {
                    "This player hasn't opened Chat Hub yet to sync encryption keys. Try again after they open the app, or contact Admin Support."
                } else {
                    "Encryption key isn't synced for your account in this group yet. Ask a group admin to re-add you."
                }
            )
        }

        val bodyText = plainText.trim().ifBlank {
            when (msgType) {
                "IMAGE" -> "Encrypted Photo"
                "VOICE" -> "Voice Clip"
                "MATCH_CARD" -> "Shared Tournament Card"
                else -> ""
            }
        }
        require(bodyText.isNotBlank()) { "Enter a message." }

        val sealedText = FZE2ECryptoEngine.encryptText(key, bodyText.take(2500))
        val sealedMedia = if (mediaBytes != null && mediaBytes.isNotEmpty()) {
            val enc = FZE2ECryptoEngine.encryptMediaAttachment(key, mediaBytes)
            require(enc.length <= 450_000) { "Attachment is too large. Try a smaller photo or shorter voice clip." }
            enc
        } else ""

        val expiresAt = if (activeThread.disappearingHours > 0L) {
            System.currentTimeMillis() + activeThread.disappearingHours * 3_600_000L
        } else 0L

        val members = (activeThread.memberUids + myUid).filter { it.isNotBlank() }.distinct().take(50)
        val msgRef = db.collection("chats").document(activeThread.id).collection("messages").document()
        val msgMap = hashMapOf<String, Any>(
            "chatId" to activeThread.id,
            "chatType" to activeThread.type,
            "memberUids" to members,
            "senderUid" to myUid,
            "senderIgn" to safeIgn,
            "senderRole" to safeRole,
            "msgType" to msgType,
            "ciphertext" to sealedText.ciphertextB64,
            "iv" to sealedText.ivB64,
            "reactions" to emptyMap<String, String>(),
            "readBy" to listOf(myUid),
            "expiresAtMillis" to expiresAt,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (sealedMedia.isNotBlank()) msgMap["mediaCiphertext"] = sealedMedia
        if (mediaDurationMs > 0L) msgMap["mediaDurationMs"] = mediaDurationMs.coerceIn(0L, 120_000L)
        if (sharedTournamentId.isNotBlank()) msgMap["sharedTournamentId"] = sharedTournamentId
        if (replyToMsgId.isNotBlank()) msgMap["replyToMsgId"] = replyToMsgId
        if (replyPreview.isNotBlank()) msgMap["replyPreview"] = replyPreview.take(180)

        val previewLabel = when {
            msgType == "IMAGE" -> "Photo"
            msgType == "VOICE" -> "Voice note"
            msgType == "MATCH_CARD" -> "Shared match card"
            activeThread.type == "SUPPORT" -> bodyText.take(90)
            else -> "Encrypted message"
        }.take(200)
        val nextUnread = activeThread.unreadCounts.toMutableMap()
        members.forEach { uid ->
            nextUnread[uid] = if (uid == myUid) 0L else ((nextUnread[uid] ?: 0L) + 1L)
        }

        val batch = db.batch()
        batch.set(msgRef, msgMap)
        batch.update(
            db.collection("chats").document(activeThread.id),
            mapOf(
                "memberUids" to members,
                "lastMessagePreview" to previewLabel,
                "lastSenderUid" to myUid,
                "lastSenderIgn" to safeIgn,
                "lastMsgType" to msgType,
                "unreadCounts" to nextUnread,
                "typingUids" to activeThread.typingUids.filter { it != myUid },
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun deleteMessage(chatId: String, messageId: String): Result<Unit> = runCatching {
        db.collection("chats").document(chatId).collection("messages").document(messageId)
            .delete().await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun toggleReaction(chatId: String, msg: ChatMessage, myUid: String, emoji: String): Result<Unit> = runCatching {
        val next = msg.reactions.toMutableMap()
        if (next[myUid] == emoji) next.remove(myUid) else next[myUid] = emoji
        db.collection("chats").document(chatId).collection("messages").document(msg.id)
            .update("reactions", next).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun markThreadRead(thread: ChatThread, messages: List<ChatMessage>, myUid: String) {
        runCatching {
            val hasUnread = (thread.unreadCounts[myUid] ?: 0L) > 0L
            val unreadMsgs = messages.filter { myUid !in it.readBy }
            if (!hasUnread && unreadMsgs.isEmpty()) return
            val batch = db.batch()
            if (hasUnread) {
                val nextUnread = thread.unreadCounts.toMutableMap()
                nextUnread[myUid] = 0L
                batch.update(db.collection("chats").document(thread.id), "unreadCounts", nextUnread)
            }
            unreadMsgs.takeLast(12).forEach { m ->
                batch.update(
                    db.collection("chats").document(thread.id).collection("messages").document(m.id),
                    "readBy",
                    (m.readBy + myUid).distinct().take(50)
                )
            }
            batch.commit().await()
        }
    }

    suspend fun setDisappearingHours(chatId: String, hours: Long): Result<Unit> = runCatching {
        val valid = if (hours in listOf(0L, 24L, 168L)) hours else 0L
        db.collection("chats").document(chatId).update(
            mapOf("disappearingHours" to valid, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun setTyping(thread: ChatThread, myUid: String, typing: Boolean) {
        runCatching {
            val current = myUid in thread.typingUids
            if (current == typing) return
            val next = if (typing) (thread.typingUids + myUid).distinct().take(20)
            else thread.typingUids.filter { it != myUid }
            db.collection("chats").document(thread.id).update("typingUids", next).await()
        }
    }

    suspend fun addGroupMember(
        thread: ChatThread,
        myUid: String,
        peer: PlayerDirectoryEntry
    ): Result<Unit> = runCatching {
        val peerUid = peer.userId.ifBlank { peer.id }
        require(thread.type == "GROUP") { "Members can only be added to Group chats." }
        require(peerUid !in thread.memberUids) { "${peer.ign} is already in this group." }
        val pair = cachedPair ?: throw IllegalStateException("E2EE keypair not initialized.")
        val myWrapped = thread.wrappedGroupKeys[myUid].orEmpty()
        val roomKey = FZE2ECryptoEngine.unwrapRoomKeyForSelf(myWrapped, pair.privateKeyB64, thread.id)
            ?: throw IllegalStateException("Unable to unwrap group encryption key.")
        val nextWrapped = thread.wrappedGroupKeys.toMutableMap()
        if (peer.publicKeyB64.isNotBlank()) {
            FZE2ECryptoEngine.wrapRoomKeyForMember(roomKey.encoded, pair, peer.publicKeyB64, thread.id)?.let {
                nextWrapped[peerUid] = it
            }
        }
        val nextMembers = (thread.memberUids + peerUid).distinct().take(50)
        db.collection("chats").document(thread.id).update(
            mapOf(
                "memberUids" to nextMembers,
                "wrappedGroupKeys" to nextWrapped,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }
}
