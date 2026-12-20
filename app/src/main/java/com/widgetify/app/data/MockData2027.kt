package com.widgetify.app.data

import java.time.LocalDate
import java.util.Locale
import kotlin.random.Random

object MockData2027 {

    private fun standardWeekend(dateStr: String, fp1Utc: String, fp2Utc: String, fp3Utc: String, qUtc: String, rUtc: String): List<SessionTime> {
        val raceDate = LocalDate.parse(dateStr)
        val sat = raceDate.minusDays(1)
        val fri = raceDate.minusDays(2)
        return listOf(
            SessionTime("Free Practice 1", "FP1", fri.dayOfWeek.name, "${fri}T$fp1Utc"),
            SessionTime("Free Practice 2", "FP2", fri.dayOfWeek.name, "${fri}T$fp2Utc"),
            SessionTime("Free Practice 3", "FP3", sat.dayOfWeek.name, "${sat}T$fp3Utc"),
            SessionTime("Qualifying", "QUALY", sat.dayOfWeek.name, "${sat}T$qUtc"),
            SessionTime("Grand Prix", "RACE", raceDate.dayOfWeek.name, "${raceDate}T$rUtc")
        )
    }

    private fun sprintWeekend(dateStr: String, fp1Utc: String, sqUtc: String, spUtc: String, qUtc: String, rUtc: String): List<SessionTime> {
        val raceDate = LocalDate.parse(dateStr)
        val sat = raceDate.minusDays(1)
        val fri = raceDate.minusDays(2)
        return listOf(
            SessionTime("Free Practice 1", "FP1", fri.dayOfWeek.name, "${fri}T$fp1Utc"),
            SessionTime("Sprint Qualifying", "SQ", fri.dayOfWeek.name, "${fri}T$sqUtc"),
            SessionTime("Sprint", "SPRINT", sat.dayOfWeek.name, "${sat}T$spUtc"),
            SessionTime("Qualifying", "QUALY", sat.dayOfWeek.name, "${sat}T$qUtc"),
            SessionTime("Grand Prix", "RACE", raceDate.dayOfWeek.name, "${raceDate}T$rUtc")
        )
    }

    private fun dateRange(raceDateStr: String): String {
        val raceDate = LocalDate.parse(raceDateStr)
        val fri = raceDate.minusDays(2)
        val mon = raceDate.month.name.take(3)
        return "${fri.dayOfMonth}-${raceDate.dayOfMonth} $mon"
    }

    private fun event(
        round: Int,
        shortName: String,
        officialName: String,
        circuit: String,
        locality: String,
        country: String,
        raceDate: String,
        isSprint: Boolean,
        qualyTempC: Double,
        raceTempC: Double,
        qualyWeatherCode: Int = 0,
        raceWeatherCode: Int = 2,
        fp1Utc: String = "10:30:00Z",
        s2Utc: String = "14:00:00Z",
        s3Utc: String = "10:30:00Z",
        qUtc: String = "14:00:00Z",
        rUtc: String = "13:00:00Z"
    ): RaceEvent = RaceEvent(
        round = round,
        raceName = shortName,
        officialName = officialName.uppercase(Locale.US),
        circuitName = circuit,
        locality = locality,
        country = country,
        flagEmoji = F1Catalog.flagForCountry(country),
        dateRangeText = dateRange(raceDate),
        sessions = if (isSprint) sprintWeekend(raceDate, fp1Utc, s2Utc, s3Utc, qUtc, rUtc)
        else standardWeekend(raceDate, fp1Utc, s2Utc, s3Utc, qUtc, rUtc),
        qualyTempC = qualyTempC,
        raceTempC = raceTempC,
        qualyWeatherCode = qualyWeatherCode,
        raceWeatherCode = raceWeatherCode
    )

    val preSeasonTesting2027: RaceEvent = RaceEvent(
        round = 0,
        raceName = "Testing",
        officialName = "FORMULA 1 ARAMCO PRE-SEASON TESTING 2027",
        circuitName = "Bahrain International Circuit",
        locality = "Sakhir",
        country = "Bahrain",
        flagEmoji = F1Catalog.flagForCountry("Bahrain"),
        lat = 26.0325,
        lon = 50.5106,
        dateRangeText = "24-27 FEB",
        sessions = listOf(
            SessionTime("Day 1", "D1", "WEDNESDAY", "2027-02-24T07:00:00Z"),
            SessionTime("Day 2", "D2", "THURSDAY", "2027-02-25T07:00:00Z"),
            SessionTime("Day 3", "D3", "FRIDAY", "2027-02-26T07:00:00Z"),
            SessionTime("Day 4", "D4", "SATURDAY", "2027-02-27T07:00:00Z")
        )
    )

