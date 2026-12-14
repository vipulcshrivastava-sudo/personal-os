package com.vipul.personalos.notifications

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.vipul.personalos.MainActivity
import com.vipul.personalos.R
import com.vipul.personalos.data.AffirmationRepository
import com.vipul.personalos.data.AffirmationSlot
import com.vipul.personalos.data.PersonalOSStorage
import com.vipul.personalos.data.RolloverClock

class AffirmationAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        NotificationHelper.createChannel(context)
        val slotName = intent.getStringExtra(NotificationHelper.EXTRA_SLOT) ?: AffirmationSlot.MORNING.name
        val slot = runCatching { AffirmationSlot.valueOf(slotName) }.getOrDefault(AffirmationSlot.MORNING)

        // Use RolloverClock active day so 1:30 AM Monday triggers Sunday Night script accurately
        val activeDay = RolloverClock.getActiveDayOfWeek()
        val script = AffirmationRepository.getScript(activeDay, slot)

        // Reschedule next day's alarm
        val settings = PersonalOSStorage(context).loadSettings()
        if (slot == AffirmationSlot.MORNING) {
            NotificationHelper.scheduleSlot(context, AffirmationSlot.MORNING, settings.morningHour, settings.morningMinute, 1001)
        } else {
            NotificationHelper.scheduleSlot(context, AffirmationSlot.NIGHT, settings.nightHour, settings.nightMinute, 1002)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(NotificationHelper.EXTRA_OPEN_READER, true)
            putExtra(NotificationHelper.EXTRA_DAY_OF_WEEK, activeDay)
            putExtra(NotificationHelper.EXTRA_SLOT, slot.name)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            if (slot == AffirmationSlot.MORNING) 2001 else 2002,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, NotificationHelper.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(script.title)
            .setContentText(script.body.take(120) + "…")
            .setStyle(NotificationCompat.BigTextStyle().bigText(script.body.take(280) + "…"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(if (slot == AffirmationSlot.MORNING) 3001 else 3002, notification)
    }
}
