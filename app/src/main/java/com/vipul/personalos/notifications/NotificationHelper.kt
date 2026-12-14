package com.vipul.personalos.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.vipul.personalos.data.AffirmationSlot
import com.vipul.personalos.data.PersonalOSStorage
import java.util.Calendar

object NotificationHelper {

    const val CHANNEL_ID = "personalos_affirmations"
    const val EXTRA_SLOT = "extra_affirmation_slot"
    const val EXTRA_DAY_OF_WEEK = "extra_affirmation_day"
    const val EXTRA_OPEN_READER = "extra_open_reader"
    private const val REQ_MORNING = 1001
    private const val REQ_NIGHT = 1002

    fun createChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Daily Affirmations",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Scheduled day-wise Morning and Night affirmation prompts"
        }
        manager.createNotificationChannel(channel)
    }

    fun scheduleAll(context: Context) {
        createChannel(context)
        val settings = PersonalOSStorage(context).loadSettings()
        scheduleSlot(context, AffirmationSlot.MORNING, settings.morningHour, settings.morningMinute, REQ_MORNING)
        scheduleSlot(context, AffirmationSlot.NIGHT, settings.nightHour, settings.nightMinute, REQ_NIGHT)
    }

    fun scheduleSlot(
        context: Context,
        slot: AffirmationSlot,
        hour: Int,
        minute: Int,
        requestCode: Int
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AffirmationAlarmReceiver::class.java).apply {
            putExtra(EXTRA_SLOT, slot.name)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
        }
    }
}
