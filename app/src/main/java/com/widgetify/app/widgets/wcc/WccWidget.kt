package com.widgetify.app.widgets.wcc

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Bundle
import android.widget.RemoteViews
import com.widgetify.app.R
import com.widgetify.app.data.F1Repository
import com.widgetify.app.data.F1Snapshot
import com.widgetify.app.data.WidgetConfig
import com.widgetify.app.data.WidgetPrefs
import com.widgetify.app.widgets.BaseWidgetConfigActivity
import com.widgetify.app.widgets.BaseWidgetProvider
import com.widgetify.app.widgets.ConfigScreenSpec
import com.widgetify.app.widgets.WidgetRenderer

class WccWidgetReceiver : BaseWidgetProvider() {
    override val configActivity = WccConfigurationActivity::class.java
    override fun render(config: WidgetConfig, snapshot: F1Snapshot): Bitmap =
        WidgetRenderer.renderWccWidget(config, snapshot)

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id -> updateWccWidget(context, id) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?
    ) {
        updateWccWidget(context, appWidgetId)
    }

    companion object {
        fun updateWccWidget(context: Context, appWidgetId: Int) {
            WidgetRenderer.initFonts(context)
            val manager = AppWidgetManager.getInstance(context)
            val config = WidgetPrefs.loadConfig(context, appWidgetId)
            val snapshot = F1Repository.getCachedSnapshot(context)
            val minW = manager.getAppWidgetOptions(appWidgetId)
                .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 360)
            val dm = context.resources.displayMetrics
            val fullScreenDp = (dm.widthPixels / dm.density).toInt()
            val compact = minW in 1 until (fullScreenDp - 35)

            val bmp = WidgetRenderer.renderWccWidget(config, snapshot, minW, compact)
            val views = RemoteViews(context.packageName, R.layout.widget_bitmap_container)
            views.setImageViewBitmap(R.id.widget_image, bmp)
            manager.updateAppWidget(appWidgetId, views)
        }
    }
}

class WccConfigurationActivity : BaseWidgetConfigActivity() {
    override val spec = ConfigScreenSpec(showThemes = true)
    override fun renderWidget(config: WidgetConfig, snapshot: F1Snapshot): Bitmap =
        WidgetRenderer.renderWccWidget(config, snapshot)

    override fun updatePlacedWidget(appWidgetId: Int) {
        WccWidgetReceiver.updateWccWidget(this, appWidgetId)
    }
}
