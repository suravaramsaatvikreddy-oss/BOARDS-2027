package com.boardcountdown.app

import android.content.Context
import java.time.LocalDate

class Prefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("board_prefs", Context.MODE_PRIVATE)

    var target: LocalDate
        get() = LocalDate.ofEpochDay(sp.getLong("target", DEFAULT_TARGET.toEpochDay()))
        set(v) = sp.edit().putLong("target", v.toEpochDay()).apply()

    /** Minutes after midnight. */
    var morning: Int
        get() = sp.getInt("morning", DEFAULT_MORNING)
        set(v) = sp.edit().putInt("morning", v).apply()

    var night: Int
        get() = sp.getInt("night", DEFAULT_NIGHT)
        set(v) = sp.edit().putInt("night", v).apply()

    fun reset() {
        target = DEFAULT_TARGET
        morning = DEFAULT_MORNING
        night = DEFAULT_NIGHT
    }

    companion object {
        val DEFAULT_TARGET: LocalDate = LocalDate.of(2027, 2, 17)
        const val DEFAULT_MORNING = 6 * 60 + 30
        const val DEFAULT_NIGHT = 21 * 60
    }
}
