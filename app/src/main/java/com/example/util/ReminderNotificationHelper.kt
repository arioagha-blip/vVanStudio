package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object ReminderNotificationHelper {
    private const val CHANNEL_ID = "kasku_bill_reminders"
    private const val CHANNEL_NAME = "Pengingat Tagihan Kas"
    private const val PREFS_NAME = "kasku_seen_reminders"
    private const val KEY_SEEN_IDS = "seen_ids"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Notifikasi pengingat iuran kas dari Bendahara KasKU"
                }
                manager.createNotificationChannel(channel)
            }
        }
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

    fun markReminderSeenAndCheckShouldNotify(context: Context, reminderId: String): Boolean {
        if (reminderId.isBlank()) return false
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val seen = prefs.getStringSet(KEY_SEEN_IDS, emptySet()).orEmpty().toMutableSet()
        if (reminderId in seen) return false
        seen.add(reminderId)
        val trimmed = if (seen.size > 100) seen.toList().takeLast(80).toSet() else seen
        prefs.edit().putStringSet(KEY_SEEN_IDS, trimmed).apply()
        return true
    }

    fun postReminderNotification(
        context: Context,
        reminderId: String,
        title: String,
        body: String
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        val pendingIntent = PendingIntent.getActivity(
            context,
            reminderId.hashCode(),
            launchIntent,
            pendingFlags
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title.ifBlank { "Pengingat KasKU" })
            .setContentText(body.lineSequence().firstOrNull().orEmpty().take(120))
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(reminderId.hashCode(), notification)
            true
        }.getOrDefault(false)
    }

    fun openEmailReminderComposer(
        context: Context,
        emails: List<String>,
        subject: String,
        body: String
    ): Result<Unit> {
        val cleanEmails = emails.map { it.trim() }.filter { ExportUtils.isValidEmail(it) }.distinct()
        if (cleanEmails.isEmpty()) {
            return Result.failure(
                IllegalStateException("Belum ada email siswa yang tersimpan untuk siswa yang belum lunas.")
            )
        }
        return runCatching {
            val mailtoIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                putExtra(Intent.EXTRA_BCC, cleanEmails.toTypedArray())
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
            }
            if (mailtoIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(Intent.createChooser(mailtoIntent, "Kirim Pengingat Email"))
            } else {
                val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_BCC, cleanEmails.toTypedArray())
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    putExtra(Intent.EXTRA_TEXT, body)
                }
                context.startActivity(Intent.createChooser(fallbackIntent, "Kirim Pengingat Email"))
            }
        }
    }
}
