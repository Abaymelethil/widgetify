package com.widgetify.app.widgets.wdc

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.widgetify.app.R
import com.widgetify.app.data.DriverInfo
import com.widgetify.app.data.F1Repository
import com.widgetify.app.data.F1Snapshot
import com.widgetify.app.data.WidgetConfig
import com.widgetify.app.data.WidgetPrefs
import com.widgetify.app.data.WidgetTheme
import com.widgetify.app.widgets.BaseWidgetConfigActivity
import com.widgetify.app.widgets.BaseWidgetProvider
import com.widgetify.app.widgets.ConfigScreenSpec
import com.widgetify.app.widgets.WidgetRenderer
import com.widgetify.app.widgets.WidgetUpdater

class WdcWidgetReceiver : BaseWidgetProvider() {
    override val configActivity = WdcConfigurationActivity::class.java
    override fun render(config: WidgetConfig, snapshot: F1Snapshot): Bitmap =
        WidgetRenderer.renderWdcWidget(config, snapshot)

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id -> updateWdcWidget(context, id) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?
    ) {
        updateWdcWidget(context, appWidgetId)
    }

    companion object {
        private fun backgroundForTheme(theme: WidgetTheme): Int = when (theme) {
            WidgetTheme.DEFAULT -> R.drawable.bg_wdc_default
            WidgetTheme.FORMULA_1 -> R.drawable.bg_wdc_f1
            WidgetTheme.DARK -> R.drawable.bg_wdc_dark
            WidgetTheme.LIGHT -> R.drawable.bg_wdc_light
            WidgetTheme.TRANSLUCENT -> R.drawable.bg_wdc_translucent
            WidgetTheme.TRANSPARENT -> R.drawable.bg_wdc_transparent
        }

        private fun isCompactWidth(context: Context, widthDp: Int): Boolean {
            val dm = context.resources.displayMetrics
            val fullScreenDp = (dm.widthPixels / dm.density).toInt()
            // Any widget narrower than full screen width (e.g. 4 cols on 5-col grid or compressed from side)
            return widthDp in 1 until (fullScreenDp - 35)
        }

        fun updateWdcWidget(context: Context, appWidgetId: Int) {
            WidgetRenderer.initFonts(context)
            val manager = AppWidgetManager.getInstance(context)
            val config = WidgetPrefs.loadConfig(context, appWidgetId)
            val snapshot = F1Repository.getCachedSnapshot(context)

            val options = manager.getAppWidgetOptions(appWidgetId)
            val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 360)
            val compact = isCompactWidth(context, minW)

            val views = RemoteViews(context.packageName, R.layout.widget_wdc_scrollable)
            views.setInt(R.id.wdc_root, "setBackgroundResource", backgroundForTheme(config.theme))
            views.setImageViewBitmap(R.id.wdc_header, WidgetRenderer.renderWdcHeaderBitmap(config, snapshot, minW, compact))

            val serviceIntent = Intent(context, WdcWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                putExtra("width_dp", minW)
                putExtra("compact", compact)
                // Unique URI per widget instance, width, and compact mode so resize refreshes immediately
                data = Uri.parse("widgetify://wdc/$appWidgetId/$minW/$compact")
            }
            @Suppress("DEPRECATION")
            views.setRemoteAdapter(R.id.wdc_list, serviceIntent)

            if (snapshot.isMock) {
                views.setViewVisibility(R.id.test_tap_overlay, android.view.View.VISIBLE)
                views.setOnClickPendingIntent(
                    R.id.test_tap_prev,
                    WidgetUpdater.createTestStepPendingIntent(context, appWidgetId, WdcConfigurationActivity::class.java, -1)
                )
                views.setOnClickPendingIntent(
                    R.id.test_tap_next,
                    WidgetUpdater.createTestStepPendingIntent(context, appWidgetId, WdcConfigurationActivity::class.java, +1)
                )
            } else {
                views.setViewVisibility(R.id.test_tap_overlay, android.view.View.GONE)
                if (WidgetPrefs.isDoubleTapSettingsEnabled(context)) {
                    val tapPi = WidgetUpdater.createDoubleTapPendingIntent(
                        context,
                        appWidgetId,
                        WdcConfigurationActivity::class.java
                    )
                    views.setOnClickPendingIntent(R.id.wdc_header, tapPi)
                    views.setPendingIntentTemplate(R.id.wdc_list, tapPi)
                }
            }

            manager.updateAppWidget(appWidgetId, views)
            @Suppress("DEPRECATION")
            manager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.wdc_list)
        }
    }
}

class WdcWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val widthDp = intent.getIntExtra("width_dp", 360)
        val compact = intent.getBooleanExtra("compact", false)
        return WdcRemoteViewsFactory(applicationContext, appWidgetId, widthDp, compact)
    }
}

private class WdcRemoteViewsFactory(
    private val context: Context,
    private val appWidgetId: Int,
    private val initialWidthDp: Int,
    private val initialCompact: Boolean
) : RemoteViewsService.RemoteViewsFactory {

    private var drivers: List<DriverInfo> = emptyList()
    private var config: WidgetConfig = WidgetConfig(appWidgetId = appWidgetId)
    private var widthDp: Int = initialWidthDp
    private var compact: Boolean = initialCompact

    override fun onCreate() {
        loadData()
    }

    override fun onDataSetChanged() {
        loadData()
    }

    private fun loadData() {
        WidgetRenderer.initFonts(context)
        config = WidgetPrefs.loadConfig(context, appWidgetId)
        drivers = F1Repository.getCachedSnapshot(context).drivers
        widthDp = AppWidgetManager.getInstance(context)
            .getAppWidgetOptions(appWidgetId)
            .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, initialWidthDp)
        val dm = context.resources.displayMetrics
        val fullScreenDp = (dm.widthPixels / dm.density).toInt()
        compact = widthDp in 1 until (fullScreenDp - 35)
    }

    override fun onDestroy() {
        drivers = emptyList()
    }

    override fun getCount(): Int = drivers.size

    override fun getViewAt(position: Int): RemoteViews? {
        val driver = drivers.getOrNull(position) ?: return null
        val rowViews = RemoteViews(context.packageName, R.layout.widget_wdc_row)
        val bmp = WidgetRenderer.renderWdcRowBitmap(config, driver, widthDp, compact)
        rowViews.setImageViewBitmap(R.id.wdc_row_image, bmp)
        rowViews.setOnClickFillInIntent(R.id.wdc_row_image, Intent())
        return rowViews
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = position.toLong()
    override fun hasStableIds(): Boolean = true
}

class WdcConfigurationActivity : BaseWidgetConfigActivity() {
    override val spec = ConfigScreenSpec(showThemes = true)
    override fun renderWidget(config: WidgetConfig, snapshot: F1Snapshot): Bitmap =
        WidgetRenderer.renderWdcWidget(config, snapshot)

    override fun updatePlacedWidget(appWidgetId: Int) {
        WdcWidgetReceiver.updateWdcWidget(this, appWidgetId)
    }
}
