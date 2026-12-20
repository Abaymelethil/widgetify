package com.widgetify.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.cos

object MediaCache {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var cacheRoot: File? = null

    private val headshotMemCache = mutableMapOf<String, Bitmap>()
    private val carMemCache = mutableMapOf<String, Bitmap>()
    private val logoMemCache = mutableMapOf<String, Bitmap>()
    private val circuitMemCache = mutableMapOf<String, List<Pair<Float, Float>>>()

    fun init(context: Context) {
        if (cacheRoot == null) {
            cacheRoot = context.applicationContext.cacheDir
        }
    }

    private fun headshotsDir(): File? = cacheRoot?.let { File(it, "driver_headshots").apply { mkdirs() } }
    private fun carsDir(): File? = cacheRoot?.let { File(it, "team_cars").apply { mkdirs() } }
    private fun logosDir(): File? = cacheRoot?.let { File(it, "team_logos").apply { mkdirs() } }
    private fun circuitsDir(): File? = cacheRoot?.let { File(it, "circuits").apply { mkdirs() } }

    private fun carSlugFor(teamId: String): String? {
        val t = teamId.lowercase(Locale.US)
        return when {
            "mercedes" in t -> "mercedes"
            "ferrari" in t -> "ferrari"
            "mclaren" in t -> "mclaren"
            "red_bull" in t || "red bull" in t || "redbull" in t -> "redbullracing"
            "williams" in t -> "williams"
            "aston" in t -> "astonmartin"
            "haas" in t -> "haasf1team"
            "audi" in t || "sauber" in t -> "audi"
            "alpine" in t -> "alpine"
            "racing_bulls" in t || "racing bulls" in t || t == "rb" || "alphatauri" in t -> "racingbulls"
            "cadillac" in t -> "cadillac"
            else -> null
        }
    }

    fun loadTeamCar(teamId: String): Bitmap? {
        val slug = carSlugFor(teamId) ?: return null
        carMemCache[slug]?.let { return it }
        val file = carsDir()?.let { File(it, "$slug.webp") } ?: return null
        if (!file.exists() || file.length() == 0L) return null
        return runCatching {
            BitmapFactory.decodeFile(file.absolutePath)?.also { bmp ->
                carMemCache[slug] = bmp
            }
        }.getOrNull()
    }

    fun loadTeamLogo(teamId: String): Bitmap? {
        val slug = carSlugFor(teamId) ?: return null
        logoMemCache[slug]?.let { return it }
        val file = logosDir()?.let { File(it, "$slug.webp") } ?: return null
        if (!file.exists() || file.length() == 0L) return null
        return runCatching {
            BitmapFactory.decodeFile(file.absolutePath)?.also { bmp ->
                logoMemCache[slug] = bmp
            }
        }.getOrNull()
    }

    private fun circuitSlugFor(name: String): String? {
        val n = name.lowercase(Locale.US)
        return when {
            "abu dhabi" in n || "yas marina" in n -> "ae-2009"
            "bahrain" in n || "sakhir" in n || "testing" in n -> "bh-2002"
            "saudi" in n || "jeddah" in n -> "sa-2021"
            "australia" in n || "melbourne" in n || "albert park" in n -> "au-1953"
            "japan" in n || "suzuka" in n -> "jp-1962"
            "china" in n || "shanghai" in n -> "cn-2004"
            "miami" in n -> "us-2022"
            "canada" in n || "montreal" in n -> "ca-1978"
            "monaco" in n || "monte carlo" in n -> "mc-1929"
            "portugal" in n || "portim" in n -> "pt-2008"
            "britain" in n || "british" in n || "silverstone" in n -> "gb-1948"
            "austria" in n || "spielberg" in n || "red bull ring" in n -> "at-1969"
            "belgium" in n || "belgian" in n || "spa" in n -> "be-1925"
            "hungary" in n || "hungarian" in n || "budapest" in n -> "hu-1986"
            "italy" in n || "italian" in n || "monza" in n || "italia" in n -> "it-1922"
            "spain" in n || "spanish" in n || "barcelona" in n || "madrid" in n -> "es-1991"
            "azerbaijan" in n || "baku" in n -> "az-2016"
            "turkey" in n || "turkish" in n || "istanbul" in n -> "tr-2005"
            "singapore" in n || "marina bay" in n -> "sg-2008"
            "las vegas" in n -> "us-2023"
            "united states" in n || "austin" in n -> "us-2012"
            "mexico" in n -> "mx-1962"
            "são paulo" in n || "sao paulo" in n || "brazil" in n || "interlagos" in n -> "br-1940"
            "qatar" in n || "lusail" in n -> "qa-2004"
            "dutch" in n || "netherlands" in n || "zandvoort" in n -> "nl-1948"
            else -> null
        }
    }

