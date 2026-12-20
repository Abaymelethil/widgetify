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

    private fun headshotsDir(): File? = cacheRoot?.let { File(it, "driver_headshots_v2").apply { mkdirs() } }
    private fun carsDir(): File? = cacheRoot?.let { File(it, "team_cars_v2").apply { mkdirs() } }
    private fun logosDir(): File? = cacheRoot?.let { File(it, "team_logos_v4").apply { mkdirs() } }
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
        val file = logosDir()?.let { File(it, "$slug.png") } ?: return null
        if (!file.exists() || file.length() == 0L) return null
        return runCatching {
            val raw = BitmapFactory.decodeFile(file.absolutePath) ?: return@runCatching null
            val processed = if (slug == "ferrari") extractDarkMaskBitmap(raw) else raw
            logoMemCache[slug] = processed
            processed
        }.getOrNull()
    }

    /** Extracts dark ink (prancing horse + border) from Ferrari's yellow shield into a smooth alpha mask. */
    private fun extractDarkMaskBitmap(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val a = (c ushr 24) and 0xFF
            if (a < 20) {
                pixels[i] = 0
                continue
            }
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            val lum = (r * 299 + g * 587 + b * 114) / 1000
            val maskAlpha = when {
                lum <= 85 -> a
                lum >= 140 -> 0
                else -> (((140 - lum) / 55f) * a).toInt().coerceIn(0, 255)
            }
            pixels[i] = (maskAlpha shl 24) or 0x00FFFFFF
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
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
            val file = File(dir, "$slug.png")
            if (file.exists() && file.length() > 0L) return@forEach
            val asset = if (slug == "ferrari") "2026ferrarilogo.png" else "2026${slug}logowhite.png"
            val url = "https://media.formula1.com/image/upload/c_fit,w_1024/f_png/q_100/v1740000001/common/f1/2026/$slug/$asset"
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
            val url = "https://media.formula1.com/image/upload/c_lfill,w_1440/q_auto:best/v1740000001/common/f1/2026/$slug/2026${slug}carright.webp"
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

    private fun f1PortraitCode(givenName: String, familyName: String): String {
        val g = givenName.trim().lowercase(Locale.US).replace(" ", "")
        val f = familyName.trim().lowercase(Locale.US).replace(" ", "")
        // Kimi Antonelli uses "andant01" on F1 media CDN (Andrea Kimi Antonelli)
        if (f == "antonelli") return "andant01"
        val g3 = g.take(3)
        val f3 = f.take(3)
        return "${g3}${f3}01"
    }

    private fun syncDriverHeadshots(snapshot: F1Snapshot) {
        val dir = headshotsDir() ?: return
        val driverMap = snapshot.drivers.associateBy { it.code.uppercase(Locale.US) }
        val neededCodes = buildSet {
            snapshot.lastRace?.results?.take(3)?.forEach { add(it.driverCode.uppercase(Locale.US)) }
            snapshot.drivers.forEach { add(it.code.uppercase(Locale.US)) }
        }
        val missingCodes = neededCodes.filter { code ->
            val f = File(dir, "$code.png")
            !f.exists() || f.length() == 0L
        }
        if (missingCodes.isEmpty()) return

        val urlByCode = mutableMapOf<String, String>()
        runCatching {
            val req = Request.Builder()
                .url("https://api.openf1.org/v1/drivers?session_key=latest")
                .build()
            val body = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()
            }
            if (!body.isNullOrBlank()) {
                val arr = json.parseToJsonElement(body).jsonArray
                for (elem in arr) {
                    val obj = elem.jsonObject
                    val code = obj["name_acronym"]?.jsonPrimitive?.contentOrNull?.uppercase(Locale.US) ?: continue
                    val url = obj["headshot_url"]?.jsonPrimitive?.contentOrNull ?: continue
                    if (url.startsWith("http")) {
                        urlByCode[code] = url
                    }
                }
            }
        }

        missingCodes.forEach { code ->
            val drv = driverMap[code]
            val teamSlug = drv?.constructorId?.let { carSlugFor(it) }
            val portraitCode = drv?.let { f1PortraitCode(it.givenName, it.familyName) }
            val candidates = buildList {
                if (teamSlug != null && portraitCode != null) {
                    add("https://media.formula1.com/image/upload/c_lfill,w_512/f_png/q_100/v1740000001/common/f1/2026/$teamSlug/$portraitCode/2026${teamSlug}${portraitCode}right.png")
                }
                urlByCode[code]?.let { openF1Url ->
                    add(openF1Url.replace("/d_driver_fallback_image.png", "").replace("/1col/", "/2col/"))
                    add(openF1Url.replace("/1col/", "/2col/"))
                    add(openF1Url)
                }
            }
            for (url in candidates) {
                val saved = runCatching {
                    val imgReq = Request.Builder().url(url).build()
                    client.newCall(imgReq).execute().use { imgResp ->
                        if (!imgResp.isSuccessful) return@use false
                        val bytes = imgResp.body?.bytes() ?: return@use false
                        if (bytes.size > 800) {
                            File(dir, "$code.png").writeBytes(bytes)
                            headshotMemCache.remove(code)
                            true
                        } else false
                    }
                }.getOrDefault(false)
                if (saved) break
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
