package com.boardcountdown.app

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

object Notifier {
    private const val CHANNEL = "board_countdown_alerts"

    private fun ensureChannel(ctx: Context) {
        val ch = NotificationChannel(CHANNEL, "Daily countdown alerts", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Morning and night reminders with days left until boards"
            enableVibration(true)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    @SuppressLint("MissingPermission")
    fun show(ctx: Context, slot: Int) {
        val days = Countdown.daysLeft(Prefs(ctx).target)
        if (days < 0) return
        ensureChannel(ctx)
        val open = Intent(ctx, CountdownAlertActivity::class.java)
            .putExtra(Scheduler.EXTRA_SLOT, slot)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val pi = PendingIntent.getActivity(
            ctx, slot, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val msg = Countdown.message(slot, days)
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(Countdown.title(days))
            .setContentText(msg)
            .setStyle(NotificationCompat.BigTextStyle().bigText(msg))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .setFullScreenIntent(pi, true)
            .build()
        val nm = NotificationManagerCompat.from(ctx)
        if (nm.areNotificationsEnabled()) nm.notify(slot, n)
    }
}

/** Permission / setting checks and shortcuts to the right system screens. */
object Perms {
    fun notificationsOk(c: Context) = NotificationManagerCompat.from(c).areNotificationsEnabled()

    fun exactOk(c: Context) = Scheduler.canExact(c)

    fun fullScreenOk(c: Context) =
        Build.VERSION.SDK_INT < 34 ||
            c.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()

    fun openExact(c: Context) {
        if (Build.VERSION.SDK_INT >= 31) launch(c, Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM), true)
    }

    fun openFullScreen(c: Context) {
        if (Build.VERSION.SDK_INT >= 34) launch(c, Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT), true)
    }

    fun openNotifications(c: Context) {
        launch(
            c,
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, c.packageName),
            false
        )
    }

    private fun launch(c: Context, i: Intent, withPackage: Boolean) {
        if (withPackage) i.data = Uri.parse("package:${c.packageName}")
        try {
            c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData(Uri.parse("package:${c.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try { c.startActivity(fallback) } catch (_: Exception) { }
        }
    }
}
