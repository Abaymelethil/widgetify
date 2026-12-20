package com.widgetify.app.widgets.nextrace

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import com.widgetify.app.data.F1Repository
import com.widgetify.app.data.F1Snapshot
import com.widgetify.app.data.WidgetConfig
import com.widgetify.app.widgets.BaseWidgetConfigActivity
import com.widgetify.app.widgets.BaseWidgetProvider
import com.widgetify.app.widgets.ConfigScreenSpec
import com.widgetify.app.widgets.WidgetRenderer
import com.widgetify.app.widgets.WidgetUpdater

class NextRoundWidgetReceiver : BaseWidgetProvider() {
    override val configActivity = NextRoundConfigurationActivity::class.java
    override fun render(config: WidgetConfig, snapshot: F1Snapshot): Bitmap =
        WidgetRenderer.renderNextRaceWidget(config, snapshot)

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_NEXT_MOCK_ROUND && F1Repository.isMockMode(context)) {
            val current = F1Repository.getMockRound(context)
            val next = if (current >= 24) 0 else current + 1
            F1Repository.setMockRound(context, next)
            F1Repository.applyMockSnapshot(context, next)
            WidgetUpdater.updateAllWidgets(context)
        }
    }

    companion object {
        const val ACTION_NEXT_MOCK_ROUND = "com.widgetify.app.ACTION_NEXT_MOCK_ROUND"
    }
}

class NextRoundConfigurationActivity : BaseWidgetConfigActivity() {
    override val spec = ConfigScreenSpec(
        showThemes = true,
        show24h = true,
        showCountdownToggle = true,
        showWeatherToggle = true,
        showFahrenheitToggle = true
    )
    override fun renderWidget(config: WidgetConfig, snapshot: F1Snapshot): Bitmap =
        WidgetRenderer.renderNextRaceWidget(config, snapshot)
}
