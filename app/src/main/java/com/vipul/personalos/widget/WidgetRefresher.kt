package com.vipul.personalos.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

object WidgetRefresher {
    fun refreshAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)

        val checklistIds = manager.getAppWidgetIds(
            ComponentName(context, PersonalOSChecklistWidget::class.java)
        )
        if (checklistIds.isNotEmpty()) {
            val intent = Intent(context, PersonalOSChecklistWidget::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, checklistIds)
            }
            context.sendBroadcast(intent)
        }

        val graphIds = manager.getAppWidgetIds(
            ComponentName(context, PersonalOSGraphWidget::class.java)
        )
        if (graphIds.isNotEmpty()) {
            val intent = Intent(context, PersonalOSGraphWidget::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, graphIds)
            }
            context.sendBroadcast(intent)
        }
    }
}
