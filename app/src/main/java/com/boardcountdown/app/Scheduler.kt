package com.boardcountdown.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.ZonedDateTime

object Scheduler {
    const val MORNING = 1
    const val NIGHT = 2
    const val EXTRA_SLOT = "slot"

    fun canExact(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 31 || ctx.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    fun scheduleAll(ctx: Context) {
        schedule(ctx, MORNING)
        schedule(ctx, NIGHT)
    }

    /** Schedules the next occurrence of this slot. The receiver calls this again after firing. */
    fun schedule(ctx: Context, slot: Int) {
        val prefs = Prefs(ctx)
        val minute = if (slot == MORNING) prefs.morning else prefs.night
        val at = nextTrigger(minute)
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(
            ctx, slot,
            Intent(ctx, ReminderReceiver::class.java).putExtra(EXTRA_SLOT, slot),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (canExact(ctx)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi) // inexact fallback
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    private fun nextTrigger(minuteOfDay: Int): Long {
        val now = ZonedDateTime.now()
        var t = now.toLocalDate().atTime(minuteOfDay / 60, minuteOfDay % 60).atZone(now.zone)
        if (!t.isAfter(now)) t = t.plusDays(1)
        return t.toInstant().toEpochMilli()
    }
}
