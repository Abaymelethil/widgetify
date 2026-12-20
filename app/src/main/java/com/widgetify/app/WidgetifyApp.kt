package com.widgetify.app

import android.app.Application
import com.widgetify.app.data.WidgetRefreshWorker

class WidgetifyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        WidgetRefreshWorker.schedulePeriodic(this)
    }
}
