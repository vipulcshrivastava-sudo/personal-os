package com.vipul.personalos.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object RolloverClock {

    private val keyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayFormat = SimpleDateFormat("EEE, MMM d", Locale.US)

    /**
     * Rolls over to a new YYYY-MM-DD day key at 4:00 AM local time.
     * Hours 00:00..03:59 belong to the previous calendar date.
     */
    fun getActiveCalendar(nowMillis: Long = System.currentTimeMillis()): Calendar {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        if (cal.get(Calendar.HOUR_OF_DAY) < 4) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return cal
    }

    fun getActiveDateKey(nowMillis: Long = System.currentTimeMillis()): String {
        return keyFormat.format(getActiveCalendar(nowMillis).time)
    }

    fun getActiveDayOfWeek(nowMillis: Long = System.currentTimeMillis()): Int {
        return getActiveCalendar(nowMillis).get(Calendar.DAY_OF_WEEK)
    }

    fun getActiveDisplayDate(nowMillis: Long = System.currentTimeMillis()): String {
        return displayFormat.format(getActiveCalendar(nowMillis).time)
    }

    /**
     * Morning Affirmation: 4:00 AM to 6:59 PM (hour in 4..18)
     * Night Affirmation: 7:00 PM to 3:59 AM (hour >= 19 || hour < 4)
     */
    fun getActiveAffirmationSlot(nowMillis: Long = System.currentTimeMillis()): AffirmationSlot {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        return if (hour in 4..18) AffirmationSlot.MORNING else AffirmationSlot.NIGHT
    }

    fun isMonToFri(dayOfWeek: Int): Boolean {
        return dayOfWeek in Calendar.MONDAY..Calendar.FRIDAY
    }

    fun isNightGymWindow(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val activeDay = getActiveDayOfWeek(nowMillis)
        return isMonToFri(activeDay) && (hour >= 19 || hour < 4)
    }

    fun getWeekKey(dateKey: String): String {
        val cal = Calendar.getInstance()
        cal.time = keyFormat.parse(dateKey) ?: return dateKey
        cal.firstDayOfWeek = Calendar.MONDAY
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        val year = cal.get(Calendar.YEAR)
        return String.format(Locale.US, "%d-W%02d", year, week)
    }

    fun getPreviousDateKeys(count: Int, nowMillis: Long = System.currentTimeMillis()): List<String> {
        val active = getActiveCalendar(nowMillis)
        val list = mutableListOf<String>()
        for (i in (count - 1) downTo 0) {
            val copy = active.clone() as Calendar
            copy.add(Calendar.DAY_OF_YEAR, -i)
            list.add(keyFormat.format(copy.time))
        }
        return list
    }
}
