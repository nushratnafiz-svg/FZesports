package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val key: String) {
    PLAYER("player"),
    MATCH_HOST("match_host"),
    SUPER_ADMIN("super_admin");

    companion object {
        fun from(raw: String?): UserRole =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: PLAYER
    }
}

enum class MatchCategory(val label: String, val bnLabel: String, val shortTag: String) {
    BR_SOLO("BR Solo", "বিআর সোলো", "SOLO"),
    BR_DUO("BR Duo", "বিআর ডুও", "DUO"),
    BR_SQUAD("BR Squad", "বিআর স্কোয়াড", "SQUAD"),
    CLASH_SQUAD("Clash Squad", "ক্ল্যাশ স্কোয়াড", "CS"),
    LONE_WOLF("Lone Wolf", "লোন উলফ", "1v1"),
    CUSTOM("Custom Challenges", "কাস্টম চ্যালেঞ্জ", "CUSTOM"),
    FREE_GIVEAWAY("Free / Giveaway", "ফ্রি / গিভঅ্যাওয়ে", "FREE"),
    MEGA_CUP("Mega Championship", "মেগা চ্যাম্পিয়নশিপ", "MEGA");

    companion object {
        fun from(raw: String?): MatchCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BR_SQUAD
    }
}

enum class MatchStatus {
    DRAFT, UPCOMING, LIVE, FULL, WAITLIST, RESULT, CANCELED;

    companion object {
        fun from(raw: String?): MatchStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UPCOMING
    }
}

enum class TxType {
    DEPOSIT, WITHDRAWAL, ENTRY_FEE, WINNING, REFUND, BONUS, DIAMOND_TOPUP;

    companion object {
        fun from(raw: String?): TxType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DEPOSIT
    }
}

enum class TxMethod {
    BKASH, NAGAD, ROCKET, UPAY, WALLET, DIAMOND;

    companion object {
        fun from(raw: String?): TxMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BKASH
    }
}

enum class TxStatus {
    PENDING, APPROVED, REJECTED, PAID, COMPLETED, CANCELED;

