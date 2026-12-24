package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class FZSocialAndArenaRepository(private val db: FirebaseFirestore) {
    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun <T> Flow<T>.guardStream(op: OperationType, path: String): Flow<T> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            handleFirestoreError(fsError ?: error, op, path)
            throw error
        }

    // ---- Bookmarks & Match Reminders ----
    fun observeBookmarks(uid: String): Flow<List<MatchBookmark>> =
        db.collection("users").document(uid)
            .collection("bookmarks")
            .snapshots()
            .map { snap ->
                snap.toObjects(MatchBookmark::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .guardStream(OperationType.LIST, "users/$uid/bookmarks")

    suspend fun toggleBookmark(
        tournament: Tournament,
        bookmarked: Boolean,
        reminderEnabled: Boolean = true
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val ref = db.collection("users").document(uid).collection("bookmarks").document(tournament.id)
        if (bookmarked) {
            ref.set(
                mapOf(
                    "tournamentId" to tournament.id,
                    "reminderEnabled" to reminderEnabled,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (reminderEnabled) {
                db.collection("notifications").document("rem_${tournament.id}_$uid").set(
                    mapOf(
                        "userId" to uid,
                        "title" to "Reminder Set • #${tournament.matchCode}",
                        "body" to "${tournament.title} on ${tournament.mapName}. We'll highlight room updates for you.",
                        "type" to "REMINDER",
                        "tournamentId" to tournament.id,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } else {
            ref.delete().await()
        }
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.WRITE, "users/bookmarks")
    }

    // ---- Host Announcement, Live Timeline & Manual Archive ----
    suspend fun postHostAnnouncement(
        tournament: Tournament,
        announcement: String,
        phaseLabel: String = ""
    ): Result<Unit> = runCatching {
        val clean = announcement.trim().take(380)
        require(clean.length >= 2) { "Enter a short announcement message." }
        val existing = tournament.timelineEvents.toMutableList()
        existing.add(
            mapOf(
                "label" to phaseLabel.ifBlank { "Host Update" }.take(40),
                "message" to clean.take(180),
                "atMillis" to System.currentTimeMillis()
            )
        )
        val trimmed = existing.takeLast(20)
        db.collection("tournaments").document(tournament.id).update(
            mapOf(
                "hostAnnouncement" to clean,
                "hostAnnouncementAt" to FieldValue.serverTimestamp(),
                "timelineEvents" to trimmed,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.UPDATE, "tournaments/${tournament.id}")
    }

    suspend fun setTournamentArchived(tournamentId: String, archived: Boolean): Result<Unit> = runCatching {
        db.collection("tournaments").document(tournamentId).update(
            mapOf(
                "archived" to archived,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.UPDATE, "tournaments/$tournamentId")
    }

    // ---- Match Bracket Slots ----
    fun observeBracketSlots(tournamentId: String): Flow<List<BracketSlot>> =
        db.collection("tournaments").document(tournamentId)
            .collection("bracket_slots")
            .snapshots()
            .map { snap ->
                snap.toObjects(BracketSlot::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<BracketSlot> { it.roundNumber }.thenBy { it.slotIndex })
            }
            .guardStream(OperationType.LIST, "tournaments/$tournamentId/bracket_slots")

    suspend fun saveBracketSlot(
        tournamentId: String,
        slotId: String?,
        roundNumber: Long,
        roundLabel: String,
        slotIndex: Long,
        teamA: String,
        teamB: String,
        scoreA: Long,
        scoreB: Long,
        winner: String,
        status: String
    ): Result<Unit> = runCatching {
        require(teamA.isNotBlank() && teamB.isNotBlank()) { "Both teams are required." }
        val col = db.collection("tournaments").document(tournamentId).collection("bracket_slots")
        val ref = if (!slotId.isNullOrBlank()) col.document(slotId) else col.document()
        ref.set(
            mapOf(
                "tournamentId" to tournamentId,
                "roundNumber" to roundNumber.coerceIn(1L, 8L),
                "roundLabel" to roundLabel.trim().ifBlank { "Round $roundNumber" }.take(38),
                "slotIndex" to slotIndex.coerceIn(0L, 64L),
                "teamA" to teamA.trim().take(48),
                "teamB" to teamB.trim().take(48),
                "scoreA" to scoreA.coerceAtLeast(0L),
                "scoreB" to scoreB.coerceAtLeast(0L),
                "winner" to winner.trim().take(48),
                "status" to status.uppercase(Locale.ROOT).takeIf { it in listOf("PENDING", "LIVE", "DONE") }.orEmpty().ifBlank { "PENDING" },
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.WRITE, "tournaments/$tournamentId/bracket_slots")
    }

    suspend fun deleteBracketSlot(tournamentId: String, slotId: String): Result<Unit> = runCatching {
        db.collection("tournaments").document(tournamentId)
            .collection("bracket_slots").document(slotId).delete().await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.DELETE, "tournaments/$tournamentId/bracket_slots/$slotId")
    }

    // ---- All Guilds (Clan Rankings) & Clan Wars ----
    fun observeAllGuilds(): Flow<List<Guild>> =
        db.collection("guilds")
            .snapshots()
            .map { snap ->
                snap.toObjects(Guild::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareByDescending<Guild> { it.warPoints }.thenByDescending { it.wins })
            }
            .guardStream(OperationType.LIST, "guilds")

    fun observeClanWars(): Flow<List<ClanWar>> =
        db.collection("clan_wars")
            .snapshots()
            .map { snap ->
                snap.toObjects(ClanWar::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .guardStream(OperationType.LIST, "clan_wars")

    suspend fun createClanWar(
        guild: Guild,
        title: String,
        mode: String,
        mapName: String,
        stakePoints: Long
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        require(guild.ownerId == uid) { "Only the squad captain can post a Clan War." }
        val cleanTitle = title.trim().take(95)
        require(cleanTitle.length >= 2) { "Enter a war title." }
        val safeMode = mode.takeIf { it in listOf("CLASH_SQUAD", "BR_SQUAD", "CUSTOM", "LONE_WOLF") } ?: "CLASH_SQUAD"
        db.collection("clan_wars").document().set(
            mapOf(
                "title" to cleanTitle,
                "mode" to safeMode,
                "mapName" to mapName.take(38),
                "challengerGuildId" to guild.id,
                "challengerGuildName" to guild.name.take(48),
                "challengerTag" to guild.tag.take(10),
                "challengerOwnerUid" to uid,
                "opponentGuildId" to "",
                "opponentGuildName" to "",
                "opponentTag" to "",
                "opponentOwnerUid" to "",
                "roomId" to "",
                "roomPassword" to "",
                "stakePoints" to stakePoints.coerceIn(0L, 1000L),
                "status" to "OPEN",
                "winnerGuildId" to "",
                "winnerGuildName" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.CREATE, "clan_wars")
    }

    suspend fun acceptClanWar(war: ClanWar, opponentGuild: Guild): Result<Unit> = runCatching {
        val uid = requireUserId()
        require(war.status == "OPEN") { "This clan war is no longer open." }
        require(war.challengerOwnerUid != uid) { "You cannot accept your own squad's war." }
        require(opponentGuild.ownerId == uid) { "Only your squad captain can accept." }
        db.collection("clan_wars").document(war.id).update(
            mapOf(
                "opponentGuildId" to opponentGuild.id,
                "opponentGuildName" to opponentGuild.name.take(48),
                "opponentTag" to opponentGuild.tag.take(10),
                "opponentOwnerUid" to uid,
                "status" to "ACCEPTED",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.UPDATE, "clan_wars/${war.id}")
    }

    suspend fun cancelClanWar(war: ClanWar): Result<Unit> = runCatching {
        val uid = requireUserId()
        require(war.status == "OPEN" && war.challengerOwnerUid == uid) { "Only the challenger captain can cancel an open war." }
        db.collection("clan_wars").document(war.id).update(
            mapOf(
                "status" to "CANCELED",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.UPDATE, "clan_wars/${war.id}")
    }

    suspend fun staffSetClanWarRoom(warId: String, roomId: String, roomPass: String): Result<Unit> = runCatching {
        db.collection("clan_wars").document(warId).update(
            mapOf(
                "roomId" to roomId.trim().take(38),
                "roomPassword" to roomPass.trim().take(38),
                "status" to "LIVE",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.UPDATE, "clan_wars/$warId")
    }

    suspend fun adminCompleteClanWar(war: ClanWar, challengerWon: Boolean): Result<Unit> = runCatching {
        val winnerId = if (challengerWon) war.challengerGuildId else war.opponentGuildId
        val winnerName = if (challengerWon) war.challengerGuildName else war.opponentGuildName
        val loserId = if (challengerWon) war.opponentGuildId else war.challengerGuildId
        require(winnerId.isNotBlank() && loserId.isNotBlank()) { "Both squads must be set before completing a war." }

        val warRef = db.collection("clan_wars").document(war.id)
        val winGuildRef = db.collection("guilds").document(winnerId)
        val loseGuildRef = db.collection("guilds").document(loserId)

        db.runTransaction { tx ->
            val winSnap = tx.get(winGuildRef)
            val loseSnap = tx.get(loseGuildRef)
            val pts = war.stakePoints.coerceAtLeast(10L)

            tx.update(
                warRef,
                mapOf(
                    "status" to "COMPLETED",
                    "winnerGuildId" to winnerId,
                    "winnerGuildName" to winnerName.take(48),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (winSnap.exists()) {
                tx.update(
                    winGuildRef,
                    mapOf(
                        "wins" to ((winSnap.getLong("wins") ?: 0L) + 1L),
                        "warPoints" to ((winSnap.getLong("warPoints") ?: 0L) + pts),
                        "matchesPlayed" to ((winSnap.getLong("matchesPlayed") ?: 0L) + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (loseSnap.exists()) {
                tx.update(
                    loseGuildRef,
                    mapOf(
                        "losses" to ((loseSnap.getLong("losses") ?: 0L) + 1L),
                        "matchesPlayed" to ((loseSnap.getLong("matchesPlayed") ?: 0L) + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }.await()
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.WRITE, "clan_wars/${war.id}")
    }

    // ---- Referral Tracking ----
    fun observeMyReferrals(uid: String): Flow<List<ReferralRecord>> =
        db.collection("referrals")
            .whereEqualTo("referrerUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .guardStream(OperationType.LIST, "referrals")

    // ---- One-Time Mission XP Claims ----
    fun observeMissionClaims(uid: String): Flow<List<MissionClaim>> =
        db.collection("users").document(uid)
            .collection("mission_claims")
            .snapshots()
            .map { snap ->
                snap.toObjects(MissionClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .guardStream(OperationType.LIST, "users/$uid/mission_claims")

    suspend fun claimMissionXp(
        profile: UserProfile,
        mission: MissionProgress
    ): Result<Pair<Long, Boolean>> = runCatching {
        val uid = requireUserId()
        require(mission.completed) { "Complete this mission first." }
        require(!mission.claimed) { "Already claimed." }
        val safeXp = mission.xpReward.coerceIn(1L, 500L)
        val claimRef = db.collection("users").document(uid)
            .collection("mission_claims").document(mission.claimKey)
        val userRef = db.collection("users").document(uid)

        val oldRank = computeRankProgress(profile).current
        val newXp = profile.xp + safeXp
        val rankedUp = computeRankProgress(profile.copy(xp = newXp)).current != oldRank

        val batch = db.batch()
        batch.set(
            claimRef,
            mapOf(
                "missionId" to mission.id,
                "periodKey" to mission.periodKey,
                "xpReward" to safeXp,
                "claimedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            userRef,
            mapOf(
                "xp" to newXp,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        safeXp to rankedUp
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.WRITE, "users/mission_claims")
    }

    // ---- Live Match Lobby Chat ----
    fun observeChatMessages(tournamentId: String): Flow<List<LobbyChatMessage>> =
        db.collection("tournaments").document(tournamentId)
            .collection("chat_messages")
            .snapshots()
            .map { snap ->
                snap.toObjects(LobbyChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                    .takeLast(80)
            }
            .guardStream(OperationType.LIST, "tournaments/$tournamentId/chat_messages")

    suspend fun sendChatMessage(
        tournamentId: String,
        senderIgn: String,
        senderRole: String,
        text: String,
        isQuickCallout: Boolean = false
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val clean = text.trim().take(220)
        require(clean.isNotEmpty()) { "Message cannot be empty." }
        val safeRole = senderRole.takeIf { it in listOf("player", "match_host", "super_admin") } ?: "player"
        val safeIgn = senderIgn.trim().ifBlank { "FZ Player" }.take(38)
        db.collection("tournaments").document(tournamentId)
            .collection("chat_messages").document()
            .set(
                mapOf(
                    "tournamentId" to tournamentId,
                    "senderUid" to uid,
                    "senderIgn" to safeIgn,
                    "senderRole" to safeRole,
                    "text" to clean,
                    "isQuickCallout" to isQuickCallout,
                    "isPinned" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.CREATE, "tournaments/$tournamentId/chat_messages")
    }

    suspend fun togglePinChatMessage(
        tournamentId: String,
        messageId: String,
        pinned: Boolean
    ): Result<Unit> = runCatching {
        db.collection("tournaments").document(tournamentId)
            .collection("chat_messages").document(messageId)
            .update("isPinned", pinned).await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.UPDATE, "tournaments/$tournamentId/chat_messages/$messageId")
    }

    suspend fun deleteChatMessage(
        tournamentId: String,
        messageId: String
    ): Result<Unit> = runCatching {
        db.collection("tournaments").document(tournamentId)
            .collection("chat_messages").document(messageId)
            .delete().await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.DELETE, "tournaments/$tournamentId/chat_messages/$messageId")
    }
}
