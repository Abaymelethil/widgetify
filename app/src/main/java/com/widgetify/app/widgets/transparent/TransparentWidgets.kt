package com.widgetify.app.widgets.transparent

import android.graphics.Bitmap
import com.widgetify.app.data.F1Snapshot
import com.widgetify.app.data.WidgetConfig
import com.widgetify.app.widgets.BaseWidgetConfigActivity
import com.widgetify.app.widgets.BaseWidgetProvider
import com.widgetify.app.widgets.ConfigScreenSpec
import com.widgetify.app.widgets.WidgetRenderer

class TransparentDriverWidgetReceiver : BaseWidgetProvider() {
    override val configActivity = TransparentDriverWidgetConfigurationActivity::class.java
    override fun render(config: WidgetConfig, snapshot: F1Snapshot): Bitmap =
        WidgetRenderer.renderTransparentDriverWidget(config, snapshot)
}

class TransparentDriverWidgetConfigurationActivity : BaseWidgetConfigActivity() {
    override val spec = ConfigScreenSpec(
        needsDriver = true,
        showThemes = false,
        show24h = true,
        showBackgroundToggle = true,
        showDarkFontToggle = true
    )
    override fun renderWidget(config: WidgetConfig, snapshot: F1Snapshot): Bitmap =
        WidgetRenderer.renderTransparentDriverWidget(config, snapshot)
}

class TransparentTeamWidgetReceiver : BaseWidgetProvider() {
    override val configActivity = TransparentTeamWidgetConfigurationActivity::class.java
    override fun render(config: WidgetConfig, snapshot: F1Snapshot): Bitmap =
        WidgetRenderer.renderTransparentTeamWidget(config, snapshot)
}

class TransparentTeamWidgetConfigurationActivity : BaseWidgetConfigActivity() {
    override val spec = ConfigScreenSpec(
        needsTeam = true,
        showThemes = false,
        show24h = true,
        showBackgroundToggle = true,
        showDarkFontToggle = true
    )
    override fun renderWidget(config: WidgetConfig, snapshot: F1Snapshot): Bitmap =
        WidgetRenderer.renderTransparentTeamWidget(config, snapshot)
}

class TransparentCountdownWidgetReceiver : BaseWidgetProvider() {
    override val configActivity = TransparentCountdownWidgetConfigurationActivity::class.java
    override fun render(config: WidgetConfig, snapshot: F1Snapshot): Bitmap =
        WidgetRenderer.renderTransparentCountdownWidget(config, snapshot)
}

class TransparentCountdownWidgetConfigurationActivity : BaseWidgetConfigActivity() {
    override val spec = ConfigScreenSpec(
        showThemes = false,
        show24h = true,
        showBackgroundToggle = true,
        showDarkFontToggle = true
    )
    override fun renderWidget(config: WidgetConfig, snapshot: F1Snapshot): Bitmap =
        WidgetRenderer.renderTransparentCountdownWidget(config, snapshot)
}