    companion object {
        fun from(raw: String?): TxStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

val ALL_FF_MAPS = listOf(
    "Bermuda",
    "Bermuda Remastered",
    "Purgatory",
    "Kalahari",
    "Alpine",
    "NeXTerra"
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val ign: String = "",
    val ffUid: String = "",
    val phone: String = "",
    val bkashNumber: String = "",
    val nagadNumber: String = "",
    val deviceId: String = "",
    val role: String = "player",
    val avatarUrl: String = "",
    val referralCode: String = "",
    val referredBy: String = "",
    val matchesPlayed: Long = 0L,
    val totalKills: Long = 0L,
    val totalWon: Long = 0L,
    val totalBooyahs: Long = 0L,
    val xp: Long = 0L,
    val dailyStreak: Long = 0L,
    val lastCheckInDay: String = "",
    val banned: Boolean = false,
    val profileComplete: Boolean = false,
    val preferredLang: String = "bn",
    val liteAnimations: Boolean = false,
    val soundEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val luckySpendBdt: Long = 0L,
    val luckySpinsUsed: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.from(role)
    val level: Int get() = (xp / 500L).toInt() + 1
    val xpProgress: Float get() = ((xp % 500L) / 500f).coerceIn(0f, 1f)
    val winRatePercent: Int get() = if (matchesPlayed > 0L) ((totalBooyahs * 100L) / matchesPlayed).toInt().coerceIn(0, 100) else 0
    val avgKills: Double get() = if (matchesPlayed > 0L) totalKills.toDouble() / matchesPlayed.toDouble() else 0.0
    val kdRatio: Double get() {
        val deaths = (matchesPlayed - totalBooyahs).coerceAtLeast(1L)
        return if (matchesPlayed > 0L) totalKills.toDouble() / deaths.toDouble() else 0.0
    }
}

@Keep
@IgnoreExtraProperties
data class Wallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val walletId: String = "",
    val depositBalance: Long = 0L,
    val winningBalance: Long = 0L,
    val bonusBalance: Long = 0L,
    val lastPromoCode: String = "",
    val lastRefundChallengeId: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val totalBalance: Long get() = depositBalance + winningBalance + bonusBalance
}

@Keep
@IgnoreExtraProperties
data class Tournament(
    @DocumentId val id: String = "",
    val matchCode: String = "",
    val title: String = "",
    val category: String = "BR_SQUAD",
    val mapName: String = "Bermuda",
    val status: String = "UPCOMING",
    val startTimeMillis: Long = 0L,
    val prizePool: Long = 0L,
    val perKill: Long = 0L,
    val entryFee: Long = 0L,
    val minPlayers: Long = 12L,
    val maxPlayers: Long = 48L,
    val joinedCount: Long = 0L,
    val waitlistCount: Long = 0L,
    val perspective: String = "TPP",
    val hp: Long = 200L,
    val limitedAmmo: Boolean = true,
    val characterSkill: Boolean = true,
    val gunAttributes: Boolean = false,
    val loadout: String = "Standard",
    val deviceRule: String = "Mobile Only",
    val roomType: String = "Classic",
    val streamUrl: String = "",
    val rulesNote: String = "",
    val customRulesBn: String = "",
    val customRulesEn: String = "",
    val paymentGuideBn: String = "",
    val paymentGuideEn: String = "",
    val claimGuideBn: String = "",
    val claimGuideEn: String = "",
    val prizeHoldersCount: Long = 5L,
    val prizeTiers: List<Map<String, Any>> = emptyList(),
    val isAdminChallenge: Boolean = false,
    val reminderCount: Long = 0L,
    val roomReleased: Boolean = false,
    val winnerIgn: String = "",
    val winnerPrize: Long = 0L,
    val archived: Boolean = false,
    val hostAnnouncement: String = "",
    val hostAnnouncementAt: Timestamp? = null,
    val timelineEvents: List<Map<String, Any>> = emptyList(),
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCategory: MatchCategory get() = MatchCategory.from(category)
    val parsedStatus: MatchStatus get() = MatchStatus.from(status)
    val isDraft: Boolean get() = parsedStatus == MatchStatus.DRAFT
    val isAutoArchived: Boolean
        get() {
            if (archived) return true
            if (status != "RESULT" && status != "CANCELED") return false
            val sevenDaysMs = 7L * 24L * 60L * 60L * 1000L
            val refMs = updatedAt?.toDate()?.time ?: startTimeMillis
            return refMs > 0L && (System.currentTimeMillis() - refMs) >= sevenDaysMs
        }
    val fillRatio: Float get() = if (maxPlayers > 0L) (joinedCount.toFloat() / maxPlayers.toFloat()).coerceIn(0f, 1f) else 0f
    val minRatio: Float get() = if (maxPlayers > 0L) (minPlayers.toFloat() / maxPlayers.toFloat()).coerceIn(0f, 1f) else 0f
    val openSlots: Long get() = (maxPlayers - joinedCount).coerceAtLeast(0L)
    val isFull: Boolean get() = joinedCount >= maxPlayers
    val belowMin: Boolean get() = joinedCount < minPlayers

    val resolvedPrizeTiers: List<PrizeTier>
        get() {
            if (prizeTiers.isNotEmpty()) {
                return prizeTiers.mapIndexed { idx, map ->
                    val rank = (map["rank"] as? Number)?.toLong() ?: (idx + 1L)
                    PrizeTier(
                        rank = rank,
                        labelEn = map["labelEn"]?.toString().orEmpty().ifBlank { rankLabelEn(rank) },
                        labelBn = map["labelBn"]?.toString().orEmpty().ifBlank { rankLabelBn(rank) },
                        amount = (map["amount"] as? Number)?.toLong() ?: 0L
                    )
                }.sortedBy { it.rank }.take(5)
            }
            val tpl = defaultModeTemplateFor(parsedCategory)
            val count = prizeHoldersCount.toInt().coerceIn(1, 5)
            return buildPrizeTiers(prizePool, count, defaultSplitRatios(count), tpl.winnerUnitEn, tpl.winnerUnitBn)
        }

    fun rulesText(bn: Boolean): String {
        val tpl = defaultModeTemplateFor(parsedCategory)
        val custom = if (bn) customRulesBn else customRulesEn
        return when {
            custom.isNotBlank() -> custom
            rulesNote.isNotBlank() -> rulesNote
            else -> if (bn) tpl.rulesBn else tpl.rulesEn
        }
    }

    fun paymentGuide(bn: Boolean): String {
        val tpl = defaultModeTemplateFor(parsedCategory)
        val custom = if (bn) paymentGuideBn else paymentGuideEn
        return custom.ifBlank { if (bn) tpl.paymentGuideBn else tpl.paymentGuideEn }
    }

    fun claimGuide(bn: Boolean): String {
        val tpl = defaultModeTemplateFor(parsedCategory)
        val custom = if (bn) claimGuideBn else claimGuideEn
        return custom.ifBlank { if (bn) tpl.claimGuideBn else tpl.claimGuideEn }
    }
}

@Keep
@IgnoreExtraProperties
data class RoomVault(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val roomId: String = "",
    val roomPassword: String = "",
    val released: Boolean = false,
    val releaseTimeMillis: Long = 0L,
    val allowedUids: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Registration(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val tournamentTitle: String = "",
    val matchCode: String = "",
    val category: String = "",
    val mapName: String = "",
    val userId: String = "",
    val ign: String = "",
    val ffUid: String = "",
    val slotNumber: Long = 0L,
    val status: String = "JOINED",
    val entryPaid: Long = 0L,
    val teamMembers: List<String> = emptyList(),
    val rank: Long = 0L,
    val kills: Long = 0L,
    val placementPoints: Long = 0L,
    val killPoints: Long = 0L,
    val totalPoints: Long = 0L,
    val placementPrize: Long = 0L,
    val killPrize: Long = 0L,
    val totalWon: Long = 0L,
    val usedVoucherId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TournamentStanding(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val userId: String = "",
    val ign: String = "",
    val rank: Long = 0L,
    val kills: Long = 0L,
    val placementPoints: Long = 0L,
    val killPoints: Long = 0L,
    val totalPoints: Long = 0L,
    val totalWon: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userIgn: String = "",
    val userPhone: String = "",
    val type: String = "DEPOSIT",
    val method: String = "BKASH",
    val amount: Long = 0L,
    val status: String = "PENDING",
    val senderNumber: String = "",
    val trxId: String = "",
    val screenshotData: String = "",
    val diamondPack: String = "",
    val ffUid: String = "",
    val note: String = "",
    val rejectionReason: String = "",
    val processedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: TxType get() = TxType.from(type)
    val parsedMethod: TxMethod get() = TxMethod.from(method)
    val parsedStatus: TxStatus get() = TxStatus.from(status)
}

@Keep
@IgnoreExtraProperties
data class PaymentProof(
    @DocumentId val id: String = "",
    val maskedPhone: String = "",
    val winnerIgn: String = "",
    val amount: Long = 0L,
    val method: String = "BKASH",
    val matchTitle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ign: String = "",
    val ffUid: String = "",
    val matchesPlayed: Long = 0L,
    val kills: Long = 0L,
    val booyahs: Long = 0L,
    val earnings: Long = 0L,
    val seasonPoints: Long = 0L,
    val modeKills: Map<String, Long> = emptyMap(),
    val modeBooyahs: Map<String, Long> = emptyMap(),
    val modeEarnings: Map<String, Long> = emptyMap(),
    val modeMatches: Map<String, Long> = emptyMap(),
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val winRatePercent: Int get() = if (matchesPlayed > 0L) ((booyahs * 100L) / matchesPlayed).toInt().coerceIn(0, 100) else 0
    val avgKills: Double get() = if (matchesPlayed > 0L) kills.toDouble() / matchesPlayed.toDouble() else 0.0
    val kdRatio: Double get() {
        val deaths = (matchesPlayed - booyahs).coerceAtLeast(1L)
        return if (matchesPlayed > 0L) kills.toDouble() / deaths.toDouble() else 0.0
    }
    fun earningsForMode(modeKey: String): Long = if (modeKey == "ALL") earnings else (modeEarnings[modeKey] ?: 0L)
    fun killsForMode(modeKey: String): Long = if (modeKey == "ALL") kills else (modeKills[modeKey] ?: 0L)
    fun booyahsForMode(modeKey: String): Long = if (modeKey == "ALL") booyahs else (modeBooyahs[modeKey] ?: 0L)
    fun matchesForMode(modeKey: String): Long = if (modeKey == "ALL") matchesPlayed else (modeMatches[modeKey] ?: 0L)
}

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "SYSTEM",
    val tournamentId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Guild(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val tag: String = "",
    val inviteCode: String = "",
    val memberUids: List<String> = emptyList(),
    val members: List<String> = emptyList(),
    val wins: Long = 0L,
    val losses: Long = 0L,
    val warPoints: Long = 0L,
    val matchesPlayed: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val winRatePercent: Int
        get() = if (matchesPlayed > 0L) ((wins * 100L) / matchesPlayed).toInt().coerceIn(0, 100) else 0
}

@Keep
@IgnoreExtraProperties
data class Dispute(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userIgn: String = "",
    val tournamentId: String = "",
    val proofType: String = "DISPUTE",
    val claimedKills: Long = 0L,
    val reason: String = "",
    val screenshotData: String = "",
    val status: String = "OPEN",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Ticket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userIgn: String = "",
    val subject: String = "",
    val message: String = "",
    val reply: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "",
    val bkashNumber: String = "",
    val bkashType: String = "Personal",
    val nagadNumber: String = "",
    val nagadType: String = "Personal",
    val rocketNumber: String = "",
    val rocketType: String = "Personal",
    val upayNumber: String = "",
    val upayType: String = "Personal",
    val paymentInstructions: String = "",
    val autoGatewayEnabled: Boolean = false,
    val gatewayProvider: String = "",
    val minDeposit: Long = 50L,
    val maxDeposit: Long = 10000L,
    val minWithdraw: Long = 100L,
    val maxWithdraw: Long = 20000L,
    val withdrawFeePercent: Long = 0L,
    val challengeFeePercent: Long = 10L,
    val referralBonus: Long = 0L,
    val maintenanceMode: Boolean = false,
    val announcement: String = "",
    val whatsappUrl: String = "",
    val telegramUrl: String = "",
    val totalPaidOut: Long = 0L,
    val demoPurged: Boolean = false,
    val latestVersionCode: Long = 1L,
    val latestVersionName: String = "1.0",
    val updateDownloadUrl: String = "",
    val updateFeedUrl: String = "",
    val updateSha256: String = "",
    val forceUpdate: Boolean = false,
    val updateNotesBn: String = "",
    val updateNotesEn: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val target: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PromoCode(
    @DocumentId val id: String = "",
    val code: String = "",
    val bonusAmount: Long = 0L,
    val maxUses: Long = 100L,
    val usedCount: Long = 0L,
    val active: Boolean = true,
    val expiresAtMillis: Long = 0L,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PromoRedemption(
    @DocumentId val id: String = "",
    val code: String = "",
    val userId: String = "",
    val bonusAmount: Long = 0L,
    @ServerTimestamp val redeemedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VictoryClaim(
    @DocumentId val id: String = "",
    val sourceType: String = "TOURNAMENT",
    val sourceId: String = "",
    val sourceTitle: String = "",
    val category: String = "BR_SQUAD",
    val userId: String = "",
    val ign: String = "",
    val ffUid: String = "",
    val claimedRank: Long = 1L,
    val claimedKills: Long = 0L,
    val screenshotData: String = "",
    val status: String = "PENDING",
    val awardedPrize: Long = 0L,
    val adminNote: String = "",
    val processedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Challenge(
    @DocumentId val id: String = "",
    val challengeType: String = "PLAYER",
    val title: String = "",
    val mode: String = "LONE_WOLF",
    val mapName: String = "Bermuda",
    val creatorUid: String = "",
    val creatorIgn: String = "",
    val creatorFfUid: String = "",
    val opponentUid: String = "",
    val opponentIgn: String = "",
    val opponentFfUid: String = "",
    val entryStake: Long = 50L,
    val totalPot: Long = 100L,
    val platformFeePercent: Long = 10L,
    val platformFeeAmount: Long = 10L,
    val winnerPrize: Long = 90L,
    val rulesBn: String = "",
    val rulesEn: String = "",
    val roomId: String = "",
    val roomPassword: String = "",
    val status: String = "OPEN",
    val winnerUid: String = "",
    val winnerIgn: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isAdmin: Boolean get() = challengeType == "ADMIN"
    val parsedMode: MatchCategory get() = MatchCategory.from(mode)
}

@Keep
@IgnoreExtraProperties
data class PlatformRevenue(
    @DocumentId val id: String = "",
    val challengeId: String = "",
    val mode: String = "",
    val totalPot: Long = 0L,
    val feePercent: Long = 10L,
    val revenueAmount: Long = 0L,
    val winnerUid: String = "",
    val winnerIgn: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed class UpdatePromptState {
    data object None : UpdatePromptState()
    data class Optional(
        val versionName: String,
        val versionCode: Long,
        val downloadUrl: String,
        val notesBn: String,
        val notesEn: String,
        val sha256: String = "",
        val fileName: String = "fzesports.apk",
        val sizeBytes: Long = 0L,
        val sourceLabel: String = "Official"
    ) : UpdatePromptState()
    data class Mandatory(
        val versionName: String,
        val versionCode: Long,
        val downloadUrl: String,
        val notesBn: String,
        val notesEn: String,
        val sha256: String = "",
        val fileName: String = "fzesports.apk",
        val sizeBytes: Long = 0L,
        val sourceLabel: String = "Official"
    ) : UpdatePromptState()
}

data class RoomPreset(
    val id: String,
    val labelEn: String,
    val labelBn: String,
    val category: MatchCategory,
    val mapName: String,
    val entryFee: Long,
    val prizePool: Long,
    val perKill: Long,
    val minPlayers: Long,
    val maxPlayers: Long,
    val hp: Long,
    val limitedAmmo: Boolean,
    val characterSkill: Boolean,
    val roomType: String
)

val ROOM_PRESETS = listOf(
    RoomPreset("br_squad", "BR Squad Scrim", "বিআর স্কোয়াড স্ক্রিম", MatchCategory.BR_SQUAD, "Bermuda", 80L, 3200L, 25L, 16L, 48L, 200L, true, true, "Classic"),
    RoomPreset("cs_4v4", "CS 4v4 Rush", "সিএস 4v4 রাশ", MatchCategory.CLASH_SQUAD, "Bermuda Remastered", 200L, 1400L, 0L, 8L, 8L, 200L, false, false, "Clash Squad"),
    RoomPreset("lone_wolf", "Lone Wolf 1v1", "লোন উলফ 1v1", MatchCategory.LONE_WOLF, "Alpine", 50L, 90L, 0L, 2L, 2L, 500L, false, false, "Headshot Only"),
    RoomPreset("free_give", "Free Giveaway", "ফ্রি গিভঅ্যাওয়ে", MatchCategory.FREE_GIVEAWAY, "Bermuda", 0L, 500L, 10L, 20L, 48L, 200L, true, true, "Classic")
)

fun placementPointsForRank(rank: Long): Long = when (rank) {
    1L -> 12L
    2L -> 9L
    3L -> 8L
    4L -> 7L
    5L -> 6L
    6L -> 5L
    7L -> 4L
    8L -> 3L
    9L -> 2L
    10L -> 1L
    else -> 0L
}

data class DiamondPack(
    val id: String,
    val title: String,
    val diamonds: String,
    val priceBdt: Long,
    val tag: String = ""
)

val DIAMOND_PACKS = listOf(
    DiamondPack("d115", "115 Diamonds", "115 💎", 90L),
    DiamondPack("d240", "240 Diamonds", "240 💎", 180L),
    DiamondPack("d610", "610 Diamonds", "610 💎", 435L, "Popular"),
    DiamondPack("d1240", "1240 Diamonds", "1240 💎", 860L),
    DiamondPack("weekly", "Weekly Membership", "450 💎", 165L, "Best Value"),
    DiamondPack("monthly", "Monthly Membership", "2600 💎", 820L, "VIP"),
)

@Keep
@IgnoreExtraProperties
data class MatchBookmark(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val reminderEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BracketSlot(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val roundNumber: Long = 1L,
    val roundLabel: String = "Round 1",
    val slotIndex: Long = 0L,
    val teamA: String = "",
    val teamB: String = "",
    val scoreA: Long = 0L,
    val scoreB: Long = 0L,
    val winner: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ClanWar(
    @DocumentId val id: String = "",
    val title: String = "",
    val mode: String = "CLASH_SQUAD",
    val mapName: String = "Bermuda",
    val challengerGuildId: String = "",
    val challengerGuildName: String = "",
    val challengerTag: String = "",
    val challengerOwnerUid: String = "",
    val opponentGuildId: String = "",
    val opponentGuildName: String = "",
    val opponentTag: String = "",
    val opponentOwnerUid: String = "",
    val roomId: String = "",
    val roomPassword: String = "",
    val stakePoints: Long = 50L,
    val status: String = "OPEN",
    val winnerGuildId: String = "",
    val winnerGuildName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val referrerUid: String = "",
    val referrerCode: String = "",
    val invitedUid: String = "",
    val invitedIgn: String = "",
    val bonusAmount: Long = 0L,
    val status: String = "VERIFIED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class PlayerBadge(
    val id: String,
    val labelEn: String,
    val labelBn: String,
    val descEn: String,
    val descBn: String,
    val unlocked: Boolean
)

fun computePlayerBadges(entry: LeaderboardEntry): List<PlayerBadge> = listOf(
    PlayerBadge("booyah_hunter", "Booyah Hunter", "বয়্যাহ হান্টার", "Win 1+ match", "1+ ম্যাচ জয় করুন", entry.booyahs >= 1L),
    PlayerBadge("sharpshooter", "Sharpshooter", "শার্পশুটার", "Score 10+ total kills", "মোট 10+ কিল করুন", entry.kills >= 10L),
    PlayerBadge("veteran", "Arena Veteran", "অ্যারেনা ভেটেরান", "Play 5+ matches", "5+ ম্যাচ খেলুন", entry.matchesPlayed >= 5L),
    PlayerBadge("top_earner", "Prize Champion", "প্রাইজ চ্যাম্পিয়ন", "Earn ৳500+ total", "মোট ৳500+ আয় করুন", entry.earnings >= 500L),
    PlayerBadge("challenge_king", "Challenge Ace", "চ্যালেঞ্জ এইস", "Win a Challenge", "একটি চ্যালেঞ্জ জিতুন", entry.booyahsForMode("CHALLENGE") >= 1L),
    PlayerBadge("season_star", "Season Star", "সিজন স্টার", "Reach 100+ season pts", "100+ সিজন পয়েন্ট অর্জন", entry.seasonPoints >= 100L)
)

@Keep
@IgnoreExtraProperties
data class PlayerDirectoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ign: String = "",
    val ignLower: String = "",
    val ffUid: String = "",
    val role: String = "player",
    val publicKeyB64: String = "",
    val online: Boolean = false,
    @ServerTimestamp val lastSeenAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatKeyVault(
    @DocumentId val id: String = "",
    val userId: String = "",
    val publicKeyB64: String = "",
    val encryptedPrivateKey: String = "",
    val saltB64: String = "",
    val ivB64: String = "",
    val keyVersion: Long = 1L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val type: String = "DM",
    val title: String = "",
    val memberUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    val wrappedGroupKeys: Map<String, String> = emptyMap(),
    val supportOwnerUid: String = "",
    val disappearingHours: Long = 0L,
    val lastMessagePreview: String = "",
    val lastSenderUid: String = "",
    val lastSenderIgn: String = "",
    val lastMsgType: String = "TEXT",
    val unreadCounts: Map<String, Long> = emptyMap(),
    val typingUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val chatType: String = "DM",
    val memberUids: List<String> = emptyList(),
    val senderUid: String = "",
    val senderIgn: String = "",
    val senderRole: String = "player",
    val msgType: String = "TEXT",
    val ciphertext: String = "",
    val iv: String = "",
    val mediaCiphertext: String = "",
    val mediaDurationMs: Long = 0L,
    val sharedTournamentId: String = "",
    val replyToMsgId: String = "",
    val replyPreview: String = "",
    val reactions: Map<String, String> = emptyMap(),
    val readBy: List<String> = emptyList(),
    val expiresAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LuckyVoucher(
    @DocumentId val id: String = "",
    val userId: String = "",
    val voucherCode: String = "",
    val source: String = "MILESTONE_500",
    val category: String = "ANY",
    val maxEntryFee: Long = 200L,
    val status: String = "AVAILABLE",
    val usedTournamentId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val usedAt: Timestamp? = null
) {
    fun matchesTournament(t: Tournament): Boolean =
        status == "AVAILABLE" &&
            (category == "ANY" || category.equals(t.category, ignoreCase = true)) &&
            t.entryFee <= maxEntryFee
}

@Keep
@IgnoreExtraProperties
data class LuckyDrawRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val drawType: String = "MILESTONE_500",
    val tierIndex: Long = 0L,
    val spendSnapshot: Long = 0L,
    val rewardTitle: String = "",
    val voucherId: String = "",
    val bonusAmount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class LuckyWheelSegment(
    val id: String,
    val titleEn: String,
    val titleBn: String,
    val category: String,
    val maxEntryFee: Long,
    val colorHex: Long
)

val LUCKY_WHEEL_SEGMENTS = listOf(
    LuckyWheelSegment("solo", "Free BR Solo", "ফ্রি BR সোলো", "BR_SOLO", 120L, 0xFFFF6B00),
    LuckyWheelSegment("squad", "Free BR Squad", "ফ্রি BR স্কোয়াড", "BR_SQUAD", 180L, 0xFFE63946),
    LuckyWheelSegment("cs", "Free Clash 4v4", "ফ্রি ক্ল্যাশ 4v4", "CLASH_SQUAD", 250L, 0xFF00D4FF),
    LuckyWheelSegment("duo", "Free BR Duo", "ফ্রি BR ডুও", "BR_DUO", 150L, 0xFFFFC107),
    LuckyWheelSegment("lw", "Free Lone Wolf", "ফ্রি লোন উলফ", "LONE_WOLF", 120L, 0xFF8B5CF6),
    LuckyWheelSegment("any", "VIP Any Match", "VIP যেকোনো ম্যাচ", "ANY", 300L, 0xFF10B981)
)