    val calendar2027: List<RaceEvent> = listOf(
        event(1, "Bahrain", "FORMULA 1 GULF AIR BAHRAIN GRAND PRIX 2027", "Bahrain International Circuit", "Sakhir", "Bahrain", "2027-03-14", true, 26.0, 24.0, 0, 1, "11:30:00Z", "15:00:00Z", "12:00:00Z", "16:00:00Z", "15:00:00Z"),
        event(2, "Saudi Arabia", "FORMULA 1 STC SAUDI ARABIAN GRAND PRIX 2027", "Jeddah Corniche Circuit", "Jeddah", "Saudi Arabia", "2027-03-21", false, 29.0, 27.0, 0, 0, "13:30:00Z", "17:00:00Z", "13:30:00Z", "17:00:00Z", "17:00:00Z"),
        event(3, "Australia", "FORMULA 1 ROLEX AUSTRALIAN GRAND PRIX 2027", "Albert Park", "Melbourne", "Australia", "2027-04-04", true, 22.0, 23.0, 1, 2, "01:30:00Z", "05:00:00Z", "02:00:00Z", "05:00:00Z", "04:00:00Z"),
        event(4, "Japan", "FORMULA 1 JAPANESE GRAND PRIX 2027", "Suzuka Circuit", "Suzuka", "Japan", "2027-04-11", true, 17.0, 19.0, 61, 2, "02:30:00Z", "06:00:00Z", "02:30:00Z", "06:00:00Z", "05:00:00Z"),
        event(5, "China", "FORMULA 1 CHINESE GRAND PRIX 2027", "Shanghai International Circuit", "Shanghai", "China", "2027-04-18", false, 18.0, 20.0, 2, 2, "03:30:00Z", "07:00:00Z", "03:30:00Z", "07:00:00Z", "07:00:00Z"),
        event(6, "Miami", "FORMULA 1 CRYPTO.COM MIAMI GRAND PRIX 2027", "Miami International Autodrome", "Miami", "USA", "2027-05-02", false, 29.0, 30.0, 0, 0, "16:30:00Z", "20:00:00Z", "16:30:00Z", "20:00:00Z", "20:00:00Z"),
        event(7, "Canada", "FORMULA 1 CANADIAN GRAND PRIX 2027", "Circuit Gilles Villeneuve", "Montreal", "Canada", "2027-05-23", true, 21.0, 22.0, 2, 61, "17:30:00Z", "21:00:00Z", "16:00:00Z", "20:00:00Z", "18:00:00Z"),
        event(8, "Monaco", "FORMULA 1 GRAND PRIX DE MONACO 2027", "Circuit de Monaco", "Monte Carlo", "Monaco", "2027-06-06", true, 21.0, 22.0, 0, 2, "11:30:00Z", "15:00:00Z", "10:30:00Z", "14:00:00Z", "13:00:00Z"),
        event(9, "Portugal", "FORMULA 1 PORTUGUESE GRAND PRIX 2027", "Algarve International Circuit", "Portimao", "Portugal", "2027-06-20", false, 25.0, 26.0, 0, 0, "10:30:00Z", "14:00:00Z", "10:30:00Z", "14:00:00Z", "13:00:00Z"),
        event(10, "Britain", "FORMULA 1 BRITISH GRAND PRIX 2027", "Silverstone Circuit", "Silverstone", "UK", "2027-07-04", true, 19.0, 20.0, 2, 61, "11:30:00Z", "15:00:00Z", "11:00:00Z", "15:00:00Z", "14:00:00Z"),
        event(11, "Austria", "FORMULA 1 AUSTRIAN GRAND PRIX 2027", "Red Bull Ring", "Spielberg", "Austria", "2027-07-11", false, 23.0, 24.0, 0, 2, "11:30:00Z", "15:00:00Z", "10:30:00Z", "14:00:00Z", "13:00:00Z"),
        event(12, "Belgium", "FORMULA 1 BELGIAN GRAND PRIX 2027", "Circuit de Spa-Francorchamps", "Spa", "Belgium", "2027-07-25", false, 20.0, 21.0, 61, 61, "11:30:00Z", "15:00:00Z", "10:30:00Z", "14:00:00Z", "13:00:00Z"),
        event(13, "Hungary", "FORMULA 1 HUNGARIAN GRAND PRIX 2027", "Hungaroring", "Budapest", "Hungary", "2027-08-01", false, 29.0, 31.0, 0, 0, "11:30:00Z", "15:00:00Z", "10:30:00Z", "14:00:00Z", "13:00:00Z"),
        event(14, "Italy", "FORMULA 1 GRAN PREMIO D'ITALIA 2027", "Autodromo Nazionale Monza", "Monza", "Italy", "2027-09-05", true, 26.0, 27.0, 0, 0, "11:30:00Z", "15:00:00Z", "10:30:00Z", "14:00:00Z", "13:00:00Z"),
        event(15, "Spain", "FORMULA 1 SPANISH GRAND PRIX 2027", "Madring", "Madrid", "Spain", "2027-09-12", false, 27.0, 28.0, 0, 0, "11:30:00Z", "15:00:00Z", "10:30:00Z", "14:00:00Z", "13:00:00Z"),
        event(16, "Azerbaijan", "FORMULA 1 AZERBAIJAN GRAND PRIX 2027", "Baku City Circuit", "Baku", "Azerbaijan", "2027-09-26", false, 23.0, 22.0, 2, 0, "09:30:00Z", "13:00:00Z", "08:30:00Z", "12:00:00Z", "11:00:00Z"),
        event(17, "Turkey", "FORMULA 1 TURKISH GRAND PRIX 2027", "Intercity Istanbul Park", "Istanbul", "Turkey", "2027-10-03", false, 20.0, 21.0, 2, 2, "09:30:00Z", "13:00:00Z", "08:30:00Z", "12:00:00Z", "11:00:00Z"),
        event(18, "Singapore", "FORMULA 1 SINGAPORE AIRLINES SINGAPORE GRAND PRIX 2027", "Marina Bay Street Circuit", "Singapore", "Singapore", "2027-10-10", false, 30.0, 29.0, 61, 2, "09:30:00Z", "13:00:00Z", "09:30:00Z", "13:00:00Z", "12:00:00Z"),
        event(19, "United States", "FORMULA 1 UNITED STATES GRAND PRIX 2027", "Circuit of the Americas", "Austin", "USA", "2027-10-24", false, 26.0, 27.0, 0, 0, "17:30:00Z", "21:00:00Z", "17:30:00Z", "21:00:00Z", "19:00:00Z"),
        event(20, "Mexico City", "FORMULA 1 GRAN PREMIO DE LA CIUDAD DE MÉXICO 2027", "Autodromo Hermanos Rodriguez", "Mexico City", "Mexico", "2027-10-31", false, 22.0, 23.0, 0, 2, "18:30:00Z", "22:00:00Z", "17:30:00Z", "21:00:00Z", "20:00:00Z"),
        event(21, "São Paulo", "FORMULA 1 SÃO PAULO GRAND PRIX 2027", "Interlagos", "Sao Paulo", "Brazil", "2027-11-07", true, 24.0, 25.0, 61, 61, "14:30:00Z", "18:30:00Z", "14:00:00Z", "18:00:00Z", "17:00:00Z"),
        event(22, "Las Vegas", "FORMULA 1 HEINEKEN SILVER LAS VEGAS GRAND PRIX 2027", "Las Vegas Strip Circuit", "Las Vegas", "USA", "2027-11-20", false, 14.0, 12.0, 0, 0, "02:30:00Z", "06:00:00Z", "02:30:00Z", "06:00:00Z", "06:00:00Z"),
        event(23, "Qatar", "FORMULA 1 QATAR AIRWAYS QATAR GRAND PRIX 2027", "Lusail International Circuit", "Lusail", "Qatar", "2027-12-05", true, 25.0, 24.0, 0, 0, "13:30:00Z", "17:30:00Z", "14:00:00Z", "18:00:00Z", "16:00:00Z"),
        event(24, "Abu Dhabi", "FORMULA 1 ETIHAD AIRWAYS ABU DHABI GRAND PRIX 2027", "Yas Marina Circuit", "Abu Dhabi", "UAE", "2027-12-12", true, 26.0, 24.0, 0, 0, "09:30:00Z", "13:30:00Z", "10:00:00Z", "14:00:00Z", "13:00:00Z")
    )

