package com.widgetify.app

import android.app.Application
import com.widgetify.app.data.WidgetRefreshWorker
import com.widgetify.app.widgets.CountdownTicker

class WidgetifyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        WidgetRefreshWorker.schedulePeriodic(this)
        CountdownTicker.scheduleIfNeeded(this)
    }
}
