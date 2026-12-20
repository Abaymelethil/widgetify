package com.widgetify.app.widgets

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
import android.widget.RemoteViews
import com.widgetify.app.R
import com.widgetify.app.data.F1Repository
import com.widgetify.app.data.F1Snapshot
import com.widgetify.app.data.WidgetConfig
import com.widgetify.app.data.WidgetPrefs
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
                    val cycleOnTap = entry.receiver == NextRoundWidgetReceiver::class.java ||
                        entry.receiver == TransparentCountdownWidgetReceiver::class.java
                    pushBitmap(context, manager, id, entry.configActivity, bmp, cycleOnTap && snapshot.isMock)
                }
            }
        }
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
        val cycleOnTap = configActivity == NextRoundConfigurationActivity::class.java ||
            configActivity == TransparentCountdownWidgetConfigurationActivity::class.java
        pushBitmap(context, manager, appWidgetId, configActivity, bmp, cycleOnTap && snapshot.isMock)
    }

    private fun pushBitmap(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        configActivity: Class<*>,
        bitmap: Bitmap,
        cycleMockOnTap: Boolean = false
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_bitmap_container)
        views.setImageViewBitmap(R.id.widget_image, bitmap)
        if (cycleMockOnTap) {
            val intent = Intent(context, NextRoundWidgetReceiver::class.java).apply {
                action = NextRoundWidgetReceiver.ACTION_NEXT_MOCK_ROUND
            }
            val pi = PendingIntent.getBroadcast(
                context,
                appWidgetId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_image, pi)
        } else if (WidgetPrefs.isDoubleTapSettingsEnabled(context)) {
            views.setOnClickPendingIntent(
                R.id.widget_image,
                createDoubleTapPendingIntent(context, appWidgetId, configActivity)
            )
        }
        // Reconfiguration is via long-press -> Settings or optional double-tap
        manager.updateAppWidget(appWidgetId, views)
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

    companion object {
        const val ACTION_WIDGET_TAP = "com.widgetify.app.ACTION_WIDGET_TAP"
        const val EXTRA_CONFIG_CLASS = "config_class_name"
        private const val TAP_PREFS = "widgetify_tap_prefs"
        private const val DOUBLE_TAP_WINDOW_MS = 500L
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
