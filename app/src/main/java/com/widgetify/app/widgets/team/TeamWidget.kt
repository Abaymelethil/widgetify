package com.widgetify.app.widgets.team

import android.graphics.Bitmap
import com.widgetify.app.data.F1Snapshot
import com.widgetify.app.data.WidgetConfig
import com.widgetify.app.widgets.BaseWidgetConfigActivity
import com.widgetify.app.widgets.BaseWidgetProvider
import com.widgetify.app.widgets.ConfigScreenSpec
import com.widgetify.app.widgets.WidgetRenderer

class TeamWidgetReceiver : BaseWidgetProvider() {
    override val configActivity = TeamWidgetConfigurationActivity::class.java
    override fun render(config: WidgetConfig, snapshot: F1Snapshot): Bitmap =
        WidgetRenderer.renderTeamWidget(config, snapshot)
}

class TeamWidgetConfigurationActivity : BaseWidgetConfigActivity() {
    override val spec = ConfigScreenSpec(needsTeam = true, showThemes = true)
    override fun renderWidget(config: WidgetConfig, snapshot: F1Snapshot): Bitmap =
        WidgetRenderer.renderTeamWidget(config, snapshot)
}