    fun loadDriverHeadshot(driverCode: String): Bitmap? {
        val code = driverCode.uppercase(Locale.US)
        headshotMemCache[code]?.let { return it }
        val file = headshotsDir()?.let { File(it, "$code.png") } ?: return null
        if (!file.exists() || file.length() == 0L) return null
        return runCatching {
            BitmapFactory.decodeFile(file.absolutePath)?.also { bmp ->
                headshotMemCache[code] = bmp
            }
        }.getOrNull()
    }

    fun loadCircuitPoints(raceName: String): List<Pair<Float, Float>>? {
        val slug = circuitSlugFor(raceName) ?: return null
        circuitMemCache[slug]?.let { return it }
        val file = circuitsDir()?.let { File(it, "$slug.txt") } ?: return null
        if (!file.exists() || file.length() == 0L) return null
        return runCatching {
            file.readLines().mapNotNull { line ->
                val parts = line.split(",")
                if (parts.size == 2) parts[0].toFloatOrNull()?.let { x ->
                    parts[1].toFloatOrNull()?.let { y -> x to y }
                } else null
            }.takeIf { it.size >= 3 }?.also { circuitMemCache[slug] = it }
        }.getOrNull()
    }

    fun syncMedia(context: Context, snapshot: F1Snapshot) {
        init(context)
        // 1. Sync driver headshots from OpenF1 API
        syncDriverHeadshots(snapshot)
        // 2. Sync real 2026 F1 car side-profile renders
        syncTeamCars(snapshot)
        // 3. Sync real 2026 F1 team logos
        syncTeamLogos(snapshot)
        // 4. Sync circuit GeoJSON outlines for last race and next race
        snapshot.lastRace?.raceName?.let { fetchCircuitIfNeeded(it) }
        snapshot.nextRace?.raceName?.let { fetchCircuitIfNeeded(it) }
    }

