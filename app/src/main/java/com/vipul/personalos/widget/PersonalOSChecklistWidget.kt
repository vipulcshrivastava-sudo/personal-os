package com.vipul.personalos.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.vipul.personalos.MainActivity
import com.vipul.personalos.R
import com.vipul.personalos.data.AffirmationSlot
import com.vipul.personalos.data.GymChoice
import com.vipul.personalos.data.PersonalOSStorage
import com.vipul.personalos.data.RolloverClock

class PersonalOSChecklistWidget : AppWidgetProvider() {

    companion object {
        const val ACTION_TOGGLE_TASK = "com.vipul.personalos.ACTION_TOGGLE_WIDGET_TASK"
        const val EXTRA_TASK_KEY = "task_key"
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_TASK) {
            val taskKey = intent.getStringExtra(EXTRA_TASK_KEY) ?: return
            val storage = PersonalOSStorage(context)
            val state = storage.loadState()
            val activeSlot = state.activeSlot
            val activeDay = state.activeDayOfWeek

            storage.updateTodayLog { log ->
                when (taskKey) {
                    "affirmation" -> if (activeSlot == AffirmationSlot.MORNING) {
                        log.copy(morningAffirmationRead = !log.morningAffirmationRead)
                    } else {
                        log.copy(nightAffirmationRead = !log.nightAffirmationRead)
                    }
                    "gym_steps" -> {
                        if (RolloverClock.isMonToFri(activeDay)) {
                            val nextGym = if (log.gymChoice == GymChoice.TRAINED) GymChoice.UNSET else GymChoice.TRAINED
                            val nextSteps = if (nextGym == GymChoice.TRAINED && log.steps < 10_000) 10_000 else log.steps
                            log.copy(gymChoice = nextGym, steps = nextSteps)
                        } else {
                            log.copy(steps = if (log.steps >= 10_000) 0 else 10_500)
                        }
                    }
                    "diet" -> {
                        if (log.caloriesKcal >= 1100) {
                            log.copy(caloriesKcal = 0, proteinGrams = 0)
                        } else {
                            log.copy(caloriesKcal = 1690, proteinGrams = 107)
                        }
                    }
                    "prep_focus" -> {
                        val allDone = log.noShortsCleanFocus && log.focusedPrepMinutes >= 15
                        if (allDone) {
                            log.copy(noShortsCleanFocus = false, focusedPrepMinutes = 0, completedPrepTaskIds = emptyList())
                        } else {
                            log.copy(
                                noShortsCleanFocus = true,
                                focusedPrepMinutes = log.focusedPrepMinutes.coerceAtLeast(15),
                                completedPrepTaskIds = state.prepTasks.map { it.id }
                            )
                        }
                    }
                    "minoxidil" -> {
                        val both = log.minoxidilAm && log.minoxidilPm
                        log.copy(minoxidilAm = !both, minoxidilPm = !both)
                    }
                    "creatine_water" -> {
                        val both = log.creatine && log.waterGoal
                        log.copy(creatine = !both, waterGoal = !both)
                    }
                    "derma_roller" -> {
                        if (storage.isDermaRollerDay(activeDay)) {
                            log.copy(dermaRoller = !log.dermaRoller)
                        } else log
                    }
                    else -> log
                }
            }

            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, PersonalOSChecklistWidget::class.java))
            onUpdate(context, manager, ids)
            WidgetRefresher.refreshAll(context)
        }
    }

    private fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val storage = PersonalOSStorage(context)
        val state = storage.loadState()
        val log = state.todayLog
        val views = RemoteViews(context.packageName, R.layout.widget_checklist)

        views.setTextViewText(R.id.tv_widget_title, "PersonalOS · ${RolloverClock.getActiveDisplayDate()}")
        views.setTextViewText(R.id.tv_widget_win, "${state.currentWinScore}% WIN")

        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.tv_widget_title, openAppIntent)

        val affDone = if (state.activeSlot == AffirmationSlot.MORNING) log.morningAffirmationRead else log.nightAffirmationRead
        val gymStepsDone = if (RolloverClock.isMonToFri(state.activeDayOfWeek)) {
            log.gymChoice == GymChoice.TRAINED || log.steps >= 10_000
        } else {
            log.steps >= 10_000
        }
        val dietDone = log.caloriesKcal in 1100..storage.getCalorieCap(log)
        val prepDone = log.noShortsCleanFocus && log.focusedPrepMinutes >= 15
        val minoxDone = log.minoxidilAm && log.minoxidilPm
        val creatWaterDone = log.creatine && log.waterGoal

        bindRow(context, views, R.id.row_affirmation, "affirmation", "Morning/Night Affirmation Read", affDone, 101)
        bindRow(context, views, R.id.row_gym_steps, "gym_steps", "Gym / 10k Steps Goal", gymStepsDone, 102)
        bindRow(context, views, R.id.row_diet, "diet", "1,700 kcal Clean Diet", dietDone, 103)
        bindRow(context, views, R.id.row_prep_focus, "prep_focus", "Prep & No-Shorts Focus", prepDone, 104)
        bindRow(context, views, R.id.row_minoxidil, "minoxidil", "Minoxidil AM & PM", minoxDone, 105)
        bindRow(context, views, R.id.row_creatine_water, "creatine_water", "Creatine 2.5g & 3.5L Water", creatWaterDone, 106)

        if (storage.isDermaRollerDay(state.activeDayOfWeek)) {
            views.setViewVisibility(R.id.row_derma_roller, View.VISIBLE)
            bindRow(context, views, R.id.row_derma_roller, "derma_roller", "Derma Roller Session", log.dermaRoller, 107)
        } else {
            views.setViewVisibility(R.id.row_derma_roller, View.GONE)
        }

        manager.updateAppWidget(widgetId, views)
    }

    private fun bindRow(
        context: Context,
        views: RemoteViews,
        viewId: Int,
        taskKey: String,
        label: String,
        done: Boolean,
        reqCode: Int
    ) {
        val prefix = if (done) "✓  " else "○  "
        views.setTextViewText(viewId, prefix + label)
        views.setTextColor(viewId, if (done) Color.parseColor("#00E676") else Color.parseColor("#F0F6FC"))

        val intent = Intent(context, PersonalOSChecklistWidget::class.java).apply {
            action = ACTION_TOGGLE_TASK
            putExtra(EXTRA_TASK_KEY, taskKey)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(viewId, pi)
    }
}