    val officialCalendarWithTesting: List<RaceEvent>
        get() = listOf(preSeasonTesting2027) + calendar2027

    val mockDrivers2027: List<DriverInfo> = listOf(
        DriverInfo("antonelli", "ANT", "1", "Kimi", "Antonelli", "Italian", "\uD83C\uDDEE\uD83C\uDDF9", "mercedes", "Mercedes", 0xFF00D7B6, 1, "442", 7),
        DriverInfo("max_verstappen", "VER", "3", "Max", "Verstappen", "Dutch", "\uD83C\uDDF3\uD83C\uDDF1", "red_bull", "Red Bull", 0xFF4781D7, 2, "341", 5),
        DriverInfo("russell", "RUS", "63", "George", "Russell", "British", "\uD83C\uDDEC\uD83C\uDDE7", "mercedes", "Mercedes", 0xFF00D7B6, 3, "294", 3),
        DriverInfo("norris", "NOR", "4", "Lando", "Norris", "British", "\uD83C\uDDEC\uD83C\uDDE7", "mclaren", "McLaren", 0xFFF47600, 4, "284", 3),
        DriverInfo("hamilton", "HAM", "44", "Lewis", "Hamilton", "British", "\uD83C\uDDEC\uD83C\uDDE7", "ferrari", "Ferrari", 0xFFED1131, 5, "283", 2),
        DriverInfo("leclerc", "LEC", "16", "Charles", "Leclerc", "Monegasque", "\uD83C\uDDF2\uD83C\uDDE8", "ferrari", "Ferrari", 0xFFED1131, 6, "262", 2),
        DriverInfo("piastri", "PIA", "81", "Oscar", "Piastri", "Australian", "\uD83C\uDDE6\uD83C\uDDFA", "mclaren", "McLaren", 0xFFF47600, 7, "200", 1),
        DriverInfo("hadjar", "HAD", "6", "Isack", "Hadjar", "French", "\uD83C\uDDEB\uD83C\uDDF7", "red_bull", "Red Bull", 0xFF4781D7, 8, "130", 1),
        DriverInfo("sainz", "SAI", "55", "Carlos", "Sainz", "Spanish", "\uD83C\uDDEA\uD83C\uDDF8", "williams", "Williams", 0xFF1868DB, 9, "118", 0),
        DriverInfo("albon", "ALB", "23", "Alexander", "Albon", "Thai", "\uD83C\uDDF9\uD83C\uDDED", "williams", "Williams", 0xFF1868DB, 10, "96", 0),
        DriverInfo("alonso", "ALO", "14", "Fernando", "Alonso", "Spanish", "\uD83C\uDDEA\uD83C\uDDF8", "aston_martin", "Aston Martin", 0xFF229971, 11, "82", 0),
        DriverInfo("gasly", "GAS", "10", "Pierre", "Gasly", "French", "\uD83C\uDDEB\uD83C\uDDF7", "alpine", "Alpine", 0xFF00A1E8, 12, "68", 0),
        DriverInfo("hulkenberg", "HUL", "27", "Nico", "Hulkenberg", "German", "\uD83C\uDDE9\uD83C\uDDEA", "audi", "Audi", 0xFFF50537, 13, "54", 0),
        DriverInfo("bearman", "BEA", "87", "Oliver", "Bearman", "British", "\uD83C\uDDEC\uD83C\uDDE7", "haas", "Haas", 0xFF9C9FA2, 14, "47", 0),
        DriverInfo("lawson", "LAW", "30", "Liam", "Lawson", "New Zealander", "\uD83C\uDDF3\uD83C\uDDFF", "racing_bulls", "Racing Bulls", 0xFF6C98FF, 15, "41", 0),
        DriverInfo("camara", "CAM", "51", "Rafael", "Camara", "Brazilian", "\uD83C\uDDE7\uD83C\uDDF7", "haas", "Haas", 0xFF9C9FA2, 16, "36", 0),
        DriverInfo("bortoleto", "BOR", "5", "Gabriel", "Bortoleto", "Brazilian", "\uD83C\uDDE7\uD83C\uDDF7", "audi", "Audi", 0xFFF50537, 17, "29", 0),
        DriverInfo("stroll", "STR", "18", "Lance", "Stroll", "Canadian", "\uD83C\uDDE8\uD83C\uDDE6", "aston_martin", "Aston Martin", 0xFF229971, 18, "24", 0),
        DriverInfo("lindblad", "LIN", "41", "Arvid", "Lindblad", "British", "\uD83C\uDDEC\uD83C\uDDE7", "racing_bulls", "Racing Bulls", 0xFF6C98FF, 19, "18", 0),
        DriverInfo("colapinto", "COL", "43", "Franco", "Colapinto", "Argentine", "\uD83C\uDDE6\uD83C\uDDF7", "alpine", "Alpine", 0xFF00A1E8, 20, "14", 0),
        DriverInfo("bottas", "BOT", "77", "Valtteri", "Bottas", "Finnish", "\uD83C\uDDEB\uD83C\uDDEE", "cadillac", "Cadillac", 0xFF909090, 21, "9", 0),
        DriverInfo("perez", "PER", "11", "Sergio", "Perez", "Mexican", "\uD83C\uDDF2\uD83C\uDDFD", "cadillac", "Cadillac", 0xFF909090, 22, "6", 0)
    )

