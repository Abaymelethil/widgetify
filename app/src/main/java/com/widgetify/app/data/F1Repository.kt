package com.widgetify.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

object F1Repository {
    private const val CACHE_PREFS = "widgetify_f1_cache"
    private const val KEY_SNAPSHOT = "snapshot_json"
    private const val KEY_MOCK_MODE = "mock_2027_enabled_v2"
    private const val KEY_MOCK_ROUND = "mock_2027_round"
    private const val KEY_MOCK_LAST_ROUND = "mock_2027_last_round"

    fun isMockMode(context: Context): Boolean = false

    fun setMockMode(context: Context, enabled: Boolean) {
        context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_MOCK_MODE, false).apply()
    }

    fun getMockRound(context: Context): Int =
        context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_MOCK_ROUND, 1)

    fun setMockRound(context: Context, round: Int) {
        context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE)
            .edit().putInt(KEY_MOCK_ROUND, round).apply()
    }

    fun getMockLastRound(context: Context): Int =
        context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_MOCK_LAST_ROUND, 24)

    fun setMockLastRound(context: Context, round: Int) {
        context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE)
            .edit().putInt(KEY_MOCK_LAST_ROUND, round).apply()
    }

    fun applyMockSnapshot(
        context: Context,
        round: Int = getMockRound(context),
        lastRound: Int = getMockLastRound(context)
    ): F1Snapshot {
        val snap = MockData2027.buildSnapshot(round, lastRaceRound = lastRound)
        saveSnapshot(context, snap)
        return snap
    }

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    fun getCachedSnapshot(context: Context): F1Snapshot {
        val prefs = context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SNAPSHOT, null)
        if (isMockMode(context)) {
            if (!raw.isNullOrBlank()) {
                runCatching {
                    val saved = json.decodeFromString<F1Snapshot>(raw)
                    if (saved.isMock) return saved
                }
            }
            return applyMockSnapshot(context, getMockRound(context))
        }
        if (!raw.isNullOrBlank()) {
            runCatching {
                val saved = json.decodeFromString<F1Snapshot>(raw)
                if (!saved.isMock) return saved
            }
        }
        return buildPreSeasonFallback()
    }

    private fun buildPreSeasonFallback(): F1Snapshot {
        val now = Instant.now()
        val nextEvent = MockData2027.officialCalendarWithTesting.firstOrNull { ev ->
            val lastIso = ev.sessions.lastOrNull()?.isoUtc ?: return@firstOrNull false
            runCatching { Instant.parse(lastIso).isAfter(now) }.getOrDefault(false)
        } ?: MockData2027.preSeasonTesting2027
        val zeroDrivers = MockData2027.mockDrivers2027.map { it.copy(points = "0", wins = 0) }
        val zeroTeams = MockData2027.mockTeams2027.map { it.copy(points = "0", wins = 0) }
        return F1Snapshot(
            seasonYear = 2027,
            drivers = zeroDrivers,
            teams = zeroTeams,
            nextRace = nextEvent,
            lastRace = MockData2027.mockLastRace2027,
            updatedAtMillis = 0L,
            isMock = false
        )
    }

    private fun saveSnapshot(context: Context, snapshot: F1Snapshot) {
        val prefs = context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE)
        val encoded = json.encodeToString(F1Snapshot.serializer(), snapshot)
        prefs.edit().putString(KEY_SNAPSHOT, encoded).apply()
    }

    suspend fun refreshFromNetwork(context: Context): F1Snapshot = withContext(Dispatchers.IO) {
        if (isMockMode(context)) {
            val snap = applyMockSnapshot(context, getMockRound(context))
            MediaCache.syncMedia(context, snap)
            return@withContext snap
        }
        val cached = getCachedSnapshot(context)
        try {
            val driversJson = fetchJson("https://api.jolpi.ca/ergast/f1/current/driverStandings.json")
            val teamsJson = fetchJson("https://api.jolpi.ca/ergast/f1/current/constructorStandings.json")
            val racesJson = fetchJson("https://api.jolpi.ca/ergast/f1/current/races.json")
            val lastRaceJson = fetchJson("https://api.jolpi.ca/ergast/f1/current/last/results.json")

            val apiSeason = driversJson
                ?.get("MRData")?.jsonObject
                ?.get("StandingsTable")?.jsonObject
                ?.get("season")?.jsonPrimitive?.intOrNull
                ?: cached.seasonYear

            val parsedDrivers = driversJson?.let { parseDriverStandings(it) }.orEmpty()
            val parsedTeams = teamsJson?.let { parseTeamStandings(it, parsedDrivers) }.orEmpty()

            // Before the 2027 season begins, preserve last season's order with everything zeroed
            val isPreSeason = apiSeason < 2027
            val drivers = (parsedDrivers.ifEmpty { cached.drivers }).let { list ->
                if (isPreSeason) list.map { it.copy(points = "0", wins = 0) } else list
            }
            val teams = (parsedTeams.ifEmpty { cached.teams }).let { list ->
                if (isPreSeason) list.map { it.copy(points = "0", wins = 0) } else list
            }

            val now = Instant.now()
            val nextOfficial = MockData2027.officialCalendarWithTesting.firstOrNull { ev ->
                val lastIso = ev.sessions.lastOrNull()?.isoUtc ?: return@firstOrNull false
                runCatching { Instant.parse(lastIso).isAfter(now) }.getOrDefault(false)
            }
            val apiNextRace = racesJson?.let { parseNextRace(it) }
            val nextRaceRaw = if (isPreSeason) (nextOfficial ?: apiNextRace ?: cached.nextRace) else (apiNextRace ?: nextOfficial ?: cached.nextRace)
            val nextRace = nextRaceRaw?.let { enrichWeather(it) }

            val lastRace = lastRaceJson?.let { parseLastRace(it) } ?: cached.lastRace
            val seasonYear = if (isPreSeason) 2027 else apiSeason

            val snapshot = F1Snapshot(
                seasonYear = seasonYear,
                drivers = drivers,
                teams = teams,
                nextRace = nextRace,
                lastRace = lastRace,
                updatedAtMillis = System.currentTimeMillis(),
                isMock = false
            )
            saveSnapshot(context, snapshot)
            MediaCache.syncMedia(context, snapshot)
            snapshot
        } catch (_: Exception) {
            cached
        }
    }

    private fun fetchJson(url: String): JsonObject? {
        return try {
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                json.parseToJsonElement(body).jsonObject
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseDriverStandings(root: JsonObject): List<DriverInfo> {
        val lists = root["MRData"]?.jsonObject
            ?.get("StandingsTable")?.jsonObject
            ?.get("StandingsLists")?.jsonArray
            ?: return emptyList()
        if (lists.isEmpty()) return emptyList()
        val standings = lists[0].jsonObject["DriverStandings"]?.jsonArray ?: return emptyList()
        return standings.mapIndexedNotNull { idx, elem ->
            val obj = elem.jsonObject
            val drv = obj["Driver"]?.jsonObject ?: return@mapIndexedNotNull null
            val constructors = obj["Constructors"]?.jsonArray
            val cons = constructors?.firstOrNull()?.jsonObject
            val consId = cons?.get("constructorId")?.jsonPrimitive?.contentOrNull ?: "f1"
            val consName = F1Catalog.shortTeamName(
                cons?.get("name")?.jsonPrimitive?.contentOrNull ?: "Team"
            )
            val nat = drv["nationality"]?.jsonPrimitive?.contentOrNull ?: ""
            DriverInfo(
                id = drv["driverId"]?.jsonPrimitive?.contentOrNull ?: "d$idx",
                code = drv["code"]?.jsonPrimitive?.contentOrNull ?: drv["familyName"]?.jsonPrimitive?.contentOrNull?.take(3)?.uppercase() ?: "DRV",
                number = drv["permanentNumber"]?.jsonPrimitive?.contentOrNull ?: "${idx + 1}",
                givenName = drv["givenName"]?.jsonPrimitive?.contentOrNull ?: "",
                familyName = drv["familyName"]?.jsonPrimitive?.contentOrNull ?: "",
                nationality = nat,
                flagEmoji = F1Catalog.flagForNationality(nat),
                constructorId = consId,
                constructorName = consName,
                teamColorHex = F1Catalog.teamColor(consId),
                position = obj["position"]?.jsonPrimitive?.intOrNull ?: (idx + 1),
                points = obj["points"]?.jsonPrimitive?.contentOrNull ?: "0",
                wins = obj["wins"]?.jsonPrimitive?.intOrNull ?: 0
            )
        }
    }

    private fun parseTeamStandings(root: JsonObject, drivers: List<DriverInfo>): List<TeamInfo> {
        val lists = root["MRData"]?.jsonObject
            ?.get("StandingsTable")?.jsonObject
            ?.get("StandingsLists")?.jsonArray
            ?: return emptyList()
        if (lists.isEmpty()) return emptyList()
        val standings = lists[0].jsonObject["ConstructorStandings"]?.jsonArray ?: return emptyList()
        return standings.mapIndexedNotNull { idx, elem ->
            val obj = elem.jsonObject
            val cons = obj["Constructor"]?.jsonObject ?: return@mapIndexedNotNull null
            val consId = cons["constructorId"]?.jsonPrimitive?.contentOrNull ?: "team$idx"
            val fullName = cons["name"]?.jsonPrimitive?.contentOrNull ?: "Team"
            val teamDrivers = drivers.filter { it.constructorId == consId }
                .take(2)
                .map { DriverTag(it.number, it.code) }
            TeamInfo(
                id = consId,
                name = fullName,
                shortName = F1Catalog.shortTeamName(fullName),
                colorHex = F1Catalog.teamColor(consId),
                position = obj["position"]?.jsonPrimitive?.intOrNull ?: (idx + 1),
                points = obj["points"]?.jsonPrimitive?.contentOrNull ?: "0",
                wins = obj["wins"]?.jsonPrimitive?.intOrNull ?: 0,
                drivers = teamDrivers
            )
        }
    }

    private fun parseNextRace(root: JsonObject): RaceEvent? {
        val races = root["MRData"]?.jsonObject
            ?.get("RaceTable")?.jsonObject
            ?.get("Races")?.jsonArray
            ?: return null
        val now = Instant.now()
        for (elem in races) {
            val r = elem.jsonObject
            val dateStr = r["date"]?.jsonPrimitive?.contentOrNull ?: continue
            val timeStr = r["time"]?.jsonPrimitive?.contentOrNull ?: "14:00:00Z"
            val raceInstant = runCatching { Instant.parse("${dateStr}T${timeStr}") }.getOrNull() ?: continue
            if (raceInstant.isAfter(now)) {
                return buildRaceEvent(r)
            }
        }
        return races.lastOrNull()?.jsonObject?.let { buildRaceEvent(it) }
    }

    private fun buildRaceEvent(r: JsonObject): RaceEvent {
        val round = r["round"]?.jsonPrimitive?.intOrNull ?: 1
        val raceName = r["raceName"]?.jsonPrimitive?.contentOrNull ?: "Grand Prix"
        val circuit = r["Circuit"]?.jsonObject
        val circuitName = circuit?.get("circuitName")?.jsonPrimitive?.contentOrNull ?: ""
        val location = circuit?.get("Location")?.jsonObject
        val locality = location?.get("locality")?.jsonPrimitive?.contentOrNull ?: ""
        val country = location?.get("country")?.jsonPrimitive?.contentOrNull ?: ""
        val lat = location?.get("lat")?.jsonPrimitive?.doubleOrNull ?: 0.0
        val lon = location?.get("long")?.jsonPrimitive?.doubleOrNull ?: 0.0

        val sessions = mutableListOf<SessionTime>()
        fun addSession(key: String, name: String, shortName: String) {
            val s = r[key]?.jsonObject ?: return
            val d = s["date"]?.jsonPrimitive?.contentOrNull ?: return
            val t = s["time"]?.jsonPrimitive?.contentOrNull ?: "12:00:00Z"
            val iso = "${d}T${t}"
            val dow = runCatching {
                LocalDate.parse(d).dayOfWeek.name.lowercase()
                    .replaceFirstChar { it.uppercase() }
            }.getOrDefault("")
            sessions.add(SessionTime(name, shortName, dow.uppercase(), iso))
        }

        addSession("FirstPractice", "Free Practice 1", "FP1")
        addSession("SecondPractice", "Free Practice 2", "FP2")
        addSession("SprintQualifying", "Sprint Qualifying", "SQ")
        addSession("ThirdPractice", "Free Practice 3", "FP3")
        addSession("Sprint", "Sprint", "SPRINT")
        addSession("Qualifying", "Qualifying", "QUALY")

        val raceDate = r["date"]?.jsonPrimitive?.contentOrNull ?: ""
        val raceTime = r["time"]?.jsonPrimitive?.contentOrNull ?: "14:00:00Z"
        if (raceDate.isNotBlank()) {
            val dow = runCatching {
                LocalDate.parse(raceDate).dayOfWeek.name.uppercase()
            }.getOrDefault("SUNDAY")
            sessions.add(SessionTime("Grand Prix", "RACE", dow, "${raceDate}T${raceTime}"))
        }

        val dateRange = buildDateRange(sessions, raceDate)
        return RaceEvent(
            round = round,
            raceName = raceName.replace("Grand Prix", "GP").trim(),
            officialName = "FORMULA 1 ${raceName.uppercase(Locale.US)}",
            circuitName = circuitName,
            locality = locality,
            country = country,
            flagEmoji = F1Catalog.flagForCountry(country),
            lat = lat,
            lon = lon,
            dateRangeText = dateRange,
            sessions = sessions
        )
    }

    private fun buildDateRange(sessions: List<SessionTime>, raceDate: String): String {
        val dates = sessions.mapNotNull {
            runCatching { LocalDate.parse(it.isoUtc.substring(0, 10)) }.getOrNull()
        }.sorted()
        if (dates.isEmpty()) return raceDate
        val first = dates.first()
        val last = dates.last()
        val month = last.month.name.take(3)
        return "${first.dayOfMonth}-${last.dayOfMonth} $month"
    }

    private fun enrichWeather(event: RaceEvent): RaceEvent {
        if (event.lat == 0.0 && event.lon == 0.0) return event
        val raceIso = event.sessions.lastOrNull()?.isoUtc ?: return event
        val daysUntilRace = runCatching {
            java.time.Duration.between(Instant.now(), Instant.parse(raceIso)).toDays()
        }.getOrDefault(99L)
        // Weather forecasts are only reliable ~2-3 days before the race
        if (daysUntilRace > 3 || daysUntilRace < -1) return event

        val url = "https://api.open-meteo.com/v1/forecast?latitude=${event.lat}&longitude=${event.lon}&hourly=temperature_2m,weather_code&timezone=UTC"
        val weatherJson = fetchJson(url) ?: return event
        val hourly = weatherJson["hourly"]?.jsonObject ?: return event
        val times = hourly["time"]?.jsonArray ?: return event
        val temps = hourly["temperature_2m"]?.jsonArray ?: return event
        val codes = hourly["weather_code"]?.jsonArray

        fun tempForSession(shortName: String): Double? {
            val session = event.sessions.firstOrNull { it.shortName == shortName } ?: return null
            val targetHour = session.isoUtc.take(13)
            for (i in 0 until minOf(times.size, temps.size)) {
                val t = times[i].jsonPrimitive.contentOrNull ?: continue
                if (t.startsWith(targetHour)) return temps[i].jsonPrimitive.doubleOrNull
            }
            return null
        }

        fun codeForSession(shortName: String): Int? {
            if (codes == null) return null
            val session = event.sessions.firstOrNull { it.shortName == shortName } ?: return null
            val targetHour = session.isoUtc.take(13)
            for (i in 0 until minOf(times.size, codes.size)) {
                val t = times[i].jsonPrimitive.contentOrNull ?: continue
                if (t.startsWith(targetHour)) return codes[i].jsonPrimitive.intOrNull
            }
            return null
        }

        return event.copy(
            qualyTempC = tempForSession("QUALY") ?: event.qualyTempC,
            raceTempC = tempForSession("RACE") ?: event.raceTempC,
            qualyWeatherCode = codeForSession("QUALY") ?: event.qualyWeatherCode,
            raceWeatherCode = codeForSession("RACE") ?: event.raceWeatherCode
        )
    }

    private fun parseLastRace(root: JsonObject): LastSessionResult? {
        val races = root["MRData"]?.jsonObject
            ?.get("RaceTable")?.jsonObject
            ?.get("Races")?.jsonArray
            ?: return null
        if (races.isEmpty()) return null
        val race = races[0].jsonObject
        val round = race["round"]?.jsonPrimitive?.intOrNull ?: 1
        val raceName = race["raceName"]?.jsonPrimitive?.contentOrNull ?: "Grand Prix"
        val circuit = race["Circuit"]?.jsonObject
        val location = circuit?.get("Location")?.jsonObject
        val country = location?.get("country")?.jsonPrimitive?.contentOrNull ?: ""
        val resultsArr = race["Results"]?.jsonArray ?: JsonArray(emptyList())
        val entries = resultsArr.take(10).mapIndexedNotNull { idx, elem ->
            val obj = elem.jsonObject
            val drv = obj["Driver"]?.jsonObject ?: return@mapIndexedNotNull null
            val cons = obj["Constructor"]?.jsonObject
            val consId = cons?.get("constructorId")?.jsonPrimitive?.contentOrNull ?: "f1"
            val consName = F1Catalog.shortTeamName(cons?.get("name")?.jsonPrimitive?.contentOrNull ?: "").uppercase(Locale.US)
            val nat = drv["nationality"]?.jsonPrimitive?.contentOrNull ?: ""
            val pts = obj["points"]?.jsonPrimitive?.contentOrNull ?: "0"
            val timeStr = obj["Time"]?.jsonObject?.get("time")?.jsonPrimitive?.contentOrNull
                ?: obj["status"]?.jsonPrimitive?.contentOrNull ?: ""
            RaceResultEntry(
                position = obj["position"]?.jsonPrimitive?.intOrNull ?: (idx + 1),
                driverCode = drv["code"]?.jsonPrimitive?.contentOrNull ?: "DRV",
                givenName = drv["givenName"]?.jsonPrimitive?.contentOrNull ?: "",
                familyName = drv["familyName"]?.jsonPrimitive?.contentOrNull ?: "",
                flagEmoji = F1Catalog.flagForNationality(nat),
                constructorName = consName,
                teamColorHex = F1Catalog.teamColor(consId),
                points = "$pts PTS",
                timeOrStatus = timeStr
            )
        }
        return LastSessionResult(
            round = round,
            raceName = raceName.replace("Grand Prix", "").trim(),
            officialName = "FORMULA 1 ${raceName.uppercase(Locale.US)}",
            countryFlag = F1Catalog.flagForCountry(country),
            sessionLabel = "LAST RACE RESULTS",
            results = entries
        )
    }
}
