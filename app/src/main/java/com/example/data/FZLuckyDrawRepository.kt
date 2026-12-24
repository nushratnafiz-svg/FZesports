package com.example.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale
import kotlin.math.abs

class FZLuckyDrawRepository(private val db: FirebaseFirestore) {

    fun observeMyVouchers(uid: String): Flow<List<LuckyVoucher>> =
        db.collection("users").document(uid)
            .collection("lucky_vouchers")
            .snapshots()
            .map { snap ->
                snap.toObjects(LuckyVoucher::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareBy<LuckyVoucher> { if (it.status == "AVAILABLE") 0 else 1 }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
            }

    fun observeMyDraws(uid: String): Flow<List<LuckyDrawRecord>> =
        db.collection("users").document(uid)
            .collection("lucky_draws")
            .snapshots()
            .map { snap ->
                snap.toObjects(LuckyDrawRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    private fun generateVoucherCode(prefix: String, uid: String, salt: Long): String {
        val raw = abs((uid + salt + System.nanoTime()).hashCode()).toString(36).uppercase(Locale.ROOT)
        return (prefix + raw).take(12).padEnd(8, '7')
    }

    /**
     * First Milestone (500+ BDT spent): Guarantees 1 Free Match Pass (up to ৳200 entry, any mode).
     */
    suspend fun claimMilestone500(profile: UserProfile): Result<LuckyVoucher> = runCatching {
        val uid = profile.userId.ifBlank { profile.id }
        require(profile.luckySpendBdt >= 500L) {
            "Play ৳${500L - profile.luckySpendBdt} more in paid matches to unlock your Guaranteed Free Match Pass."
        }
        val drawRef = db.collection("users").document(uid).collection("lucky_draws").document("MILESTONE_500")
        val voucherRef = db.collection("users").document(uid).collection("lucky_vouchers").document("MILESTONE_500")
        if (drawRef.get().await().exists()) {
            throw IllegalStateException("First ৳500 Milestone Free Match Pass already claimed.")
        }

        val code = generateVoucherCode("FZM", uid, 500L)
        val batch = db.batch()
        batch.set(
            drawRef,
            mapOf(
                "userId" to uid,
                "drawType" to "MILESTONE_500",
                "tierIndex" to 0L,
                "spendSnapshot" to profile.luckySpendBdt,
                "rewardTitle" to "Guaranteed Free Match Pass (৳200 Max)",
                "voucherId" to "MILESTONE_500",
                "bonusAmount" to 0L,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            voucherRef,
            mapOf(
                "userId" to uid,
                "voucherCode" to code,
                "source" to "MILESTONE_500",
                "category" to "ANY",
                "maxEntryFee" to 200L,
                "status" to "AVAILABLE",
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            db.collection("notifications").document(),
            mapOf(
                "userId" to uid,
                "title" to "Free Match Pass Unlocked!",
                "body" to "You reached ৳500+ match spend. Voucher $code is ready in your Wallet & Join Match sheet.",
                "type" to "REWARD",
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()

        LuckyVoucher(
            id = "MILESTONE_500",
            userId = uid,
            voucherCode = code,
            source = "MILESTONE_500",
            category = "ANY",
            maxEntryFee = 200L,
            status = "AVAILABLE"
        )
    }.onFailure { if (it is CancellationException) throw it }

    /**
     * 500–1000+ BDT Spend Bracket Lucky Spin: Awards a random Free Match Entry Pass.
     * Spin tier i unlocks at luckySpendBdt >= i * 500 (e.g. SPIN_1 at 500-999, SPIN_2 at 1000-1499, etc.).
     */
    suspend fun claimSpinReward(
        profile: UserProfile,
        tierIndex: Long,
        segment: LuckyWheelSegment
    ): Result<LuckyVoucher> = runCatching {
        val uid = profile.userId.ifBlank { profile.id }
        val requiredSpend = tierIndex * 500L
        require(tierIndex >= 1L && profile.luckySpendBdt >= requiredSpend) {
            "Need ৳$requiredSpend total match spend for Lucky Spin #$tierIndex."
        }
        val docId = "SPIN_$tierIndex"
        val drawRef = db.collection("users").document(uid).collection("lucky_draws").document(docId)
        val voucherRef = db.collection("users").document(uid).collection("lucky_vouchers").document(docId)
        if (drawRef.get().await().exists()) {
            throw IllegalStateException("Lucky Spin #$tierIndex already claimed.")
        }

        val code = generateVoucherCode("FZS", uid, tierIndex)
        val batch = db.batch()
        batch.update(
            db.collection("users").document(uid),
            mapOf(
                "luckySpinsUsed" to (profile.luckySpinsUsed + 1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            drawRef,
            mapOf(
                "userId" to uid,
                "drawType" to "SPIN_TIER",
                "tierIndex" to tierIndex,
                "spendSnapshot" to profile.luckySpendBdt,
                "rewardTitle" to "${segment.titleEn} (৳${segment.maxEntryFee} Max)",
                "voucherId" to docId,
                "bonusAmount" to 0L,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            voucherRef,
            mapOf(
                "userId" to uid,
                "voucherCode" to code,
                "source" to "LUCKY_SPIN",
                "category" to segment.category,
                "maxEntryFee" to segment.maxEntryFee,
                "status" to "AVAILABLE",
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()

        LuckyVoucher(
            id = docId,
            userId = uid,
            voucherCode = code,
            source = "LUCKY_SPIN",
            category = segment.category,
            maxEntryFee = segment.maxEntryFee,
            status = "AVAILABLE"
        )
    }.onFailure { if (it is CancellationException) throw it }
}
