package com.widgetify.app.data

object F1Catalog {

    fun teamColor(constructorId: String): Long = when (constructorId.lowercase()) {
        "mclaren" -> 0xFFFF8000
        "ferrari" -> 0xFFE8002D
        "red_bull", "red bull" -> 0xFF3671C6
        "mercedes" -> 0xFF27F4D2
        "aston_martin", "aston martin" -> 0xFF229971
        "alpine" -> 0xFFFF87BC
        "williams" -> 0xFF64C4FF
        "rb", "racing_bulls", "alphatauri" -> 0xFF6692FF
        "sauber", "kick_sauber", "audi" -> 0xFF52E252
        "haas" -> 0xFFB6BABD
        "cadillac" -> 0xFFCCCCCC
        else -> 0xFFE10600
    }

    fun shortTeamName(name: String): String = when {
        name.contains("Red Bull", ignoreCase = true) -> "Red Bull"
        name.contains("Ferrari", ignoreCase = true) -> "Ferrari"
        name.contains("McLaren", ignoreCase = true) -> "McLaren"
        name.contains("Mercedes", ignoreCase = true) -> "Mercedes"
        name.contains("Aston", ignoreCase = true) -> "Aston Martin"
        name.contains("Alpine", ignoreCase = true) -> "Alpine"
        name.contains("Williams", ignoreCase = true) -> "Williams"
        name.contains("Haas", ignoreCase = true) -> "Haas"
        name.contains("Sauber", ignoreCase = true) -> "Sauber"
        name.contains("Audi", ignoreCase = true) -> "Audi"
        name.contains("RB", ignoreCase = true) || name.contains("Racing Bulls", ignoreCase = true) -> "Racing Bulls"
        name.contains("Cadillac", ignoreCase = true) -> "Cadillac"
        else -> name
    }

    fun flagForNationality(nationality: String): String = when (nationality.lowercase()) {
        "british" -> "\uD83C\uDDEC\uD83C\uDDE7"
        "dutch" -> "\uD83C\uDDF3\uD83C\uDDF1"
        "monegasque" -> "\uD83C\uDDF2\uD83C\uDDE8"
        "spanish" -> "\uD83C\uDDEA\uD83C\uDDF8"
        "australian" -> "\uD83C\uDDE6\uD83C\uDDFA"
        "italian" -> "\uD83C\uDDEE\uD83C\uDDF9"
        "french" -> "\uD83C\uDDEB\uD83C\uDDF7"
        "german" -> "\uD83C\uDDE9\uD83C\uDDEA"
        "canadian" -> "\uD83C\uDDE8\uD83C\uDDE6"
        "japanese" -> "\uD83C\uDDEF\uD83C\uDDF5"
        "thai" -> "\uD83C\uDDF9\uD83C\uDDED"
        "new zealander" -> "\uD83C\uDDF3\uD83C\uDDFF"
        "brazilian" -> "\uD83C\uDDE7\uD83C\uDDF7"
        "argentine" -> "\uD83C\uDDE6\uD83C\uDDF7"
        "mexican" -> "\uD83C\uDDF2\uD83C\uDDFD"
        "finnish" -> "\uD83C\uDDEB\uD83C\uDDEE"
        "danish" -> "\uD83C\uDDE9\uD83C\uDDF0"
        "chinese" -> "\uD83C\uDDE8\uD83C\uDDF3"
        "american" -> "\uD83C\uDDFA\uD83C\uDDF8"
        else -> "\uD83C\uDFC1"
    }

