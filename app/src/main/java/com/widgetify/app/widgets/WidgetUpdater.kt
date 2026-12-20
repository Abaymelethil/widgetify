package com.widgetify.app.widgets

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.widgetify.app.R
import com.widgetify.app.data.F1Repository
import com.widgetify.app.data.F1Snapshot
import com.widgetify.app.data.MediaCache
import com.widgetify.app.data.WidgetConfig
import com.widgetify.app.data.WidgetPrefs
import com.widgetify.app.data.WidgetTheme
import com.widgetify.app.widgets.driver.DriverWidgetConfigurationActivity
import com.widgetify.app.widgets.driver.DriverWidgetReceiver
import com.widgetify.app.widgets.lastrace.LastRaceConfigurationActivity
import com.widgetify.app.widgets.lastrace.LastRaceWidgetReceiver
import com.widgetify.app.widgets.nextrace.NextRoundConfigurationActivity
import com.widgetify.app.widgets.nextrace.NextRoundWidgetReceiver
import com.widgetify.app.widgets.team.TeamWidgetConfigurationActivity
import com.widgetify.app.widgets.team.TeamWidgetReceiver
import com.widgetify.app.widgets.transparent.TransparentCountdownWidgetConfigurationActivity
import com.widgetify.app.widgets.transparent.TransparentCountdownWidgetReceiver
import com.widgetify.app.widgets.transparent.TransparentDriverWidgetConfigurationActivity
import com.widgetify.app.widgets.transparent.TransparentDriverWidgetReceiver
import com.widgetify.app.widgets.transparent.TransparentTeamWidgetConfigurationActivity
import com.widgetify.app.widgets.transparent.TransparentTeamWidgetReceiver
import com.widgetify.app.widgets.wcc.WccConfigurationActivity
import com.widgetify.app.widgets.wcc.WccWidgetReceiver
import com.widgetify.app.widgets.wdc.WdcConfigurationActivity
import com.widgetify.app.widgets.wdc.WdcWidgetReceiver

object WidgetUpdater {

    private data class WidgetEntry(
        val receiver: Class<out AppWidgetProvider>,
        val configActivity: Class<*>,
        val render: (WidgetConfig, F1Snapshot) -> Bitmap
    )

    private val entries = listOf(
        WidgetEntry(DriverWidgetReceiver::class.java, DriverWidgetConfigurationActivity::class.java, WidgetRenderer::renderDriverWidget),
        WidgetEntry(TeamWidgetReceiver::class.java, TeamWidgetConfigurationActivity::class.java, WidgetRenderer::renderTeamWidget),
        WidgetEntry(NextRoundWidgetReceiver::class.java, NextRoundConfigurationActivity::class.java, WidgetRenderer::renderNextRaceWidget),
        WidgetEntry(LastRaceWidgetReceiver::class.java, LastRaceConfigurationActivity::class.java, WidgetRenderer::renderLastSessionWidget),
        WidgetEntry(WccWidgetReceiver::class.java, WccConfigurationActivity::class.java, WidgetRenderer::renderWccWidget),
        WidgetEntry(WdcWidgetReceiver::class.java, WdcConfigurationActivity::class.java, WidgetRenderer::renderWdcWidget),
        WidgetEntry(TransparentDriverWidgetReceiver::class.java, TransparentDriverWidgetConfigurationActivity::class.java, WidgetRenderer::renderTransparentDriverWidget),
        WidgetEntry(TransparentTeamWidgetReceiver::class.java, TransparentTeamWidgetConfigurationActivity::class.java, WidgetRenderer::renderTransparentTeamWidget),
        WidgetEntry(TransparentCountdownWidgetReceiver::class.java, TransparentCountdownWidgetConfigurationActivity::class.java, WidgetRenderer::renderTransparentCountdownWidget)
    )

    fun updateAllWidgets(context: Context) {
        WidgetRenderer.initFonts(context)
        val manager = AppWidgetManager.getInstance(context)
        val snapshot = F1Repository.getCachedSnapshot(context)
        entries.forEach { entry ->
            val ids = manager.getAppWidgetIds(ComponentName(context, entry.receiver))
            ids.forEach { id ->
                if (entry.receiver == WdcWidgetReceiver::class.java) {
                    WdcWidgetReceiver.updateWdcWidget(context, id)
                } else if (entry.receiver == WccWidgetReceiver::class.java) {
                    WccWidgetReceiver.updateWccWidget(context, id)
                } else {
                    val cfg = WidgetPrefs.loadConfig(context, id)
                    val bmp = entry.render(cfg, snapshot)
                    pushBitmap(context, manager, id, entry.configActivity, bmp, snapshot.isMock)
                }
            }
        }
        CountdownTicker.scheduleIfNeeded(context)
    }

