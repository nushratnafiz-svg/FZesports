package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class LobbyChatMessage(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val senderUid: String = "",
    val senderIgn: String = "",
    val senderRole: String = "player",
    val text: String = "",
    @get:PropertyName("isQuickCallout") @PropertyName("isQuickCallout") val isQuickCallout: Boolean = false,
    @get:PropertyName("isPinned") @PropertyName("isPinned") val isPinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val isStaffMessage: Boolean get() = senderRole == "super_admin" || senderRole == "match_host"
}

@Keep
@IgnoreExtraProperties
data class MissionClaim(
    @DocumentId val id: String = "",
    val missionId: String = "",
    val periodKey: String = "",
    val xpReward: Long = 0L,
    @ServerTimestamp val claimedAt: Timestamp? = null
)

enum class EsportsRankTier(
    val labelEn: String,
    val labelBn: String,
    val minXp: Long,
    val colorHex: Long,
    val perkEn: String,
    val perkBn: String
) {
    BRONZE("Bronze", "ব্রোঞ্জ", 0L, 0xFFCD7F32L, "Entry arena access", "টুর্নামেন্ট এন্ট্রি অ্যাক্সেস"),
    SILVER("Silver", "সিলভার", 400L, 0xFFB8C6D6L, "Verified callsign badge", "ভেরিফায়েড কলসাইন ব্যাজ"),
    GOLD("Gold", "গোল্ড", 1000L, 0xFFFFB800L, "Priority lobby chat badge", "লবি চ্যাটে গোল্ড ব্যাজ"),
    PLATINUM("Platinum", "প্ল্যাটিনাম", 2000L, 0xFF42E2D0L, "Streak shield eligibility", "স্ট্রিক শিল্ড সুবিধা"),
    DIAMOND("Diamond", "ডায়মন্ড", 3500L, 0xFF00B4FFL, "Elite squad emblem", "এলিট স্কোয়াড এমব্লেম"),
    HEROIC("Heroic", "হিরোইক", 5500L, 0xFFFF5E14L, "Featured Hall of Fame spot", "হল অফ ফেম ফিচার"),
    GRANDMASTER("Grandmaster", "গ্র্যান্ডমাস্টার", 8500L, 0xFFFF3B4EL, "Crown emblem & legend status", "ক্রাউন এমব্লেম ও লেজেন্ড");

    fun label(bn: Boolean): String = if (bn) labelBn else labelEn
    fun perk(bn: Boolean): String = if (bn) perkBn else perkEn
}

data class RankProgressInfo(
    val current: EsportsRankTier,
    val next: EsportsRankTier?,
    val xp: Long,
    val progressToNext: Float,
    val xpRemaining: Long
)

fun computeRankProgress(profile: UserProfile?): RankProgressInfo {
    val xp = profile?.xp ?: 0L
    val tiers = EsportsRankTier.entries
    val currentIdx = tiers.indexOfLast { xp >= it.minXp }.coerceAtLeast(0)
    val current = tiers[currentIdx]
    val next = tiers.getOrNull(currentIdx + 1)
    if (next == null) {
        return RankProgressInfo(current, null, xp, 1f, 0L)
    }
    val span = (next.minXp - current.minXp).coerceAtLeast(1L)
    val progressed = (xp - current.minXp).coerceIn(0L, span)
    return RankProgressInfo(
        current = current,
        next = next,
        xp = xp,
        progressToNext = (progressed.toFloat() / span.toFloat()).coerceIn(0f, 1f),
        xpRemaining = (next.minXp - xp).coerceAtLeast(0L)
    )
}

data class MissionProgress(
    val id: String,
    val periodKey: String,
    val isDaily: Boolean,
    val titleEn: String,
    val titleBn: String,
    val descEn: String,
    val descBn: String,
    val current: Long,
    val target: Long,
    val xpReward: Long,
    val claimed: Boolean
) {
    val completed: Boolean get() = current >= target
    val claimKey: String get() = "${id}_$periodKey"
    val ratio: Float get() = if (target > 0L) (current.toFloat() / target.toFloat()).coerceIn(0f, 1f) else 0f
}

