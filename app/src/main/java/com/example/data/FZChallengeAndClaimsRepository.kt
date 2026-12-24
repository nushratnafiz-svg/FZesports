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
import kotlin.math.abs

class FZChallengeAndClaimsRepository(private val db: FirebaseFirestore) {

    fun observeAllTournamentsForStaff(): Flow<List<Tournament>> =
        db.collection("tournaments")
            .snapshots()
            .map { snap ->
                snap.toObjects(Tournament::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeModeTemplates(): Flow<List<ModeTemplate>> =
        db.collection("mode_templates")
            .snapshots()
            .map { snap ->
                snap.toObjects(ModeTemplate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeChallenges(): Flow<List<Challenge>> =
        db.collection("challenges")
            .snapshots()
            .map { snap ->
                snap.toObjects(Challenge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeVictoryClaimsForStaff(): Flow<List<VictoryClaim>> =
        db.collection("victory_claims")
            .snapshots()
            .map { snap ->
                snap.toObjects(VictoryClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeMyVictoryClaims(uid: String): Flow<List<VictoryClaim>> =
        db.collection("victory_claims")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(VictoryClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observePlatformRevenue(): Flow<List<PlatformRevenue>> =
        db.collection("platform_revenue")
            .snapshots()
            .map { snap ->
                snap.toObjects(PlatformRevenue::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    suspend fun saveModeTemplate(
        adminUid: String,
        adminEmail: String,
        template: ModeTemplate
    ): Result<Unit> = runCatching {
        val catKey = template.category.ifBlank { "BR_SQUAD" }
        val minP = template.minPlayers.coerceAtLeast(2L)
        val maxP = template.maxPlayers.coerceAtLeast(minP)
        val holders = template.prizeHoldersCount.coerceIn(1L, 5L)
        db.collection("mode_templates").document(catKey).set(
            mapOf(
                "category" to catKey,
                "minPlayers" to minP,
                "maxPlayers" to maxP,
                "prizeHoldersCount" to holders,
                "prizeSplitRatios" to template.prizeSplitRatios.take(5),
                "defaultEntryFee" to template.defaultEntryFee.coerceAtLeast(0L),
                "defaultPrizePool" to template.defaultPrizePool.coerceAtLeast(0L),
                "defaultPerKill" to template.defaultPerKill.coerceAtLeast(0L),
                "hp" to template.hp.coerceAtLeast(100L),
                "limitedAmmo" to template.limitedAmmo,
                "characterSkill" to template.characterSkill,
                "gunAttributes" to template.gunAttributes,
                "roomType" to template.roomType.take(40),
                "winnerUnitEn" to template.winnerUnitEn.take(20),
                "winnerUnitBn" to template.winnerUnitBn.take(20),
                "rulesBn" to template.rulesBn.take(1500),
                "rulesEn" to template.rulesEn.take(1500),
                "paymentGuideBn" to template.paymentGuideBn.take(1000),
                "paymentGuideEn" to template.paymentGuideEn.take(1000),
                "claimGuideBn" to template.claimGuideBn.take(1000),
                "claimGuideEn" to template.claimGuideEn.take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAudit(adminUid, adminEmail, "UPDATE_MODE_DEFAULT", catKey, "Updated permanent rules/min/prize template")
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun saveTournamentWithTiers(
        adminUid: String,
        adminEmail: String,
        existingId: String?,
        title: String,
        matchCode: String,
        category: MatchCategory,
        mapName: String,
        prizePool: Long,
        perKill: Long,
        entryFee: Long,
        minPlayers: Long,
        maxPlayers: Long,
        startInHours: Long,
        hp: Long,
        limitedAmmo: Boolean,
        characterSkill: Boolean,
        roomType: String,
        roomId: String,
        roomPass: String,
        prizeHoldersCount: Int,
        prizeTiers: List<PrizeTier>,
        rulesBn: String,
        rulesEn: String,
        paymentGuideBn: String,
        paymentGuideEn: String,
        claimGuideBn: String,
        claimGuideEn: String,
        isAdminChallenge: Boolean,
        saveAsDraft: Boolean
    ): Result<String> = runCatching {
        val cleanTitle = title.trim()
        require(cleanTitle.length >= 2) { "Enter a valid match title." }
        val cleanCode = matchCode.trim().uppercase(Locale.ROOT).replace(Regex("[^A-Z0-9_-]"), "").ifBlank {
            "FZ${1000 + abs(cleanTitle.hashCode() % 8999)}"
        }
        val safeMin = minPlayers.coerceAtLeast(2L)
        val safeMax = maxPlayers.coerceAtLeast(safeMin)
        val status = if (saveAsDraft) "DRAFT" else "UPCOMING"
        val tRef = if (!existingId.isNullOrBlank()) {
            db.collection("tournaments").document(existingId)
        } else {
            db.collection("tournaments").document()
        }
        val safeTiers = prizeTiers.take(5)
        val data = mutableMapOf<String, Any>(
            "matchCode" to cleanCode.take(24),
            "title" to cleanTitle.take(120),
            "category" to category.name,
            "mapName" to mapName.take(40),
            "status" to status,
            "startTimeMillis" to (System.currentTimeMillis() + startInHours.coerceAtLeast(1L) * 3_600_000L),
            "prizePool" to prizePool.coerceAtLeast(0L),
            "perKill" to perKill.coerceAtLeast(0L),
            "entryFee" to entryFee.coerceAtLeast(0L),
            "minPlayers" to safeMin,
            "maxPlayers" to safeMax,
            "perspective" to "TPP",
            "hp" to hp,
            "limitedAmmo" to limitedAmmo,
            "characterSkill" to characterSkill,
            "gunAttributes" to false,
            "loadout" to "Standard",
            "deviceRule" to "Mobile Only",
            "roomType" to roomType.take(40),
            "rulesNote" to rulesEn.take(1500),
            "customRulesBn" to rulesBn.take(1500),
            "customRulesEn" to rulesEn.take(1500),
            "paymentGuideBn" to paymentGuideBn.take(1000),
            "paymentGuideEn" to paymentGuideEn.take(1000),
            "claimGuideBn" to claimGuideBn.take(1000),
            "claimGuideEn" to claimGuideEn.take(1000),
            "prizeHoldersCount" to prizeHoldersCount.toLong().coerceIn(1L, 5L),
            "prizeTiers" to prizeTierListToMaps(safeTiers),
            "isAdminChallenge" to isAdminChallenge,
            "createdBy" to adminUid,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (existingId.isNullOrBlank()) {
            data["joinedCount"] = 0L
            data["waitlistCount"] = 0L
            data["roomReleased"] = false
            data["createdAt"] = FieldValue.serverTimestamp()
            tRef.set(data).await()
        } else {
            tRef.set(data, SetOptions.merge()).await()
        }

        if (roomId.isNotBlank() || roomPass.isNotBlank()) {
            db.collection("room_vaults").document(tRef.id).set(
                mapOf(
                    "tournamentId" to tRef.id,
                    "roomId" to roomId.trim().take(40),
                    "roomPassword" to roomPass.trim().take(40),
                    "released" to false,
                    "allowedUids" to emptyList<String>(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
        }

        if (!saveAsDraft) {
            db.collection("notifications").document().set(
                mapOf(
                    "userId" to "ALL",
                    "title" to if (isAdminChallenge) "New Admin Challenge!" else "New Match Live: $cleanTitle",
                    "body" to "${category.label} • $mapName • Prize ৳$prizePool • Entry ৳$entryFee",
                    "type" to if (isAdminChallenge) "CHALLENGE" else "MATCH_NEW",
                    "tournamentId" to tRef.id,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        logAudit(
            adminUid,
            adminEmail,
            if (saveAsDraft) "SAVE_DRAFT_MATCH" else "PUBLISH_MATCH",
            tRef.id,
            "$cleanTitle • Prize ৳$prizePool • Tiers=${safeTiers.size}"
        )
        tRef.id
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun publishDraftTournament(
        adminUid: String,
        adminEmail: String,
        tournament: Tournament
    ): Result<Unit> = runCatching {
        db.collection("tournaments").document(tournament.id).update(
            mapOf(
                "status" to "UPCOMING",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        db.collection("notifications").document().set(
            mapOf(
                "userId" to "ALL",
                "title" to "New Match Live: ${tournament.title}",
                "body" to "${tournament.parsedCategory.label} • ${tournament.mapName} • Prize ৳${tournament.prizePool}",
                "type" to "MATCH_NEW",
                "tournamentId" to tournament.id,
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAudit(adminUid, adminEmail, "PUBLISH_DRAFT", tournament.id, tournament.title)
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun createPlayerChallenge(
        profile: UserProfile,
        mode: MatchCategory,
        mapName: String,
        title: String,
        entryStake: Long,
        rulesBn: String,
        rulesEn: String
    ): Result<String> = runCatching {
        require(entryStake >= 10L) { "Minimum challenge stake is ৳10." }
        val uid = profile.userId.ifBlank { profile.id }
        val cleanTitle = title.trim().ifBlank { "${profile.ign} ${mode.shortTag} Challenge" }
        val totalPot = entryStake * 2L
        val feePercent = 10L
        val feeAmount = (totalPot * feePercent) / 100L
        val winnerPrize = totalPot - feeAmount

        val walletRef = db.collection("wallets").document(uid)
        val userRef = db.collection("users").document(uid)
        val chRef = db.collection("challenges").document()

        db.runTransaction { tx ->
            val walletSnap = tx.get(walletRef)
            if (!walletSnap.exists()) {
                throw IllegalStateException("FZ Wallet not ready yet.")
            }
            val userSnap = tx.get(userRef)
            var dep = walletSnap.getLong("depositBalance") ?: 0L
            var win = walletSnap.getLong("winningBalance") ?: 0L
            var bon = walletSnap.getLong("bonusBalance") ?: 0L
            val available = dep + win + bon
            if (available < entryStake) {
                throw IllegalStateException("Insufficient FZ Wallet balance (need ৳$entryStake, have ৳$available).")
            }
            var rem = entryStake
            val fromBon = minOf(bon, rem); bon -= fromBon; rem -= fromBon
            val fromDep = minOf(dep, rem); dep -= fromDep; rem -= fromDep
            val fromWin = minOf(win, rem); win -= fromWin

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
                        "luckySpendBdt" to (curSpend + entryStake),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            tx.set(
                chRef,
                mapOf(
                    "challengeType" to "PLAYER",
                    "title" to cleanTitle.take(120),
                    "mode" to mode.name,
                    "mapName" to mapName.take(40),
                    "creatorUid" to uid,
                    "creatorIgn" to profile.ign.take(40),
                    "creatorFfUid" to profile.ffUid.take(20),
                    "opponentUid" to "",
                    "opponentIgn" to "",
                    "opponentFfUid" to "",
                    "entryStake" to entryStake,
                    "totalPot" to totalPot,
                    "platformFeePercent" to feePercent,
                    "platformFeeAmount" to feeAmount,
                    "winnerPrize" to winnerPrize,
                    "rulesBn" to rulesBn.take(1500),
                    "rulesEn" to rulesEn.take(1500),
                    "roomId" to "",
                    "roomPassword" to "",
                    "status" to "OPEN",
                    "winnerUid" to "",
                    "winnerIgn" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                db.collection("transactions").document(),
                mapOf(
                    "userId" to uid,
                    "userIgn" to profile.ign,
                    "type" to "ENTRY_FEE",
                    "method" to "WALLET",
                    "amount" to entryStake,
                    "status" to "COMPLETED",
                    "note" to "Challenge escrow: $cleanTitle",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()

        db.collection("notifications").document().set(
            mapOf(
                "userId" to "ALL",
                "title" to "New Player Challenge: ৳$winnerPrize Prize",
                "body" to "${profile.ign} opened a ${mode.label} challenge on $mapName (Entry ৳$entryStake).",
                "type" to "CHALLENGE",
                "tournamentId" to chRef.id,
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        chRef.id
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun createAdminChallenge(
        adminUid: String,
        adminEmail: String,
        mode: MatchCategory,
        mapName: String,
        title: String,
        prizePool: Long,
        entryStake: Long,
        rulesBn: String,
        rulesEn: String
    ): Result<String> = runCatching {
        val cleanTitle = title.trim()
        require(cleanTitle.length >= 2) { "Enter a valid challenge title." }
        val totalPot = if (prizePool > 0L) prizePool else entryStake * 2L
        val chRef = db.collection("challenges").document()
        chRef.set(
            mapOf(
                "challengeType" to "ADMIN",
                "title" to cleanTitle.take(120),
                "mode" to mode.name,
                "mapName" to mapName.take(40),
                "creatorUid" to adminUid,
                "creatorIgn" to "FZ Official",
                "creatorFfUid" to "ADMIN",
                "opponentUid" to "",
                "opponentIgn" to "",
                "opponentFfUid" to "",
                "entryStake" to entryStake.coerceAtLeast(0L),
                "totalPot" to totalPot.coerceAtLeast(0L),
                "platformFeePercent" to 0L,
                "platformFeeAmount" to 0L,
                "winnerPrize" to totalPot.coerceAtLeast(0L),
                "rulesBn" to rulesBn.take(1500),
                "rulesEn" to rulesEn.take(1500),
                "roomId" to "",
                "roomPassword" to "",
                "status" to "OPEN",
                "winnerUid" to "",
                "winnerIgn" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        db.collection("notifications").document().set(
            mapOf(
                "userId" to "ALL",
                "title" to "Special Admin Challenge: $cleanTitle",
                "body" to "${mode.label} • $mapName • Win ৳$totalPot!",
                "type" to "CHALLENGE",
                "tournamentId" to chRef.id,
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAudit(adminUid, adminEmail, "CREATE_ADMIN_CHALLENGE", chRef.id, "$cleanTitle • ৳$totalPot")
        chRef.id
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun acceptChallenge(profile: UserProfile, challenge: Challenge): Result<Unit> = runCatching {
        val uid = profile.userId.ifBlank { profile.id }
        require(challenge.creatorUid != uid) { "You cannot accept your own challenge." }
        val stake = challenge.entryStake
        val chRef = db.collection("challenges").document(challenge.id)
        val walletRef = db.collection("wallets").document(uid)
        val userRef = db.collection("users").document(uid)

        db.runTransaction { tx ->
            val chSnap = tx.get(chRef)
            if (!chSnap.exists() || chSnap.getString("status") != "OPEN") {
                throw IllegalStateException("This challenge is no longer open.")
            }
            if (stake > 0L) {
                val wSnap = tx.get(walletRef)
                if (!wSnap.exists()) throw IllegalStateException("FZ Wallet not ready yet.")
                val uSnap = tx.get(userRef)
                var dep = wSnap.getLong("depositBalance") ?: 0L
                var win = wSnap.getLong("winningBalance") ?: 0L
                var bon = wSnap.getLong("bonusBalance") ?: 0L
                val avail = dep + win + bon
                if (avail < stake) {
                    throw IllegalStateException("Insufficient FZ Wallet balance (need ৳$stake, have ৳$avail).")
                }
                var rem = stake
                val fromBon = minOf(bon, rem); bon -= fromBon; rem -= fromBon
                val fromDep = minOf(dep, rem); dep -= fromDep; rem -= fromDep
                val fromWin = minOf(win, rem); win -= fromWin
                tx.update(
                    walletRef,
                    mapOf(
                        "depositBalance" to dep,
                        "winningBalance" to win,
                        "bonusBalance" to bon,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (uSnap.exists()) {
                    val curSpend = uSnap.getLong("luckySpendBdt") ?: 0L
                    tx.update(
                        userRef,
                        mapOf(
                            "luckySpendBdt" to (curSpend + stake),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            tx.update(
                chRef,
                mapOf(
                    "opponentUid" to uid,
                    "opponentIgn" to profile.ign.take(40),
                    "opponentFfUid" to profile.ffUid.take(20),
                    "status" to "ACCEPTED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (stake > 0L) {
                tx.set(
                    db.collection("transactions").document(),
                    mapOf(
                        "userId" to uid,
                        "userIgn" to profile.ign,
                        "type" to "ENTRY_FEE",
                        "method" to "WALLET",
                        "amount" to stake,
                        "status" to "COMPLETED",
                        "note" to "Accepted challenge: ${challenge.title}",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }.await()

        db.collection("notifications").document().set(
            mapOf(
                "userId" to challenge.creatorUid,
                "title" to "Challenge Accepted!",
                "body" to "${profile.ign} accepted '${challenge.title}'. Play and submit Victory Claim!",
                "type" to "CHALLENGE_JOIN",
                "tournamentId" to challenge.id,
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun cancelOpenChallenge(profile: UserProfile, challenge: Challenge): Result<Unit> = runCatching {
        val uid = profile.userId.ifBlank { profile.id }
        val chRef = db.collection("challenges").document(challenge.id)
        val walletRef = db.collection("wallets").document(uid)

        db.runTransaction { tx ->
            val chSnap = tx.get(chRef)
            if (!chSnap.exists() || chSnap.getString("status") != "OPEN") {
                throw IllegalStateException("Only open challenges can be canceled.")
            }
            if (chSnap.getString("creatorUid") != uid) {
                throw IllegalStateException("Only the creator can cancel this challenge.")
            }
            val stake = chSnap.getLong("entryStake") ?: 0L
            tx.update(
                chRef,
                mapOf(
                    "status" to "CANCELED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (stake > 0L) {
                val wSnap = tx.get(walletRef)
                val dep = wSnap.getLong("depositBalance") ?: 0L
                tx.update(
                    walletRef,
                    mapOf(
                        "depositBalance" to dep + stake,
                        "lastRefundChallengeId" to challenge.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    db.collection("transactions").document(),
                    mapOf(
                        "userId" to uid,
                        "userIgn" to profile.ign,
                        "type" to "REFUND",
                        "method" to "WALLET",
                        "amount" to stake,
                        "status" to "COMPLETED",
                        "note" to "Canceled open challenge refund: ${challenge.title}",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }.await()
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun updateChallengeRoom(
        adminUid: String,
        adminEmail: String,
        challenge: Challenge,
        roomId: String,
        roomPass: String
    ): Result<Unit> = runCatching {
        db.collection("challenges").document(challenge.id).update(
            mapOf(
                "roomId" to roomId.trim().take(40),
                "roomPassword" to roomPass.trim().take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        listOf(challenge.creatorUid, challenge.opponentUid).filter { it.isNotBlank() && it != adminUid }.distinct().forEach { targetUid ->
            db.collection("notifications").document().set(
                mapOf(
                    "userId" to targetUid,
                    "title" to "Challenge Room Ready!",
                    "body" to "${challenge.title}: Room ID $roomId",
                    "type" to "ROOM",
                    "tournamentId" to challenge.id,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        logAudit(adminUid, adminEmail, "CHALLENGE_ROOM_SET", challenge.id, "Room ID: $roomId")
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun submitVictoryClaim(
        profile: UserProfile,
        sourceType: String,
        sourceId: String,
        sourceTitle: String,
        category: String,
        ffUid: String,
        ign: String,
        claimedRank: Long,
        claimedKills: Long,
        screenshotData: String
    ): Result<String> = runCatching {
        val cleanUid = ffUid.trim()
        val cleanIgn = ign.trim()
        require(cleanUid.length in 5..20) { "Enter a valid Free Fire UID (5–20 digits)." }
        require(cleanIgn.length in 1..40) { "Enter your in-game name." }
        require(screenshotData.length >= 20) { "Attach your Victory screenshot proof." }

        val userId = profile.userId.ifBlank { profile.id }
        val claimRef = db.collection("victory_claims").document()
        claimRef.set(
            mapOf(
                "sourceType" to sourceType,
                "sourceId" to sourceId,
                "sourceTitle" to sourceTitle.take(140),
                "category" to category.take(40),
                "userId" to userId,
                "ign" to cleanIgn,
                "ffUid" to cleanUid,
                "claimedRank" to claimedRank.coerceIn(1L, 5L),
                "claimedKills" to claimedKills.coerceIn(0L, 60L),
                "screenshotData" to screenshotData,
                "status" to "PENDING",
                "awardedPrize" to 0L,
                "adminNote" to "",
                "processedBy" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (sourceType == "CHALLENGE") {
            runCatching {
                db.collection("challenges").document(sourceId).update(
                    mapOf("status" to "CLAIM_PENDING", "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
        }

        db.collection("notifications").document().set(
            mapOf(
                "userId" to userId,
                "title" to "Victory Claim Submitted",
                "body" to "Claim for '$sourceTitle' sent for Admin screenshot verification.",
                "type" to "CLAIM",
                "tournamentId" to sourceId,
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        claimRef.id
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun reviewVictoryClaim(
        adminUid: String,
        adminEmail: String,
        claim: VictoryClaim,
        approve: Boolean,
        finalRank: Long,
        finalKills: Long,
        finalPrize: Long,
        adminNote: String
    ): Result<Unit> = runCatching {
        val claimRef = db.collection("victory_claims").document(claim.id)
        if (!approve) {
            claimRef.update(
                mapOf(
                    "status" to "REJECTED",
                    "adminNote" to adminNote.take(300),
                    "processedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("notifications").document().set(
                mapOf(
                    "userId" to claim.userId,
                    "title" to "Victory Claim Rejected",
                    "body" to "${claim.sourceTitle}: ${adminNote.ifBlank { "Screenshot did not pass verification." }}",
                    "type" to "CLAIM",
                    "tournamentId" to claim.sourceId,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit(adminUid, adminEmail, "REJECT_VICTORY_CLAIM", claim.id, adminNote)
            return@runCatching
        }

        val safePrize = finalPrize.coerceAtLeast(0L)
        val safeKills = finalKills.coerceAtLeast(0L)
        val safeRank = finalRank.coerceIn(1L, 5L)
        val isBooyah = safeRank == 1L
        val modeKey = if (claim.sourceType == "CHALLENGE") "CHALLENGE" else claim.category.ifBlank { "BR_SQUAD" }

        val walletRef = db.collection("wallets").document(claim.userId)
        val userRef = db.collection("users").document(claim.userId)
        val lbRef = db.collection("leaderboard").document(claim.userId)
        val settingsRef = db.collection("app_settings").document("main")
        val chRef = if (claim.sourceType == "CHALLENGE") db.collection("challenges").document(claim.sourceId) else null

        db.runTransaction { tx ->
            val claimSnap = tx.get(claimRef)
            if (claimSnap.getString("status") == "APPROVED") {
                throw IllegalStateException("This claim has already been approved and paid.")
            }
            val wSnap = tx.get(walletRef)
            val uSnap = tx.get(userRef)
            val lbSnap = tx.get(lbRef)
            val setSnap = tx.get(settingsRef)
            val chSnap = chRef?.let { tx.get(it) }

            // 1. Update claim
            tx.update(
                claimRef,
                mapOf(
                    "status" to "APPROVED",
                    "awardedPrize" to safePrize,
                    "claimedRank" to safeRank,
                    "claimedKills" to safeKills,
                    "adminNote" to adminNote.take(300),
                    "processedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // 2. Credit winner wallet
            val curWin = wSnap.getLong("winningBalance") ?: 0L
            tx.set(
                walletRef,
                mapOf(
                    "userId" to claim.userId,
                    "walletId" to (wSnap.getString("walletId") ?: "FZW-${claim.userId.take(6).uppercase(Locale.ROOT)}"),
                    "depositBalance" to (wSnap.getLong("depositBalance") ?: 0L),
                    "winningBalance" to (curWin + safePrize),
                    "bonusBalance" to (wSnap.getLong("bonusBalance") ?: 0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )

            // 3. Transaction ledger row
            tx.set(
                db.collection("transactions").document(),
                mapOf(
                    "userId" to claim.userId,
                    "userIgn" to claim.ign,
                    "type" to "WINNING",
                    "method" to "WALLET",
                    "amount" to safePrize,
                    "status" to "COMPLETED",
                    "note" to "Victory Claim payout • Rank #$safeRank • ${claim.sourceTitle}",
                    "processedBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // 4. Anonymized payout ticker proof
            if (safePrize > 0L) {
                tx.set(
                    db.collection("payment_proofs").document(),
                    mapOf(
                        "maskedPhone" to "UID ***${claim.ffUid.takeLast(4)}",
                        "winnerIgn" to claim.ign,
                        "amount" to safePrize,
                        "method" to "WALLET",
                        "matchTitle" to claim.sourceTitle.take(120),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // 5. Update user profile stats
            if (uSnap.exists()) {
                tx.update(
                    userRef,
                    mapOf(
                        "matchesPlayed" to ((uSnap.getLong("matchesPlayed") ?: 0L) + 1L),
                        "totalKills" to ((uSnap.getLong("totalKills") ?: 0L) + safeKills),
                        "totalWon" to ((uSnap.getLong("totalWon") ?: 0L) + safePrize),
                        "totalBooyahs" to ((uSnap.getLong("totalBooyahs") ?: 0L) + if (isBooyah) 1L else 0L),
                        "xp" to ((uSnap.getLong("xp") ?: 0L) + 120L + safeKills * 15L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // 6. AUTO-UPDATE GLOBAL + PER-MODE LEADERBOARD
            @Suppress("UNCHECKED_CAST")
            val mKills = (lbSnap.get("modeKills") as? Map<String, Any>)?.mapValues { (it.value as? Number)?.toLong() ?: 0L }?.toMutableMap() ?: mutableMapOf()
            @Suppress("UNCHECKED_CAST")
            val mBooyahs = (lbSnap.get("modeBooyahs") as? Map<String, Any>)?.mapValues { (it.value as? Number)?.toLong() ?: 0L }?.toMutableMap() ?: mutableMapOf()
            @Suppress("UNCHECKED_CAST")
            val mEarn = (lbSnap.get("modeEarnings") as? Map<String, Any>)?.mapValues { (it.value as? Number)?.toLong() ?: 0L }?.toMutableMap() ?: mutableMapOf()
            @Suppress("UNCHECKED_CAST")
            val mMatches = (lbSnap.get("modeMatches") as? Map<String, Any>)?.mapValues { (it.value as? Number)?.toLong() ?: 0L }?.toMutableMap() ?: mutableMapOf()

            mKills[modeKey] = (mKills[modeKey] ?: 0L) + safeKills
            mBooyahs[modeKey] = (mBooyahs[modeKey] ?: 0L) + if (isBooyah) 1L else 0L
            mEarn[modeKey] = (mEarn[modeKey] ?: 0L) + safePrize
            mMatches[modeKey] = (mMatches[modeKey] ?: 0L) + 1L

            val seasonAdd = placementPointsForRank(safeRank) + safeKills
            tx.set(
                lbRef,
                mapOf(
                    "userId" to claim.userId,
                    "ign" to claim.ign,
                    "ffUid" to claim.ffUid,
                    "matchesPlayed" to ((lbSnap.getLong("matchesPlayed") ?: 0L) + 1L),
                    "kills" to ((lbSnap.getLong("kills") ?: 0L) + safeKills),
                    "booyahs" to ((lbSnap.getLong("booyahs") ?: 0L) + if (isBooyah) 1L else 0L),
                    "earnings" to ((lbSnap.getLong("earnings") ?: 0L) + safePrize),
                    "seasonPoints" to ((lbSnap.getLong("seasonPoints") ?: 0L) + seasonAdd),
                    "modeKills" to mKills,
                    "modeBooyahs" to mBooyahs,
                    "modeEarnings" to mEarn,
                    "modeMatches" to mMatches,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )

            // 7. Public standings if Tournament
            if (claim.sourceType == "TOURNAMENT") {
                val pPts = placementPointsForRank(safeRank)
                tx.set(
                    db.collection("tournaments").document(claim.sourceId).collection("standings").document(claim.userId),
                    mapOf(
                        "tournamentId" to claim.sourceId,
                        "userId" to claim.userId,
                        "ign" to claim.ign,
                        "rank" to safeRank,
                        "kills" to safeKills,
                        "placementPoints" to pPts,
                        "killPoints" to safeKills,
                        "totalPoints" to (pPts + safeKills),
                        "totalWon" to safePrize,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                )
            }

            // 8. Complete challenge + record immutable 10% platform revenue
            if (chRef != null && chSnap != null && chSnap.exists()) {
                val chType = chSnap.getString("challengeType") ?: "PLAYER"
                val totalPot = chSnap.getLong("totalPot") ?: 0L
                val feePct = chSnap.getLong("platformFeePercent") ?: 10L
                val feeAmt = chSnap.getLong("platformFeeAmount") ?: ((totalPot * feePct) / 100L)
                tx.update(
                    chRef,
                    mapOf(
                        "status" to "COMPLETED",
                        "winnerUid" to claim.userId,
                        "winnerIgn" to claim.ign,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (chType == "PLAYER" && feeAmt > 0L) {
                    tx.set(
                        db.collection("platform_revenue").document(),
                        mapOf(
                            "challengeId" to claim.sourceId,
                            "mode" to (chSnap.getString("mode") ?: modeKey),
                            "totalPot" to totalPot,
                            "feePercent" to feePct,
                            "revenueAmount" to feeAmt,
                            "winnerUid" to claim.userId,
                            "winnerIgn" to claim.ign,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            // 9. Total paid out counter
            if (setSnap.exists()) {
                tx.update(
                    settingsRef,
                    mapOf(
                        "totalPaidOut" to FieldValue.increment(safePrize),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                tx.set(
                    settingsRef,
                    mapOf(
                        "bkashNumber" to "",
                        "nagadNumber" to "",
                        "totalPaidOut" to safePrize,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }.await()

        db.collection("notifications").document().set(
            mapOf(
                "userId" to claim.userId,
                "title" to "৳$safePrize Victory Prize Paid!",
                "body" to "Your victory claim for '${claim.sourceTitle}' (Rank #$safeRank) was verified. Leaderboard updated!",
                "type" to "WINNING",
                "tournamentId" to claim.sourceId,
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAudit(adminUid, adminEmail, "APPROVE_VICTORY_CLAIM", claim.id, "Paid ৳$safePrize to ${claim.ign}")
    }.onFailure { if (it is CancellationException) throw it }

    private suspend fun logAudit(actorUid: String, actorEmail: String, action: String, target: String, reason: String) {
        runCatching {
            db.collection("audit_logs").document().set(
                mapOf(
                    "actorUid" to actorUid,
                    "actorEmail" to actorEmail,
                    "action" to action.take(80),
                    "target" to target.take(160),
                    "reason" to reason.take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }
}