    val mockTeams2027: List<TeamInfo> = listOf(
        TeamInfo("mercedes", "Mercedes-AMG", "Mercedes", 0xFF00D7B6, 1, "736", 10, listOf(DriverTag("1", "ANT"), DriverTag("63", "RUS"))),
        TeamInfo("ferrari", "Scuderia Ferrari", "Ferrari", 0xFFED1131, 2, "545", 4, listOf(DriverTag("44", "HAM"), DriverTag("16", "LEC"))),
        TeamInfo("mclaren", "McLaren F1 Team", "McLaren", 0xFFF47600, 3, "484", 4, listOf(DriverTag("4", "NOR"), DriverTag("81", "PIA"))),
        TeamInfo("red_bull", "Oracle Red Bull Racing", "Red Bull", 0xFF4781D7, 4, "471", 6, listOf(DriverTag("3", "VER"), DriverTag("6", "HAD"))),
        TeamInfo("williams", "Williams Racing", "Williams", 0xFF1868DB, 5, "214", 0, listOf(DriverTag("55", "SAI"), DriverTag("23", "ALB"))),
        TeamInfo("aston_martin", "Aston Martin", "Aston Martin", 0xFF229971, 6, "106", 0, listOf(DriverTag("14", "ALO"), DriverTag("18", "STR"))),
        TeamInfo("haas", "Haas F1 Team", "Haas", 0xFF9C9FA2, 7, "83", 0, listOf(DriverTag("87", "BEA"), DriverTag("51", "CAM"))),
        TeamInfo("audi", "Audi F1 Team", "Audi", 0xFFF50537, 8, "83", 0, listOf(DriverTag("27", "HUL"), DriverTag("5", "BOR"))),
        TeamInfo("alpine", "Alpine F1 Team", "Alpine", 0xFF00A1E8, 9, "82", 0, listOf(DriverTag("10", "GAS"), DriverTag("43", "COL"))),
        TeamInfo("racing_bulls", "Racing Bulls", "Racing Bulls", 0xFF6C98FF, 10, "59", 0, listOf(DriverTag("30", "LAW"), DriverTag("41", "LIN"))),
        TeamInfo("cadillac", "Cadillac F1 Team", "Cadillac", 0xFF909090, 11, "15", 0, listOf(DriverTag("77", "BOT"), DriverTag("11", "PER")))
    )