    fun updateCountdownWidgets(context: Context) {
        WidgetRenderer.initFonts(context)
        val manager = AppWidgetManager.getInstance(context)
        val snapshot = F1Repository.getCachedSnapshot(context)
        listOf(
            entries[2], // NextRoundWidgetReceiver
            entries[8]  // TransparentCountdownWidgetReceiver
        ).forEach { entry ->
            val ids = manager.getAppWidgetIds(ComponentName(context, entry.receiver))
            ids.forEach { id ->
                val cfg = WidgetPrefs.loadConfig(context, id)
                val bmp = entry.render(cfg, snapshot)
                pushBitmap(context, manager, id, entry.configActivity, bmp, snapshot.isMock)
            }
        }
        CountdownTicker.scheduleIfNeeded(context)
    }

    fun updateSingleWidget(
        context: Context,
        appWidgetId: Int,
        configActivity: Class<*>,
        render: (WidgetConfig, F1Snapshot) -> Bitmap
    ) {
        WidgetRenderer.initFonts(context)
        val manager = AppWidgetManager.getInstance(context)
        val snapshot = F1Repository.getCachedSnapshot(context)
        val cfg = WidgetPrefs.loadConfig(context, appWidgetId)
        val bmp = render(cfg, snapshot)
        pushBitmap(context, manager, appWidgetId, configActivity, bmp, snapshot.isMock)
        if (configActivity == NextRoundConfigurationActivity::class.java ||
            configActivity == TransparentCountdownWidgetConfigurationActivity::class.java
        ) {
            CountdownTicker.scheduleIfNeeded(context)
        }
    }

