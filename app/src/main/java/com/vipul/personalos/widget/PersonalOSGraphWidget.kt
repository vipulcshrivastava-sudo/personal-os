package com.vipul.personalos.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.widget.RemoteViews
import com.vipul.personalos.MainActivity
import com.vipul.personalos.R
import com.vipul.personalos.data.CatalogData
import com.vipul.personalos.data.PersonalOSStorage
import com.vipul.personalos.data.WeightEntry
import java.text.NumberFormat
import java.util.Locale

class PersonalOSGraphWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    private fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val storage = PersonalOSStorage(context)
        val state = storage.loadState()
        val views = RemoteViews(context.packageName, R.layout.widget_graph)

        val latestWeight = state.weightEntries.lastOrNull()?.weightKg ?: 76.3f
        views.setTextViewText(R.id.tv_graph_weight, String.format(Locale.US, "%.1f → 60.0 kg", latestWeight))
        views.setTextViewText(R.id.tv_graph_streak, "${state.currentStreak}d Streak")

        val stepsFormatted = NumberFormat.getNumberInstance(Locale.US).format(state.todayLog.steps)
        views.setTextViewText(R.id.tv_graph_steps, "$stepsFormatted steps")
        views.setTextViewText(R.id.tv_graph_mood, CatalogData.moodText(state.todayLog.mood))
        views.setTextViewText(R.id.tv_graph_win, "${state.currentWinScore}% WIN")

        val sparkline = renderSparklineBitmap(state.weightEntries, 480, 140)
        views.setImageViewBitmap(R.id.iv_weight_sparkline, sparkline)

        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_graph_root, openAppIntent)

        manager.updateAppWidget(widgetId, views)
    }

    private fun renderSparklineBitmap(entries: List<WeightEntry>, width: Int, height: Int): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val pts = if (entries.isEmpty()) listOf(WeightEntry("", "", 76.3f)) else entries

        val minW = 58f
        val maxW = (pts.maxOfOrNull { it.weightKg } ?: 76.3f).coerceAtLeast(77f)
        val padX = 16f
        val padY = 14f
        val plotW = width - padX * 2
        val plotH = height - padY * 2

        fun yFor(w: Float): Float {
            val norm = ((w - minW) / (maxW - minW)).coerceIn(0f, 1f)
            return padY + plotH * (1f - norm)
        }

        // Dashed 60.0 kg target line
        val goalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFAB00")
            style = Paint.Style.STROKE
            strokeWidth = 2f
            pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
        }
        val goalY = yFor(60f)
        canvas.drawLine(padX, goalY, width - padX, goalY, goalPaint)

        val linePath = Path()
        val fillPath = Path()

        val coords = pts.mapIndexed { idx, entry ->
            val x = if (pts.size == 1) padX + plotW / 2f else padX + (idx.toFloat() / (pts.size - 1)) * plotW
            val y = yFor(entry.weightKg)
            x to y
        }

        coords.forEachIndexed { idx, (x, y) ->
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, height - padY)
                fillPath.lineTo(x, y)
            } else {
                val (px, py) = coords[idx - 1]
                val cx = (px + x) / 2f
                linePath.cubicTo(cx, py, cx, y, x, y)
                fillPath.cubicTo(cx, py, cx, y, x, y)
            }
        }

        if (coords.isNotEmpty()) {
            fillPath.lineTo(coords.last().first, height - padY)
            fillPath.close()

            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                shader = LinearGradient(
                    0f, padY, 0f, height - padY,
                    Color.argb(90, 0, 176, 255),
                    Color.argb(0, 0, 176, 255),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawPath(fillPath, fillPaint)
        }

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00B0FF")
            style = Paint.Style.STROKE
            strokeWidth = 4.5f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawPath(linePath, strokePaint)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00E676")
            style = Paint.Style.FILL
        }
        coords.lastOrNull()?.let { (lx, ly) ->
            canvas.drawCircle(lx, ly, 7f, dotPaint)
        }

        return bmp
    }
}
