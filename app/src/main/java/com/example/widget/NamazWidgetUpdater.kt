package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.AlarmClock
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.NextPrayerInfo
import com.example.data.PrayerDay
import com.example.data.PrayerRepository
import com.example.data.PrayerTimeUtils
import com.example.data.PrayerType
import com.example.data.WidgetThemeMode
import com.example.data.local.UserSettings
import com.example.notifications.PrayerAlarmScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object NamazWidgetUpdater {

    const val ACTION_REFRESH_WIDGETS = "com.aistudio.namazvakti.trqkmz.ACTION_REFRESH_WIDGETS"
    private const val REQUEST_CODE_CLOCK = 9001

    private data class WidgetPalette(
        val bgRes: Int,
        val pillRes: Int,
        val primaryText: Int,
        val secondaryText: Int,
        val accentText: Int,
        val countdownText: Int,
        val dividerColor: Int
    )

    private fun resolveEffectiveTheme(
        base: WidgetThemeMode,
        autoNight: Boolean,
        today: PrayerDay?
    ): WidgetThemeMode {
        if (!autoNight) return base
        val isNight = PrayerTimeUtils.isNightPeriod(today)
        return if (!isNight) {
            base
        } else {
            when (base) {
                WidgetThemeMode.LIGHT -> WidgetThemeMode.DARK
                WidgetThemeMode.DARK -> WidgetThemeMode.BLACK
                WidgetThemeMode.BLACK -> WidgetThemeMode.BLACK
                WidgetThemeMode.TRANSPARENT -> WidgetThemeMode.TRANSPARENT
            }
        }
    }

    private fun paletteFor(theme: WidgetThemeMode): WidgetPalette = when (theme) {
        WidgetThemeMode.LIGHT -> WidgetPalette(
            bgRes = R.drawable.widget_bg_light,
            pillRes = R.drawable.widget_pill_light,
            primaryText = Color.parseColor("#11211C"),
            secondaryText = Color.parseColor("#546B64"),
            accentText = Color.parseColor("#0B5D4B"),
            countdownText = Color.parseColor("#9A7420"),
            dividerColor = Color.parseColor("#D3DFDA")
        )
        WidgetThemeMode.DARK -> WidgetPalette(
            bgRes = R.drawable.widget_bg_dark,
            pillRes = R.drawable.widget_pill_dark,
            primaryText = Color.parseColor("#F4F8F6"),
            secondaryText = Color.parseColor("#A4BCB4"),
            accentText = Color.parseColor("#5ED3B2"),
            countdownText = Color.parseColor("#E8C973"),
            dividerColor = Color.parseColor("#2B4039")
        )
        WidgetThemeMode.BLACK -> WidgetPalette(
            bgRes = R.drawable.widget_bg_black,
            pillRes = R.drawable.widget_pill_dark,
            primaryText = Color.parseColor("#FFFFFF"),
            secondaryText = Color.parseColor("#9CB0A9"),
            accentText = Color.parseColor("#5ED3B2"),
            countdownText = Color.parseColor("#E8C973"),
            dividerColor = Color.parseColor("#242E2B")
        )
        WidgetThemeMode.TRANSPARENT -> WidgetPalette(
            bgRes = R.drawable.widget_bg_transparent,
            pillRes = R.drawable.widget_pill_dark,
            primaryText = Color.parseColor("#FFFFFF"),
            secondaryText = Color.parseColor("#E2ECE8"),
            accentText = Color.parseColor("#7CEAD0"),
            countdownText = Color.parseColor("#FFE08A"),
            dividerColor = Color.parseColor("#55FFFFFF")
        )
    }

    enum class WidgetSizeType { COMPACT_2X1, WIDE_4X1, LARGE_4X2 }

    private enum class LayoutTier { MICRO, COMPACT_2X1, WIDE_4X1, EXPANDED }

    private fun chooseLayoutTier(options: Bundle?, defaultSize: WidgetSizeType): LayoutTier {
        val minWidth = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
        val minHeight = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0

        if (minWidth == 0 && minHeight == 0) {
            return when (defaultSize) {
                WidgetSizeType.COMPACT_2X1 -> LayoutTier.COMPACT_2X1
                WidgetSizeType.WIDE_4X1 -> LayoutTier.WIDE_4X1
                WidgetSizeType.LARGE_4X2 -> LayoutTier.EXPANDED
            }
        }
        return when {
            minWidth >= 190 && minHeight >= 100 -> LayoutTier.EXPANDED
            minWidth >= 220 -> LayoutTier.WIDE_4X1
            minWidth < 130 -> LayoutTier.MICRO
            else -> LayoutTier.COMPACT_2X1
        }
    }

    suspend fun updateAllWidgets(context: Context) = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val manager = AppWidgetManager.getInstance(appCtx)
        val repo = PrayerRepository(appCtx)
        val settings = repo.preferences.current()
        val (today, tomorrow) = repo.getTodayAndTomorrow(settings.districtId)

        val compactIds = manager.getAppWidgetIds(
            ComponentName(appCtx, NamazWidgetCompactProvider::class.java)
        )
        compactIds.forEach { id ->
            val options = manager.getAppWidgetOptions(id)
            val views = buildRemoteViews(appCtx, settings, today, tomorrow, options, WidgetSizeType.COMPACT_2X1)
            manager.updateAppWidget(id, views)
        }

        val wideIds = manager.getAppWidgetIds(
            ComponentName(appCtx, NamazWidgetWideProvider::class.java)
        )
        wideIds.forEach { id ->
            val options = manager.getAppWidgetOptions(id)
            val views = buildRemoteViews(appCtx, settings, today, tomorrow, options, WidgetSizeType.WIDE_4X1)
            manager.updateAppWidget(id, views)
        }

        val largeIds = manager.getAppWidgetIds(
            ComponentName(appCtx, NamazWidgetLargeProvider::class.java)
        )
        largeIds.forEach { id ->
            val options = manager.getAppWidgetOptions(id)
            val views = buildRemoteViews(appCtx, settings, today, tomorrow, options, WidgetSizeType.LARGE_4X2)
            manager.updateAppWidget(id, views)
        }

        if (compactIds.isNotEmpty() || wideIds.isNotEmpty() || largeIds.isNotEmpty()) {
            PrayerAlarmScheduler.scheduleNext(appCtx)
        }
    }

    suspend fun updateWidgetIds(
        context: Context,
        appWidgetIds: IntArray,
        isDefaultWide: Boolean
    ) = updateWidgetIds(
        context = context,
        appWidgetIds = appWidgetIds,
        defaultSize = if (isDefaultWide) WidgetSizeType.WIDE_4X1 else WidgetSizeType.COMPACT_2X1
    )

    suspend fun updateWidgetIds(
        context: Context,
        appWidgetIds: IntArray,
        defaultSize: WidgetSizeType
    ) = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val manager = AppWidgetManager.getInstance(appCtx)
        val repo = PrayerRepository(appCtx)
        val settings = repo.preferences.current()
        val (today, tomorrow) = repo.getTodayAndTomorrow(settings.districtId)

        appWidgetIds.forEach { id ->
            val options = manager.getAppWidgetOptions(id)
            val views = buildRemoteViews(appCtx, settings, today, tomorrow, options, defaultSize)
            manager.updateAppWidget(id, views)
        }
    }

    private fun buildRemoteViews(
        context: Context,
        settings: UserSettings,
        today: PrayerDay?,
        tomorrow: PrayerDay?,
        options: Bundle?,
        defaultSize: WidgetSizeType
    ): RemoteViews {
        val now = System.currentTimeMillis()
        val next = today?.let { PrayerTimeUtils.computeNextPrayer(it, tomorrow, now) }
        val effectiveTheme = resolveEffectiveTheme(
            base = settings.widgetTheme,
            autoNight = settings.widgetAutoNightTheme,
            today = today
        )
        val palette = paletteFor(effectiveTheme)
        val tier = chooseLayoutTier(options, defaultSize)

        val layoutRes = when (tier) {
            LayoutTier.MICRO -> R.layout.widget_namaz_micro
            LayoutTier.COMPACT_2X1 -> R.layout.widget_namaz_compact_2x1
            LayoutTier.WIDE_4X1 -> R.layout.widget_namaz_wide_4x1
            LayoutTier.EXPANDED -> R.layout.widget_namaz_expanded
        }

        val rv = RemoteViews(context.packageName, layoutRes)

        // Tap anywhere on widget opens the app
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            layoutRes,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        rv.setOnClickPendingIntent(R.id.widget_root, pi)

        // Apply theme background and independent background transparency (text stays crisp)
        val bgAlpha = ((100 - settings.widgetTransparencyPercent.coerceIn(0, 100)) * 255 / 100)
            .coerceIn(0, 255)
        rv.setImageViewResource(R.id.widget_bg_image, palette.bgRes)
        rv.setInt(R.id.widget_bg_image, "setImageAlpha", bgAlpha)

        val shortLocation = settings.districtName.ifBlank { settings.cityName }
        val fullLocation = if (settings.districtName.isNotBlank() &&
            settings.districtName != settings.cityName
        ) {
            "${settings.cityName} · ${settings.districtName}"
        } else {
            settings.cityName
        }

        when (tier) {
            LayoutTier.MICRO -> {
                bindNextAndCountdown(rv, next, now, palette, includeTimeInLabel = false)
            }

            LayoutTier.COMPACT_2X1 -> {
                rv.setTextViewText(R.id.widget_location, shortLocation)
                rv.setTextColor(R.id.widget_location, palette.secondaryText)
                rv.setTextColor(R.id.widget_countdown_label, palette.secondaryText)
                rv.setInt(R.id.widget_divider, "setBackgroundColor", palette.dividerColor)
                bindNextAndCountdown(rv, next, now, palette, includeTimeInLabel = false)
            }

            LayoutTier.WIDE_4X1 -> {
                rv.setTextViewText(R.id.widget_location, fullLocation)
                rv.setTextColor(R.id.widget_location, palette.primaryText)
                bindClockShortcut(context, rv, palette)
                bindNextAndCountdown(rv, next, now, palette, includeTimeInLabel = true)
                bindAllPrayerSlots(rv, today, next?.type, palette)
            }

            LayoutTier.EXPANDED -> {
                rv.setTextViewText(R.id.widget_location, fullLocation)
                rv.setTextColor(R.id.widget_location, palette.primaryText)
                val dateText = PrayerTimeUtils.formatWidgetGregorianDate(now)
                rv.setTextViewText(R.id.widget_date, dateText)
                rv.setTextColor(R.id.widget_date, palette.secondaryText)
                bindClockShortcut(context, rv, palette)
                bindNextAndCountdown(rv, next, now, palette, includeTimeInLabel = true)
                bindAllPrayerSlots(rv, today, next?.type, palette)
            }
        }

        return rv
    }

    private fun bindClockShortcut(
        context: Context,
        rv: RemoteViews,
        palette: WidgetPalette
    ) {
        rv.setTextColor(R.id.widget_clock, palette.primaryText)
        rv.setOnClickPendingIntent(R.id.widget_clock, createClockPendingIntent(context))
    }

    private fun createClockPendingIntent(context: Context): PendingIntent {
        val pm = context.packageManager
        val showAlarms = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val showTimers = Intent(AlarmClock.ACTION_SHOW_TIMERS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val targetIntent = when {
            showAlarms.resolveActivity(pm) != null -> showAlarms
            showTimers.resolveActivity(pm) != null -> showTimers
            else -> Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        }
        return PendingIntent.getActivity(
            context,
            REQUEST_CODE_CLOCK,
            targetIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun bindNextAndCountdown(
        rv: RemoteViews,
        next: NextPrayerInfo?,
        nowMillis: Long,
        palette: WidgetPalette,
        includeTimeInLabel: Boolean
    ) {
        if (next != null) {
            val labelText = if (includeTimeInLabel) {
                "${next.type.turkishName} · ${next.timeText}"
            } else {
                next.type.turkishName
            }
            rv.setTextViewText(R.id.widget_next_label, labelText)
            rv.setTextColor(R.id.widget_next_label, palette.accentText)

            if (!includeTimeInLabel) {
                rv.setTextViewText(R.id.widget_next_time, next.timeText)
                rv.setTextColor(R.id.widget_next_time, palette.primaryText)
            }

            // Native zero-battery live Chronometer countdown
            val remainingMs = (next.targetMillis - nowMillis).coerceAtLeast(0L)
            val baseElapsed = SystemClock.elapsedRealtime() + remainingMs
            rv.setTextColor(R.id.widget_countdown, palette.countdownText)
            rv.setChronometer(R.id.widget_countdown, baseElapsed, null, true)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                rv.setChronometerCountDown(R.id.widget_countdown, true)
            }
        } else {
            rv.setTextViewText(R.id.widget_next_label, "Veri yok")
            rv.setTextColor(R.id.widget_next_label, palette.secondaryText)
            if (!includeTimeInLabel) {
                rv.setTextViewText(R.id.widget_next_time, "--:--")
                rv.setTextColor(R.id.widget_next_time, palette.primaryText)
            }
            rv.setTextColor(R.id.widget_countdown, palette.secondaryText)
            rv.setChronometer(R.id.widget_countdown, SystemClock.elapsedRealtime(), "--:--", false)
        }
    }

    private fun bindAllPrayerSlots(
        rv: RemoteViews,
        today: PrayerDay?,
        nextType: PrayerType?,
        palette: WidgetPalette
    ) {
        val slots = listOf(
            Triple(PrayerType.IMSAK, R.id.slot_imsak, R.id.lbl_imsak to R.id.time_imsak),
            Triple(PrayerType.GUNES, R.id.slot_gunes, R.id.lbl_gunes to R.id.time_gunes),
            Triple(PrayerType.OGLE, R.id.slot_ogle, R.id.lbl_ogle to R.id.time_ogle),
            Triple(PrayerType.IKINDI, R.id.slot_ikindi, R.id.lbl_ikindi to R.id.time_ikindi),
            Triple(PrayerType.AKSAM, R.id.slot_aksam, R.id.lbl_aksam to R.id.time_aksam),
            Triple(PrayerType.YATSI, R.id.slot_yatsi, R.id.lbl_yatsi to R.id.time_yatsi)
        )
        slots.forEach { (type, slotId, textIds) ->
            val (lblId, timeId) = textIds
            val isNext = type == nextType
            rv.setTextViewText(lblId, type.turkishName)
            rv.setTextViewText(timeId, today?.timeFor(type) ?: "--:--")
            if (isNext) {
                rv.setInt(slotId, "setBackgroundResource", palette.pillRes)
                rv.setTextColor(lblId, palette.accentText)
                rv.setTextColor(timeId, palette.countdownText)
            } else {
                rv.setInt(slotId, "setBackgroundResource", 0)
                rv.setTextColor(lblId, palette.secondaryText)
                rv.setTextColor(timeId, palette.primaryText)
            }
        }
    }

    /**
     * Requests Android 8+ launcher to pin the 2x1, 4x1, or 4x2 widget directly from the app UI.
     */
    fun requestPinWidget(context: Context, size: WidgetSizeType): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(
            context,
            when (size) {
                WidgetSizeType.COMPACT_2X1 -> NamazWidgetCompactProvider::class.java
                WidgetSizeType.WIDE_4X1 -> NamazWidgetWideProvider::class.java
                WidgetSizeType.LARGE_4X2 -> NamazWidgetLargeProvider::class.java
            }
        )
        return manager.requestPinAppWidget(provider, null, null)
    }

    fun requestPinWidget(context: Context, wide: Boolean): Boolean =
        requestPinWidget(context, if (wide) WidgetSizeType.WIDE_4X1 else WidgetSizeType.COMPACT_2X1)

    fun sendRefreshBroadcast(context: Context) {
        val intent = Intent(ACTION_REFRESH_WIDGETS).apply {
            setPackage(context.packageName)
        }
        context.sendBroadcast(intent)
    }
}