    private fun pushBitmap(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        configActivity: Class<*>,
        bitmap: Bitmap,
        isMock: Boolean = false
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_bitmap_container)
        views.setImageViewBitmap(R.id.widget_image, bitmap)
        if (isMock) {
            views.setViewVisibility(R.id.test_tap_overlay, View.VISIBLE)
            views.setOnClickPendingIntent(
                R.id.test_tap_prev,
                createTestStepPendingIntent(context, appWidgetId, configActivity, -1)
            )
            views.setOnClickPendingIntent(
                R.id.test_tap_next,
                createTestStepPendingIntent(context, appWidgetId, configActivity, +1)
            )
        } else {
            views.setViewVisibility(R.id.test_tap_overlay, View.GONE)
            if (WidgetPrefs.isDoubleTapSettingsEnabled(context)) {
                views.setOnClickPendingIntent(
                    R.id.widget_image,
                    createDoubleTapPendingIntent(context, appWidgetId, configActivity)
                )
            }
        }
        // Reconfiguration is via long-press -> Settings or optional double-tap
        manager.updateAppWidget(appWidgetId, views)
    }

    fun createTestStepPendingIntent(
        context: Context,
        appWidgetId: Int,
        configActivity: Class<*>,
        delta: Int
    ): PendingIntent {
        val intent = Intent(context, WidgetTapReceiver::class.java).apply {
            action = WidgetTapReceiver.ACTION_TEST_STEP
            data = Uri.parse("widgetify://teststep/$appWidgetId/$delta")
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(WidgetTapReceiver.EXTRA_CONFIG_CLASS, configActivity.name)
            putExtra(WidgetTapReceiver.EXTRA_DELTA, delta)
        }
        return PendingIntent.getBroadcast(
            context,
            appWidgetId * 10 + (if (delta > 0) 1 else 2),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun createDoubleTapPendingIntent(
        context: Context,
        appWidgetId: Int,
        configActivity: Class<*>
    ): PendingIntent {
        val intent = Intent(context, WidgetTapReceiver::class.java).apply {
            action = WidgetTapReceiver.ACTION_WIDGET_TAP
            data = Uri.parse("widgetify://tap/$appWidgetId")
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(WidgetTapReceiver.EXTRA_CONFIG_CLASS, configActivity.name)
        }
        return PendingIntent.getBroadcast(
            context,
            appWidgetId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class WidgetTapReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TEST_STEP && F1Repository.isMockMode(context)) {
            handleTestStep(context, intent)
            return
        }
        if (intent.action != ACTION_WIDGET_TAP) return
        if (!WidgetPrefs.isDoubleTapSettingsEnabled(context)) return

        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val configClassName = intent.getStringExtra(EXTRA_CONFIG_CLASS) ?: return
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return

        val prefs = context.getSharedPreferences(TAP_PREFS, Context.MODE_PRIVATE)
        val key = "last_tap_$appWidgetId"
        val now = System.currentTimeMillis()
        val lastTap = prefs.getLong(key, 0L)

        if (now - lastTap in 1..DOUBLE_TAP_WINDOW_MS) {
            prefs.edit().putLong(key, 0L).apply()
            runCatching {
                val clazz = Class.forName(configClassName)
                val cfgIntent = Intent(context, clazz).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                }
                context.startActivity(cfgIntent)
            }
        } else {
            prefs.edit().putLong(key, now).apply()
        }
    }

    private fun handleTestStep(context: Context, intent: Intent) {
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val configClass = intent.getStringExtra(EXTRA_CONFIG_CLASS) ?: return
        val delta = intent.getIntExtra(EXTRA_DELTA, 1)
        val snapshot = F1Repository.getCachedSnapshot(context)

        when {
            configClass.contains("NextRound") || configClass.contains("TransparentCountdown") -> {
                val cur = F1Repository.getMockRound(context)
                val next = ((cur + delta) % 25 + 25) % 25
                F1Repository.setMockRound(context, next)
                val updatedSnap = F1Repository.applyMockSnapshot(context, next)
                MediaCache.init(context)
                updatedSnap.nextRace?.raceName?.let {
                    Thread { runCatching { MediaCache.syncMedia(context, updatedSnap); WidgetUpdater.updateAllWidgets(context) } }.start()
                }
                WidgetUpdater.updateAllWidgets(context)
            }
            configClass.contains("LastRace") -> {
                val cur = F1Repository.getMockLastRound(context)
                val next = ((cur - 1 + delta) % 24 + 24) % 24 + 1
                F1Repository.setMockLastRound(context, next)
                val updatedSnap = F1Repository.applyMockSnapshot(context, lastRound = next)
                Thread { runCatching { MediaCache.syncMedia(context, updatedSnap); WidgetUpdater.updateAllWidgets(context) } }.start()
                WidgetUpdater.updateAllWidgets(context)
            }
            configClass.contains("Driver") -> {
                val drivers = snapshot.drivers
                if (drivers.isNotEmpty() && appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val cfg = WidgetPrefs.loadConfig(context, appWidgetId)
                    val curIdx = drivers.indexOfFirst { it.id == cfg.driverId }.let { if (it < 0) 0 else it }
                    val nextIdx = ((curIdx + delta) % drivers.size + drivers.size) % drivers.size
                    WidgetPrefs.saveConfig(context, cfg.copy(driverId = drivers[nextIdx].id))
                    WidgetUpdater.updateAllWidgets(context)
                }
            }
            configClass.contains("Team") -> {
                val teams = snapshot.teams
                if (teams.isNotEmpty() && appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val cfg = WidgetPrefs.loadConfig(context, appWidgetId)
                    val curIdx = teams.indexOfFirst { it.id == cfg.teamId }.let { if (it < 0) 0 else it }
                    val nextIdx = ((curIdx + delta) % teams.size + teams.size) % teams.size
                    WidgetPrefs.saveConfig(context, cfg.copy(teamId = teams[nextIdx].id))
                    WidgetUpdater.updateAllWidgets(context)
                }
            }
            configClass.contains("Wdc") || configClass.contains("Wcc") -> {
                if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val cfg = WidgetPrefs.loadConfig(context, appWidgetId)
                    val themes = WidgetTheme.entries
                    val nextIdx = ((cfg.theme.ordinal + delta) % themes.size + themes.size) % themes.size
                    WidgetPrefs.saveConfig(context, cfg.copy(theme = themes[nextIdx]))
                    WidgetUpdater.updateAllWidgets(context)
                }
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_TAP = "com.widgetify.app.ACTION_WIDGET_TAP"
        const val ACTION_TEST_STEP = "com.widgetify.app.ACTION_TEST_STEP"
        const val EXTRA_CONFIG_CLASS = "config_class_name"
        const val EXTRA_DELTA = "step_delta"
        private const val TAP_PREFS = "widgetify_tap_prefs"
        private const val DOUBLE_TAP_WINDOW_MS = 500L
    }
}

object CountdownTicker {
    const val ACTION_MINUTE_TICK = "com.widgetify.app.ACTION_COUNTDOWN_TICK"

    private fun hasCountdownWidgets(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        val nextIds = manager.getAppWidgetIds(ComponentName(context, NextRoundWidgetReceiver::class.java))
        val minIds = manager.getAppWidgetIds(ComponentName(context, TransparentCountdownWidgetReceiver::class.java))
        return nextIds.isNotEmpty() || minIds.isNotEmpty()
    }

    fun scheduleIfNeeded(context: Context) {
        val appCtx = context.applicationContext
        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(appCtx, CountdownTickReceiver::class.java).apply {
            action = ACTION_MINUTE_TICK
        }
        val pi = PendingIntent.getBroadcast(
            appCtx,
            9901,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (!hasCountdownWidgets(appCtx)) {
            alarmManager.cancel(pi)
            return
        }
        val now = System.currentTimeMillis()
        // Align to the start of the next minute (+250ms buffer so clock rolls over cleanly)
        val nextMinute = ((now / 60_000L) + 1L) * 60_000L + 250L
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, nextMinute, pi)
    }
}

class CountdownTickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != CountdownTicker.ACTION_MINUTE_TICK) return
        WidgetUpdater.updateCountdownWidgets(context)
    }
}

abstract class BaseWidgetProvider : AppWidgetProvider() {
    abstract val configActivity: Class<*>
    abstract fun render(config: WidgetConfig, snapshot: F1Snapshot): Bitmap

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            WidgetUpdater.updateSingleWidget(context, id, configActivity, ::render)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        WidgetUpdater.updateSingleWidget(context, appWidgetId, configActivity, ::render)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { WidgetPrefs.deleteConfig(context, it) }
    }
}