    fun flagForCountry(country: String): String = when (country.lowercase()) {
        "australia" -> "\uD83C\uDDE6\uD83C\uDDFA"
        "china" -> "\uD83C\uDDE8\uD83C\uDDF3"
        "japan" -> "\uD83C\uDDEF\uD83C\uDDF5"
        "bahrain" -> "\uD83C\uDDE7\uD83C\uDDED"
        "saudi arabia" -> "\uD83C\uDDF8\uD83C\uDDE6"
        "usa", "united states" -> "\uD83C\uDDFA\uD83C\uDDF8"
        "italy" -> "\uD83C\uDDEE\uD83C\uDDF9"
        "monaco" -> "\uD83C\uDDF2\uD83C\uDDE8"
        "spain" -> "\uD83C\uDDEA\uD83C\uDDF8"
        "canada" -> "\uD83C\uDDE8\uD83C\uDDE6"
        "austria" -> "\uD83C\uDDE6\uD83C\uDDF9"
        "uk", "united kingdom", "great britain" -> "\uD83C\uDDEC\uD83C\uDDE7"
        "belgium" -> "\uD83C\uDDE7\uD83C\uDDEA"
        "hungary" -> "\uD83C\uDDED\uD83C\uDDFA"
        "netherlands" -> "\uD83C\uDDF3\uD83C\uDDF1"
        "azerbaijan" -> "\uD83C\uDDE6\uD83C\uDDFF"
        "singapore" -> "\uD83C\uDDF8\uD83C\uDDEC"
        "mexico" -> "\uD83C\uDDF2\uD83C\uDDFD"
        "brazil" -> "\uD83C\uDDE7\uD83C\uDDF7"
        "qatar" -> "\uD83C\uDDF6\uD83C\uDDE6"
        "uae", "united arab emirates" -> "\uD83C\uDDE6\uD83C\uDDEA"
        "portugal" -> "\uD83C\uDDF5\uD83C\uDDF9"
        "turkey" -> "\uD83C\uDDF9\uD83C\uDDF7"
        else -> "\uD83C\uDFC1"
    }

