package com.widgetify.app.widgets.lastrace

import android.graphics.Bitmap
import com.widgetify.app.data.F1Snapshot
import com.widgetify.app.data.WidgetConfig
import com.widgetify.app.widgets.BaseWidgetConfigActivity
import com.widgetify.app.widgets.BaseWidgetProvider
import com.widgetify.app.widgets.ConfigScreenSpec
import com.widgetify.app.widgets.WidgetRenderer

class LastRaceWidgetReceiver : BaseWidgetProvider() {
    override val configActivity = LastRaceConfigurationActivity::class.java
    override fun render(config: WidgetConfig, snapshot: F1Snapshot): Bitmap =
        WidgetRenderer.renderLastSessionWidget(config, snapshot)
}

class LastRaceConfigurationActivity : BaseWidgetConfigActivity() {
    override val spec = ConfigScreenSpec(showThemes = true)
    override fun renderWidget(config: WidgetConfig, snapshot: F1Snapshot): Bitmap =
        WidgetRenderer.renderLastSessionWidget(config, snapshot)
}
