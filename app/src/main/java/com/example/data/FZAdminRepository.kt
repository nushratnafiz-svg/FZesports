package com.example.data

import android.content.Context
import com.example.R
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

class FZAdminRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth get() = Firebase.auth

    private fun <T> Flow<T>.guardStream(op: OperationType, path: String): Flow<T> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            handleFirestoreError(fsError ?: error, op, path)
            throw error
        }

    fun observeAllUsers(): Flow<List<UserProfile>> =
        db.collection("users").snapshots()
            .map { it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guardStream(OperationType.LIST, "users")

    fun observeAllTransactions(): Flow<List<WalletTransaction>> =
        db.collection("transactions").snapshots()
            .map { snap ->
                snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .guardStream(OperationType.LIST, "transactions")

    fun observeAllRegistrations(): Flow<List<Registration>> =
        db.collection("registrations").snapshots()
            .map { it.toObjects(Registration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guardStream(OperationType.LIST, "registrations")

    fun observeAllDisputes(): Flow<List<Dispute>> =
        db.collection("disputes").snapshots()
            .map { snap ->
                snap.toObjects(Dispute::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .guardStream(OperationType.LIST, "disputes")

    fun observeAllTickets(): Flow<List<Ticket>> =
        db.collection("tickets").snapshots()
            .map { snap ->
                snap.toObjects(Ticket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .guardStream(OperationType.LIST, "tickets")

    fun observeAuditLogs(): Flow<List<AuditLog>> =
        db.collection("audit_logs").snapshots()
            .map { snap ->
                snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .guardStream(OperationType.LIST, "audit_logs")

    fun observePromoCodes(): Flow<List<PromoCode>> =
        db.collection("promo_codes").snapshots()
            .map { it.toObjects(PromoCode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guardStream(OperationType.LIST, "promo_codes")

    private suspend fun writeAudit(action: String, target: String, reason: String = "") {
        val user = auth.currentUser ?: return
        db.collection("audit_logs").document().set(
            mapOf(
                "actorUid" to user.uid,
                "actorEmail" to (user.email ?: ""),
                "action" to action.take(75),
                "target" to target.take(150),
                "reason" to reason.take(280),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun createTournament(
        title: String,
        matchCode: String,
        category: MatchCategory,
        mapName: String,
        prizePool: Long,
        perKill: Long,
        entryFee: Long,
        minPlayers: Long,
        maxPlayers: Long,
        hoursFromNow: Long,
        perspective: String,
        hp: Long,
        limitedAmmo: Boolean,
        characterSkill: Boolean,
        gunAttributes: Boolean,
        deviceRule: String,
        roomType: String,
        roomId: String,
        roomPassword: String,
        rulesNote: String
    ): Result<Unit> {
        return try {
            val uid = auth.currentUser?.uid ?: error("Not signed in")
            val docRef = db.collection("tournaments").document()
            val startMillis = System.currentTimeMillis() + hoursFromNow.coerceAtLeast(1L) * 3600_000L
            val batch = db.batch()
            batch.set(
                docRef,
                mapOf(
                    "matchCode" to matchCode.trim().uppercase(),
                    "title" to title.trim(),
                    "category" to category.name,
                    "mapName" to mapName,
                    "status" to "UPCOMING",
                    "startTimeMillis" to startMillis,
                    "prizePool" to prizePool.coerceAtLeast(0L),
                    "perKill" to perKill.coerceAtLeast(0L),
                    "entryFee" to entryFee.coerceAtLeast(0L),
                    "minPlayers" to minPlayers.coerceAtLeast(2L),
                    "maxPlayers" to maxPlayers.coerceAtLeast(minPlayers.coerceAtLeast(2L)),
                    "joinedCount" to 0L,
                    "waitlistCount" to 0L,
                    "perspective" to perspective,
                    "hp" to hp,
                    "limitedAmmo" to limitedAmmo,
                    "characterSkill" to characterSkill,
                    "gunAttributes" to gunAttributes,
                    "loadout" to "Standard",
                    "deviceRule" to deviceRule,
                    "roomType" to roomType,
                    "rulesNote" to rulesNote.take(450),
                    "reminderCount" to 0L,
                    "roomReleased" to false,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("room_vaults").document(docRef.id),
                mapOf(
                    "tournamentId" to docRef.id,
                    "roomId" to roomId.ifBlank { "58901234" },
                    "roomPassword" to roomPassword.ifBlank { "FZ2026" },
                    "released" to false,
                    "releaseTimeMillis" to startMillis - 15 * 60_000L,
                    "allowedUids" to emptyList<String>(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            writeAudit("CREATE_TOURNAMENT", matchCode, title)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "tournaments")
            Result.failure(e)
        }
    }

    suspend fun releaseRoomCredentials(
        tournamentId: String,
        roomId: String,
        roomPassword: String,
        matchCode: String
    ): Result<Unit> {
        return try {
            val batch = db.batch()
            batch.set(
                db.collection("room_vaults").document(tournamentId),
                mapOf(
                    "tournamentId" to tournamentId,
                    "roomId" to roomId.trim(),
                    "roomPassword" to roomPassword.trim(),
                    "released" to true,
                    "releaseTimeMillis" to System.currentTimeMillis(),
                    "allowedUids" to emptyList<String>(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("tournaments").document(tournamentId),
                mapOf(
                    "roomReleased" to true,
                    "status" to "LIVE",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val regs = db.collection("registrations").whereEqualTo("tournamentId", tournamentId).get().await()
            regs.documents.forEach { reg ->
                val uid = reg.getString("userId") ?: return@forEach
                batch.set(
                    db.collection("notifications").document(),
                    mapOf(
                        "userId" to uid,
                        "title" to "Room ID & Password Released • $matchCode",
                        "body" to "Tap Open Room in My Matches to copy credentials and join Free Fire now!",
                        "type" to "ROOM",
                        "tournamentId" to tournamentId,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            writeAudit("RELEASE_ROOM", matchCode, "Released room ID to ${regs.size()} players")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "room_vaults/$tournamentId")
            Result.failure(e)
        }
    }

    suspend fun notifyNonJoinedPlayers(tournament: Tournament): Result<Int> {
        return try {
            if (tournament.reminderCount >= 2L) {
                return Result.failure(IllegalStateException("Reminder cap reached (max 2 per match)."))
            }
            val joinedUids = db.collection("registrations")
                .whereEqualTo("tournamentId", tournament.id).get().await()
                .documents.mapNotNull { it.getString("userId") }.toSet()
            val allUsers = db.collection("users").get().await().documents
                .mapNotNull { it.getString("userId") }
            val targets = allUsers.filter { it !in joinedUids }.take(200)
            val needed = (tournament.minPlayers - tournament.joinedCount).coerceAtLeast(1L)

            val batch = db.batch()
            targets.forEach { uid ->
                batch.set(
                    db.collection("notifications").document(),
                    mapOf(
                        "userId" to uid,
                        "title" to "${tournament.title} needs $needed more players!",
                        "body" to "Prize Pool: ৳${tournament.prizePool} — Join ${tournament.matchCode} before cutoff!",
                        "type" to "MATCH",
                        "tournamentId" to tournament.id,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                db.collection("tournaments").document(tournament.id),
                mapOf(
                    "reminderCount" to tournament.reminderCount + 1L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            writeAudit("MIN_PLAYER_ALERT", tournament.matchCode, "Alerted ${targets.size} non-joined players")
            Result.success(targets.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "notifications")
            Result.failure(e)
        }
    }

    suspend fun cancelAndRefundTournament(tournament: Tournament, reason: String): Result<Int> {
        return try {
            val regs = db.collection("registrations")
                .whereEqualTo("tournamentId", tournament.id).get().await().documents
            val activeRegs = regs.filter {
                val st = it.getString("status")
                st == "JOINED" || st == "CHECKED_IN" || st == "WAITLIST"
            }

            val batch = db.batch()
            batch.update(
                db.collection("tournaments").document(tournament.id),
                mapOf(
                    "status" to "CANCELED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            activeRegs.forEach { reg ->
                val uid = reg.getString("userId") ?: return@forEach
                val paid = reg.getLong("entryPaid") ?: 0L
                batch.update(
                    reg.reference,
                    mapOf("status" to "REFUNDED", "updatedAt" to FieldValue.serverTimestamp())
                )
                if (paid > 0L) {
                    batch.update(
                        db.collection("wallets").document(uid),
                        mapOf(
                            "depositBalance" to FieldValue.increment(paid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.set(
                        db.collection("transactions").document(),
                        mapOf(
                            "userId" to uid,
                            "userIgn" to (reg.getString("ign") ?: ""),
                            "type" to "REFUND",
                            "method" to "WALLET",
                            "amount" to paid,
                            "status" to "COMPLETED",
                            "note" to "Auto-refund: ${tournament.matchCode} canceled ($reason)",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.set(
                    db.collection("notifications").document(),
                    mapOf(
                        "userId" to uid,
                        "title" to "Match Canceled & Refunded • ${tournament.matchCode}",
                        "body" to "৳$paid refunded to your Deposit Balance. Reason: $reason",
                        "type" to "WALLET",
                        "tournamentId" to tournament.id,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            writeAudit("CANCEL_REFUND", tournament.matchCode, "Refunded ${activeRegs.size} players: $reason")
            Result.success(activeRegs.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "tournaments/${tournament.id}")
            Result.failure(e)
        }
    }

    suspend fun approveOrRejectTransaction(
        tx: WalletTransaction,
        approve: Boolean,
        reason: String = ""
    ): Result<Unit> {
        return try {
            val adminUid = auth.currentUser?.uid ?: error("Not signed in")
            val txRef = db.collection("transactions").document(tx.id)
            val walletRef = db.collection("wallets").document(tx.userId)
            val batch = db.batch()
            when (tx.parsedType) {
                TxType.DEPOSIT -> {
                    val newStatus = if (approve) "APPROVED" else "REJECTED"
                    batch.update(
                        txRef,
                        mapOf(
                            "status" to newStatus,
                            "rejectionReason" to if (approve) "" else reason.take(280),
                            "processedBy" to adminUid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (approve) {
                        batch.update(
                            walletRef,
                            mapOf(
                                "depositBalance" to FieldValue.increment(tx.amount),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.set(
                        db.collection("notifications").document(),
                        mapOf(
                            "userId" to tx.userId,
                            "title" to if (approve) "Deposit Approved • ৳${tx.amount}" else "Deposit Rejected • ৳${tx.amount}",
                            "body" to if (approve) "৳${tx.amount} added to your Deposit Balance." else "Reason: $reason",
                            "type" to "WALLET",
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                TxType.WITHDRAWAL, TxType.DIAMOND_TOPUP -> {
                    val newStatus = if (approve) "PAID" else "REJECTED"
                    batch.update(
                        txRef,
                        mapOf(
                            "status" to newStatus,
                            "rejectionReason" to if (approve) "" else reason.take(280),
                            "processedBy" to adminUid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (!approve) {
                        batch.update(
                            walletRef,
                            mapOf(
                                "winningBalance" to FieldValue.increment(tx.amount),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else if (tx.parsedType == TxType.WITHDRAWAL) {
                        val masked = tx.userPhone.let {
                            if (it.length >= 6) it.take(3) + "***" + it.takeLast(2) else "017***89"
                        }
                        batch.set(
                            db.collection("payment_proofs").document(),
                            mapOf(
                                "maskedPhone" to masked,
                                "winnerIgn" to tx.userIgn.ifBlank { "FZ Player" },
                                "amount" to tx.amount,
                                "method" to tx.method,
                                "matchTitle" to "Verified Withdrawal",
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                        batch.update(
                            db.collection("app_settings").document("main"),
                            mapOf(
                                "totalPaidOut" to FieldValue.increment(tx.amount),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.set(
                        db.collection("notifications").document(),
                        mapOf(
                            "userId" to tx.userId,
                            "title" to if (approve) "${if (tx.parsedType == TxType.DIAMOND_TOPUP) "Diamonds Sent" else "Withdrawal Paid"} • ৳${tx.amount}" else "Request Rejected & Refunded",
                            "body" to if (approve) "Your ${tx.method} payout has been completed." else "৳${tx.amount} returned to Winning Balance. $reason",
                            "type" to "WALLET",
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                else -> Unit
            }
            batch.commit().await()
            writeAudit(if (approve) "APPROVE_${tx.type}" else "REJECT_${tx.type}", tx.id, reason)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "transactions/${tx.id}")
            Result.failure(e)
        }
    }

    data class BulkScoreInput(
        val reg: Registration,
        val rank: Long,
        val kills: Long,
        val placementPrize: Long
    )

    suspend fun publishScoreAndPay(
        tournament: Tournament,
        reg: Registration,
        rank: Long,
        kills: Long,
        placementPrize: Long
    ): Result<Unit> = bulkPublishScoresAndPay(
        tournament,
        listOf(BulkScoreInput(reg, rank, kills, placementPrize))
    )

    suspend fun bulkPublishScoresAndPay(
        tournament: Tournament,
        entries: List<BulkScoreInput>
    ): Result<Unit> {
        return try {
            if (entries.isEmpty()) return Result.success(Unit)
            // Chunk batches to stay well under Firestore's 500-write limit
            entries.chunked(40).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { entry ->
                    val reg = entry.reg
                    val placementPts = placementPointsForRank(entry.rank)
                    val killPts = entry.kills
                    val totalPts = placementPts + killPts
                    val killPrize = entry.kills * tournament.perKill
                    val totalWon = entry.placementPrize + killPrize

                    batch.update(
                        db.collection("registrations").document(reg.id),
                        mapOf(
                            "status" to "COMPLETED",
                            "rank" to entry.rank,
                            "kills" to entry.kills,
                            "placementPoints" to placementPts,
                            "killPoints" to killPts,
                            "totalPoints" to totalPts,
                            "placementPrize" to entry.placementPrize,
                            "killPrize" to killPrize,
                            "totalWon" to totalWon,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.set(
                        db.collection("tournaments").document(tournament.id)
                            .collection("standings").document(reg.userId),
                        mapOf(
                            "tournamentId" to tournament.id,
                            "userId" to reg.userId,
                            "ign" to reg.ign,
                            "rank" to entry.rank,
                            "kills" to entry.kills,
                            "placementPoints" to placementPts,
                            "killPoints" to killPts,
                            "totalPoints" to totalPts,
                            "totalWon" to totalWon,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (entry.rank == 1L) {
                        batch.update(
                            db.collection("tournaments").document(tournament.id),
                            mapOf(
                                "status" to "RESULT",
                                "winnerIgn" to reg.ign,
                                "winnerPrize" to totalWon,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    if (totalWon > 0L) {
                        batch.update(
                            db.collection("wallets").document(reg.userId),
                            mapOf(
                                "winningBalance" to FieldValue.increment(totalWon),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        batch.set(
                            db.collection("transactions").document(),
                            mapOf(
                                "userId" to reg.userId,
                                "userIgn" to reg.ign,
                                "type" to "WINNING",
                                "method" to "WALLET",
                                "amount" to totalWon,
                                "status" to "COMPLETED",
                                "note" to "${tournament.matchCode} • Rank #${entry.rank} • ${entry.kills} kills • $totalPts pts",
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.update(
                        db.collection("users").document(reg.userId),
                        mapOf(
                            "matchesPlayed" to FieldValue.increment(1L),
                            "totalKills" to FieldValue.increment(entry.kills),
                            "totalWon" to FieldValue.increment(totalWon),
                            "totalBooyahs" to FieldValue.increment(if (entry.rank == 1L) 1L else 0L),
                            "xp" to FieldValue.increment(50L + entry.kills * 10L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.set(
                        db.collection("leaderboard").document(reg.userId),
                        mapOf(
                            "userId" to reg.userId,
                            "ign" to reg.ign,
                            "ffUid" to reg.ffUid,
                            "matchesPlayed" to FieldValue.increment(1L),
                            "kills" to FieldValue.increment(entry.kills),
                            "booyahs" to FieldValue.increment(if (entry.rank == 1L) 1L else 0L),
                            "earnings" to FieldValue.increment(totalWon),
                            "seasonPoints" to FieldValue.increment(totalPts * 2L + if (entry.rank == 1L) 50L else 0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        ),
                        com.google.firebase.firestore.SetOptions.merge()
                    )
                    batch.set(
                        db.collection("notifications").document(),
                        mapOf(
                            "userId" to reg.userId,
                            "title" to if (entry.rank == 1L) "BOOYAH! ৳$totalWon Credited • ${tournament.matchCode}" else "Results Published • ৳$totalWon Won",
                            "body" to "Rank #${entry.rank} • ${entry.kills} kills • $totalPts pts. Winnings added to Winning Balance.",
                            "type" to "RESULT",
                            "tournamentId" to tournament.id,
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            writeAudit("BULK_RESULT_PAY", tournament.matchCode, "Published & paid ${entries.size} player(s)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "tournaments/${tournament.id}/standings")
            Result.failure(e)
        }
    }

    fun buildResultsCsv(tournament: Tournament, regs: List<Registration>): String {
        val header = "Match,Rank,IGN,FF_UID,Kills,PlacementPts,KillPts,TotalPts,TotalWon_BDT,Status"
        val rows = regs.sortedWith(compareBy<Registration> { if (it.rank > 0L) it.rank else 999L }.thenBy { it.slotNumber })
            .map { r ->
                val pPts = if (r.placementPoints > 0L) r.placementPoints else placementPointsForRank(r.rank)
                val kPts = if (r.killPoints > 0L) r.killPoints else r.kills
                val tPts = if (r.totalPoints > 0L) r.totalPoints else (pPts + kPts)
                "${tournament.matchCode},${r.rank},\"${r.ign.replace("\"", "")}\",${r.ffUid},${r.kills},$pPts,$kPts,$tPts,${r.totalWon},${r.status}"
            }
        return (listOf(header) + rows).joinToString("\n")
    }

    suspend fun deleteTournament(tournament: Tournament): Result<Unit> {
        return try {
            val batch = db.batch()
            batch.delete(db.collection("tournaments").document(tournament.id))
            batch.delete(db.collection("room_vaults").document(tournament.id))
            batch.commit().await()
            writeAudit("DELETE_TOURNAMENT", tournament.matchCode, tournament.title)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "tournaments/${tournament.id}")
            Result.failure(e)
        }
    }

    suspend fun createPromoCode(
        rawCode: String,
        bonusAmount: Long,
        maxUses: Long,
        note: String
    ): Result<Unit> {
        val code = rawCode.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
        return try {
            require(code.length in 2..30) { "Promo code must be 2–30 characters." }
            require(bonusAmount in 1L..1000L) { "Bonus must be ৳1–৳1,000." }
            require(maxUses >= 1L) { "Max uses must be at least 1." }
            db.collection("promo_codes").document(code).set(
                mapOf(
                    "code" to code,
                    "bonusAmount" to bonusAmount,
                    "maxUses" to maxUses,
                    "usedCount" to 0L,
                    "active" to true,
                    "expiresAtMillis" to 0L,
                    "note" to note.trim().take(150),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAudit("CREATE_PROMO", code, "৳$bonusAmount × $maxUses uses")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "promo_codes/$code")
            Result.failure(e)
        }
    }

    suspend fun togglePromoCode(promo: PromoCode, active: Boolean): Result<Unit> {
        return try {
            db.collection("promo_codes").document(promo.code).update("active", active).await()
            writeAudit(if (active) "ENABLE_PROMO" else "PAUSE_PROMO", promo.code)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "promo_codes/${promo.code}")
            Result.failure(e)
        }
    }

    suspend fun deletePromoCode(code: String): Result<Unit> {
        return try {
            db.collection("promo_codes").document(code).delete().await()
            writeAudit("DELETE_PROMO", code)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "promo_codes/$code")
            Result.failure(e)
        }
    }

    suspend fun updateAppSettings(settings: AppSettings): Result<Unit> {
        return try {
            db.collection("app_settings").document("main").set(
                mapOf(
                    "bkashNumber" to settings.bkashNumber.trim(),
                    "bkashType" to settings.bkashType,
                    "nagadNumber" to settings.nagadNumber.trim(),
                    "nagadType" to settings.nagadType,
                    "rocketNumber" to settings.rocketNumber.trim(),
                    "rocketType" to settings.rocketType,
                    "upayNumber" to settings.upayNumber.trim(),
                    "upayType" to settings.upayType,
                    "paymentInstructions" to settings.paymentInstructions.take(480),
                    "autoGatewayEnabled" to settings.autoGatewayEnabled,
                    "gatewayProvider" to settings.gatewayProvider,
                    "minDeposit" to settings.minDeposit.coerceAtLeast(1L),
                    "maxDeposit" to settings.maxDeposit.coerceAtLeast(settings.minDeposit.coerceAtLeast(1L)),
                    "minWithdraw" to settings.minWithdraw.coerceAtLeast(1L),
                    "maxWithdraw" to settings.maxWithdraw.coerceAtLeast(settings.minWithdraw.coerceAtLeast(1L)),
                    "withdrawFeePercent" to settings.withdrawFeePercent.coerceIn(0L, 30L),
                    "referralBonus" to settings.referralBonus.coerceAtLeast(0L),
                    "maintenanceMode" to settings.maintenanceMode,
                    "announcement" to settings.announcement.take(280),
                    "whatsappUrl" to settings.whatsappUrl.trim(),
                    "telegramUrl" to settings.telegramUrl.trim(),
                    "totalPaidOut" to settings.totalPaidOut.coerceAtLeast(0L),
                    "demoPurged" to true,
                    "latestVersionCode" to settings.latestVersionCode.coerceAtLeast(1L),
                    "latestVersionName" to settings.latestVersionName.trim().ifBlank { "1.0" }.take(24),
                    "updateDownloadUrl" to settings.updateDownloadUrl.trim().take(280),
                    "updateFeedUrl" to settings.updateFeedUrl.trim().take(280),
                    "updateSha256" to settings.updateSha256.trim().take(80),
                    "forceUpdate" to settings.forceUpdate,
                    "updateNotesBn" to settings.updateNotesBn.trim().take(380),
                    "updateNotesEn" to settings.updateNotesEn.trim().take(380),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAudit("UPDATE_SETTINGS", "app_settings/main", "Updated live app/payment/version config")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_settings/main")
            Result.failure(e)
        }
    }

    suspend fun toggleUserBan(targetUser: UserProfile, ban: Boolean, reason: String): Result<Unit> {
        return try {
            db.collection("users").document(targetUser.userId).update(
                mapOf("banned" to ban, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            writeAudit(if (ban) "BAN_USER" else "UNBAN_USER", targetUser.ign, reason)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${targetUser.userId}")
            Result.failure(e)
        }
    }

    suspend fun assignMatchHost(targetUser: UserProfile, makeHost: Boolean): Result<Unit> {
        return try {
            val adminUid = auth.currentUser?.uid ?: error("Not signed in")
            val batch = db.batch()
            if (makeHost) {
                batch.set(
                    db.collection("admins").document(targetUser.userId),
                    mapOf(
                        "role" to "match_host",
                        "email" to targetUser.email,
                        "assignedBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("users").document(targetUser.userId),
                    mapOf("role" to "match_host", "updatedAt" to FieldValue.serverTimestamp())
                )
            } else {
                batch.delete(db.collection("admins").document(targetUser.userId))
                batch.update(
                    db.collection("users").document(targetUser.userId),
                    mapOf("role" to "player", "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
            writeAudit(if (makeHost) "ASSIGN_HOST" else "REVOKE_HOST", targetUser.email)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "admins/${targetUser.userId}")
            Result.failure(e)
        }
    }

    suspend fun adjustUserBalance(targetUser: UserProfile, deltaDeposit: Long, reason: String): Result<Unit> {
        return try {
            require(reason.isNotBlank()) { "Adjustment reason is mandatory." }
            val batch = db.batch()
            batch.update(
                db.collection("wallets").document(targetUser.userId),
                mapOf(
                    "depositBalance" to FieldValue.increment(deltaDeposit),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("transactions").document(),
                mapOf(
                    "userId" to targetUser.userId,
                    "userIgn" to targetUser.ign,
                    "type" to if (deltaDeposit >= 0) "BONUS" else "ENTRY_FEE",
                    "method" to "WALLET",
                    "amount" to kotlin.math.abs(deltaDeposit),
                    "status" to "COMPLETED",
                    "note" to "Admin adjust: $reason",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            writeAudit("ADJUST_BALANCE", targetUser.ign, "৳$deltaDeposit: $reason")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "wallets/${targetUser.userId}")
            Result.failure(e)
        }
    }

    suspend fun replyTicket(ticket: Ticket, reply: String): Result<Unit> {
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("tickets").document(ticket.id),
                mapOf(
                    "reply" to reply.trim(),
                    "status" to "REPLIED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("notifications").document(),
                mapOf(
                    "userId" to ticket.userId,
                    "title" to "Support Reply • ${ticket.subject}",
                    "body" to reply.trim().take(200),
                    "type" to "SYSTEM",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            writeAudit("REPLY_TICKET", ticket.id, reply.take(80))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "tickets/${ticket.id}")
            Result.failure(e)
        }
    }

    suspend fun resolveDispute(dispute: Dispute, status: String, note: String): Result<Unit> {
        return try {
            db.collection("disputes").document(dispute.id).update(
                mapOf(
                    "status" to status,
                    "adminNote" to note.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAudit("RESOLVE_DISPUTE", dispute.id, "$status: $note")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "disputes/${dispute.id}")
            Result.failure(e)
        }
    }

    suspend fun sendBroadcast(title: String, body: String): Result<Unit> {
        return try {
            db.collection("notifications").document().set(
                mapOf(
                    "userId" to "ALL",
                    "title" to title.trim().take(110),
                    "body" to body.trim().take(380),
                    "type" to "PROMO",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAudit("BROADCAST", "ALL", title)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
            Result.failure(e)
        }
    }

    suspend fun purgeDemoDataNow(): Result<Int> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return SeedData.purgeDemoDataOnce(db, uid, force = true)
    }
}