fun todayPeriodKey(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun buildMissionCatalog(
    profile: UserProfile?,
    registrationsCount: Int,
    bookmarksCount: Int,
    referralsCount: Int,
    claimedKeys: Set<String>
): List<MissionProgress> {
    val today = todayPeriodKey()
    val checkedInToday = profile?.lastCheckInDay == today
    val streak = profile?.dailyStreak ?: 0L
    val matches = profile?.matchesPlayed ?: 0L
    val kills = profile?.totalKills ?: 0L
    val booyahs = profile?.totalBooyahs ?: 0L
    val hasPayments = !profile?.bkashNumber.isNullOrBlank() || !profile?.nagadNumber.isNullOrBlank()

    fun daily(
        id: String,
        titleEn: String,
        titleBn: String,
        descEn: String,
        descBn: String,
        cur: Long,
        tgt: Long,
        xp: Long
    ) = MissionProgress(
        id = id,
        periodKey = today,
        isDaily = true,
        titleEn = titleEn,
        titleBn = titleBn,
        descEn = descEn,
        descBn = descBn,
        current = cur.coerceAtMost(tgt),
        target = tgt,
        xpReward = xp,
        claimed = "${id}_$today" in claimedKeys
    )

    fun career(
        id: String,
        titleEn: String,
        titleBn: String,
        descEn: String,
        descBn: String,
        cur: Long,
        tgt: Long,
        xp: Long
    ) = MissionProgress(
        id = id,
        periodKey = "CAREER",
        isDaily = false,
        titleEn = titleEn,
        titleBn = titleBn,
        descEn = descEn,
        descBn = descBn,
        current = cur.coerceAtMost(tgt),
        target = tgt,
        xpReward = xp,
        claimed = "${id}_CAREER" in claimedKeys
    )

    return listOf(
        daily(
            "daily_checkin",
            "Daily Roll Call",
            "দৈনিক চেক-ইন",
            "Claim today's check-in bonus",
            "আজকের ডেইলি চেক-ইন বোনাস নিন",
            if (checkedInToday) 1L else 0L,
            1L,
            60L
        ),
        daily(
            "daily_bookmark",
            "Scout a Match",
            "ম্যাচ রিমাইন্ডার সেট",
            "Bookmark at least 1 tournament for auto alerts",
            "অটো অ্যালার্টের জন্য অন্তত ১টি ম্যাচ বুকমার্ক করুন",
            bookmarksCount.toLong(),
            1L,
            40L
        ),
        daily(
            "daily_join",
            "Lock In & Deploy",
            "ম্যাচে নাম লেখান",
            "Hold an active registration in any arena match",
            "যেকোনো একটি অ্যারেনা ম্যাচে নিবন্ধিত থাকুন",
            registrationsCount.toLong(),
            1L,
            100L
        ),
        career(
            "career_wallet_ready",
            "Payout Ready",
            "পেমেন্ট নম্বর যুক্ত",
            "Save bKash or Nagad number in Settings",
            "সেটিংসে বিকাশ বা নগদ নম্বর সংরক্ষণ করুন",
            if (hasPayments) 1L else 0L,
            1L,
            80L
        ),
        career(
            "career_streak_3",
            "Hot Streak (3 Days)",
            "৩ দিনের স্ট্রিক",
            "Reach a 3-day check-in streak",
            "টানা ৩ দিন চেক-ইন স্ট্রিক সম্পন্ন করুন",
            streak,
            3L,
            150L
        ),
        career(
            "career_streak_7",
            "Iron Discipline (7 Days)",
            "৭ দিনের স্ট্রিক",
            "Reach a 7-day check-in streak",
            "টানা ৭ দিন চেক-ইন স্ট্রিক সম্পন্ন করুন",
            streak,
            7L,
            300L
        ),
        career(
            "career_kills_10",
            "First 10 Eliminations",
            "১০টি এলিমিনেশন",
            "Rack up 10 confirmed tournament kills",
            "মোট ১০টি কনফার্মড কিল অর্জন করুন",
            kills,
            10L,
            200L
        ),
        career(
            "career_matches_5",
            "Arena Regular",
            "অ্যারেনা রেগুলার",
            "Complete 5 official matches",
            "৫টি অফিশিয়াল ম্যাচ খেলুন",
            matches,
            5L,
            220L
        ),
        career(
            "career_booyah_1",
            "First Booyah Crown",
            "প্রথম বয়্যাহ জয়",
            "Win your first official Booyah",
            "আপনার প্রথম অফিশিয়াল বয়্যাহ জিতুন",
            booyahs,
            1L,
            250L
        ),
        career(
            "career_refer_1",
            "Squad Recruiter",
            "বন্ধু ইনভাইট",
            "Invite 1 player with your referral code",
            "রেফার কোডে ১ জন প্লেয়ার আনুন",
            referralsCount.toLong(),
            1L,
            180L
        )
    )
}

enum class FraudSeverity { HIGH, MEDIUM }

data class FraudAlert(
    val id: String,
    val severity: FraudSeverity,
    val titleEn: String,
    val titleBn: String,
    val detailEn: String,
    val detailBn: String,
    val affectedUsers: List<UserProfile>
)

fun detectFraudAlerts(
    users: List<UserProfile>,
    claims: List<VictoryClaim>
): List<FraudAlert> {
    val alerts = mutableListOf<FraudAlert>()

    // 1. Duplicate Device IDs across accounts
    users.filter { it.deviceId.length >= 6 }
        .groupBy { it.deviceId.trim() }
        .filter { it.value.size > 1 }
        .forEach { (dev, group) ->
            alerts.add(
                FraudAlert(
                    id = "dev_$dev",
                    severity = FraudSeverity.HIGH,
                    titleEn = "Shared Device ID (${group.size} accounts)",
                    titleBn = "একই ডিভাইস আইডি (${group.size} অ্যাকাউন্ট)",
                    detailEn = group.joinToString(", ") { it.ign.ifBlank { it.email } },
                    detailBn = group.joinToString(", ") { it.ign.ifBlank { it.email } },
                    affectedUsers = group
                )
            )
        }

    // 2. Duplicate Free Fire UIDs across accounts
    users.filter { it.ffUid.length >= 5 }
        .groupBy { it.ffUid.trim() }
        .filter { it.value.size > 1 }
        .forEach { (uid, group) ->
            alerts.add(
                FraudAlert(
                    id = "uid_$uid",
                    severity = FraudSeverity.HIGH,
                    titleEn = "Duplicate Free Fire UID ($uid)",
                    titleBn = "একই Free Fire UID ($uid)",
                    detailEn = group.joinToString(", ") { it.ign.ifBlank { it.email } },
                    detailBn = group.joinToString(", ") { it.ign.ifBlank { it.email } },
                    affectedUsers = group
                )
            )
        }

    // 3. Shared Phone / bKash / Nagad payment numbers across different accounts
    val numBuckets = mutableMapOf<String, MutableList<UserProfile>>()
    users.forEach { u ->
        setOf(u.phone, u.bkashNumber, u.nagadNumber)
            .map { it.filter(Char::isDigit).takeLast(11) }
            .filter { it.length >= 10 }
            .forEach { num ->
                numBuckets.getOrPut(num) { mutableListOf() }.add(u)
            }
    }
    numBuckets.filter { it.value.distinctBy(UserProfile::userId).size > 1 }
        .forEach { (num, rawGroup) ->
            val group = rawGroup.distinctBy(UserProfile::userId)
            val masked = if (num.length >= 6) "${num.take(3)}****${num.takeLast(3)}" else num
            alerts.add(
                FraudAlert(
                    id = "num_$num",
                    severity = FraudSeverity.MEDIUM,
                    titleEn = "Shared Phone/Wallet ($masked)",
                    titleBn = "একই ফোন/পেমেন্ট নম্বর ($masked)",
                    detailEn = group.joinToString(", ") { it.ign.ifBlank { it.email } },
                    detailBn = group.joinToString(", ") { it.ign.ifBlank { it.email } },
                    affectedUsers = group
                )
            )
        }

    // 4. Rapid pending victory claims by same user (>= 3 pending claims)
    val userByUid = users.associateBy { it.userId }
    claims.filter { it.status == "PENDING" }
        .groupBy { it.userId }
        .filter { it.value.size >= 3 }
        .forEach { (uid, list) ->
            val u = userByUid[uid]
            alerts.add(
                FraudAlert(
                    id = "claims_$uid",
                    severity = FraudSeverity.MEDIUM,
                    titleEn = "Rapid Victory Claims (${list.size} pending)",
                    titleBn = "দ্রুত একাধিক ক্লেইম (${list.size} পেন্ডিং)",
                    detailEn = u?.ign ?: list.first().ign,
                    detailBn = u?.ign ?: list.first().ign,
                    affectedUsers = listOfNotNull(u)
                )
            )
        }

    // 5. Extreme Win-Rate Spike (5+ matches & >= 80% Booyah rate)
    users.filter { it.matchesPlayed >= 5L && it.winRatePercent >= 80 }
        .forEach { u ->
            alerts.add(
                FraudAlert(
                    id = "wr_${u.userId}",
                    severity = FraudSeverity.MEDIUM,
                    titleEn = "High Win Rate Alert (${u.winRatePercent}%)",
                    titleBn = "অস্বাভাবিক উইন রেট (${u.winRatePercent}%)",
                    detailEn = "${u.ign} • ${u.totalBooyahs}/${u.matchesPlayed} wins",
                    detailBn = "${u.ign} • ${u.totalBooyahs}/${u.matchesPlayed} জয়",
                    affectedUsers = listOf(u)
                )
            )
        }

    return alerts.sortedBy { if (it.severity == FraudSeverity.HIGH) 0 else 1 }
}

val QUICK_CALLOUTS_BN = listOf("রেডি!", "রুম আইডি?", "১ জন দরকার", "GLHF", "GG WP")
val QUICK_CALLOUTS_EN = listOf("Ready!", "Room ID?", "Need 1", "GLHF", "GG WP")
