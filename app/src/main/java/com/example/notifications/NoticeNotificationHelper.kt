package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

data class NoticeSnapshotItem(
    val id: String,
    val title: String,
    val body: String,
    val tag: String,
    val isUrgent: Boolean,
    val updatedAtMillis: Long,
)

object NoticeNotificationHelper {
    const val CHANNEL_ID = "union_notices_channel"
    private const val CHANNEL_NAME = "ইউনিয়ন নোটিশ ও আপডেট"
    private const val CHANNEL_DESC = "অ্যাডমিন নতুন নোটিশ বা জরুরি ঘোষণা প্রকাশ করলে তাৎক্ষণিক বার্তা"

    private const val PREFS_NAME = "amar_union_notice_prefs"
    private const val KEY_INITIALIZED = "baseline_initialized"
    private const val KEY_SEEN_KEYS = "seen_notice_signatures"
    private const val MAX_STORED_SIGNATURES = 100

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = CHANNEL_DESC
                enableVibration(true)
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Compares incoming cloud notices against previously seen notice signatures.
     * On first baseline sync, stores existing notices silently so users are not spammed.
     * For every new or updated notice afterward, shows a real Android notification bar alert.
     */
    @Synchronized
    fun processNotices(context: Context, notices: List<NoticeSnapshotItem>) {
        val appContext = context.applicationContext
        createNotificationChannel(appContext)

        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val isInitialized = prefs.getBoolean(KEY_INITIALIZED, false)
        val previous = prefs.getStringSet(KEY_SEEN_KEYS, emptySet())?.toMutableSet() ?: mutableSetOf()

        val incomingKeys = notices.map { it.signatureKey() }
        if (!isInitialized) {
            prefs.edit()
                .putBoolean(KEY_INITIALIZED, true)
                .putStringSet(KEY_SEEN_KEYS, incomingKeys.take(MAX_STORED_SIGNATURES).toSet())
                .apply()
            return
        }
        if (notices.isEmpty()) return

        val newOrUpdated = notices.filter { item ->
            item.updatedAtMillis > 0L && !previous.contains(item.signatureKey())
        }

        if (newOrUpdated.isEmpty()) return

        // Update seen set first so concurrent worker + live listener never duplicate the same alert
        previous.addAll(incomingKeys)
        val trimmed = previous.toList().takeLast(MAX_STORED_SIGNATURES).toSet()
        prefs.edit().putStringSet(KEY_SEEN_KEYS, trimmed).apply()

        newOrUpdated.take(3).forEach { notice ->
            showNoticeNotification(appContext, notice)
        }
    }

    fun showNoticeNotification(context: Context, notice: NoticeSnapshotItem) {
        if (!hasNotificationPermission(context)) {
            Log.d("NoticeNotify", "POST_NOTIFICATIONS permission not granted; skipping notification")
            return
        }
        createNotificationChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_from_notice", true)
            putExtra("notice_id", notice.id)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notice.id.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val prefix = if (notice.isUrgent) "জরুরি নোটিশ" else notice.tag.ifBlank { "নতুন নোটিশ" }
        val titleText = "$prefix: ${notice.title}"
        val bodyText = notice.body.ifBlank { "বিস্তারিত জানতে অ্যাপে ট্যাপ করুন।" }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_notice)
            .setContentTitle(titleText)
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(
                if (notice.isUrgent) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_HIGH
            )
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notice.id.hashCode(), notification)
        } catch (e: SecurityException) {
            Log.w("NoticeNotify", "Notification blocked by OS permission: ${e.message}")
        }
    }

    private fun NoticeSnapshotItem.signatureKey(): String = "$id:$updatedAtMillis"
}