    val mockLastRace2027 = LastSessionResult(
        round = 24,
        raceName = "Abu Dhabi",
        officialName = "FORMULA 1 ABU DHABI GRAND PRIX 2027",
        countryFlag = "\uD83C\uDDE6\uD83C\uDDEA",
        sessionLabel = "LAST RACE RESULTS",
        results = listOf(
            RaceResultEntry(1, "ANT", "Kimi", "Antonelli", "\uD83C\uDDEE\uD83C\uDDF9", "MERCEDES", 0xFF27F4D2, "25 PTS", "1:25:42.104"),
            RaceResultEntry(2, "VER", "Max", "Verstappen", "\uD83C\uDDF3\uD83C\uDDF1", "RED BULL", 0xFF3671C6, "18 PTS", "+2.418s"),
            RaceResultEntry(3, "HAM", "Lewis", "Hamilton", "\uD83C\uDDEC\uD83C\uDDE7", "FERRARI", 0xFFE8002D, "15 PTS", "+8.912s"),
            RaceResultEntry(4, "NOR", "Lando", "Norris", "\uD83C\uDDEC\uD83C\uDDE7", "MCLAREN", 0xFFFF8000, "12 PTS", "+14.305s"),
            RaceResultEntry(5, "LEC", "Charles", "Leclerc", "\uD83C\uDDF2\uD83C\uDDE8", "FERRARI", 0xFFE8002D, "10 PTS", "+19.671s")
        )
    )

