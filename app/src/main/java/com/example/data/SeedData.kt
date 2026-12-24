package com.example.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

/**
 * Replaces the old automatic demo seeder.
 * Purges ONLY known starter fake document IDs once on Super Admin open,
 * flips `app_settings/main.demoPurged = true`, and never deletes real user data.
 */
object SeedData {
    private val DEMO_TOURNAMENT_IDS = (1041..1049).map { "fz_$it" }
    private val DEMO_PROOF_IDS = listOf("p1", "p2", "p3", "p4")
    private val DEMO_LEADERBOARD_IDS = (1..6).map { "lb_$it" }
    private const val DEMO_PROMO_ID = "FZWELCOME"
    private const val DEMO_NOTIF_ID = "welcome_broadcast"

    private val DEMO_NUMBERS = setOf(
        "01712-345678",
        "01812-345678",
        "01912-345678",
        "01612-345678"
    )
    private const val DEMO_ANNOUNCEMENT = "Weekend Mega Cup registrations open! ৳10,000 Prize Pool."
    private const val DEMO_WHATSAPP = "https://wa.me/8801712345678"
    private const val DEMO_TELEGRAM = "https://t.me/fzesportsbd"
    private const val DEMO_TOTAL_PAID_OUT = 148500L

    suspend fun purgeDemoDataOnce(
        db: FirebaseFirestore,
        adminUid: String,
        force: Boolean = false
    ): Result<Int> {
        return try {
            val settingsRef = db.collection("app_settings").document("main")
            val settingsSnap = try {
                settingsRef.get().await()
            } catch (_: Exception) {
                null
            }
            if (!force && settingsSnap?.getBoolean("demoPurged") == true) {
                return Result.success(0)
            }

            val batch = db.batch()
            var removedCount = 0

            DEMO_TOURNAMENT_IDS.forEach { id ->
                batch.delete(db.collection("tournaments").document(id))
                batch.delete(db.collection("room_vaults").document(id))
                removedCount++
            }
            DEMO_PROOF_IDS.forEach { id ->
                batch.delete(db.collection("payment_proofs").document(id))
                removedCount++
            }
            DEMO_LEADERBOARD_IDS.forEach { id ->
                batch.delete(db.collection("leaderboard").document(id))
                removedCount++
            }
            batch.delete(db.collection("promo_codes").document(DEMO_PROMO_ID))
            batch.delete(db.collection("notifications").document(DEMO_NOTIF_ID))
            removedCount += 2

            val cleanSettings = hashMapOf<String, Any>(
                "demoPurged" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (settingsSnap == null || !settingsSnap.exists()) {
                cleanSettings["bkashNumber"] = ""
                cleanSettings["bkashType"] = "Personal"
                cleanSettings["nagadNumber"] = ""
                cleanSettings["nagadType"] = "Personal"
                cleanSettings["rocketNumber"] = ""
                cleanSettings["rocketType"] = "Personal"
                cleanSettings["upayNumber"] = ""
                cleanSettings["upayType"] = "Personal"
                cleanSettings["paymentInstructions"] = ""
                cleanSettings["autoGatewayEnabled"] = false
                cleanSettings["gatewayProvider"] = ""
                cleanSettings["minDeposit"] = 50L
                cleanSettings["maxDeposit"] = 10000L
                cleanSettings["minWithdraw"] = 100L
                cleanSettings["maxWithdraw"] = 20000L
                cleanSettings["withdrawFeePercent"] = 0L
                cleanSettings["referralBonus"] = 0L
                cleanSettings["maintenanceMode"] = false
                cleanSettings["announcement"] = ""
                cleanSettings["whatsappUrl"] = ""
                cleanSettings["telegramUrl"] = ""
                cleanSettings["totalPaidOut"] = 0L
                cleanSettings["latestVersionCode"] = 1L
                cleanSettings["latestVersionName"] = "1.0"
                cleanSettings["updateDownloadUrl"] = ""
                cleanSettings["updateFeedUrl"] = ""
                cleanSettings["updateSha256"] = ""
                cleanSettings["forceUpdate"] = false
                cleanSettings["updateNotesBn"] = ""
                cleanSettings["updateNotesEn"] = ""
            } else {
                if (settingsSnap.getString("bkashNumber") in DEMO_NUMBERS) cleanSettings["bkashNumber"] = ""
                if (settingsSnap.getString("nagadNumber") in DEMO_NUMBERS) cleanSettings["nagadNumber"] = ""
                if (settingsSnap.getString("rocketNumber") in DEMO_NUMBERS) cleanSettings["rocketNumber"] = ""
                if (settingsSnap.getString("upayNumber") in DEMO_NUMBERS) cleanSettings["upayNumber"] = ""
                if (settingsSnap.getString("announcement") == DEMO_ANNOUNCEMENT) cleanSettings["announcement"] = ""
                if (settingsSnap.getString("whatsappUrl") == DEMO_WHATSAPP) cleanSettings["whatsappUrl"] = ""
                if (settingsSnap.getString("telegramUrl") == DEMO_TELEGRAM) cleanSettings["telegramUrl"] = ""
                if (settingsSnap.getLong("totalPaidOut") == DEMO_TOTAL_PAID_OUT) cleanSettings["totalPaidOut"] = 0L
                if (settingsSnap.getLong("latestVersionCode") == null) cleanSettings["latestVersionCode"] = 1L
                if (settingsSnap.getString("latestVersionName") == null) cleanSettings["latestVersionName"] = "1.0"
            }

            batch.set(settingsRef, cleanSettings, SetOptions.merge())
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorUid" to adminUid,
                    "action" to "PURGE_DEMO_DATA",
                    "target" to "starter_seed_ids",
                    "reason" to "Auto-removed legacy sample/demo documents",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(removedCount)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
