package com.example.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object FZNotificationHelper {
    const val CHANNEL_MATCHES = "fz_matches_rooms"
    const val CHANNEL_WALLET = "fz_wallet_prizes"
    const val CHANNEL_CHALLENGES = "fz_challenges"
    const val CHANNEL_ANNOUNCEMENTS = "fz_announcements"

    private const val PREFS_NAME = "fz_notif_seen_prefs"
    private const val KEY_SEEN_IDS = "seen_ids"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channels = listOf(
            NotificationChannel(
                CHANNEL_MATCHES,
                "Matches & Rooms",
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Room ID, password releases, and new tournaments" },
            NotificationChannel(
                CHANNEL_WALLET,
                "Wallet & Prizes",
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Victory claim approvals, payouts, deposits, and refunds" },
            NotificationChannel(
                CHANNEL_CHALLENGES,
                "Challenges",
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Admin and player challenge alerts" },
            NotificationChannel(
                CHANNEL_ANNOUNCEMENTS,
                "Announcements",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Admin broadcasts and live updates" }
        )
        channels.forEach { nm.createNotificationChannel(it) }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun channelForType(type: String): String = when (type.uppercase()) {
        "ROOM", "MATCH", "REMINDER", "MATCH_NEW", "TOURNAMENT" -> CHANNEL_MATCHES
        "WINNING", "PRIZE", "WALLET", "DEPOSIT", "WITHDRAW", "REFUND", "CLAIM" -> CHANNEL_WALLET
        "CHALLENGE", "CHALLENGE_JOIN", "CHALLENGE_WIN" -> CHANNEL_CHALLENGES
        else -> CHANNEL_ANNOUNCEMENTS
    }

    fun dispatchUnseenNotifications(
        context: Context,
        items: List<NotificationItem>,
        notificationsEnabled: Boolean
    ) {
        if (!notificationsEnabled || items.isEmpty()) return
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val seen = prefs.getStringSet(KEY_SEEN_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        val isFirstRun = seen.isEmpty()

        // On very first hydration, seed IDs so old history doesn't flood the tray,
        // while keeping truly recent (< 2 min) unread alerts visible.
        val nowMs = System.currentTimeMillis()
        var changed = false

        items.take(25).forEach { item ->
            if (item.id.isBlank() || item.id in seen) return@forEach
            val createdMs = item.createdAt?.toDate()?.time ?: nowMs
            val isFresh = (nowMs - createdMs) < 120_000L
            seen.add(item.id)
            changed = true
            if (!item.read && (!isFirstRun || isFresh)) {
                showLocalNotification(
                    context = context,
                    id = item.id.hashCode(),
                    title = item.title,
                    body = item.body,
                    type = item.type
                )
            }
        }

        if (changed) {
            val trimmed = if (seen.size > 120) seen.toList().takeLast(120).toSet() else seen
            prefs.edit().putStringSet(KEY_SEEN_IDS, trimmed).apply()
        }
    }

    fun showLocalNotification(
        context: Context,
        id: Int,
        title: String,
        body: String,
        type: String = "SYSTEM"
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelForType(type))
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title.ifBlank { "FZ Esports" })
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)

        try {
            NotificationManagerCompat.from(context).notify(id, builder.build())
        } catch (_: SecurityException) {
            // Gracefully ignore if permission revoked between check and notify
        }
    }
}