    /** Returns a Monaco race-week simulation (2 days out) so countdown + weather icons can be tested live. */
    fun raceWeekTestEvent(): RaceEvent {
        val raceDate = LocalDate.now().plusDays(2)
        return event(
            round = 8,
            shortName = "Monaco",
            officialName = "FORMULA 1 GRAND PRIX DE MONACO 2027",
            circuit = "Circuit de Monaco",
            locality = "Monte Carlo",
            country = "Monaco",
            raceDate = raceDate.toString(),
            isSprint = false,
            qualyTempC = 21.0,
            raceTempC = 22.0,
            qualyWeatherCode = 0,
            raceWeatherCode = 2
        )
    }

    private val mockWeatherCodes = listOf(0, 1, 2, 61)

    private fun withRandomWeather(event: RaceEvent): RaceEvent {
        val baseQ = event.qualyTempC ?: 22.0
        val baseR = event.raceTempC ?: 22.0
        val qTemp = (baseQ + Random.nextInt(-6, 7)).coerceIn(10.0, 38.0)
        val rTemp = (baseR + Random.nextInt(-6, 7)).coerceIn(10.0, 38.0)
        return event.copy(
            qualyTempC = qTemp,
            raceTempC = rTemp,
            qualyWeatherCode = mockWeatherCodes.random(),
            raceWeatherCode = mockWeatherCodes.random()
        )
    }

    fun buildLastRaceForRound(roundNumber: Int): LastSessionResult {
        val race = calendar2027.firstOrNull { it.round == roundNumber } ?: calendar2027.last()
        val offset = (roundNumber - 1).coerceAtLeast(0)
        val pts = listOf("25 PTS", "18 PTS", "15 PTS", "12 PTS", "10 PTS")
        val gaps = listOf("1:25:42.104", "+2.418s", "+8.912s", "+14.305s", "+19.671s")
        val entries = (0 until 5).map { i ->
            val drv = mockDrivers2027[(offset + i) % mockDrivers2027.size]
            RaceResultEntry(
                position = i + 1,
                driverCode = drv.code,
                givenName = drv.givenName,
                familyName = drv.familyName,
                flagEmoji = drv.flagEmoji,
                constructorName = drv.constructorName.uppercase(Locale.US),
                teamColorHex = drv.teamColorHex,
                points = pts[i],
                timeOrStatus = gaps[i]
            )
        }
        return LastSessionResult(
            round = race.round,
            raceName = race.raceName,
            officialName = race.officialName,
            countryFlag = race.flagEmoji,
            sessionLabel = "LAST RACE RESULTS",
            results = entries
        )
    }

    fun buildSnapshot(roundNumber: Int = 1, randomizeWeather: Boolean = true, lastRaceRound: Int = 24): F1Snapshot {
        val baseRace = if (roundNumber == 0) raceWeekTestEvent()
        else calendar2027.firstOrNull { it.round == roundNumber } ?: calendar2027.first()
        val race = if (randomizeWeather) withRandomWeather(baseRace) else baseRace
        return F1Snapshot(
            seasonYear = 2027,
            drivers = mockDrivers2027,
            teams = mockTeams2027,
            nextRace = race,
            lastRace = buildLastRaceForRound(lastRaceRound),
            updatedAtMillis = System.currentTimeMillis(),
            isMock = true
        )
    }
}
