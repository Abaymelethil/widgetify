package com.widgetify.app.widgets.driver

import android.graphics.Bitmap
import com.widgetify.app.data.F1Snapshot
import com.widgetify.app.data.WidgetConfig
import com.widgetify.app.widgets.BaseWidgetConfigActivity
import com.widgetify.app.widgets.BaseWidgetProvider
import com.widgetify.app.widgets.ConfigScreenSpec
import com.widgetify.app.widgets.WidgetRenderer

class DriverWidgetReceiver : BaseWidgetProvider() {
    override val configActivity = DriverWidgetConfigurationActivity::class.java
    override fun render(config: WidgetConfig, snapshot: F1Snapshot): Bitmap =
        WidgetRenderer.renderDriverWidget(config, snapshot)
}

class DriverWidgetConfigurationActivity : BaseWidgetConfigActivity() {
    override val spec = ConfigScreenSpec(needsDriver = true, showThemes = true)
    override fun renderWidget(config: WidgetConfig, snapshot: F1Snapshot): Bitmap =
        WidgetRenderer.renderDriverWidget(config, snapshot)
}
