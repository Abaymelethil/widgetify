package com.widgetify.app.data

import kotlinx.serialization.Serializable

enum class WidgetTheme(val label: String) {
    DEFAULT("Default theme"),
    FORMULA_1("Formula 1 theme"),
    DARK("Dark theme"),
    LIGHT("Light theme"),
    TRANSLUCENT("Translucent theme"),
    TRANSPARENT("Transparent theme");

    companion object {
        fun fromName(name: String?): WidgetTheme =
            entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}

@Serializable
data class DriverInfo(
    val id: String,
    val code: String,
    val number: String,
    val givenName: String,
    val familyName: String,
    val nationality: String,
    val flagEmoji: String,
    val constructorId: String,
    val constructorName: String,
    val teamColorHex: Long,
    val position: Int,
    val points: String,
    val wins: Int = 0
)

@Serializable
data class DriverTag(
    val number: String,
    val code: String
)

@Serializable
data class TeamInfo(
    val id: String,
    val name: String,
    val shortName: String,
    val colorHex: Long,
    val position: Int,
    val points: String,
    val wins: Int = 0,
    val drivers: List<DriverTag> = emptyList()
)

@Serializable
data class SessionTime(
    val name: String,
    val shortName: String,
    val dayOfWeek: String,
    val isoUtc: String
)

@Serializable
data class RaceEvent(
    val round: Int,
    val raceName: String,
    val officialName: String,
    val circuitName: String,
    val locality: String,
    val country: String,
    val flagEmoji: String,
    val lat: Double = 0.0,
    val lon: Double = 0.0,
    val dateRangeText: String,
    val sessions: List<SessionTime>,
    val qualyTempC: Double? = null,
    val raceTempC: Double? = null,
    val qualyWeatherCode: Int? = null,
    val raceWeatherCode: Int? = null
)

@Serializable
data class RaceResultEntry(
    val position: Int,
    val driverCode: String,
    val givenName: String,
    val familyName: String,
    val flagEmoji: String,
    val constructorName: String,
    val teamColorHex: Long,
    val points: String,
    val timeOrStatus: String
)

@Serializable
data class LastSessionResult(
    val round: Int,
    val raceName: String,
    val officialName: String,
    val countryFlag: String,
    val sessionLabel: String = "LAST RACE RESULTS",
    val results: List<RaceResultEntry>
)

@Serializable
data class F1Snapshot(
    val seasonYear: Int,
    val drivers: List<DriverInfo>,
    val teams: List<TeamInfo>,
    val nextRace: RaceEvent?,
    val lastRace: LastSessionResult?,
    val updatedAtMillis: Long = 0L,
    val isMock: Boolean = false
)

data class WidgetConfig(
    val appWidgetId: Int,
    val driverId: String? = null,
    val teamId: String? = null,
    val theme: WidgetTheme = WidgetTheme.DEFAULT,
    val use24h: Boolean = false,
    val showCountdown: Boolean = true,
    val showWeather: Boolean = true,
    val useFahrenheit: Boolean = false,
    val showBackground: Boolean = true,
    val darkFont: Boolean = false
)
