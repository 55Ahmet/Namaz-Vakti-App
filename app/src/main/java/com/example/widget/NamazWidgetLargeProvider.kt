package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.example.notifications.PrayerAlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NamazWidgetLargeProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                NamazWidgetUpdater.updateWidgetIds(
                    context = appCtx,
                    appWidgetIds = appWidgetIds,
                    defaultSize = NamazWidgetUpdater.WidgetSizeType.LARGE_4X2
                )
                PrayerAlarmScheduler.scheduleNext(appCtx)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        val pendingResult = goAsync()
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                NamazWidgetUpdater.updateWidgetIds(
                    context = appCtx,
                    appWidgetIds = intArrayOf(appWidgetId),
                    defaultSize = NamazWidgetUpdater.WidgetSizeType.LARGE_4X2
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == NamazWidgetUpdater.ACTION_REFRESH_WIDGETS) {
            val pendingResult = goAsync()
            val appCtx = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    NamazWidgetUpdater.updateAllWidgets(appCtx)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    override fun onEnabled(context: Context) {
        val pendingResult = goAsync()
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                PrayerAlarmScheduler.scheduleNext(appCtx)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
