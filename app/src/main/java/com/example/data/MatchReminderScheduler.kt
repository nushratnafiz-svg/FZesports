package com.example.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * Play-policy compliant BroadcastReceiver that posts local T-15m / T-5m match alerts
 * without requiring restricted SCHEDULE_EXACT_ALARM permissions.
 */
class MatchReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return
        val title = intent.getStringExtra(MatchReminderScheduler.EXTRA_TITLE) ?: "FZ Esports Match Alert"
        val body = intent.getStringExtra(MatchReminderScheduler.EXTRA_BODY) ?: "Your match starts soon!"
        val notifId = intent.getIntExtra(MatchReminderScheduler.EXTRA_NOTIF_ID, title.hashCode())
        FXAudioEngine.play(context, SfxType.ALERT_TICK)
        FZNotificationHelper.showLocalNotification(
            context = context,
            id = notifId,
            title = title,
            body = body,
            type = "REMINDER"
        )
    }
}

object MatchReminderScheduler {
    const val EXTRA_TITLE = "fz_extra_title"
    const val EXTRA_BODY = "fz_extra_body"
    const val EXTRA_NOTIF_ID = "fz_extra_notif_id"

    private const val PREFS = "fz_match_reminders"
    private const val KEY_IDS = "scheduled_match_ids"
    private const val FIFTEEN_MIN_MS = 15L * 60L * 1000L
    private const val FIVE_MIN_MS = 5L * 60L * 1000L

    fun scheduleForMatch(
        context: Context,
        tournament: Tournament,
        isBangla: Boolean = true,
        enabled: Boolean = true
    ) {
        if (!enabled) {
            cancelForMatch(context, tournament.id)
            return
        }
        val start = tournament.startTimeMillis
        val now = System.currentTimeMillis()
        if (start <= now + 60_000L) return

        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val t15 = start - FIFTEEN_MIN_MS
        val t5 = start - FIVE_MIN_MS

        if (t15 > now + 15_000L) {
            val title15 = if (isBangla) {
                "আর ১৫ মিনিট বাকি! #${tournament.matchCode}"
            } else {
                "Starts in 15 mins! #${tournament.matchCode}"
            }
            val body15 = if (isBangla) {
                "${tournament.title} (${tournament.mapName}) — রুম আইডি শীঘ্রই আসছে, প্রস্তুত হন!"
            } else {
                "${tournament.title} (${tournament.mapName}) — Room ID unlocking soon. Gear up!"
            }
            scheduleOne(context, am, requestCode(tournament.id, 15), t15, title15, body15)
        }

        if (t5 > now + 15_000L) {
            val title5 = if (isBangla) {
                "ম্যাচ শুরু হতে ৫ মিনিট! #${tournament.matchCode}"
            } else {
                "Match live in 5 mins! #${tournament.matchCode}"
            }
            val body5 = if (isBangla) {
                "এখনই FZ Esports খুলুন এবং Room ID ও পাসওয়ার্ড নিয়ে লবিতে ঢুকুন।"
            } else {
                "Open FZ Esports now to copy Room ID & Password and enter the lobby."
            }
            scheduleOne(context, am, requestCode(tournament.id, 5), t5, title5, body5)
        }

        saveScheduledId(context, tournament.id, add = true)
    }

    fun cancelForMatch(context: Context, tournamentId: String) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        listOf(15, 5).forEach { mins ->
            val pi = PendingIntent.getBroadcast(
                context,
                requestCode(tournamentId, mins),
                Intent(context, MatchReminderReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                am.cancel(pi)
                pi.cancel()
            }
        }
        saveScheduledId(context, tournamentId, add = false)
    }

    fun syncReminders(
        context: Context,
        tournaments: List<Tournament>,
        joinedIds: Set<String>,
        bookmarkedIds: Set<String>,
        isBangla: Boolean,
        notificationsEnabled: Boolean
    ) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val currentlyScheduled = prefs.getStringSet(KEY_IDS, emptySet())?.toSet().orEmpty()
        if (!notificationsEnabled) {
            currentlyScheduled.forEach { cancelForMatch(context, it) }
            return
        }
        val activeTargets = (joinedIds + bookmarkedIds)
        // Cancel stale/unbookmarked ones
        currentlyScheduled.filter { it !in activeTargets }.forEach { cancelForMatch(context, it) }
        // Ensure upcoming active targets have alerts scheduled
        tournaments
            .filter { it.id in activeTargets && it.status in listOf("UPCOMING", "FULL", "WAITLIST") }
            .forEach { t ->
                scheduleForMatch(context, t, isBangla = isBangla, enabled = true)
            }
    }

    fun hasReminder(context: Context, tournamentId: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return tournamentId in prefs.getStringSet(KEY_IDS, emptySet()).orEmpty()
    }

    private fun scheduleOne(
        context: Context,
        am: AlarmManager,
        reqCode: Int,
        triggerAtMillis: Long,
        title: String,
        body: String
    ) {
        val intent = Intent(context, MatchReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_NOTIF_ID, reqCode)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                am.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } catch (_: SecurityException) {
            // Gracefully ignore if OEM restricts wake alarms
        }
    }

    private fun requestCode(tournamentId: String, mins: Int): Int =
        ("${tournamentId}_$mins").hashCode()

    private fun saveScheduledId(context: Context, id: String, add: Boolean) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val set = prefs.getStringSet(KEY_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (add) set.add(id) else set.remove(id)
        prefs.edit().putStringSet(KEY_IDS, set).apply()
    }
}
