package com.example.data

/**
 * Bilingual formatters for canonical Firestore keys (maps, modes, statuses, payment methods, roles)
 * while preserving 0-9 numerals for timers, IDs, UIDs, phones, and Taka amounts.
 */
fun localizedCategoryLabel(category: MatchCategory, isBangla: Boolean): String =
    if (isBangla) category.bnLabel else category.label

fun localizedCategoryShortTag(category: MatchCategory, isBangla: Boolean): String =
    if (!isBangla) category.shortTag else when (category) {
        MatchCategory.BR_SOLO -> "সোলো"
        MatchCategory.BR_DUO -> "ডুও"
        MatchCategory.BR_SQUAD -> "স্কোয়াড"
        MatchCategory.CLASH_SQUAD -> "সিএস"
        MatchCategory.LONE_WOLF -> "1v1"
        MatchCategory.CUSTOM -> "কাস্টম"
        MatchCategory.FREE_GIVEAWAY -> "ফ্রি"
        MatchCategory.MEGA_CUP -> "মেগা"
    }

fun localizedMapName(raw: String, isBangla: Boolean): String =
    if (!isBangla) raw else when (raw.trim().lowercase()) {
        "bermuda" -> "বারমুডা"
        "bermuda remastered" -> "বারমুডা রিমাস্টার্ড"
        "purgatory" -> "পারগেটরি"
        "kalahari" -> "কালাহারি"
        "alpine" -> "আলপাইন"
        "nexterra" -> "নেক্সটেরা"
        "all maps", "all" -> "সব ম্যাপ"
        else -> raw
    }

fun localizedMatchStatus(status: MatchStatus, isBangla: Boolean): String =
    if (!isBangla) status.name else when (status) {
        MatchStatus.DRAFT -> "ড্রাফট"
        MatchStatus.UPCOMING -> "আসন্ন"
        MatchStatus.LIVE -> "লাইভ"
        MatchStatus.FULL -> "পূর্ণ"
        MatchStatus.WAITLIST -> "ওয়েটলিস্ট"
        MatchStatus.RESULT -> "ফলাফল"
        MatchStatus.CANCELED -> "বাতিল"
    }

fun localizedMatchStatus(raw: String, isBangla: Boolean): String =
    localizedMatchStatus(MatchStatus.from(raw), isBangla)

fun localizedRegStatus(raw: String, isBangla: Boolean): String =
    if (!isBangla) raw.uppercase() else when (raw.uppercase()) {
        "JOINED" -> "জয়েনড"
        "WAITLIST" -> "ওয়েটলিস্ট"
        "REFUNDED" -> "রিফান্ড"
        "RESULT" -> "ফলাফল"
        "DISQUALIFIED" -> "বাতিল"
        else -> raw
    }

fun localizedTxType(type: TxType, isBangla: Boolean): String =
    if (!isBangla) type.name.replace("_", " ") else when (type) {
        TxType.DEPOSIT -> "ডিপোজিট"
        TxType.WITHDRAWAL -> "উইথড্র"
        TxType.ENTRY_FEE -> "এন্ট্রি ফি"
        TxType.WINNING -> "উইনিং"
        TxType.REFUND -> "রিফান্ড"
        TxType.BONUS -> "বোনাস"
        TxType.DIAMOND_TOPUP -> "ডায়মন্ড টপ-আপ"
    }

fun localizedTxType(raw: String, isBangla: Boolean): String =
    localizedTxType(TxType.from(raw), isBangla)

fun localizedTxMethod(method: TxMethod, isBangla: Boolean): String =
    if (!isBangla) method.name else when (method) {
        TxMethod.BKASH -> "বিকাশ"
        TxMethod.NAGAD -> "নগদ"
        TxMethod.ROCKET -> "রকেট"
        TxMethod.UPAY -> "উপায়"
        TxMethod.WALLET -> "FZ ওয়ালেট"
        TxMethod.DIAMOND -> "ডায়মন্ড"
    }

fun localizedTxMethod(raw: String, isBangla: Boolean): String =
    localizedTxMethod(TxMethod.from(raw), isBangla)

fun localizedTxStatus(status: TxStatus, isBangla: Boolean): String =
    if (!isBangla) status.name else when (status) {
        TxStatus.PENDING -> "পেন্ডিং"
        TxStatus.APPROVED -> "অনুমোদিত"
        TxStatus.REJECTED -> "বাতিল"
        TxStatus.PAID -> "পরিশোধিত"
        TxStatus.COMPLETED -> "সম্পন্ন"
        TxStatus.CANCELED -> "বাতিলকৃত"
    }

fun localizedTxStatus(raw: String, isBangla: Boolean): String =
    localizedTxStatus(TxStatus.from(raw), isBangla)

fun localizedRole(role: UserRole, isBangla: Boolean): String =
    if (!isBangla) when (role) {
        UserRole.SUPER_ADMIN -> "SUPER ADMIN"
        UserRole.MATCH_HOST -> "MATCH HOST"
        UserRole.PLAYER -> "PLAYER"
    } else when (role) {
        UserRole.SUPER_ADMIN -> "সুপার অ্যাডমিন"
        UserRole.MATCH_HOST -> "ম্যাচ হোস্ট"
        UserRole.PLAYER -> "প্লেয়ার"
    }

fun localizedRole(raw: String, isBangla: Boolean): String =
    localizedRole(UserRole.from(raw), isBangla)

fun localizedRoomType(raw: String, isBangla: Boolean): String =
    if (!isBangla) raw else when (raw.trim().lowercase()) {
        "classic" -> "ক্লাসিক"
        "clash squad" -> "ক্ল্যাশ স্কোয়াড"
        "headshot only" -> "শুধু হেডশট"
        "sniper only" -> "শুধু স্নাইপার"
        "no grenade" -> "গ্রেনেড ছাড়া"
        "custom" -> "কাস্টম"
        else -> raw
    }

fun localizedDeviceRule(raw: String, isBangla: Boolean): String =
    if (!isBangla) raw else when (raw.trim().lowercase()) {
        "mobile only" -> "শুধু মোবাইল"
        "all devices" -> "সব ডিভাইস"
        "no emulator" -> "ইমুলেটর নিষিদ্ধ"
        else -> raw
    }

fun localizedPerspective(raw: String, isBangla: Boolean): String =
    if (!isBangla) raw else when (raw.trim().uppercase()) {
        "TPP" -> "টিপিপি (TPP)"
        "FPP" -> "এফপিপি (FPP)"
        else -> raw
    }

fun localizedTicketStatus(raw: String, isBangla: Boolean): String =
    if (!isBangla) raw.uppercase() else when (raw.uppercase()) {
        "OPEN" -> "খোলা"
        "REPLIED" -> "উত্তর দেওয়া হয়েছে"
        "RESOLVED" -> "সমাধান হয়েছে"
        "CLOSED" -> "বন্ধ"
        else -> raw
    }

fun localizedSortOption(raw: String, isBangla: Boolean): String =
    if (!isBangla) raw else when (raw) {
        "Starting Soonest" -> "শীঘ্রই শুরু"
        "Highest Prize" -> "সর্বোচ্চ প্রাইজ"
        "Lowest Entry" -> "কম এন্ট্রি"
        "Almost Full" -> "প্রায় পূর্ণ"
        else -> raw
    }

/** Convenience inline selector for concise bilingual UI copy. */
fun bi(isBangla: Boolean, bn: String, en: String): String = if (isBangla) bn else en