    fun fallbackSnapshot(): F1Snapshot {
        val drivers = listOf(
            DriverInfo("norris", "NOR", "4", "Lando", "Norris", "British", "\uD83C\uDDEC\uD83C\uDDE7", "mclaren", "McLaren", 0xFFFF8000, 1, "62", 2),
            DriverInfo("piastri", "PIA", "81", "Oscar", "Piastri", "Australian", "\uD83C\uDDE6\uD83C\uDDFA", "mclaren", "McLaren", 0xFFFF8000, 2, "54", 1),
            DriverInfo("verstappen", "VER", "1", "Max", "Verstappen", "Dutch", "\uD83C\uDDF3\uD83C\uDDF1", "red_bull", "Red Bull", 0xFF3671C6, 3, "48", 1),
            DriverInfo("leclerc", "LEC", "16", "Charles", "Leclerc", "Monegasque", "\uD83C\uDDF2\uD83C\uDDE8", "ferrari", "Ferrari", 0xFFE8002D, 4, "42", 0),
            DriverInfo("hamilton", "HAM", "44", "Lewis", "Hamilton", "British", "\uD83C\uDDEC\uD83C\uDDE7", "ferrari", "Ferrari", 0xFFE8002D, 5, "38", 0),
            DriverInfo("russell", "RUS", "63", "George", "Russell", "British", "\uD83C\uDDEC\uD83C\uDDE7", "mercedes", "Mercedes", 0xFF27F4D2, 6, "35", 0),
            DriverInfo("antonelli", "ANT", "12", "Kimi", "Antonelli", "Italian", "\uD83C\uDDEE\uD83C\uDDF9", "mercedes", "Mercedes", 0xFF27F4D2, 7, "22", 0),
            DriverInfo("sainz", "SAI", "55", "Carlos", "Sainz", "Spanish", "\uD83C\uDDEA\uD83C\uDDF8", "williams", "Williams", 0xFF64C4FF, 8, "18", 0),
            DriverInfo("albon", "ALB", "23", "Alexander", "Albon", "Thai", "\uD83C\uDDF9\uD83C\uDDED", "williams", "Williams", 0xFF64C4FF, 9, "14", 0),
            DriverInfo("alonso", "ALO", "14", "Fernando", "Alonso", "Spanish", "\uD83C\uDDEA\uD83C\uDDF8", "aston_martin", "Aston Martin", 0xFF229971, 10, "10", 0)
        )
        val teams = listOf(
            TeamInfo("mclaren", "McLaren", "McLaren", 0xFFFF8000, 1, "116", 3, listOf(DriverTag("4", "NOR"), DriverTag("81", "PIA"))),
            TeamInfo("ferrari", "Ferrari", "Ferrari", 0xFFE8002D, 2, "80", 0, listOf(DriverTag("44", "HAM"), DriverTag("16", "LEC"))),
            TeamInfo("mercedes", "Mercedes", "Mercedes", 0xFF27F4D2, 3, "57", 0, listOf(DriverTag("63", "RUS"), DriverTag("12", "ANT"))),
            TeamInfo("red_bull", "Red Bull", "Red Bull", 0xFF3671C6, 4, "54", 1, listOf(DriverTag("1", "VER"), DriverTag("22", "TSU"))),
            TeamInfo("williams", "Williams", "Williams", 0xFF64C4FF, 5, "32", 0, listOf(DriverTag("55", "SAI"), DriverTag("23", "ALB"))),
            TeamInfo("aston_martin", "Aston Martin", "Aston Martin", 0xFF229971, 6, "14", 0, listOf(DriverTag("14", "ALO"), DriverTag("18", "STR")))
        )
        val nextRace = RaceEvent(
            round = 1,
            raceName = "Australian GP",
            officialName = "FORMULA 1 AUSTRALIAN GRAND PRIX",
            circuitName = "Albert Park",
            locality = "Melbourne",
            country = "Australia",
            flagEmoji = "\uD83C\uDDE6\uD83C\uDDFA",
            dateRangeText = "14-16 MAR",
            sessions = listOf(
                SessionTime("Free Practice 1", "FP1", "FRIDAY", "2027-03-12T01:30:00Z"),
                SessionTime("Free Practice 2", "FP2", "FRIDAY", "2027-03-12T05:00:00Z"),
                SessionTime("Free Practice 3", "FP3", "SATURDAY", "2027-03-13T01:30:00Z"),
                SessionTime("Qualifying", "QUALY", "SATURDAY", "2027-03-13T05:00:00Z"),
                SessionTime("Grand Prix", "RACE", "SUNDAY", "2027-03-14T04:00:00Z")
            ),
            qualyTempC = 23.0,
            raceTempC = 25.0
        )
        val lastRace = LastSessionResult(
            round = 24,
            raceName = "Abu Dhabi",
            officialName = "FORMULA 1 ETIHAD AIRWAYS ABU DHABI GRAND PRIX",
            countryFlag = "\uD83C\uDDE6\uD83C\uDDEA",
            sessionLabel = "LAST RACE RESULTS",
            results = listOf(
                RaceResultEntry(1, "NOR", "Lando", "Norris", "\uD83C\uDDEC\uD83C\uDDE7", "MCLAREN", 0xFFFF8000, "25 PTS", "1:26:33.291"),
                RaceResultEntry(2, "SAI", "Carlos", "Sainz", "\uD83C\uDDEA\uD83C\uDDF8", "FERRARI", 0xFFE8002D, "18 PTS", "+5.832s"),
                RaceResultEntry(3, "LEC", "Charles", "Leclerc", "\uD83C\uDDF2\uD83C\uDDE8", "FERRARI", 0xFFE8002D, "15 PTS", "+31.928s"),
                RaceResultEntry(4, "HAM", "Lewis", "Hamilton", "\uD83C\uDDEC\uD83C\uDDE7", "MERCEDES", 0xFF27F4D2, "12 PTS", "+36.483s"),
                RaceResultEntry(5, "RUS", "George", "Russell", "\uD83C\uDDEC\uD83C\uDDE7", "MERCEDES", 0xFF27F4D2, "10 PTS", "+37.538s")
            )
        )
        return F1Snapshot(
            seasonYear = 2026,
            drivers = drivers,
            teams = teams,
            nextRace = nextRace,
            lastRace = lastRace,
            updatedAtMillis = 0L
        )
    }
}
