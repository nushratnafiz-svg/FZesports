package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PrizeTier(
    val rank: Long = 1L,
    val labelEn: String = "1st Place",
    val labelBn: String = "১ম স্থান",
    val amount: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class ModeTemplate(
    @DocumentId val id: String = "",
    val category: String = "BR_SQUAD",
    val minPlayers: Long = 12L,
    val maxPlayers: Long = 48L,
    val prizeHoldersCount: Long = 5L,
    val prizeSplitRatios: List<Long> = listOf(40L, 25L, 15L, 12L, 8L),
    val defaultEntryFee: Long = 40L,
    val defaultPrizePool: Long = 1500L,
    val defaultPerKill: Long = 20L,
    val hp: Long = 200L,
    val limitedAmmo: Boolean = true,
    val characterSkill: Boolean = true,
    val gunAttributes: Boolean = false,
    val roomType: String = "Classic",
    val winnerUnitEn: String = "Squad",
    val winnerUnitBn: String = "স্কোয়াড",
    val rulesBn: String = "",
    val rulesEn: String = "",
    val paymentGuideBn: String = "",
    val paymentGuideEn: String = "",
    val claimGuideBn: String = "",
    val claimGuideEn: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun rankLabelEn(rank: Long, unitEn: String = "Player"): String = when (rank) {
    1L -> "1st $unitEn"
    2L -> "2nd $unitEn"
    3L -> "3rd $unitEn"
    4L -> "4th $unitEn"
    5L -> "5th $unitEn"
    else -> "#$rank $unitEn"
}

fun rankLabelBn(rank: Long, unitBn: String = "প্লেয়ার"): String = when (rank) {
    1L -> "১ম $unitBn"
    2L -> "২য় $unitBn"
    3L -> "৩য় $unitBn"
    4L -> "৪র্থ $unitBn"
    5L -> "৫ম $unitBn"
    else -> "#$rank $unitBn"
}

fun defaultSplitRatios(holdersCount: Int): List<Long> = when (holdersCount.coerceIn(1, 5)) {
    1 -> listOf(100L)
    2 -> listOf(65L, 35L)
    3 -> listOf(50L, 30L, 20L)
    4 -> listOf(45L, 25L, 18L, 12L)
    else -> listOf(40L, 25L, 15L, 12L, 8L)
}

fun buildPrizeTiers(
    prizePool: Long,
    holdersCount: Int,
    ratios: List<Long> = defaultSplitRatios(holdersCount),
    unitEn: String = "Player",
    unitBn: String = "প্লেয়ার"
): List<PrizeTier> {
    val count = holdersCount.coerceIn(1, 5)
    val safeRatios = if (ratios.size >= count && ratios.take(count).sum() > 0L) {
        ratios.take(count)
    } else {
        defaultSplitRatios(count)
    }
    val ratioSum = safeRatios.sum().coerceAtLeast(1L)
    var allocated = 0L
    return safeRatios.mapIndexed { idx, ratio ->
        val rank = (idx + 1).toLong()
        val amount = if (idx == safeRatios.lastIndex) {
            (prizePool - allocated).coerceAtLeast(0L)
        } else {
            ((prizePool * ratio) / ratioSum).also { allocated += it }
        }
        PrizeTier(
            rank = rank,
            labelEn = rankLabelEn(rank, unitEn),
            labelBn = rankLabelBn(rank, unitBn),
            amount = amount
        )
    }
}

fun prizeTierListToMaps(tiers: List<PrizeTier>): List<Map<String, Any>> =
    tiers.take(5).map { t ->
        mapOf(
            "rank" to t.rank,
            "labelEn" to t.labelEn,
            "labelBn" to t.labelBn,
            "amount" to t.amount
        )
    }

fun defaultModeTemplateFor(category: MatchCategory): ModeTemplate = when (category) {
    MatchCategory.BR_SOLO -> ModeTemplate(
        id = category.name,
        category = category.name,
        minPlayers = 10L,
        maxPlayers = 48L,
        prizeHoldersCount = 5L,
        prizeSplitRatios = listOf(40L, 25L, 15L, 12L, 8L),
        defaultEntryFee = 20L,
        defaultPrizePool = 800L,
        defaultPerKill = 15L,
        hp = 200L,
        limitedAmmo = true,
        characterSkill = true,
        roomType = "Classic Solo",
        winnerUnitEn = "Player",
        winnerUnitBn = "প্লেয়ার",
        rulesBn = "১. শুধুমাত্র মোবাইল প্লেয়ার গ্রহণযোগ্য; পিসি/ইমুলেটর বা হ্যাক সরাসরি ব্যান।\n২. টিমিং সম্পূর্ণ নিষিদ্ধ — প্রমাণ পেলে প্রাইজ বাতিল হবে।\n৩. রুম আইডি ও পাসওয়ার্ড কাউকে শেয়ার করা যাবে না।\n৪. রুম শুরুর 10 মিনিট আগে আইডি/পাসওয়ার্ড রিলিজ হবে।",
        rulesEn = "1. Mobile players only; PC/emulators or hacks result in permanent ban.\n2. Teaming in Solo is strictly prohibited and forfeits all prizes.\n3. Never share Room ID or Password with unregistered players.\n4. Room credentials unlock 10 minutes before match start.",
        paymentGuideBn = "• FZ Wallet এ পর্যাপ্ত ব্যালেন্স থাকলে এন্ট্রি ফি স্বয়ংক্রিয়ভাবে কাটা হবে।\n• ব্যালেন্স কম হলে bKash / Nagad / Rocket / Upay দিয়ে ডিপোজিট করুন।\n• ম্যাচ বাতিল হলে সম্পূর্ণ এন্ট্রি ফি স্বয়ংক্রিয়ভাবে ওয়ালেটে রিফান্ড হবে।",
        paymentGuideEn = "• Entry fee is deducted automatically from your FZ Wallet balance.\n• Add funds via bKash, Nagad, Rocket, or Upay if balance is short.\n• If a match is canceled, 100% of your entry fee is refunded automatically.",
        claimGuideBn = "১. ম্যাচ শেষে 'প্রাইজ ক্লেইম' বাটনে চাপ দিন।\n২. আপনার Free Fire UID, গেম নাম (IGN), র‍্যাংক ও কিল লিখুন।\n৩. ভিক্টরি / রেজাল্ট স্ক্রিনশট আপলোড করুন।\n৪. অ্যাডমিন যাচাই করে আপনার FZ Wallet এ পুরস্কার পাঠাবে এবং লিডারবোর্ড আপডেট হবে।",
        claimGuideEn = "1. After the match ends, tap 'Claim Victory Prize'.\n2. Confirm your Free Fire UID, IGN, Rank, and Kills.\n3. Upload your clear Victory / Match Result screenshot.\n4. Admin verifies the screenshot, credits your FZ Wallet, and auto-updates the leaderboard."
    )
    MatchCategory.BR_DUO -> ModeTemplate(
        id = category.name,
        category = category.name,
        minPlayers = 8L,
        maxPlayers = 48L,
        prizeHoldersCount = 2L,
        prizeSplitRatios = listOf(65L, 35L),
        defaultEntryFee = 40L,
        defaultPrizePool = 1400L,
        defaultPerKill = 20L,
        hp = 200L,
        limitedAmmo = true,
        characterSkill = true,
        roomType = "Classic Duo",
        winnerUnitEn = "Duo",
        winnerUnitBn = "ডুও",
        rulesBn = "১. প্রতি ডুওতে সর্বোচ্চ 2 জন নিবন্ধিত প্লেয়ার খেলতে পারবে।\n২. অন্য ডুওর সাথে টিমিং বা পিসি ব্যবহার করলে পুরো টিম ডিসকোয়ালিফাইড হবে।\n৩. লিডারের দেওয়া UID সঠিক হতে হবে।\n৪. ম্যাচের 5 মিনিট আগে চেক-ইন সম্পন্ন করুন।",
        rulesEn = "1. Only 2 registered teammates per Duo slot are allowed.\n2. Cross-team teaming or emulator use disqualifies the entire Duo.\n3. The leader's submitted UID must match the in-game account.\n4. Complete check-in at least 5 minutes before room launch.",
        paymentGuideBn = "• টিম লিডারের FZ Wallet থেকে ডুও এন্ট্রি ফি কাটা হবে।\n• ডুও পুরস্কার 2 জন প্রাইজ হোল্ডার অনুযায়ী টিম লিডারের ওয়ালেটে যাবে।\n• ম্যাচ ক্যানসেল হলে পুরো ফি সাথে সাথে রিফান্ড হবে।",
        paymentGuideEn = "• Duo entry fee is deducted from the team leader's FZ Wallet.\n• Winning prizes are split across the top 2 Duo holders and paid to the claiming leader.\n• Canceled matches refund 100% automatically.",
        claimGuideBn = "১. টিম লিডার ভিক্টরি স্ক্রিনশট, নিজের UID ও IGN দিয়ে ক্লেইম করবেন।\n২. উভয় প্লেয়ারের কিল সংখ্যা স্ক্রিনশটে পরিষ্কার দেখা যেতে হবে।\n৩. অ্যাডমিন অনুমোদনের পর ওয়ালেটে টাকা ও লিডারবোর্ডে পয়েন্ট যোগ হবে।",
        claimGuideEn = "1. Team leader submits the Victory Claim with UID, IGN, and full scoreboard screenshot.\n2. Make sure both teammates' kills are clearly visible.\n3. Once verified by Admin, winnings credit to your wallet and auto-update the leaderboard."
    )
    MatchCategory.BR_SQUAD -> ModeTemplate(
        id = category.name,
        category = category.name,
        minPlayers = 12L,
        maxPlayers = 48L,
        prizeHoldersCount = 5L,
        prizeSplitRatios = listOf(40L, 25L, 15L, 12L, 8L),
        defaultEntryFee = 80L,
        defaultPrizePool = 3000L,
        defaultPerKill = 25L,
        hp = 200L,
        limitedAmmo = true,
        characterSkill = true,
        roomType = "Classic Squad",
        winnerUnitEn = "Squad",
        winnerUnitBn = "স্কোয়াড",
        rulesBn = "১. প্রতি স্কোয়াডে 4 জন প্লেয়ার; রেজিস্টার্ড নাম ও UID মিলতে হবে।\n২. হ্যাক, স্ক্রিপ্ট, গ্লিচ বা ইমুলেটর ব্যবহার করলে স্থায়ী ব্যান।\n৩. সর্বোচ্চ 5 টি স্কোয়াড প্লেসমেন্ট প্রাইজ পাবে (অ্যাডমিন পরিবর্তন করতে পারবে)।\n৪. স্ক্রিনশট এডিট করলে কোনো পেমেন্ট দেওয়া হবে না।",
        rulesEn = "1. Maximum 4 players per squad; registered names and UIDs must match in-game.\n2. Hacks, scripts, glitches, or emulators result in permanent ban.\n3. Up to 5 top squads receive placement prizes (editable by Admin).\n4. Edited screenshots void all payouts immediately.",
        paymentGuideBn = "• স্কোয়াড ক্যাপ্টেনের FZ Wallet থেকে এন্ট্রি ফি কাটা হবে।\n• 1–5 তম স্থানের প্রাইজ ও কিল রিওয়ার্ড ক্যাপ্টেনের ওয়ালেটে জমা হবে।\n• ওয়ালেট থেকে bKash / Nagad এ সহজে উইথড্র করা যাবে।",
        paymentGuideEn = "• Squad captain's FZ Wallet is charged the single squad entry fee.\n• Placement (1st–5th) and kill rewards are credited to the verified captain's wallet.\n• Withdraw directly to bKash, Nagad, Rocket, or Upay anytime.",
        claimGuideBn = "১. ম্যাচ শেষে পুরো স্কোয়াড রেজাল্ট স্ক্রিনশট নিন।\n২. 'প্রাইজ ক্লেইম' এ UID, IGN, র‍্যাংক (1–5) এবং মোট কিল সাবমিট করুন।\n৩. অ্যাডমিন যাচাই করে পেমেন্ট অনুমোদন করলে সরাসরি ফোনে নোটিফিকেশন পাবেন।",
        claimGuideEn = "1. Capture the complete squad scoreboard right after the match.\n2. Submit UID, IGN, Rank (1–5), and total squad kills in 'Claim Victory Prize'.\n3. Receive a direct phone notification when Admin verifies and pays your wallet."
    )
    MatchCategory.CLASH_SQUAD -> ModeTemplate(
        id = category.name,
        category = category.name,
        minPlayers = 2L,
        maxPlayers = 8L,
        prizeHoldersCount = 1L,
        prizeSplitRatios = listOf(100L),
        defaultEntryFee = 120L,
        defaultPrizePool = 216L,
        defaultPerKill = 0L,
        hp = 200L,
        limitedAmmo = false,
        characterSkill = false,
        roomType = "Clash Squad 4v4",
        winnerUnitEn = "Team",
        winnerUnitBn = "টিম",
        rulesBn = "১. আনলিমিটেড গ্লু ওয়াল / অ্যামো ও ক্যারেক্টার স্কিল অফ (অ্যাডমিন চাইলে পরিবর্তন করতে পারবে)।\n২. ছাদে ওঠা, ডাবল ভেক্টর বা গ্রেনেড স্প্যাম নিষিদ্ধ (যদি রুমে সেট করা থাকে)।\n৩. শুধুমাত্র 1 টি বিজয়ী টিম সম্পূর্ণ প্রাইজ পাবে।\n৪. রুমের সময়মতো না ঢুকলে অপর টিম ওয়াকওভার পাবে।",
        rulesEn = "1. Unlimited ammo/gloo walls, character skills off (unless overridden by Admin).\n2. Roof camping, double vector, or grenade spam banned if noted in room rules.\n3. Winner-takes-all: 1 winning team receives the entire prize pool.\n4. Late teams forfeit by walkover after room countdown expires.",
        paymentGuideBn = "• উভয় টিমের এন্ট্রি ফি FZ Wallet এ এসক্রো হিসেবে লক থাকে।\n• ম্যাচ জিতলে বিজয়ী টিম সরাসরি প্রাইজ পাবে।\n• ম্যাচ বাতিল হলে উভয় টিমের ফি স্বয়ংক্রিয়ভাবে রিফান্ড হবে।",
        paymentGuideEn = "• Entry fees are held safely in FZ Wallet escrow.\n• The winning team receives the full prize pot after screenshot verification.\n• Canceled rooms trigger instant automatic refunds.",
        claimGuideBn = "১. 7-রাউন্ড ভিক্টরি স্ক্রিনশট (উভয় টিমের নাম ও কিলসহ) আপলোড করুন।\n২. আপনার UID ও IGN নিশ্চিত করুন।\n৩. অ্যাডমিন যাচাই করে সাথে সাথে বিজয়ী টিমের ওয়ালেটে টাকা পাঠাবে।",
        claimGuideEn = "1. Upload the final Victory scoreboard showing both teams clearly.\n2. Confirm your registered UID and IGN.\n3. Admin verifies and credits the winning team's wallet."
    )
    MatchCategory.LONE_WOLF -> ModeTemplate(
        id = category.name,
        category = category.name,
        minPlayers = 2L,
        maxPlayers = 2L,
        prizeHoldersCount = 1L,
        prizeSplitRatios = listOf(100L),
        defaultEntryFee = 50L,
        defaultPrizePool = 90L,
        defaultPerKill = 0L,
        hp = 500L,
        limitedAmmo = false,
        characterSkill = false,
        roomType = "1v1 Headshot Only",
        winnerUnitEn = "Player",
        winnerUnitBn = "প্লেয়ার",
        rulesBn = "১. 1v1 ডুয়েল — শুধুমাত্র 1 জন বিজয়ী প্রাইজ পাবে।\n২. বডি শট / প্যানেল / ম্যাক্রো ব্যবহার সম্পূর্ণ নিষিদ্ধ।\n৩. শুধুমাত্র নির্ধারিত অস্ত্র (যেমন: Desert Eagle / M1887) ব্যবহার করতে হবে।\n৪. ম্যাচ ড্র হলে অ্যাডমিনের সিদ্ধান্তে রিম্যাচ হবে।",
        rulesEn = "1. Pure 1v1 duel — winner takes 100% of the prize pool.\n2. Macro, config files, panels, or emulators mean instant ban.\n3. Use only approved weapons (e.g., Desert Eagle / M1887).\n4. Disputed draws are resolved via Admin-ordered rematch.",
        paymentGuideBn = "• 2 জন প্লেয়ারের এন্ট্রি ফি FZ Wallet এ সুরক্ষিত থাকে।\n• 1 জন বিজয়ী ভিক্টরি প্রুফ অনুমোদনের পর টাকা পাবেন।",
        paymentGuideEn = "• Both players' entry fees are securely held in FZ Wallet escrow.\n• The single winner receives the payout after Admin verification.",
        claimGuideBn = "১. BOOYAH / VICTORY স্ক্রিনশট আপলোড করুন যেখানে আপনার ও প্রতিপক্ষের নাম স্পষ্ট।\n২. UID ও IGN সাবমিট করে অ্যাডমিন অনুমোদনের জন্য অপেক্ষা করুন।",
        claimGuideEn = "1. Upload the VICTORY screenshot showing both player names clearly.\n2. Confirm UID and IGN and await fast Admin approval."
    )
    MatchCategory.CUSTOM -> ModeTemplate(
        id = category.name,
        category = category.name,
        minPlayers = 2L,
        maxPlayers = 12L,
        prizeHoldersCount = 2L,
        prizeSplitRatios = listOf(70L, 30L),
        defaultEntryFee = 60L,
        defaultPrizePool = 500L,
        defaultPerKill = 15L,
        hp = 200L,
        limitedAmmo = false,
        characterSkill = true,
        roomType = "Custom Room",
        winnerUnitEn = "Player",
        winnerUnitBn = "প্লেয়ার",
        rulesBn = "১. এই কাস্টম রুমের বিশেষ নিয়মাবলী অ্যাডমিন উপরে উল্লেখ করবেন।\n২. রুম পাসওয়ার্ড বাইরে শেয়ার করা নিষিদ্ধ।\n৩. যেকোনো সন্দেহজনক গেমপ্লেতে অ্যাডমিন ভিডিও প্রুফ চাইতে পারবে।",
        rulesEn = "1. Follow the custom room rules specified by the Admin for this lobby.\n2. Do not share the room password with non-registered players.\n3. Admin may request gameplay proof in disputed situations.",
        paymentGuideBn = "• FZ Wallet থেকে এন্ট্রি ফি কাটা হবে এবং ম্যাচ বাতিল হলে 100% রিফান্ড।\n• প্রাইজ হোল্ডার সংখ্যা (1–5) অ্যাডমিন প্রতি ম্যাচে নির্ধারণ করতে পারবে।",
        paymentGuideEn = "• Entry fee is deducted from FZ Wallet with automatic refund on cancellation.\n• Prize holder count (1–5) is set per match by Admin.",
        claimGuideBn = "১. ম্যাচ শেষে ক্লিয়ার রেজাল্ট স্ক্রিনশট, UID ও IGN জমা দিন।\n২. অ্যাডমিন যাচাই করে আপনার FZ Wallet এ প্রাইজ পাঠিয়ে দেবে।",
        claimGuideEn = "1. Submit your result screenshot, UID, and IGN after the match.\n2. Admin verifies and pays out directly to your FZ Wallet."
    )
    MatchCategory.FREE_GIVEAWAY -> ModeTemplate(
        id = category.name,
        category = category.name,
        minPlayers = 10L,
        maxPlayers = 48L,
        prizeHoldersCount = 5L,
        prizeSplitRatios = listOf(35L, 25L, 18L, 12L, 10L),
        defaultEntryFee = 0L,
        defaultPrizePool = 500L,
        defaultPerKill = 10L,
        hp = 200L,
        limitedAmmo = true,
        characterSkill = true,
        roomType = "Free Giveaway",
        winnerUnitEn = "Player",
        winnerUnitBn = "প্লেয়ার",
        rulesBn = "১. সম্পূর্ণ ফ্রি এন্ট্রি — কোনো টাকা লাগবে না।\n২. ফেক বা ডুপ্লিকেট একাউন্ট দিয়ে জয়েন করলে স্থায়ী ব্যান।\n৩. শীর্ষ 5 জন বিজয়ী প্রাইজ পাবে।",
        rulesEn = "1. 100% free entry — zero wallet balance needed.\n2. Multi-account / fake UID abuse leads to permanent ban.\n3. Top 5 winners share the giveaway prize pool.",
        paymentGuideBn = "• এই ম্যাচে কোনো এন্ট্রি ফি নেই।\n• বিজয়ী প্রাইজ সরাসরি FZ Wallet বোনাস/উইনিং ব্যালেন্সে জমা হবে।",
        paymentGuideEn = "• Zero entry fee required for this match.\n• Verified winners receive rewards straight into their FZ Wallet.",
        claimGuideBn = "১. আপনার র‍্যাংক স্ক্রিনশট, UID ও IGN আপলোড করুন।\n২. অ্যাডমিন যাচাই করে প্রাইজ পাঠাবে।",
        claimGuideEn = "1. Upload your rank screenshot along with UID and IGN.\n2. Admin verifies and credits your giveaway reward."
    )
    MatchCategory.MEGA_CUP -> ModeTemplate(
        id = category.name,
        category = category.name,
        minPlayers = 24L,
        maxPlayers = 48L,
        prizeHoldersCount = 5L,
        prizeSplitRatios = listOf(40L, 25L, 15L, 12L, 8L),
        defaultEntryFee = 150L,
        defaultPrizePool = 6000L,
        defaultPerKill = 30L,
        hp = 200L,
        limitedAmmo = true,
        characterSkill = true,
        roomType = "Mega Championship",
        winnerUnitEn = "Squad",
        winnerUnitBn = "স্কোয়াড",
        rulesBn = "১. বড় টুর্নামেন্ট — সময়মতো চেক-ইন না করলে স্লট বাতিল হবে।\n২. টিমের সব সদস্যের UID আগে থেকেই ভেরিফাই করা থাকতে হবে।\n৩. পিসি/ইমুলেটর/হ্যাকের কোনো ছাড় নেই; লাইভ স্ক্রিন রেকর্ড রাখা ভালো।\n৪. সর্বোচ্চ 5 টি চ্যাম্পিয়ন স্কোয়াড প্রাইজ হোল্ডার হবে।",
        rulesEn = "1. Championship lobby — missing check-in forfeits your slot.\n2. Every squad member's UID must be verified prior to launch.\n3. Zero tolerance for emulators/hacks; keep screen recording ready.\n4. Up to 5 top squads win placement prize payouts.",
        paymentGuideBn = "• ক্যাপ্টেনের FZ Wallet থেকে এন্ট্রি ফি কাটা হবে।\n• 1–5 স্থান ও কিল প্রাইজ অ্যাডমিন ভেরিফিকেশনের পর দ্রুত পেমেন্ট হবে।",
        paymentGuideEn = "• Captain's FZ Wallet is charged once per squad.\n• Top 5 placements and kill rewards are paid right after verification.",
        claimGuideBn = "১. ফাইনাল ম্যাচ রেজাল্ট স্ক্রিনশট, ক্যাপ্টেন UID, IGN এবং কিল সংখ্যা সাবমিট করুন।\n২. যাচাই শেষে সরাসরি ফোনে পেমেন্ট কনফার্মেশন নোটিফিকেশন পাবেন।",
        claimGuideEn = "1. Submit the final match screenshot, Captain UID, IGN, and total kills.\n2. Get a direct phone notification once Admin verifies and pays out."
    )
}
