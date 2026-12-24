package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

class FZRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun <T> Flow<T>.logStreamError(op: OperationType, path: String, expectedUid: String): Flow<T> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val ex = fsError ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(ex, op, path)
            }
            throw error
        }

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logStreamError(OperationType.GET, "users/$uid", uid)

    fun observeWallet(uid: String): Flow<Wallet?> =
        db.collection("wallets").document(uid)
            .snapshots()
            .map { it.toObject(Wallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logStreamError(OperationType.GET, "wallets/$uid", uid)

    fun observeAdminRole(uid: String): Flow<String?> =
        db.collection("admins").document(uid)
            .snapshots()
            .map { snap -> snap.getString("role") }
            .catch { emit(null) }

    fun observeTournaments(uid: String): Flow<List<Tournament>> =
        db.collection("tournaments")
            .whereNotEqualTo("status", "DRAFT")
            .snapshots()
            .map { snap ->
                snap.toObjects(Tournament::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.startTimeMillis }
            }
            .logStreamError(OperationType.LIST, "tournaments", uid)

    fun observeMyRegistrations(uid: String): Flow<List<Registration>> =
        db.collection("registrations")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Registration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logStreamError(OperationType.LIST, "registrations", uid)

    fun observeMyTransactions(uid: String): Flow<List<WalletTransaction>> =
        db.collection("transactions")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logStreamError(OperationType.LIST, "transactions", uid)

    fun observeNotifications(uid: String): Flow<List<NotificationItem>> =
        db.collection("notifications")
            .whereIn("userId", listOf(uid, "ALL"))
            .snapshots()
            .map { snap ->
                snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logStreamError(OperationType.LIST, "notifications", uid)

    fun observePaymentProofs(uid: String): Flow<List<PaymentProof>> =
        db.collection("payment_proofs")
            .snapshots()
            .map { snap ->
                snap.toObjects(PaymentProof::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logStreamError(OperationType.LIST, "payment_proofs", uid)

    private fun DocumentSnapshot.toSafeLeaderboardEntry(): LeaderboardEntry? = try {
        val rawMapLong: (String) -> Map<String, Long> = { field ->
            val m = get(field) as? Map<*, *>
            m?.entries?.mapNotNull { (k, v) ->
                val key = k as? String ?: return@mapNotNull null
                val num = when (v) {
                    is Number -> v.toLong()
                    is String -> v.toLongOrNull() ?: 0L
                    else -> 0L
                }
                key to num
            }?.toMap().orEmpty()
        }
        val safeLong: (String) -> Long = { field ->
            when (val v = get(field)) {
                is Number -> v.toLong()
                is String -> v.toLongOrNull() ?: 0L
                else -> 0L
            }
        }
        LeaderboardEntry(
            id = id,
            userId = getString("userId").orEmpty(),
            ign = getString("ign").orEmpty().ifBlank { "Player" },
            ffUid = getString("ffUid").orEmpty(),
            matchesPlayed = safeLong("matchesPlayed").coerceAtLeast(0L),
            kills = safeLong("kills").coerceAtLeast(0L),
            booyahs = safeLong("booyahs").coerceAtLeast(0L),
            earnings = safeLong("earnings").coerceAtLeast(0L),
            seasonPoints = safeLong("seasonPoints").coerceAtLeast(0L),
            modeKills = rawMapLong("modeKills"),
            modeBooyahs = rawMapLong("modeBooyahs"),
            modeEarnings = rawMapLong("modeEarnings"),
            modeMatches = rawMapLong("modeMatches"),
            updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    } catch (_: Exception) {
        null
    }

    fun observeLeaderboard(uid: String): Flow<List<LeaderboardEntry>> =
        db.collection("leaderboard")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { it.toSafeLeaderboardEntry() }
                    .sortedByDescending { it.earnings }
            }
            .logStreamError(OperationType.LIST, "leaderboard", uid)

    fun observeSettings(uid: String): Flow<AppSettings> =
        db.collection("app_settings").document("main")
            .snapshots()
            .map { snap ->
                snap.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: AppSettings()
            }
            .logStreamError(OperationType.GET, "app_settings/main", uid)

    fun observeTournamentStandings(tournamentId: String, uid: String): Flow<List<TournamentStanding>> =
        db.collection("tournaments").document(tournamentId)
            .collection("standings")
            .snapshots()
            .map { snap ->
                snap.toObjects(TournamentStanding::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareByDescending<TournamentStanding> { it.totalPoints }.thenByDescending { it.kills })
            }
            .logStreamError(OperationType.LIST, "tournaments/$tournamentId/standings", uid)

    fun observeMyGuilds(uid: String): Flow<List<Guild>> =
        db.collection("guilds")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Guild::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logStreamError(OperationType.LIST, "guilds", uid)

    fun observeMyTickets(uid: String): Flow<List<Ticket>> =
        db.collection("tickets")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Ticket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logStreamError(OperationType.LIST, "tickets", uid)

    fun observeMyDisputes(uid: String): Flow<List<Dispute>> =
        db.collection("disputes")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Dispute::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logStreamError(OperationType.LIST, "disputes", uid)

    suspend fun getRoomVault(tournamentId: String): Result<RoomVault> {
        val path = "room_vaults/$tournamentId"
        return try {
            requireUserId()
            val snap = db.collection("room_vaults").document(tournamentId).get().await()
            val vault = snap.toObject(RoomVault::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Room credentials are not released yet."))
            Result.success(vault)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(IllegalStateException("Room ID & Password unlock at T-15 mins for registered players."))
        }
    }

    suspend fun autoPurgeDemoIfAdmin(isAdmin: Boolean): Result<Int> {
        if (!isAdmin) return Result.success(0)
        val uid = auth.currentUser?.uid ?: return Result.success(0)
        return SeedData.purgeDemoDataOnce(db, uid, force = false)
    }

    suspend fun savePlayerBinding(
        ign: String,
        ffUid: String,
        phone: String,
        referralCodeInput: String,
        deviceId: String
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "none"}"
        return try {
            val user = auth.currentUser ?: error("User must be signed in.")
            val uid = user.uid
            val cleanIgn = ign.trim()
            val cleanFfUid = ffUid.trim()
            val cleanPhone = phone.trim()
            require(cleanIgn.length in 2..30) { "Game Name (IGN) must be 2–30 characters." }
            require(cleanFfUid.matches(Regex("^\\d{5,15}$"))) { "Free Fire UID must be numeric (5–15 digits)." }
            require(cleanPhone.matches(Regex("^\\+?\\d{10,15}$"))) { "Enter a valid mobile number." }

            val userRef = db.collection("users").document(uid)
            val existing = userRef.get().await()
            val refCode = "FZ" + abs(uid.hashCode()).toString().takeLast(5).padStart(5, '0')
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "email" to (user.email ?: "player@fzesports.app"),
                "ign" to cleanIgn,
                "ffUid" to cleanFfUid,
                "phone" to cleanPhone,
                "deviceId" to deviceId,
                "profileComplete" to true,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (referralCodeInput.isNotBlank()) {
                payload["referredBy"] = referralCodeInput.trim().uppercase(Locale.ROOT).take(24)
            }
            if (!existing.exists()) {
                payload["role"] = "player"
                payload["banned"] = false
                payload["referralCode"] = refCode
                payload["matchesPlayed"] = 0L
                payload["totalKills"] = 0L
                payload["totalWon"] = 0L
                payload["totalBooyahs"] = 0L
                payload["xp"] = 100L
                payload["dailyStreak"] = 0L
                payload["lastCheckInDay"] = ""
                payload["preferredLang"] = "bn"
                payload["liteAnimations"] = false
                payload["soundEnabled"] = true
                payload["notificationsEnabled"] = true
                payload["createdAt"] = FieldValue.serverTimestamp()
                userRef.set(payload).await()
            } else {
                userRef.update(payload).await()
            }

            // Auto-create Official FZ Wallet at ৳0 if missing
            val walletRef = db.collection("wallets").document(uid)
            if (!walletRef.get().await().exists()) {
                val walletId = "FZW-" + abs(uid.hashCode()).toString().takeLast(6).padStart(6, '0')
                walletRef.set(
                    mapOf(
                        "userId" to uid,
                        "walletId" to walletId,
                        "depositBalance" to 0L,
                        "winningBalance" to 0L,
                        "bonusBalance" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Create/update public leaderboard entry (no PII)
            val lbRef = db.collection("leaderboard").document(uid)
            if (!lbRef.get().await().exists()) {
                lbRef.set(
                    mapOf(
                        "userId" to uid,
                        "ign" to cleanIgn,
                        "ffUid" to cleanFfUid,
                        "matchesPlayed" to 0L,
                        "kills" to 0L,
                        "booyahs" to 0L,
                        "earnings" to 0L,
                        "seasonPoints" to 10L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                lbRef.update(
                    mapOf(
                        "ign" to cleanIgn,
                        "ffUid" to cleanFfUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Sync public zero-PII player directory for E2EE chat discovery
            try {
                db.collection("player_directory").document(uid).set(
                    mapOf(
                        "userId" to uid,
                        "ign" to cleanIgn.take(40),
                        "ignLower" to cleanIgn.lowercase(Locale.ROOT).take(40),
                        "ffUid" to cleanFfUid.take(20),
                        "role" to (existing.getString("role") ?: "player"),
                        "online" to true,
                        "lastSeenAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                ).await()
            } catch (_: Exception) {
            }

            // Register PII-free referral code directory entry
            try {
                db.collection("referral_codes").document(refCode).set(
                    mapOf(
                        "userId" to uid,
                        "code" to refCode,
                        "ign" to cleanIgn.take(38),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (_: Exception) {
            }

            // Record referral tracking row on first binding if valid referrer code entered
            if (!existing.exists() && referralCodeInput.isNotBlank()) {
                val enteredCode = referralCodeInput.trim().uppercase(Locale.ROOT).take(24)
                if (enteredCode != refCode && enteredCode.matches(Regex("^[a-zA-Z0-9_-]{3,24}$"))) {
                    try {
                        val refSnap = db.collection("referral_codes").document(enteredCode).get().await()
                        val referrerUid = refSnap.getString("userId").orEmpty()
                        if (referrerUid.isNotBlank() && referrerUid != uid) {
                            val settingsSnap = try {
                                db.collection("app_settings").document("main").get().await()
                            } catch (_: Exception) { null }
                            val bonusAmt = (settingsSnap?.getLong("referralBonus") ?: 0L).coerceIn(0L, 1000L)
                            db.collection("referrals").document(uid).set(
                                mapOf(
                                    "referrerUid" to referrerUid,
                                    "referrerCode" to enteredCode,
                                    "invitedUid" to uid,
                                    "invitedIgn" to cleanIgn.take(38),
                                    "bonusAmount" to bonusAmt,
                                    "status" to "VERIFIED",
                                    "createdAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    } catch (_: Exception) {
                    }
                }
            }

            // Welcome notification on first binding
            if (!existing.exists()) {
                db.collection("notifications").document("welcome_$uid").set(
                    mapOf(
                        "userId" to uid,
                        "title" to "Welcome to FZ Esports, $cleanIgn!",
                        "body" to "Your Official FZ Wallet is active. Claim your Day 1 Daily Check-In bonus in Profile.",
                        "type" to "SYSTEM",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlayerSettings(
        ign: String,
        ffUid: String,
        phone: String,
        bkashNumber: String,
        nagadNumber: String,
        currentReferralCode: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val cleanIgn = ign.trim()
            val cleanFfUid = ffUid.trim()
            val cleanPhone = phone.trim()
            val cleanBkash = bkashNumber.trim()
            val cleanNagad = nagadNumber.trim()
            val phoneRegex = Regex("^\\+?\\d{10,15}$")

            require(cleanIgn.length in 2..30) { "Game Name (IGN) must be 2–30 characters." }
            require(cleanFfUid.matches(Regex("^\\d{5,15}$"))) { "Free Fire UID must be 5–15 digits." }
            require(cleanPhone.matches(phoneRegex)) { "Enter a valid mobile number (10–15 digits)." }
            require(cleanBkash.isEmpty() || cleanBkash.matches(phoneRegex)) { "Enter a valid bKash number (10–15 digits)." }
            require(cleanNagad.isEmpty() || cleanNagad.matches(phoneRegex)) { "Enter a valid Nagad number (10–15 digits)." }

            db.collection("users").document(uid).update(
                mapOf(
                    "ign" to cleanIgn,
                    "ffUid" to cleanFfUid,
                    "phone" to cleanPhone,
                    "bkashNumber" to cleanBkash,
                    "nagadNumber" to cleanNagad,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Best-effort sync of non-PII IGN & FF UID to public leaderboard
            try {
                val lbRef = db.collection("leaderboard").document(uid)
                if (lbRef.get().await().exists()) {
                    lbRef.update(
                        mapOf(
                            "ign" to cleanIgn.take(48),
                            "ffUid" to cleanFfUid.take(20),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }

            // Best-effort sync of non-PII IGN & FF UID to chat player_directory
            try {
                db.collection("player_directory").document(uid).set(
                    mapOf(
                        "userId" to uid,
                        "ign" to cleanIgn.take(40),
                        "ignLower" to cleanIgn.lowercase(Locale.ROOT).take(40),
                        "ffUid" to cleanFfUid.take(20),
                        "online" to true,
                        "lastSeenAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                ).await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }

            // Best-effort sync of IGN to public referral code directory
            val cleanRef = currentReferralCode.trim()
            if (cleanRef.isNotBlank() && cleanRef.matches(Regex("^[a-zA-Z0-9_-]{3,30}$"))) {
                try {
                    val refDoc = db.collection("referral_codes").document(cleanRef)
                    if (refDoc.get().await().exists()) {
                        refDoc.update("ign", cleanIgn.take(38)).await()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserPrefs(
        preferredLang: String? = null,
        liteAnimations: Boolean? = null,
        soundEnabled: Boolean? = null,
        notificationsEnabled: Boolean? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val updates = hashMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            preferredLang?.let { updates["preferredLang"] = it }
            liteAnimations?.let { updates["liteAnimations"] = it }
            soundEnabled?.let { updates["soundEnabled"] = it }
            notificationsEnabled?.let { updates["notificationsEnabled"] = it }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinTournament(
        tournament: Tournament,
        profile: UserProfile,
        teamMembers: List<String> = emptyList(),
        voucher: LuckyVoucher? = null
    ): Result<String> {
        val path = "tournaments/${tournament.id}"
        return try {
            val uid = requireUserId()
            require(!profile.banned) { "Account is restricted. Contact support." }
            val regId = "${tournament.id}_$uid"
            val regRef = db.collection("registrations").document(regId)
            val tourRef = db.collection("tournaments").document(tournament.id)
            val walletRef = db.collection("wallets").document(uid)
            val userRef = db.collection("users").document(uid)
            val voucherRef = voucher?.let {
                db.collection("users").document(uid).collection("lucky_vouchers").document(it.id)
            }

            val outcomeStatus = db.runTransaction { tx ->
                val existingReg = tx.get(regRef)
                if (existingReg.exists()) {
                    throw IllegalStateException("You are already registered for this match.")
                }
                val tourSnap = tx.get(tourRef)
                if (!tourSnap.exists()) {
                    throw IllegalStateException("This tournament no longer exists.")
                }
                val currentStatus = tourSnap.getString("status") ?: "UPCOMING"
                if (currentStatus !in setOf("UPCOMING", "FULL", "WAITLIST")) {
                    throw IllegalStateException("Registration is closed for this match.")
                }
                val joined = tourSnap.getLong("joinedCount") ?: 0L
                val maxPlayers = tourSnap.getLong("maxPlayers") ?: 48L
                val waitlist = tourSnap.getLong("waitlistCount") ?: 0L
                val fee = tourSnap.getLong("entryFee") ?: 0L
                val cat = tourSnap.getString("category") ?: tournament.category
                val isWaitlist = joined >= maxPlayers

                var usedVoucherId = ""
                var effectiveFee = fee
                if (voucherRef != null && fee > 0L) {
                    val vSnap = tx.get(voucherRef)
                    val vStatus = vSnap.getString("status").orEmpty()
                    val vCat = vSnap.getString("category").orEmpty()
                    val vMax = vSnap.getLong("maxEntryFee") ?: 0L
                    if (!vSnap.exists() || vStatus != "AVAILABLE") {
                        throw IllegalStateException("Selected Free Match Pass is no longer available.")
                    }
                    if (vCat != "ANY" && vCat != cat) {
                        throw IllegalStateException("This Free Match Pass is only valid for $vCat matches.")
                    }
                    if (fee > vMax) {
                        throw IllegalStateException("This Free Match Pass covers entries up to ৳$vMax.")
                    }
                    usedVoucherId = voucher.id
                    effectiveFee = 0L
                    tx.update(
                        voucherRef,
                        mapOf(
                            "status" to "USED",
                            "usedTournamentId" to tournament.id,
                            "usedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val walletSnap = tx.get(walletRef)
                if (!walletSnap.exists() && effectiveFee > 0L) {
                    throw IllegalStateException("Official FZ Wallet not found. Please finish profile setup first.")
                }
                val userSnap = tx.get(userRef)
                var dep = walletSnap.getLong("depositBalance") ?: 0L
                var win = walletSnap.getLong("winningBalance") ?: 0L
                var bon = walletSnap.getLong("bonusBalance") ?: 0L
                // Block BOTH paid open-slot AND Waitlist joins when balance is insufficient
                if (effectiveFee > 0L) {
                    val totalAvailable = dep + win + bon
                    if (totalAvailable < effectiveFee) {
                        throw IllegalStateException("Insufficient FZ Wallet balance (need ৳$effectiveFee, have ৳$totalAvailable). Add money first.")
                    }
                    var rem = effectiveFee
                    val fromBon = minOf(bon, rem)
                    bon -= fromBon; rem -= fromBon
                    val fromDep = minOf(dep, rem)
                    dep -= fromDep; rem -= fromDep
                    val fromWin = minOf(win, rem)
                    win -= fromWin
                    tx.update(
                        walletRef,
                        mapOf(
                            "depositBalance" to dep,
                            "winningBalance" to win,
                            "bonusBalance" to bon,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (userSnap.exists()) {
                        val curSpend = userSnap.getLong("luckySpendBdt") ?: 0L
                        tx.update(
                            userRef,
                            mapOf(
                                "luckySpendBdt" to (curSpend + effectiveFee),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                val status = if (isWaitlist) "WAITLIST" else "JOINED"
                val slotNum = if (isWaitlist) waitlist + 1L else joined + 1L
                val regPayload = hashMapOf<String, Any>(
                    "tournamentId" to tournament.id,
                    "tournamentTitle" to tournament.title,
                    "matchCode" to tournament.matchCode,
                    "category" to tournament.category,
                    "mapName" to tournament.mapName,
                    "userId" to uid,
                    "ign" to profile.ign,
                    "ffUid" to profile.ffUid,
                    "slotNumber" to slotNum,
                    "status" to status,
                    "entryPaid" to effectiveFee,
                    "teamMembers" to teamMembers.take(3),
                    "rank" to 0L,
                    "kills" to 0L,
                    "placementPoints" to 0L,
                    "killPoints" to 0L,
                    "totalPoints" to 0L,
                    "placementPrize" to 0L,
                    "killPrize" to 0L,
                    "totalWon" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (usedVoucherId.isNotBlank()) regPayload["usedVoucherId"] = usedVoucherId
                tx.set(regRef, regPayload)

                if (isWaitlist) {
                    tx.update(
                        tourRef,
                        mapOf(
                            "waitlistCount" to waitlist + 1L,
                            "status" to "WAITLIST",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val newJoined = joined + 1L
                    tx.update(
                        tourRef,
                        mapOf(
                            "joinedCount" to newJoined,
                            "status" to if (newJoined >= maxPlayers) "FULL" else "UPCOMING",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (effectiveFee > 0L) {
                    val txRef = db.collection("transactions").document()
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to uid,
                            "userIgn" to profile.ign,
                            "type" to "ENTRY_FEE",
                            "method" to "WALLET",
                            "amount" to effectiveFee,
                            "status" to "COMPLETED",
                            "note" to if (isWaitlist) "Waitlist escrow for ${tournament.matchCode} • #$slotNum"
                                      else "Entry fee for ${tournament.matchCode} • Slot #$slotNum",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                status
            }.await()

            db.collection("notifications").document().set(
                mapOf(
                    "userId" to uid,
                    "title" to if (outcomeStatus == "WAITLIST") "Added to Waitlist • ${tournament.matchCode}" else "Slot Confirmed! • ${tournament.matchCode}",
                    "body" to if (outcomeStatus == "WAITLIST") "Entry fee reserved in escrow. Refunded automatically if canceled." else "Match ticket ready! Check in at T-15 mins for Room ID & Password.",
                    "type" to "MATCH",
                    "tournamentId" to tournament.id,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(outcomeStatus)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun checkInMatch(tournamentId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val regId = "${tournamentId}_$uid"
        val path = "registrations/$regId"
        return try {
            db.collection("registrations").document(regId).update(
                mapOf("status" to "CHECKED_IN", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitDeposit(
        profile: UserProfile,
        method: TxMethod,
        amount: Long,
        senderNumber: String,
        trxId: String,
        screenshotData: String,
        minDeposit: Long,
        maxDeposit: Long
    ): Result<Unit> {
        val path = "transactions"
        return try {
            val uid = requireUserId()
            require(amount in minDeposit..maxDeposit) { "Amount must be between ৳$minDeposit and ৳$maxDeposit." }
            val cleanSender = senderNumber.trim().take(20)
            val cleanTrx = trxId.trim().uppercase(Locale.ROOT).replace(Regex("[^A-Z0-9_-]"), "").take(40)
            val cleanIgn = profile.ign.trim().take(45)
            require(cleanSender.length >= 10) { "Enter a valid sender mobile number." }
            require(cleanTrx.length in 4..40) { "Enter a valid Transaction ID (TrxID)." }
            require(screenshotData.length >= 20) { "Screenshot proof is strictly required." }
            require(screenshotData.length <= 350_000) { "Screenshot is too large after compression. Please pick a smaller image." }

            // Block >1 pending deposit at a time
            val pending = db.collection("transactions")
                .whereEqualTo("userId", uid)
                .get().await()
                .documents
                .any { it.getString("type") == "DEPOSIT" && it.getString("status") == "PENDING" }
            if (pending) {
                return Result.failure(IllegalStateException("You already have 1 pending deposit under review."))
            }

            // Duplicate TrxID guard
            val trxDoc = db.collection("used_trx_ids").document(cleanTrx)
            if (trxDoc.get().await().exists()) {
                return Result.failure(IllegalStateException("This TrxID has already been submitted."))
            }

            val batch = db.batch()
            batch.set(
                trxDoc,
                mapOf(
                    "userId" to uid,
                    "trxId" to cleanTrx,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            val txRef = db.collection("transactions").document()
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "userIgn" to cleanIgn,
                    "userPhone" to cleanSender,
                    "type" to "DEPOSIT",
                    "method" to method.name,
                    "amount" to amount,
                    "status" to "PENDING",
                    "senderNumber" to cleanSender,
                    "trxId" to cleanTrx,
                    "screenshotData" to screenshotData,
                    "note" to "Manual ${method.name} deposit request",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("notifications").document(),
                mapOf(
                    "userId" to uid,
                    "title" to "Deposit Submitted • ৳$amount",
                    "body" to "${method.name} TrxID $cleanTrx is waiting for Admin verification.",
                    "type" to "WALLET",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestWithdrawal(
        profile: UserProfile,
        method: TxMethod,
        amount: Long,
        receiverNumber: String,
        minWithdraw: Long,
        maxWithdraw: Long
    ): Result<Unit> {
        val path = "transactions"
        return try {
            val uid = requireUserId()
            require(amount in minWithdraw..maxWithdraw) { "Amount must be between ৳$minWithdraw and ৳$maxWithdraw." }
            require(receiverNumber.trim().length >= 10) { "Enter a valid ${method.name} number." }

            val walletRef = db.collection("wallets").document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(walletRef)
                val win = snap.getLong("winningBalance") ?: 0L
                if (win < amount) {
                    throw IllegalStateException("Insufficient Winning Balance (available ৳$win).")
                }
                tx.update(
                    walletRef,
                    mapOf(
                        "winningBalance" to win - amount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val txRef = db.collection("transactions").document()
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "userIgn" to profile.ign,
                        "userPhone" to receiverNumber.trim(),
                        "type" to "WITHDRAWAL",
                        "method" to method.name,
                        "amount" to amount,
                        "status" to "PENDING",
                        "senderNumber" to receiverNumber.trim(),
                        "note" to "Withdraw winnings to ${method.name}",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelPendingWithdrawal(txId: String): Result<Unit> {
        val path = "transactions/$txId"
        return try {
            requireUserId()
            db.collection("transactions").document(txId).update(
                mapOf("status" to "CANCELED", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun redeemDiamonds(
        profile: UserProfile,
        pack: DiamondPack,
        targetUid: String
    ): Result<Unit> {
        val path = "transactions"
        return try {
            val uid = requireUserId()
            require(targetUid.trim().matches(Regex("^\\d{5,15}$"))) { "Enter a valid numeric Free Fire UID." }
            val walletRef = db.collection("wallets").document(uid)
            db.runTransaction { tx ->
                val win = tx.get(walletRef).getLong("winningBalance") ?: 0L
                if (win < pack.priceBdt) {
                    throw IllegalStateException("Need ৳${pack.priceBdt} in Winning Balance.")
                }
                tx.update(
                    walletRef,
                    mapOf(
                        "winningBalance" to win - pack.priceBdt,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    db.collection("transactions").document(),
                    mapOf(
                        "userId" to uid,
                        "userIgn" to profile.ign,
                        "type" to "DIAMOND_TOPUP",
                        "method" to "DIAMOND",
                        "amount" to pack.priceBdt,
                        "status" to "PENDING",
                        "diamondPack" to pack.title,
                        "ffUid" to targetUid.trim(),
                        "note" to "${pack.title} to UID ${targetUid.trim()}",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun claimDailyCheckIn(profile: UserProfile): Result<Long> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (profile.lastCheckInDay == todayKey) {
            return Result.failure(IllegalStateException("Today's check-in bonus already claimed!"))
        }
        val path = "users/$uid"
        return try {
            val nextStreak = if (profile.dailyStreak >= 7L) 1L else profile.dailyStreak + 1L
            val reward = (5L * nextStreak).coerceAtMost(50L)
            val walletRef = db.collection("wallets").document(uid)
            val userRef = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val bon = tx.get(walletRef).getLong("bonusBalance") ?: 0L
                tx.update(
                    walletRef,
                    mapOf("bonusBalance" to bon + reward, "updatedAt" to FieldValue.serverTimestamp())
                )
                tx.update(
                    userRef,
                    mapOf(
                        "dailyStreak" to nextStreak,
                        "lastCheckInDay" to todayKey,
                        "xp" to profile.xp + 30L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    db.collection("transactions").document(),
                    mapOf(
                        "userId" to uid,
                        "userIgn" to profile.ign,
                        "type" to "BONUS",
                        "method" to "WALLET",
                        "amount" to reward,
                        "status" to "COMPLETED",
                        "note" to "Day $nextStreak Daily Check-In streak reward",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun redeemPromoCode(profile: UserProfile, rawCode: String): Result<Long> {
        val code = rawCode.trim().uppercase(Locale.ROOT).replace(Regex("[^A-Z0-9_-]"), "")
        val path = "promo_codes/$code"
        return try {
            val uid = requireUserId()
            require(code.length in 2..30) { "Enter a valid promo code." }
            val promoRef = db.collection("promo_codes").document(code)
            val redemptionRef = db.collection("promo_redemptions").document("${code}_$uid")
            val walletRef = db.collection("wallets").document(uid)

            val bonus = db.runTransaction { tx ->
                val promoSnap = tx.get(promoRef)
                if (!promoSnap.exists()) {
                    throw IllegalStateException("Promo code '$code' does not exist.")
                }
                val active = promoSnap.getBoolean("active") ?: false
                if (!active) {
                    throw IllegalStateException("Promo code '$code' is currently paused.")
                }
                val expiresAt = promoSnap.getLong("expiresAtMillis") ?: 0L
                if (expiresAt > 0L && System.currentTimeMillis() > expiresAt) {
                    throw IllegalStateException("Promo code '$code' has expired.")
                }
                val maxUses = promoSnap.getLong("maxUses") ?: 0L
                val usedCount = promoSnap.getLong("usedCount") ?: 0L
                if (usedCount >= maxUses) {
                    throw IllegalStateException("Promo code '$code' usage limit reached.")
                }
                val alreadyUsed = tx.get(redemptionRef)
                if (alreadyUsed.exists()) {
                    throw IllegalStateException("You have already redeemed '$code'.")
                }
                val walletSnap = tx.get(walletRef)
                if (!walletSnap.exists()) {
                    throw IllegalStateException("Official FZ Wallet not initialized yet.")
                }
                val bonusAmount = promoSnap.getLong("bonusAmount") ?: 0L
                val currentBonus = walletSnap.getLong("bonusBalance") ?: 0L

                tx.update(promoRef, mapOf("usedCount" to usedCount + 1L))
                tx.set(
                    redemptionRef,
                    mapOf(
                        "code" to code,
                        "userId" to uid,
                        "bonusAmount" to bonusAmount,
                        "redeemedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    walletRef,
                    mapOf(
                        "bonusBalance" to currentBonus + bonusAmount,
                        "lastPromoCode" to code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    db.collection("transactions").document(),
                    mapOf(
                        "userId" to uid,
                        "userIgn" to profile.ign,
                        "type" to "BONUS",
                        "method" to "WALLET",
                        "amount" to bonusAmount,
                        "status" to "COMPLETED",
                        "note" to "Promo code redeemed: $code",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                bonusAmount
            }.await()
            Result.success(bonus)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun generateInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars.random() }.joinToString("")
    }

    suspend fun saveGuild(
        name: String,
        tag: String,
        members: List<String>,
        existingId: String? = null,
        existingInviteCode: String = "",
        existingMemberUids: List<String> = emptyList()
    ): Result<String> {
        val path = "guilds"
        return try {
            val uid = requireUserId()
            require(name.trim().isNotBlank()) { "Squad name is required." }
            val cleanMembers = members.map { it.trim() }.filter { it.isNotBlank() }.take(6)
            val inviteCode = existingInviteCode.ifBlank { generateInviteCode() }
            val uids = (existingMemberUids + uid).distinct().take(6)
            val ref = if (existingId.isNullOrBlank()) db.collection("guilds").document()
            else db.collection("guilds").document(existingId)
            ref.set(
                mapOf(
                    "ownerId" to uid,
                    "name" to name.trim().take(48),
                    "tag" to tag.trim().uppercase(Locale.ROOT).take(10),
                    "inviteCode" to inviteCode,
                    "memberUids" to uids,
                    "members" to cleanMembers,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(inviteCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun joinGuildByCode(profile: UserProfile, rawCode: String): Result<String> {
        val code = rawCode.trim().uppercase(Locale.ROOT).replace(Regex("[^A-Z0-9]"), "")
        val path = "guilds"
        return try {
            val uid = requireUserId()
            require(code.length >= 4) { "Enter a valid squad invite code." }
            val matches = db.collection("guilds")
                .whereEqualTo("inviteCode", code)
                .limit(1)
                .get().await()
            val doc = matches.documents.firstOrNull()
                ?: return Result.failure(IllegalStateException("No squad found with code '$code'."))
            val existingUids = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
            val existingMembers = (doc.get("members") as? List<*>)?.filterIsInstance<String>().orEmpty()
            if (uid in existingUids) {
                return Result.failure(IllegalStateException("You are already in this squad."))
            }
            if (existingUids.size >= 6 || existingMembers.size >= 6) {
                return Result.failure(IllegalStateException("This squad is already full (6/6)."))
            }
            val memberLabel = profile.ign.ifBlank { "Player" }
            doc.reference.update(
                mapOf(
                    "memberUids" to (existingUids + uid).distinct().take(6),
                    "members" to (existingMembers + memberLabel).distinct().take(6),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(doc.getString("name") ?: code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitDispute(
        profile: UserProfile,
        tournamentId: String,
        reason: String,
        screenshotData: String = "",
        proofType: String = "DISPUTE",
        claimedKills: Long = 0L
    ): Result<Unit> {
        val path = "disputes"
        return try {
            val uid = requireUserId()
            require(reason.trim().length >= 3) { "Describe the issue or kill proof note." }
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "userIgn" to profile.ign,
                "tournamentId" to tournamentId,
                "proofType" to proofType,
                "claimedKills" to claimedKills.coerceIn(0L, 60L),
                "reason" to reason.trim().take(480),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (screenshotData.isNotBlank()) payload["screenshotData"] = screenshotData
            db.collection("disputes").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitTicket(profile: UserProfile, subject: String, message: String): Result<Unit> {
        val path = "tickets"
        return try {
            val uid = requireUserId()
            require(subject.trim().length >= 3) { "Subject is required." }
            require(message.trim().length >= 5) { "Message is required." }
            db.collection("tickets").document().set(
                mapOf(
                    "userId" to uid,
                    "userIgn" to profile.ign,
                    "subject" to subject.trim().take(110),
                    "message" to message.trim().take(580),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notifId: String, ownerUid: String): Result<Unit> {
        if (ownerUid == "ALL") return Result.success(Unit)
        return try {
            db.collection("notifications").document(notifId).update("read", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/$notifId")
            Result.failure(e)
        }
    }
}
