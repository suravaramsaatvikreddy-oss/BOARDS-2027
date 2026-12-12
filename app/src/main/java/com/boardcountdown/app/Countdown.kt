package com.boardcountdown.app

import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

object Countdown {
    private val MORNING_MSGS = listOf(
        "Good morning! Start with your toughest subject while your mind is fresh.",
        "New day, new chapters. Finish one topic before you check your phone.",
        "Revise first, relax later. Today's effort is tomorrow's marks.",
        "Rise and study. Even two focused hours today move you forward."
    )
    private val NIGHT_MSGS = listOf(
        "Good night! Do a quick recap of today's topics, then sleep well.",
        "Plan tomorrow's study list now, so the morning starts easy.",
        "Rest is part of preparation. Wrap up, hydrate and get 7 hours of sleep.",
        "You showed up today. Close the books proudly and recharge."
    )

    fun daysLeft(target: LocalDate, today: LocalDate = LocalDate.now()): Long =
        ChronoUnit.DAYS.between(today, target)

    fun title(d: Long): String = when {
        d > 1 -> "$d days until boards"
        d == 1L -> "1 day until boards"
        d == 0L -> "Exam Day Today!"
        else -> "Target date has passed"
    }

    fun message(slot: Int, d: Long): String {
        if (d == 0L) return "All the best! You have prepared for this. Stay calm and give it your best."
        val list = if (slot == Scheduler.MORNING) MORNING_MSGS else NIGHT_MSGS
        return list[LocalDate.now().dayOfYear % list.size]
    }

    fun greeting(slot: Int) = if (slot == Scheduler.MORNING) "Good morning" else "Good night"

    fun formatTime(minuteOfDay: Int): String =
        LocalTime.of(minuteOfDay / 60, minuteOfDay % 60).format(DateTimeFormatter.ofPattern("hh:mm a"))

    fun formatDate(d: LocalDate): String =
        d.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy"))
}
