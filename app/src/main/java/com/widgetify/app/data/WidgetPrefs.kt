package com.widgetify.app.data

import android.content.Context

object WidgetPrefs {
    private const val PREFS_NAME = "widgetify_widget_prefs"
    private const val KEY_DOUBLE_TAP_SETTINGS = "double_tap_settings"

    fun isDoubleTapSettingsEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_DOUBLE_TAP_SETTINGS, true)

    fun setDoubleTapSettingsEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_DOUBLE_TAP_SETTINGS, enabled).apply()
    }

    fun saveConfig(context: Context, config: WidgetConfig) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val id = config.appWidgetId
        prefs.edit()
            .putString("driver_$id", config.driverId)
            .putString("team_$id", config.teamId)
            .putString("theme_$id", config.theme.name)
            .putBoolean("24h_v2_$id", config.use24h)
            .putBoolean("countdown_$id", config.showCountdown)
            .putBoolean("weather_$id", config.showWeather)
            .putBoolean("fahrenheit_$id", config.useFahrenheit)
            .putBoolean("bg_$id", config.showBackground)
            .putBoolean("darkfont_$id", config.darkFont)
            .apply()
    }

    fun loadConfig(context: Context, appWidgetId: Int): WidgetConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return WidgetConfig(
            appWidgetId = appWidgetId,
            driverId = prefs.getString("driver_$appWidgetId", null),
            teamId = prefs.getString("team_$appWidgetId", null),
            theme = WidgetTheme.fromName(prefs.getString("theme_$appWidgetId", null)),
            use24h = prefs.getBoolean("24h_v2_$appWidgetId", false),
            showCountdown = prefs.getBoolean("countdown_$appWidgetId", true),
            showWeather = prefs.getBoolean("weather_$appWidgetId", true),
            useFahrenheit = prefs.getBoolean("fahrenheit_$appWidgetId", false),
            showBackground = prefs.getBoolean("bg_$appWidgetId", true),
            darkFont = prefs.getBoolean("darkfont_$appWidgetId", false)
        )
    }

    fun deleteConfig(context: Context, appWidgetId: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .remove("driver_$appWidgetId")
            .remove("team_$appWidgetId")
            .remove("theme_$appWidgetId")
            .remove("24h_v2_$appWidgetId")
            .remove("countdown_$appWidgetId")
            .remove("weather_$appWidgetId")
            .remove("fahrenheit_$appWidgetId")
            .remove("bg_$appWidgetId")
            .remove("darkfont_$appWidgetId")
            .apply()
    }
}