    private fun syncTeamLogos(snapshot: F1Snapshot) {
        val dir = logosDir() ?: return
        val slugs = snapshot.teams.mapNotNull { carSlugFor(it.id) }.distinct()
        slugs.forEach { slug ->
            val file = File(dir, "$slug.webp")
            if (file.exists() && file.length() > 0L) return@forEach
            val url = "https://media.formula1.com/image/upload/c_lfill,w_256/q_auto/v1740000001/common/f1/2026/$slug/2026${slug}logowhite.webp"
            runCatching {
                val req = Request.Builder().url(url).build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val bytes = resp.body?.bytes() ?: return@use
                    if (bytes.isNotEmpty()) {
                        file.writeBytes(bytes)
                        logoMemCache.remove(slug)
                    }
                }
            }
        }
    }

    private fun syncTeamCars(snapshot: F1Snapshot) {
        val dir = carsDir() ?: return
        val slugs = snapshot.teams.mapNotNull { carSlugFor(it.id) }.distinct()
        slugs.forEach { slug ->
            val file = File(dir, "$slug.webp")
            if (file.exists() && file.length() > 0L) return@forEach
            val url = "https://media.formula1.com/image/upload/c_lfill,w_720/q_auto/v1740000001/common/f1/2026/$slug/2026${slug}carright.webp"
            runCatching {
                val req = Request.Builder().url(url).build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val bytes = resp.body?.bytes() ?: return@use
                    if (bytes.isNotEmpty()) {
                        file.writeBytes(bytes)
                        carMemCache.remove(slug)
                    }
                }
            }
        }
    }

    private fun syncDriverHeadshots(snapshot: F1Snapshot) {
        val dir = headshotsDir() ?: return
        val neededCodes = buildSet {
            snapshot.lastRace?.results?.take(3)?.forEach { add(it.driverCode.uppercase(Locale.US)) }
            snapshot.drivers.forEach { add(it.code.uppercase(Locale.US)) }
        }
        val missingCodes = neededCodes.filter { code ->
            val f = File(dir, "$code.png")
            !f.exists() || f.length() == 0L
        }
        if (missingCodes.isEmpty()) return

        runCatching {
            val req = Request.Builder()
                .url("https://api.openf1.org/v1/drivers?session_key=latest")
                .build()
            val body = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return
                resp.body?.string() ?: return
            }
            val arr = json.parseToJsonElement(body).jsonArray
            val urlByCode = mutableMapOf<String, String>()
            for (elem in arr) {
                val obj = elem.jsonObject
                val code = obj["name_acronym"]?.jsonPrimitive?.contentOrNull?.uppercase(Locale.US) ?: continue
                val url = obj["headshot_url"]?.jsonPrimitive?.contentOrNull ?: continue
                if (url.startsWith("http")) {
                    urlByCode[code] = url
                }
            }
            missingCodes.forEach { code ->
                val url = urlByCode[code] ?: return@forEach
                runCatching {
                    val imgReq = Request.Builder().url(url).build()
                    client.newCall(imgReq).execute().use { imgResp ->
                        if (!imgResp.isSuccessful) return@use
                        val bytes = imgResp.body?.bytes() ?: return@use
                        if (bytes.isNotEmpty()) {
                            File(dir, "$code.png").writeBytes(bytes)
                            headshotMemCache.remove(code)
                        }
                    }
                }
            }
        }
    }

    private fun fetchCircuitIfNeeded(raceName: String) {
        val slug = circuitSlugFor(raceName) ?: return
        val dir = circuitsDir() ?: return
        val file = File(dir, "$slug.txt")
        if (file.exists() && file.length() > 0L) return

        runCatching {
            val url = "https://raw.githubusercontent.com/bacinger/f1-circuits/master/circuits/$slug.geojson"
            val req = Request.Builder().url(url).build()
            val body = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return
                resp.body?.string() ?: return
            }
            val root = json.parseToJsonElement(body).jsonObject
            val coords = root["features"]?.jsonArray?.firstOrNull()
                ?.jsonObject?.get("geometry")?.jsonObject
                ?.get("coordinates")?.jsonArray ?: return

            val rawPts = coords.mapNotNull { pt ->
                val pair = pt.jsonArray
                val lon = pair.getOrNull(0)?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                val lat = pair.getOrNull(1)?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                lon to lat
            }
            if (rawPts.size < 3) return

            val avgLat = rawPts.map { it.second }.average()
            val lonScale = cos(Math.toRadians(avgLat)).coerceAtLeast(0.2)
            val projected = rawPts.map { (lon, lat) -> (lon * lonScale) to -lat }

            val minX = projected.minOf { it.first }
            val maxX = projected.maxOf { it.first }
            val minY = projected.minOf { it.second }
            val maxY = projected.maxOf { it.second }
            val span = maxOf(maxX - minX, maxY - minY).coerceAtLeast(1e-6)
            val offsetX = (span - (maxX - minX)) / 2.0
            val offsetY = (span - (maxY - minY)) / 2.0

            val normalized = projected.map { (x, y) ->
                ((x - minX + offsetX) / span).toFloat() to ((y - minY + offsetY) / span).toFloat()
            }
            file.writeText(normalized.joinToString("\n") { (x, y) -> "$x,$y" })
            circuitMemCache[slug] = normalized
        }
    }
}
