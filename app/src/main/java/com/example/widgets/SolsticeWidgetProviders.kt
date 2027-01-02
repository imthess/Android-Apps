package com.example.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.AppDatabase
import com.example.data.WidgetPresetEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object WidgetPinHelper {
    private const val PREFS = "solstice_active_widgets"
    private const val KEY_LAST_ANALOG = "last_analog_style"
    private const val KEY_LAST_DIGITAL = "last_digital_style"
    private const val KEY_LAST_TIMER = "last_timer_style"
    private const val KEY_LAST_STOPWATCH = "last_stopwatch_style"

    fun getActiveStyleId(context: Context, type: WidgetType): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val stored = when (type) {
            WidgetType.ANALOG -> prefs.getString(KEY_LAST_ANALOG, WidgetCatalog.defaultIdFor(WidgetType.ANALOG))
            WidgetType.DIGITAL -> prefs.getString(KEY_LAST_DIGITAL, WidgetCatalog.defaultIdFor(WidgetType.DIGITAL))
            WidgetType.DAY_DATE -> prefs.getString(KEY_LAST_DIGITAL, WidgetCatalog.defaultIdFor(WidgetType.DAY_DATE))
            WidgetType.TIMER -> prefs.getString(KEY_LAST_TIMER, WidgetCatalog.defaultIdFor(WidgetType.TIMER))
            WidgetType.STOPWATCH -> prefs.getString(KEY_LAST_STOPWATCH, WidgetCatalog.defaultIdFor(WidgetType.STOPWATCH))
        } ?: WidgetCatalog.defaultIdFor(type)
        return WidgetCatalog.getSpec(stored).id
    }

    fun refreshAllWidgets(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        listOf(
            SolsticeAnalogWidgetProvider::class.java to WidgetType.ANALOG,
            SolsticeDigitalWidgetProvider::class.java to WidgetType.DIGITAL,
            SolsticeTimerWidgetProvider::class.java to WidgetType.TIMER,
            SolsticeStopwatchWidgetProvider::class.java to WidgetType.STOPWATCH
        ).forEach { (cls, type) ->
            val ids = mgr.getAppWidgetIds(ComponentName(context, cls))
            if (ids.isNotEmpty()) renderAndPush(context, mgr, ids, type)
        }
    }

    internal fun renderAndPush(
        context: Context,
        manager: AppWidgetManager,
        appWidgetIds: IntArray,
        type: WidgetType
    ) {
        val styleId = getActiveStyleId(context, type)
        CoroutineScope(Dispatchers.IO).launch {
            val db = AppDatabase.getInstance(context)
            val preset: WidgetPresetEntity = runCatching {
                db.widgetPresetDao().getByStyleId(styleId)
            }.getOrNull() ?: WidgetCatalog.defaultPresetFor(styleId)

            val bitmap = WidgetBitmapRenderer.render(
                context = context,
                styleId = styleId,
                preset = preset,
                epochMillis = System.currentTimeMillis(),
                widthPx = 500,
                heightPx = if (type == WidgetType.ANALOG) 500 else 360
            )

            val layoutRes = when (type) {
                WidgetType.ANALOG -> R.layout.widget_layout_analog
                WidgetType.DIGITAL, WidgetType.DAY_DATE -> R.layout.widget_layout_digital
                WidgetType.TIMER -> R.layout.widget_layout_timer
                WidgetType.STOPWATCH -> R.layout.widget_layout_stopwatch
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                type.ordinal + 91,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, layoutRes).apply {
                    setImageViewBitmap(R.id.widget_clock_image, bitmap)
                    setOnClickPendingIntent(R.id.widget_root, openAppPending)
                }
                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}

class SolsticeAnalogWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        WidgetPinHelper.renderAndPush(context, manager, ids, WidgetType.ANALOG)
    }
}

class SolsticeDigitalWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        WidgetPinHelper.renderAndPush(context, manager, ids, WidgetType.DIGITAL)
    }
}

class SolsticeTimerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        WidgetPinHelper.renderAndPush(context, manager, ids, WidgetType.TIMER)
    }
}

class SolsticeStopwatchWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        WidgetPinHelper.renderAndPush(context, manager, ids, WidgetType.STOPWATCH)
    }
}
