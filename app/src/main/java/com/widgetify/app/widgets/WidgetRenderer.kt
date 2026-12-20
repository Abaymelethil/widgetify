package com.widgetify.app.widgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.widgetify.app.R
import com.widgetify.app.data.DriverInfo
import com.widgetify.app.data.F1Snapshot
import com.widgetify.app.data.MediaCache
import com.widgetify.app.data.TeamInfo
import com.widgetify.app.data.WidgetConfig
import com.widgetify.app.data.WidgetTheme
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object WidgetRenderer {

    private var displayWideTypeface: Typeface = Typeface.DEFAULT_BOLD
    private var displayTypeface: Typeface = Typeface.DEFAULT_BOLD
    private var displayMedTypeface: Typeface = Typeface.DEFAULT
    private var displayBoldTypeface: Typeface = Typeface.DEFAULT_BOLD
    private var bodyTypeface: Typeface = Typeface.DEFAULT
    private var bodyBoldTypeface: Typeface = Typeface.DEFAULT_BOLD

    fun initFonts(context: Context) {
        MediaCache.init(context)
        runCatching {
            ResourcesCompat.getFont(context, R.font.f1alt_wide)?.let { displayWideTypeface = it }
            ResourcesCompat.getFont(context, R.font.f1alt_bold)?.let {
                displayTypeface = it
                displayBoldTypeface = it
            }
            ResourcesCompat.getFont(context, R.font.f1alt_regular)?.let { displayMedTypeface = it }
            ResourcesCompat.getFont(context, R.font.titillium_semibold)?.let { bodyTypeface = it }
            ResourcesCompat.getFont(context, R.font.titillium_bold)?.let { bodyBoldTypeface = it }
        }
    }

    /** Pure achromatic (R==G==B) palettes matching OG Racify's neutral white-frost tint. */
    private data class ThemePalette(
        val bgStart: Int,
        val bgEnd: Int,
        val cardTop: Int,
        val cardBottom: Int,
        val textPrimary: Int,
        val textSecondary: Int,
        val pillBg: Int,
        val pillBorder: Int,
        val accentRed: Int,
        val outerBorder: Int
    )

    private fun paletteFor(theme: WidgetTheme): ThemePalette = when (theme) {
        WidgetTheme.DEFAULT -> ThemePalette(
            bgStart = 0xFF282828.toInt(),
            bgEnd = 0xFF1D1D1D.toInt(),
            cardTop = 0x30FFFFFF,
            cardBottom = 0x16FFFFFF,
            textPrimary = Color.WHITE,
            textSecondary = 0xFFC2C2C2.toInt(),
            pillBg = 0x30FFFFFF,
            pillBorder = Color.TRANSPARENT,
            accentRed = 0xFFE10600.toInt(),
            outerBorder = Color.TRANSPARENT
        )
        WidgetTheme.FORMULA_1 -> ThemePalette(
            bgStart = 0xFF151515.toInt(),
            bgEnd = 0xFF0E0E0E.toInt(),
            cardTop = 0x24FFFFFF,
            cardBottom = 0x10FFFFFF,
            textPrimary = Color.WHITE,
            textSecondary = 0xFFBEBEBE.toInt(),
            pillBg = 0x26FFFFFF,
            pillBorder = Color.TRANSPARENT,
            accentRed = 0xFFE10600.toInt(),
            outerBorder = Color.TRANSPARENT
        )
        WidgetTheme.DARK -> ThemePalette(
            bgStart = 0xFF000000.toInt(),
            bgEnd = 0xFF000000.toInt(),
            cardTop = 0xFF1C1C1C.toInt(),
            cardBottom = 0xFF141414.toInt(),
            textPrimary = Color.WHITE,
            textSecondary = 0xFFAAAAAA.toInt(),
            pillBg = 0xFF242424.toInt(),
            pillBorder = Color.TRANSPARENT,
            accentRed = 0xFFE10600.toInt(),
            outerBorder = Color.TRANSPARENT
        )
        WidgetTheme.LIGHT -> ThemePalette(
            bgStart = 0xFFF5F5F5.toInt(),
            bgEnd = 0xFFEDEDED.toInt(),
            cardTop = 0xFFFFFFFF.toInt(),
            cardBottom = 0xFFF8F8F8.toInt(),
            textPrimary = 0xFF111111.toInt(),
            textSecondary = 0xFF5A5A5A.toInt(),
            pillBg = 0xFFFFFFFF.toInt(),
            pillBorder = 0xFFD4D4D4.toInt(),
            accentRed = 0xFFE10600.toInt(),
            outerBorder = 0x1A000000
        )
        WidgetTheme.TRANSLUCENT -> ThemePalette(
            bgStart = 0x2EFFFFFF,
            bgEnd = 0x20FFFFFF,
            cardTop = 0x3AFFFFFF,
            cardBottom = 0x18FFFFFF,
            textPrimary = Color.WHITE,
            textSecondary = 0xFFD8D8D8.toInt(),
            pillBg = 0x36FFFFFF,
            pillBorder = Color.TRANSPARENT,
            accentRed = 0xFFE10600.toInt(),
            outerBorder = Color.TRANSPARENT
        )
        WidgetTheme.TRANSPARENT -> ThemePalette(
            bgStart = Color.TRANSPARENT,
            bgEnd = Color.TRANSPARENT,
            cardTop = 0x24FFFFFF,
            cardBottom = 0x10FFFFFF,
            textPrimary = Color.WHITE,
            textSecondary = 0xFFDADADA.toInt(),
            pillBg = 0x2CFFFFFF,
            pillBorder = 0x1EFFFFFF,
            accentRed = 0xFFE10600.toInt(),
            outerBorder = Color.TRANSPARENT
        )
    }

    private fun drawRoundedBg(canvas: Canvas, w: Float, h: Float, radius: Float, pal: ThemePalette) {
        if (pal.bgStart == Color.TRANSPARENT && pal.bgEnd == Color.TRANSPARENT) return
        val inset = 2f
        val rect = RectF(inset, inset, w - inset, h - inset)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, inset, 0f, h - inset, pal.bgStart, pal.bgEnd, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(rect, radius, radius, paint)

        if (pal.outerBorder != Color.TRANSPARENT) {
            val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                color = pal.outerBorder
            }
            canvas.drawRoundRect(rect, radius, radius, border)
        }
    }

    private fun drawFrostedCard(canvas: Canvas, rect: RectF, radius: Float, pal: ThemePalette) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                pal.cardTop, pal.cardBottom, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radius, radius, paint)
    }

    private fun widePaint(size: Float, color: Int, align: Paint.Align = Paint.Align.LEFT): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            textAlign = align
            typeface = displayWideTypeface
        }

    private fun displayPaint(size: Float, color: Int, align: Paint.Align = Paint.Align.LEFT): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            textAlign = align
            typeface = displayTypeface
        }

    private fun displayAltPaint(size: Float, color: Int, bold: Boolean = true, skewX: Float = 0f, align: Paint.Align = Paint.Align.LEFT): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            textAlign = align
            typeface = if (bold) displayBoldTypeface else displayMedTypeface
            textSkewX = skewX
        }

    private fun bodyPaint(size: Float, color: Int, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            textAlign = align
            typeface = if (bold) bodyBoldTypeface else bodyTypeface
        }

    private fun baselineForCenterY(centerY: Float, paint: Paint): Float {
        val fm = paint.fontMetrics
        return centerY - (fm.ascent + fm.descent) / 2f
    }

    private fun drawPill(canvas: Canvas, rect: RectF, radius: Float, pal: ThemePalette) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.pillBg }
        canvas.drawRoundRect(rect, radius, radius, fill)
        if (pal.pillBorder != Color.TRANSPARENT) {
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                color = pal.pillBorder
            }
            canvas.drawRoundRect(rect, radius, radius, stroke)
        }
    }

    fun renderDriverWidget(config: WidgetConfig, snapshot: F1Snapshot): Bitmap {
        val w = 600
        val h = 480
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val pal = paletteFor(config.theme)
        drawRoundedBg(c, w.toFloat(), h.toFloat(), 44f, pal)

        val driver = findDriver(snapshot, config.driverId)
            ?: return bmp

        val teamColor = driver.teamColorHex.toInt()

        c.save()
        val clipPath = Path().apply {
            addRoundRect(RectF(2f, 2f, w - 2f, h - 2f), 44f, 44f, Path.Direction.CW)
        }
        c.clipPath(clipPath)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), 195f,
                blendAlpha(teamColor, 0xD9), blendAlpha(teamColor, 0x55),
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), 200f, headerPaint)

        val cx = w / 2f
        val cy = 104f
        val avatarRadius = 70f
        val avatarBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = blendAlpha(teamColor, 0xFF) }
        c.drawCircle(cx, cy, avatarRadius, avatarBg)

        val headshot = MediaCache.loadDriverHeadshot(driver.code)
        if (headshot != null) {
            c.save()
            val avatarClip = Path().apply { addCircle(cx, cy, avatarRadius - 3f, Path.Direction.CW) }
            c.clipPath(avatarClip)
            val srcW = headshot.width.toFloat()
            val srcH = headshot.height.toFloat()
            val diam = (avatarRadius - 3f) * 2f
            val scale = maxOf(diam / srcW, diam / srcH)
            val drawW = srcW * scale
            val drawH = srcH * scale
            val dst = RectF(cx - drawW / 2f, cy - avatarRadius + 2f, cx + drawW / 2f, cy - avatarRadius + 2f + drawH)
            c.drawBitmap(headshot, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            c.restore()
        } else {
            val codeP = displayPaint(38f, Color.WHITE, Paint.Align.CENTER)
            c.drawText(driver.code, cx, baselineForCenterY(cy, codeP), codeP)
        }

        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = Color.WHITE
        }
        c.drawCircle(cx, cy, avatarRadius, ring)
        c.restore()

        c.drawText(driver.number, 42f, 292f, displayPaint(66f, teamColor))

        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.textSecondary
            alpha = 120
            strokeWidth = 3f
        }
        c.drawLine(180f, 232f, 180f, 308f, divPaint)

        c.drawText("${driver.givenName} ${driver.flagEmoji}", 202f, 260f, displayAltPaint(27f, pal.textSecondary, bold = false))
        c.drawText(driver.familyName.uppercase(Locale.US), 202f, 306f, displayPaint(37f, pal.textPrimary))

        c.drawText(driver.constructorName.uppercase(Locale.US), 42f, 408f, displayAltPaint(25f, teamColor, bold = true))

        val pillRect = RectF(290f, 358f, 560f, 436f)
        drawPill(c, pillRect, 20f, pal)
        val posP = displayPaint(36f, pal.textPrimary)
        c.drawText("P${driver.position}", 320f, baselineForCenterY(pillRect.centerY(), posP), posP)
        val ptsP = displayAltPaint(25f, pal.textSecondary, bold = true, align = Paint.Align.RIGHT)
        c.drawText("${driver.points} PTS", 534f, baselineForCenterY(pillRect.centerY(), ptsP), ptsP)

        return bmp
    }

    fun renderTeamWidget(config: WidgetConfig, snapshot: F1Snapshot): Bitmap {
        val w = 600
        val h = 480
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val pal = paletteFor(config.theme)
        drawRoundedBg(c, w.toFloat(), h.toFloat(), 44f, pal)

        val team = findTeam(snapshot, config.teamId)
            ?: return bmp
        val teamColor = team.colorHex.toInt()

        c.save()
        val clipPath = Path().apply {
            addRoundRect(RectF(2f, 2f, w - 2f, h - 2f), 44f, 44f, Path.Direction.CW)
        }
        c.clipPath(clipPath)
        val topPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, 150f, blendAlpha(teamColor, 0x55), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), 150f, topPaint)
        val carBmp = MediaCache.loadTeamCar(team.id)
        if (carBmp != null) {
            val targetW = w - 44f
            val targetH = 148f
            val scale = minOf(targetW / carBmp.width.toFloat(), targetH / carBmp.height.toFloat())
            val drawW = carBmp.width * scale
            val drawH = carBmp.height * scale
            val dst = RectF(
                (w - drawW) / 2f,
                16f + (targetH - drawH) / 2f,
                (w + drawW) / 2f,
                16f + (targetH + drawH) / 2f
            )
            c.drawBitmap(carBmp, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        } else {
            drawStylizedF1Car(c, w / 2f, 86f, teamColor)
        }
        c.restore()

        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = teamColor }
        c.drawRoundRect(RectF(50f, 172f, 62f, 222f), 4f, 4f, barPaint)
        val teamP = displayPaint(40f, pal.textPrimary)
        c.drawText(team.shortName.uppercase(Locale.US), 80f, baselineForCenterY(197f, teamP), teamP)

        val pillRect = RectF(165f, 242f, 546f, 316f)
        drawPill(c, pillRect, 20f, pal)
        val posP = displayPaint(37f, pal.textPrimary)
        c.drawText("P${team.position}", 200f, baselineForCenterY(pillRect.centerY(), posP), posP)
        val ptsP = displayAltPaint(25f, pal.textSecondary, bold = true, align = Paint.Align.RIGHT)
        c.drawText("${team.points} PTS", 518f, baselineForCenterY(pillRect.centerY(), ptsP), ptsP)

        val d1 = team.drivers.getOrNull(0)
        val d2 = team.drivers.getOrNull(1)
        if (d1 != null) {
            c.drawText(d1.number, 150f, 392f, displayPaint(42f, teamColor, Paint.Align.CENTER))
            c.drawText(d1.code, 150f, 438f, displayAltPaint(27f, pal.textPrimary, bold = true, align = Paint.Align.CENTER))
        }
        c.drawRoundRect(RectF(297f, 352f, 303f, 444f), 3f, 3f, barPaint)
        if (d2 != null) {
            c.drawText(d2.number, 450f, 392f, displayPaint(42f, teamColor, Paint.Align.CENTER))
            c.drawText(d2.code, 450f, 438f, displayAltPaint(27f, pal.textPrimary, bold = true, align = Paint.Align.CENTER))
        }

        return bmp
    }

    /**
     * Exact 1:1 match to OG Next Race widget (1080 x 635, ratio 1.70 : 1)
     * Neutral white-frosted surfaces, crisp tight countdown block, balanced day/time scale.
     */
    fun renderNextRaceWidget(config: WidgetConfig, snapshot: F1Snapshot): Bitmap {
        val w = 1080
        val h = 635
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val pal = paletteFor(config.theme)
        drawRoundedBg(c, w.toFloat(), h.toFloat(), 40f, pal)

        val race = snapshot.nextRace ?: return bmp

        // Top-left 2-line date range in Wide font
        val dateParts = race.dateRangeText.trim().split(" ")
        val dayPart = dateParts.getOrNull(0) ?: race.dateRangeText
        val monthPart = dateParts.getOrNull(1) ?: ""
        val daySize = if (dayPart.length >= 5) 28f else 34f
        c.drawText(dayPart, 114f, 82f, widePaint(daySize, pal.textPrimary, Paint.Align.CENTER))
        if (monthPart.isNotEmpty()) {
            c.drawText(monthPart, 114f, 122f, widePaint(32f, pal.textPrimary, Paint.Align.CENTER))
        }

        // Top-center frosted white-gradient race card (larger title + subtitle + app emoji flag)
        val cardRect = RectF(214f, 24f, 792f, 156f)
        drawFrostedCard(c, cardRect, 16f, pal)
        val headerText = "R${race.round} • ${race.raceName} ${race.flagEmoji}"
        val titleP = displayAltPaint(36f, pal.textPrimary, bold = true)
        c.drawText(headerText, 236f, 74f, titleP)
        val official = race.officialName
        val subP = displayAltPaint(20f, pal.textSecondary, bold = false)
        if (official.length > 30) {
            val splitAt = official.lastIndexOf(' ', 30).let { if (it > 10) it else 30 }
            c.drawText(official.substring(0, splitAt), 236f, 112f, subP)
            c.drawText(official.substring(splitAt).trim().take(32), 236f, 138f, subP)
        } else {
            c.drawText(official, 236f, 118f, subP)
        }

        // Top-right: Compact OG-matched Countdown OR Track Layout
        if (config.showCountdown) {
            val now = Instant.now()
            val nextSession = race.sessions.firstOrNull {
                runCatching { Instant.parse(it.isoUtc).isAfter(now) }.getOrDefault(false)
            } ?: race.sessions.lastOrNull()
            val headerLabel = when (nextSession?.shortName) {
                "D1" -> "DAY 1"
                "D2" -> "DAY 2"
                "D3" -> "DAY 3"
                "D4" -> "DAY 4"
                "FP1" -> "PRACTICE 1"
                "FP2" -> "PRACTICE 2"
                "FP3" -> "PRACTICE 3"
                "SQ" -> "SPRINT QUALY"
                "SPRINT" -> "SPRINT"
                "QUALY" -> "QUALIFYING"
                "RACE" -> "GRAND PRIX"
                else -> "SEASON END"
            }
            val (days, hrs, mins) = computeCountdown(nextSession?.isoUtc)
            val hdrP = displayPaint(24f, pal.textPrimary, Paint.Align.CENTER)
            c.drawText(headerLabel, 932f, 54f, hdrP)

            val ulPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.textPrimary; alpha = 215; strokeWidth = 1.8f }
            c.drawLine(810f, 66f, 1054f, 66f, ulPaint)

            val isThreeDigit = days >= 100
            val numP = displayPaint(if (isThreeDigit) 32f else 40f, pal.textPrimary, Paint.Align.CENTER)
            val lblP = displayAltPaint(21f, pal.textSecondary, bold = true, align = Paint.Align.CENTER)
            val c1 = if (isThreeDigit) 850f else 856f
            val sep1 = if (isThreeDigit) 901f else 894f
            val c2 = if (isThreeDigit) 938f else 932f
            val sep2 = if (isThreeDigit) 975f else 970f
            val c3 = if (isThreeDigit) 1013f else 1008f
            val numBaseline = if (isThreeDigit) 109f else 112f
            c.drawText(String.format(Locale.US, "%02d", days), c1, numBaseline, numP)
            c.drawText(String.format(Locale.US, "%02d", hrs), c2, numBaseline, numP)
            c.drawText(String.format(Locale.US, "%02d", mins), c3, numBaseline, numP)

            val sepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.textPrimary; alpha = 220; strokeWidth = 2.2f }
            c.drawLine(sep1, 76f, sep1, 144f, sepPaint)
            c.drawLine(sep2, 76f, sep2, 144f, sepPaint)

            c.drawText("DAYS", c1, 142f, lblP)
            c.drawText("HRS", c2, 142f, lblP)
            c.drawText("MINS", c3, 142f, lblP)
        } else {
            drawCircuitOutline(c, 932f, 92f, pal.textPrimary, race.raceName)
        }

        // Sessions list (balanced 4-row layout for testing, 5 rows with red divider for race weekends)
        val sessions = race.sessions.take(5)
        val isTesting = race.round == 0 || sessions.all { it.shortName.startsWith("D") }
        var rowCenterY = if (isTesting) 246f else 222f
        val rowStep = if (isTesting) 102f else 80f
        val redLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.accentRed
            strokeWidth = 2.6f
        }
        var drewRedDivider = false

        if (isTesting) {
            // Signature red divider under header
            c.drawLine(26f, 180f, w - 26f, 180f, redLine)

            // Left frosted venue + Bahrain circuit card so R0 feels rich and balanced
            val venueRect = RectF(26f, 202f, 334f, 606f)
            drawFrostedCard(c, venueRect, 20f, pal)
            drawCircuitOutline(c, venueRect.centerX(), 338f, pal.textPrimary, "Bahrain", size = 186f)
            c.drawText(
                race.locality.ifBlank { "SAKHIR" }.uppercase(Locale.US),
                venueRect.centerX(),
                506f,
                displayPaint(25f, pal.textPrimary, Paint.Align.CENTER)
            )
            c.drawText(
                "BAHRAIN CIRCUIT",
                venueRect.centerX(),
                540f,
                displayAltPaint(18f, pal.textSecondary, bold = true, align = Paint.Align.CENTER)
            )
            c.drawText(
                "PRE-SEASON",
                venueRect.centerX(),
                574f,
                displayAltPaint(16f, pal.accentRed, bold = true, align = Paint.Align.CENTER)
            )

            val hairLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.textSecondary
                alpha = 45
                strokeWidth = 1.6f
            }
            var ty = 248f
            val tStep = 102f
            sessions.forEachIndexed { idx, s ->
                val label = when (s.shortName) {
                    "D1" -> "DAY 1"
                    "D2" -> "DAY 2"
                    "D3" -> "DAY 3"
                    "D4" -> "DAY 4"
                    else -> s.name.uppercase(Locale.US)
                }
                val sPaint = displayPaint(31f, pal.textPrimary)
                c.drawText(label, 366f, baselineForCenterY(ty, sPaint), sPaint)

                val timeText = formatSessionTime(s.isoUtc, config.use24h)
                val timeP = displayAltPaint(27f, pal.textPrimary, bold = false, align = Paint.Align.CENTER)
                val pillW = maxOf(158f, timeP.measureText(timeText) + 42f)
                val pillRight = 1054f
                val pillLeft = pillRight - pillW
                val pillRect = RectF(pillLeft, ty - 25f, pillRight, ty + 25f)
                drawPill(c, pillRect, 13f, pal)
                c.drawText(timeText, pillRect.centerX(), baselineForCenterY(ty, timeP), timeP)

                val dayLblP = displayAltPaint(22f, pal.textSecondary, bold = true, align = Paint.Align.RIGHT)
                c.drawText(s.dayOfWeek, pillLeft - 20f, baselineForCenterY(ty, dayLblP), dayLblP)

                if (idx < sessions.lastIndex) {
                    val sepY = ty + tStep / 2f
                    c.drawLine(366f, sepY, 1054f, sepY, hairLine)
                }
                ty += tStep
            }
            return bmp
        }

        sessions.forEach { s ->
            val isQualyOrRace = s.shortName == "QUALY" || s.shortName == "RACE" || s.shortName == "SQ" || s.shortName == "SPRINT"
            if (isQualyOrRace && !drewRedDivider) {
                val lineY = rowCenterY - rowStep / 2f + 2f
                c.drawLine(26f, lineY, w - 26f, lineY, redLine)
                drewRedDivider = true
                rowCenterY += 14f
            }

            val displaySessionName = when (s.shortName) {
                "D1" -> "DAY 1"
                "D2" -> "DAY 2"
                "D3" -> "DAY 3"
                "D4" -> "DAY 4"
                "FP1" -> "PRACTICE 1"
                "FP2" -> "PRACTICE 2"
                "FP3" -> "PRACTICE 3"
                "SQ" -> "SPRINT QUALY"
                "SPRINT" -> "SPRINT"
                "QUALY" -> "QUALIFYING"
                "RACE" -> "GRAND PRIX"
                else -> s.name.uppercase(Locale.US)
            }
            val sPaint = displayPaint(31f, pal.textPrimary)
            c.drawText(displaySessionName, 26f, baselineForCenterY(rowCenterY, sPaint), sPaint)

            // Weather is only reliable ~2-3 days before the race
            val raceIso = race.sessions.lastOrNull()?.isoUtc
            val daysUntilRace = raceIso?.let {
                runCatching { Duration.between(Instant.now(), Instant.parse(it)).toDays() }.getOrDefault(99L)
            } ?: 99L
            val hasWeather = config.showWeather &&
                (snapshot.isMock || daysUntilRace in -1..3) &&
                (s.shortName == "QUALY" || s.shortName == "RACE") &&
                ((s.shortName == "QUALY" && race.qualyTempC != null) || (s.shortName == "RACE" && race.raceTempC != null))

            val timeText = formatSessionTime(s.isoUtc, config.use24h)
            val timeP = displayAltPaint(27f, pal.textPrimary, bold = false, align = Paint.Align.CENTER)
            val pillW = maxOf(158f, timeP.measureText(timeText) + 42f)
            val pillRight = 1054f
            val pillLeft = pillRight - pillW
            val pillRect = RectF(pillLeft, rowCenterY - 25f, pillRight, rowCenterY + 25f)
            drawPill(c, pillRect, 13f, pal)
            c.drawText(timeText, pillRect.centerX(), baselineForCenterY(rowCenterY, timeP), timeP)

            val dayLblP = displayAltPaint(22f, pal.textSecondary, bold = true, align = Paint.Align.RIGHT)
            val dayRight = pillLeft - 20f
            c.drawText(s.dayOfWeek, dayRight, baselineForCenterY(rowCenterY, dayLblP), dayLblP)

            if (hasWeather) {
                val tempC = if (s.shortName == "QUALY") race.qualyTempC else race.raceTempC
                val wCode = if (s.shortName == "QUALY") race.qualyWeatherCode else race.raceWeatherCode
                if (tempC != null) {
                    val dayLeft = dayRight - dayLblP.measureText(s.dayOfWeek)
                    val sepX = dayLeft - 18f
                    val sepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = pal.textSecondary
                        alpha = 140
                        strokeWidth = 2f
                    }
                    c.drawLine(sepX, rowCenterY - 15f, sepX, rowCenterY + 15f, sepPaint)

                    val iconCx = sepX - 30f
                    drawWeatherIcon(c, iconCx, rowCenterY, wCode ?: 0, config.theme == WidgetTheme.LIGHT)

                    val tempStr = if (config.useFahrenheit) {
                        "${((tempC * 9 / 5) + 32).toInt()}°F"
                    } else {
                        "${tempC.toInt()}°C"
                    }
                    val tempP = displayAltPaint(22f, pal.textPrimary, bold = false, align = Paint.Align.RIGHT)
                    c.drawText(tempStr, iconCx - 28f, baselineForCenterY(rowCenterY, tempP), tempP)
                }
            }
            rowCenterY += rowStep
        }

        return bmp
    }

    fun renderLastSessionWidget(config: WidgetConfig, snapshot: F1Snapshot): Bitmap {
        val w = 1080
        val h = 800
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val pal = paletteFor(config.theme)
        drawRoundedBg(c, w.toFloat(), h.toFloat(), 44f, pal)

        val last = snapshot.lastRace ?: return bmp

        c.drawText("LAST RACE", 46f, 68f, displayPaint(29f, pal.textPrimary))
        c.drawText("RESULTS", 46f, 102f, displayPaint(29f, pal.textPrimary))

        drawFrostedCard(c, RectF(274f, 30f, 845f, 128f), 16f, pal)
        c.drawText("R${last.round} • ${last.raceName} ${last.countryFlag}", 298f, 74f, displayAltPaint(30f, pal.textPrimary, bold = true))
        c.drawText(last.officialName.take(36), 298f, 108f, displayAltPaint(18f, pal.textSecondary, bold = false))

        drawCircuitOutline(c, 965f, 78f, pal.textPrimary, last.raceName)

        val redLine = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.accentRed; strokeWidth = 2.6f }
        c.drawLine(40f, 148f, w - 40f, 148f, redLine)

        val p1 = last.results.getOrNull(0)
        val p2 = last.results.getOrNull(1)
        val p3 = last.results.getOrNull(2)
        if (p2 != null) drawPodiumSlot(c, 220f, 222f, p2.position, p2.driverCode, p2.familyName, p2.flagEmoji, p2.teamColorHex.toInt(), pal)
        if (p1 != null) drawPodiumSlot(c, 540f, 192f, p1.position, p1.driverCode, p1.familyName, p1.flagEmoji, p1.teamColorHex.toInt(), pal)
        if (p3 != null) drawPodiumSlot(c, 860f, 234f, p3.position, p3.driverCode, p3.familyName, p3.flagEmoji, p3.teamColorHex.toInt(), pal)

        var rowCenterY = 468f
        last.results.take(5).forEach { entry ->
            val posP = displayPaint(29f, pal.textPrimary)
            c.drawText("${entry.position}", 50f, baselineForCenterY(rowCenterY, posP), posP)
            val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = entry.teamColorHex.toInt() }
            c.drawRoundRect(RectF(94f, rowCenterY - 20f, 102f, rowCenterY + 20f), 3f, 3f, bar)

            val firstP = displayAltPaint(26f, pal.textPrimary, bold = false, skewX = -0.18f)
            val firstText = "${entry.givenName} "
            c.drawText(firstText, 122f, baselineForCenterY(rowCenterY, firstP), firstP)
            val firstW = firstP.measureText(firstText)
            val lastP = displayPaint(27f, pal.textPrimary)
            val lastText = entry.familyName.uppercase(Locale.US)
            c.drawText(lastText, 122f + firstW, baselineForCenterY(rowCenterY, lastP), lastP)
            val lastW = lastP.measureText(lastText)
            val teamP = displayAltPaint(20f, pal.textSecondary, bold = true)
            c.drawText(entry.constructorName, 122f + firstW + lastW + 18f, baselineForCenterY(rowCenterY, teamP), teamP)

            val pillRect = RectF(855f, rowCenterY - 23f, 1032f, rowCenterY + 23f)
            drawPill(c, pillRect, 13f, pal)
            val ptsP = displayAltPaint(22f, pal.textPrimary, bold = true, align = Paint.Align.CENTER)
            c.drawText(entry.points, pillRect.centerX(), baselineForCenterY(rowCenterY, ptsP), ptsP)
            rowCenterY += 68f
        }

        return bmp
    }

    fun renderWccWidget(config: WidgetConfig, snapshot: F1Snapshot, widthDp: Int = 360, compact: Boolean = false): Bitmap {
        val w = wdcCanvasWidth(widthDp, compact)
        val h = 760
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val pal = paletteFor(config.theme)
        drawRoundedBg(c, w.toFloat(), h.toFloat(), 44f, pal)

        val titleSize = if (compact) 28f else 32f
        c.drawText("CONSTRUCTOR STANDINGS", w / 2f, 56f, displayPaint(titleSize, pal.textPrimary, Paint.Align.CENTER))
        c.drawText("${snapshot.seasonYear}", w / 2f, 94f, displayPaint(28f, pal.textPrimary, Paint.Align.CENTER))
        val redLine = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.accentRed; strokeWidth = 2.6f }
        c.drawLine(32f, 116f, w - 32f, 116f, redLine)

        var rowCenterY = 166f
        snapshot.teams.take(8).forEach { team ->
            drawTeamStandingRow(c, rowCenterY, team, pal, canvasW = w, showDrivers = !compact)
            rowCenterY += 73f
        }
        return bmp
    }

    fun renderWdcWidget(config: WidgetConfig, snapshot: F1Snapshot): Bitmap {
        val w = 1080
        val h = 800
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val pal = paletteFor(config.theme)
        drawRoundedBg(c, w.toFloat(), h.toFloat(), 44f, pal)

        c.drawText("DRIVER STANDINGS", w / 2f, 58f, displayPaint(32f, pal.textPrimary, Paint.Align.CENTER))
        c.drawText("${snapshot.seasonYear}", w / 2f, 98f, displayPaint(30f, pal.textPrimary, Paint.Align.CENTER))
        val redLine = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.accentRed; strokeWidth = 2.6f }
        c.drawLine(40f, 120f, w - 40f, 120f, redLine)

        var rowCenterY = 172f
        snapshot.drivers.take(8).forEach { drv ->
            drawDriverStandingRow(c, rowCenterY, drv, pal)
            rowCenterY += 76f
        }
        return bmp
    }

    private fun wdcCanvasWidth(widthDp: Int, compact: Boolean): Int =
        if (compact) (widthDp * 2.4f).toInt().coerceIn(580, 780) else 1080

    /** Header bitmap for scrollable WDC widget: responsive width so narrow widgets stay crisp */
    fun renderWdcHeaderBitmap(config: WidgetConfig, snapshot: F1Snapshot, widthDp: Int = 360, compact: Boolean = false): Bitmap {
        val w = wdcCanvasWidth(widthDp, compact)
        val h = 114
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val pal = paletteFor(config.theme)
        c.drawText("DRIVER STANDINGS", w / 2f, 47f, displayPaint(30f, pal.textPrimary, Paint.Align.CENTER))
        c.drawText("${snapshot.seasonYear}", w / 2f, 83f, displayPaint(27f, pal.textPrimary, Paint.Align.CENTER))
        val redLine = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.accentRed; strokeWidth = 2.6f }
        c.drawLine(26f, 103f, w - 26f, 103f, redLine)
        return bmp
    }

    /** Single row bitmap for scrollable WDC ListView; hides team name when compressed narrow */
    fun renderWdcRowBitmap(config: WidgetConfig, driver: DriverInfo, widthDp: Int = 360, compact: Boolean = false): Bitmap {
        val w = wdcCanvasWidth(widthDp, compact)
        val h = 73
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val pal = paletteFor(config.theme)
        drawDriverStandingRow(c, h / 2f, driver, pal, canvasW = w, showTeam = !compact)
        return bmp
    }

    /** Matches OG Transparent Driver (2x HD canvas 880x800 so text & lines stay razor-sharp) */
    fun renderTransparentDriverWidget(config: WidgetConfig, snapshot: F1Snapshot): Bitmap {
        val w = 440f
        val h = 400f
        val bmp = Bitmap.createBitmap(880, 800, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp).apply { scale(2f, 2f) }
        val textColor = if (config.darkFont) 0xFF111111.toInt() else Color.WHITE
        val subColor = if (config.darkFont) 0xFF444444.toInt() else 0xFFE6E6E6.toInt()

        if (config.showBackground) {
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (config.darkFont) 0x44FFFFFF else 0x4D5A5A5A
            }
            c.drawRoundRect(RectF(4f, 4f, w - 4f, h - 4f), 56f, 56f, bg)
        }

        val driver = findDriver(snapshot, config.driverId)
            ?: return bmp

        c.drawText(driver.number, w / 2f, 114f, widePaint(82f, textColor, Paint.Align.CENTER))
        c.drawText(driver.code, w / 2f, 186f, displayPaint(66f, textColor, Paint.Align.CENTER))

        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = textColor; alpha = 170; strokeWidth = 3f }
        c.drawLine(52f, 218f, w - 52f, 218f, line)

        c.drawText("P${driver.position}", w / 2f, 304f, displayPaint(74f, textColor, Paint.Align.CENTER))
        c.drawText("${driver.points} PTS", w / 2f, 362f, displayAltPaint(40f, subColor, bold = true, align = Paint.Align.CENTER))
        return bmp
    }

    /** Matches OG Transparent Team (2x HD canvas 880x800 so 1024px team logos stay razor-sharp) */
    fun renderTransparentTeamWidget(config: WidgetConfig, snapshot: F1Snapshot): Bitmap {
        val w = 440f
        val h = 400f
        val bmp = Bitmap.createBitmap(880, 800, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp).apply { scale(2f, 2f) }
        val textColor = if (config.darkFont) 0xFF111111.toInt() else Color.WHITE
        val subColor = if (config.darkFont) 0xFF444444.toInt() else 0xFFE6E6E6.toInt()

        if (config.showBackground) {
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (config.darkFont) 0x44FFFFFF else 0x4D5A5A5A
            }
            c.drawRoundRect(RectF(4f, 4f, w - 4f, h - 4f), 56f, 56f, bg)
        }

        val team = findTeam(snapshot, config.teamId)
            ?: return bmp

        val logoBmp = MediaCache.loadTeamLogo(team.id)
        if (logoBmp != null) {
            val maxW = 240f
            val maxH = 148f
            val scale = minOf(maxW / logoBmp.width.toFloat(), maxH / logoBmp.height.toFloat())
            val drawW = logoBmp.width * scale
            val drawH = logoBmp.height * scale
            val dst = RectF(
                (w - drawW) / 2f,
                114f - drawH / 2f,
                (w + drawW) / 2f,
                114f + drawH / 2f
            )
            val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = PorterDuffColorFilter(textColor, PorterDuff.Mode.SRC_IN)
            }
            c.drawBitmap(logoBmp, null, dst, logoPaint)
        } else {
            val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 8f
                color = textColor
            }
            c.drawCircle(w / 2f, 114f, 76f, ring)
            val monoP = displayPaint(48f, textColor, Paint.Align.CENTER)
            c.drawText(team.shortName.take(3).uppercase(Locale.US), w / 2f, baselineForCenterY(114f, monoP), monoP)
        }

        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = textColor; alpha = 170; strokeWidth = 3f }
        c.drawLine(52f, 218f, w - 52f, 218f, line)

        c.drawText("P${team.position}", w / 2f, 304f, displayPaint(74f, textColor, Paint.Align.CENTER))
        c.drawText("${team.points} PTS", w / 2f, 362f, displayAltPaint(40f, subColor, bold = true, align = Paint.Align.CENTER))
        return bmp
    }

    /** Matches OG Transparent Next Race (840x360, bolder larger typography & tighter margins) */
    fun renderTransparentCountdownWidget(config: WidgetConfig, snapshot: F1Snapshot): Bitmap {
        val w = 840
        val h = 360
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val textColor = if (config.darkFont) 0xFF111111.toInt() else Color.WHITE
        val subColor = if (config.darkFont) 0xFF444444.toInt() else 0xFFE6E6E6.toInt()

        if (config.showBackground) {
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (config.darkFont) 0x44FFFFFF else 0x4D5A5A5A
            }
            c.drawRoundRect(RectF(4f, 4f, w - 4f, h - 4f), 48f, 48f, bg)
        }

        val race = snapshot.nextRace ?: return bmp
        c.drawText("R${race.round} • ${race.raceName}", 32f, 80f, displayPaint(56f, textColor))
        c.drawText(race.dateRangeText, 32f, 128f, displayAltPaint(34f, subColor, bold = true))

        val hLine = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = textColor; alpha = 170; strokeWidth = 2.6f }
        c.drawLine(30f, 150f, w - 30f, 150f, hLine)

        // Bottom-left: 3 key sessions (FP1/D1, QUALY/D2, RACE/D3)
        val picked = listOfNotNull(
            race.sessions.firstOrNull { it.shortName == "FP1" },
            race.sessions.firstOrNull { it.shortName == "QUALY" },
            race.sessions.firstOrNull { it.shortName == "RACE" }
        ).ifEmpty { race.sessions.take(3) }

        var y = 212f
        picked.forEach { s ->
            val shortLbl = if (s.shortName == "QUALY") "Q1" else s.shortName
            c.drawText(shortLbl, 32f, y, displayPaint(33f, textColor))
            c.drawText(s.dayOfWeek.take(3), 160f, y, displayAltPaint(27f, subColor, bold = true))
            c.drawText(formatSessionTime(s.isoUtc, config.use24h), 406f, y, displayAltPaint(31f, textColor, bold = false, align = Paint.Align.RIGHT))
            y += 58f
        }

        // Vertical divider
        val vLine = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = textColor; alpha = 170; strokeWidth = 2.6f }
        c.drawLine(426f, 168f, 426f, 336f, vLine)

        // Bottom-right: Countdown
        val nextSession = race.sessions.firstOrNull {
            runCatching { Instant.parse(it.isoUtc).isAfter(Instant.now()) }.getOrDefault(false)
        } ?: race.sessions.lastOrNull()
        val hdr = if (nextSession?.shortName == "RACE") "GRAND PRIX" else nextSession?.shortName ?: "RACE"
        val (days, hrs, mins) = computeCountdown(nextSession?.isoUtc)

        c.drawText(hdr, 628f, 206f, displayPaint(33f, textColor, Paint.Align.CENTER))
        c.drawLine(452f, 222f, 804f, 222f, hLine)

        val isThreeDigit = days >= 100
        val numP = displayPaint(if (isThreeDigit) 44f else 54f, textColor, Paint.Align.CENTER)
        val lblP = displayAltPaint(26f, subColor, bold = true, align = Paint.Align.CENTER)
        c.drawText(String.format(Locale.US, "%02d", days), 516f, 288f, numP)
        c.drawText(String.format(Locale.US, "%02d", hrs), 628f, 288f, numP)
        c.drawText(String.format(Locale.US, "%02d", mins), 740f, 288f, numP)
        c.drawLine(572f, 240f, 572f, 326f, vLine)
        c.drawLine(684f, 240f, 684f, 326f, vLine)
        c.drawText("DAYS", 516f, 324f, lblP)
        c.drawText("HRS", 628f, 324f, lblP)
        c.drawText("MINS", 740f, 324f, lblP)
        return bmp
    }

    private fun drawPodiumSlot(
        c: Canvas, cx: Float, topY: Float, pos: Int, code: String, family: String, flag: String, teamColor: Int, pal: ThemePalette
    ) {
        val boxRect = RectF(cx - 64f, topY - 4f, cx + 64f, topY + 114f)
        val box = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = blendAlpha(teamColor, 0x99) }
        c.drawRoundRect(boxRect, 24f, 24f, box)

        val headshot = MediaCache.loadDriverHeadshot(code)
        if (headshot != null) {
            val save = c.save()
            val clip = Path().apply { addRoundRect(boxRect, 24f, 24f, Path.Direction.CW) }
            c.clipPath(clip)
            val srcW = headshot.width.toFloat()
            val srcH = headshot.height.toFloat()
            val scale = maxOf(boxRect.width() / srcW, boxRect.height() / srcH)
            val drawW = srcW * scale
            val drawH = srcH * scale
            val dst = RectF(
                boxRect.centerX() - drawW / 2f,
                boxRect.top,
                boxRect.centerX() + drawW / 2f,
                boxRect.top + drawH
            )
            c.drawBitmap(headshot, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            c.restoreToCount(save)
        } else {
            val codeP = displayPaint(34f, Color.WHITE, Paint.Align.CENTER)
            c.drawText(code, cx, baselineForCenterY(boxRect.centerY(), codeP), codeP)
        }

        val labelRect = RectF(cx - 122f, topY + 122f, cx + 122f, topY + 178f)
        drawPill(c, labelRect, 14f, pal)
        val lblP = displayAltPaint(20f, pal.textPrimary, bold = true, align = Paint.Align.CENTER)
        c.drawText("$pos | ${family.uppercase(Locale.US)} $flag", cx, baselineForCenterY(labelRect.centerY(), lblP), lblP)
    }

    private fun drawTeamStandingRow(
        c: Canvas,
        rowCenterY: Float,
        team: TeamInfo,
        pal: ThemePalette,
        canvasW: Int = 1080,
        showDrivers: Boolean = true
    ) {
        val posP = displayPaint(27f, pal.textPrimary)
        c.drawText("${team.position}", 28f, baselineForCenterY(rowCenterY, posP), posP)
        val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = team.colorHex.toInt() }
        c.drawRoundRect(RectF(72f, rowCenterY - 18f, 80f, rowCenterY + 18f), 3f, 3f, bar)

        val nameP = displayAltPaint(25f, pal.textPrimary, bold = true)
        c.drawText(team.shortName, 100f, baselineForCenterY(rowCenterY, nameP), nameP)
        if (showDrivers) {
            val nameW = nameP.measureText(team.shortName)
            val codes = team.drivers.joinToString(" / ") { it.code }
            val codesP = displayAltPaint(19f, pal.textSecondary, bold = true)
            c.drawText(codes, 100f + nameW + 18f, baselineForCenterY(rowCenterY, codesP), codesP)
        }

        val pillRight = canvasW - 26f
        val pillLeft = pillRight - 166f
        val pillRect = RectF(pillLeft, rowCenterY - 21f, pillRight, rowCenterY + 21f)
        drawPill(c, pillRect, 12f, pal)
        val ptsP = displayAltPaint(21f, pal.textPrimary, bold = true, align = Paint.Align.CENTER)
        c.drawText("${team.points} PTS", pillRect.centerX(), baselineForCenterY(rowCenterY, ptsP), ptsP)
    }

    private fun drawDriverStandingRow(
        c: Canvas,
        rowCenterY: Float,
        drv: DriverInfo,
        pal: ThemePalette,
        canvasW: Int = 1080,
        showTeam: Boolean = true
    ) {
        val posP = displayPaint(27f, pal.textPrimary)
        c.drawText("${drv.position}", 28f, baselineForCenterY(rowCenterY, posP), posP)
        val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = drv.teamColorHex.toInt() }
        c.drawRoundRect(RectF(72f, rowCenterY - 18f, 80f, rowCenterY + 18f), 3f, 3f, bar)

        val firstP = displayAltPaint(24f, pal.textPrimary, bold = false, skewX = -0.18f)
        val firstStr = "${drv.givenName} "
        c.drawText(firstStr, 100f, baselineForCenterY(rowCenterY, firstP), firstP)
        val firstW = firstP.measureText(firstStr)

        val lastP = displayPaint(25f, pal.textPrimary)
        val lastStr = drv.familyName.uppercase(Locale.US)
        c.drawText(lastStr, 100f + firstW, baselineForCenterY(rowCenterY, lastP), lastP)
        val lastW = lastP.measureText(lastStr)

        if (showTeam) {
            val teamP = displayAltPaint(19f, pal.textSecondary, bold = true)
            c.drawText(drv.constructorName, 100f + firstW + lastW + 16f, baselineForCenterY(rowCenterY, teamP), teamP)
        }

        val pillRight = canvasW - 26f
        val pillLeft = pillRight - 166f
        val pillRect = RectF(pillLeft, rowCenterY - 21f, pillRight, rowCenterY + 21f)
        drawPill(c, pillRect, 12f, pal)
        val ptsP = displayAltPaint(21f, pal.textPrimary, bold = true, align = Paint.Align.CENTER)
        c.drawText("${drv.points} PTS", pillRect.centerX(), baselineForCenterY(rowCenterY, ptsP), ptsP)
    }

    /** Crisp vector weather icon (sun, partly cloudy, cloud, rain) matching OG Monaco style */
    private fun drawWeatherIcon(c: Canvas, cx: Float, cy: Float, weatherCode: Int, isLight: Boolean) {
        val cloudColor = if (isLight) 0xFF666666.toInt() else 0xFFE6E6E6.toInt()
        when {
            weatherCode == 0 || weatherCode == 1 -> {
                // Sunny icon
                val sun = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFC107.toInt() }
                c.drawCircle(cx, cy, 9f, sun)
                val ray = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFFFC107.toInt()
                    strokeWidth = 2.6f
                    strokeCap = Paint.Cap.ROUND
                }
                for (i in 0 until 8) {
                    val ang = Math.toRadians(i * 45.0)
                    val x1 = (cx + Math.cos(ang) * 12.5).toFloat()
                    val y1 = (cy + Math.sin(ang) * 12.5).toFloat()
                    val x2 = (cx + Math.cos(ang) * 16.5).toFloat()
                    val y2 = (cy + Math.sin(ang) * 16.5).toFloat()
                    c.drawLine(x1, y1, x2, y2, ray)
                }
            }
            weatherCode >= 51 -> {
                // Rain cloud icon
                val cloud = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cloudColor }
                c.drawRoundRect(RectF(cx - 14f, cy - 6f, cx + 14f, cy + 5f), 5f, 5f, cloud)
                c.drawCircle(cx - 5f, cy - 5f, 6.5f, cloud)
                c.drawCircle(cx + 4f, cy - 7f, 8f, cloud)
                val drop = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF4FC3F7.toInt()
                    strokeWidth = 2.4f
                    strokeCap = Paint.Cap.ROUND
                }
                c.drawLine(cx - 7f, cy + 9f, cx - 9f, cy + 14f, drop)
                c.drawLine(cx, cy + 9f, cx - 2f, cy + 14f, drop)
                c.drawLine(cx + 7f, cy + 9f, cx + 5f, cy + 14f, drop)
            }
            else -> {
                // Clean overcast / cloudy icon
                val cloud = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cloudColor }
                c.drawRoundRect(RectF(cx - 15f, cy - 2f, cx + 15f, cy + 10f), 6f, 6f, cloud)
                c.drawCircle(cx - 5f, cy - 1f, 7f, cloud)
                c.drawCircle(cx + 4f, cy - 4f, 8.5f, cloud)
            }
        }
    }

    /** Crisp flat rounded-rectangle vector flag so flags never misalign or blur like emojis */
    private fun drawCountryFlag(c: Canvas, rect: RectF, country: String) {
        val save = c.save()
        val clip = Path().apply { addRoundRect(rect, 4f, 4f, Path.Direction.CW) }
        c.clipPath(clip)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val w = rect.width()
        val h = rect.height()
        when (country.lowercase(Locale.US)) {
            "monaco" -> {
                p.color = 0xFFCE1126.toInt(); c.drawRect(rect.left, rect.top, rect.right, rect.top + h / 2f, p)
                p.color = Color.WHITE; c.drawRect(rect.left, rect.top + h / 2f, rect.right, rect.bottom, p)
            }
            "bahrain" -> {
                p.color = Color.WHITE; c.drawRect(rect.left, rect.top, rect.left + w * 0.34f, rect.bottom, p)
                p.color = 0xFFCE1126.toInt(); c.drawRect(rect.left + w * 0.34f, rect.top, rect.right, rect.bottom, p)
            }
            "qatar" -> {
                p.color = Color.WHITE; c.drawRect(rect.left, rect.top, rect.left + w * 0.34f, rect.bottom, p)
                p.color = 0xFF8A1538.toInt(); c.drawRect(rect.left + w * 0.34f, rect.top, rect.right, rect.bottom, p)
            }
            "austria" -> {
                p.color = 0xFFED2939.toInt(); c.drawRect(rect.left, rect.top, rect.right, rect.top + h / 3f, p)
                p.color = Color.WHITE; c.drawRect(rect.left, rect.top + h / 3f, rect.right, rect.top + 2 * h / 3f, p)
                p.color = 0xFFED2939.toInt(); c.drawRect(rect.left, rect.top + 2 * h / 3f, rect.right, rect.bottom, p)
            }
            "italy" -> {
                p.color = 0xFF009246.toInt(); c.drawRect(rect.left, rect.top, rect.left + w / 3f, rect.bottom, p)
                p.color = Color.WHITE; c.drawRect(rect.left + w / 3f, rect.top, rect.left + 2 * w / 3f, rect.bottom, p)
                p.color = 0xFFCE2B37.toInt(); c.drawRect(rect.left + 2 * w / 3f, rect.top, rect.right, rect.bottom, p)
            }
            "belgium" -> {
                p.color = 0xFF000000.toInt(); c.drawRect(rect.left, rect.top, rect.left + w / 3f, rect.bottom, p)
                p.color = 0xFFFAE042.toInt(); c.drawRect(rect.left + w / 3f, rect.top, rect.left + 2 * w / 3f, rect.bottom, p)
                p.color = 0xFFED2939.toInt(); c.drawRect(rect.left + 2 * w / 3f, rect.top, rect.right, rect.bottom, p)
            }
            "hungary" -> {
                p.color = 0xFFCD2A3E.toInt(); c.drawRect(rect.left, rect.top, rect.right, rect.top + h / 3f, p)
                p.color = Color.WHITE; c.drawRect(rect.left, rect.top + h / 3f, rect.right, rect.top + 2 * h / 3f, p)
                p.color = 0xFF436F4D.toInt(); c.drawRect(rect.left, rect.top + 2 * h / 3f, rect.right, rect.bottom, p)
            }
            "netherlands" -> {
                p.color = 0xFFAE1C28.toInt(); c.drawRect(rect.left, rect.top, rect.right, rect.top + h / 3f, p)
                p.color = Color.WHITE; c.drawRect(rect.left, rect.top + h / 3f, rect.right, rect.top + 2 * h / 3f, p)
                p.color = 0xFF21468B.toInt(); c.drawRect(rect.left, rect.top + 2 * h / 3f, rect.right, rect.bottom, p)
            }
            "spain" -> {
                p.color = 0xFFAA151B.toInt(); c.drawRect(rect, p)
                p.color = 0xFFF1BF00.toInt(); c.drawRect(rect.left, rect.top + h * 0.25f, rect.right, rect.top + h * 0.75f, p)
            }
            "japan" -> {
                p.color = Color.WHITE; c.drawRect(rect, p)
                p.color = 0xFFBC002D.toInt(); c.drawCircle(rect.centerX(), rect.centerY(), h * 0.3f, p)
            }
            "china" -> {
                p.color = 0xFFDE2910.toInt(); c.drawRect(rect, p)
                p.color = 0xFFFFDE00.toInt(); c.drawCircle(rect.left + w * 0.26f, rect.top + h * 0.36f, h * 0.14f, p)
            }
            "singapore" -> {
                p.color = 0xFFEF3340.toInt(); c.drawRect(rect.left, rect.top, rect.right, rect.top + h / 2f, p)
                p.color = Color.WHITE; c.drawRect(rect.left, rect.top + h / 2f, rect.right, rect.bottom, p)
            }
            "portugal" -> {
                p.color = 0xFF006600.toInt(); c.drawRect(rect.left, rect.top, rect.left + w * 0.4f, rect.bottom, p)
                p.color = 0xFFFF0000.toInt(); c.drawRect(rect.left + w * 0.4f, rect.top, rect.right, rect.bottom, p)
                p.color = 0xFFFFCC00.toInt(); c.drawCircle(rect.left + w * 0.4f, rect.centerY(), h * 0.18f, p)
            }
            "canada" -> {
                p.color = 0xFFFF0000.toInt(); c.drawRect(rect, p)
                p.color = Color.WHITE; c.drawRect(rect.left + w * 0.25f, rect.top, rect.left + w * 0.75f, rect.bottom, p)
                p.color = 0xFFFF0000.toInt(); c.drawCircle(rect.centerX(), rect.centerY(), h * 0.2f, p)
            }
            "mexico" -> {
                p.color = 0xFF006847.toInt(); c.drawRect(rect.left, rect.top, rect.left + w / 3f, rect.bottom, p)
                p.color = Color.WHITE; c.drawRect(rect.left + w / 3f, rect.top, rect.left + 2 * w / 3f, rect.bottom, p)
                p.color = 0xFFCE1126.toInt(); c.drawRect(rect.left + 2 * w / 3f, rect.top, rect.right, rect.bottom, p)
            }
            "brazil" -> {
                p.color = 0xFF009B3A.toInt(); c.drawRect(rect, p)
                val diamond = Path().apply {
                    moveTo(rect.centerX(), rect.top + h * 0.16f)
                    lineTo(rect.right - w * 0.14f, rect.centerY())
                    lineTo(rect.centerX(), rect.bottom - h * 0.16f)
                    lineTo(rect.left + w * 0.14f, rect.centerY())
                    close()
                }
                p.color = 0xFFFEDF00.toInt(); c.drawPath(diamond, p)
                p.color = 0xFF002776.toInt(); c.drawCircle(rect.centerX(), rect.centerY(), h * 0.18f, p)
            }
            "uae", "united arab emirates" -> {
                p.color = 0xFF00732F.toInt(); c.drawRect(rect.left, rect.top, rect.right, rect.top + h / 3f, p)
                p.color = Color.WHITE; c.drawRect(rect.left, rect.top + h / 3f, rect.right, rect.top + 2 * h / 3f, p)
                p.color = 0xFF000000.toInt(); c.drawRect(rect.left, rect.top + 2 * h / 3f, rect.right, rect.bottom, p)
                p.color = 0xFFFF0000.toInt(); c.drawRect(rect.left, rect.top, rect.left + w * 0.25f, rect.bottom, p)
            }
            "azerbaijan" -> {
                p.color = 0xFF00B5E2.toInt(); c.drawRect(rect.left, rect.top, rect.right, rect.top + h / 3f, p)
                p.color = 0xFFEF3340.toInt(); c.drawRect(rect.left, rect.top + h / 3f, rect.right, rect.top + 2 * h / 3f, p)
                p.color = 0xFF509E2F.toInt(); c.drawRect(rect.left, rect.top + 2 * h / 3f, rect.right, rect.bottom, p)
            }
            "saudi arabia" -> {
                p.color = 0xFF006C35.toInt(); c.drawRect(rect, p)
                p.color = Color.WHITE; c.drawRect(rect.left + w * 0.2f, rect.centerY() + h * 0.12f, rect.right - w * 0.2f, rect.centerY() + h * 0.2f, p)
            }
            "turkey" -> {
                p.color = 0xFFE30A17.toInt(); c.drawRect(rect, p)
                p.color = Color.WHITE; c.drawCircle(rect.left + w * 0.38f, rect.centerY(), h * 0.24f, p)
                p.color = 0xFFE30A17.toInt(); c.drawCircle(rect.left + w * 0.44f, rect.centerY(), h * 0.19f, p)
            }
            "uk", "united kingdom", "great britain" -> {
                p.color = 0xFF012169.toInt(); c.drawRect(rect, p)
                p.color = Color.WHITE
                c.drawRect(rect.left, rect.centerY() - h * 0.18f, rect.right, rect.centerY() + h * 0.18f, p)
                c.drawRect(rect.centerX() - w * 0.12f, rect.top, rect.centerX() + w * 0.12f, rect.bottom, p)
                p.color = 0xFFC8102E.toInt()
                c.drawRect(rect.left, rect.centerY() - h * 0.1f, rect.right, rect.centerY() + h * 0.1f, p)
                c.drawRect(rect.centerX() - w * 0.065f, rect.top, rect.centerX() + w * 0.065f, rect.bottom, p)
            }
            "usa", "united states" -> {
                p.color = Color.WHITE; c.drawRect(rect, p)
                p.color = 0xFFB22234.toInt()
                for (i in 0..6 step 2) {
                    val sy = rect.top + (i / 7f) * h
                    c.drawRect(rect.left, sy, rect.right, sy + h / 7f, p)
                }
                p.color = 0xFF3C3B6E.toInt(); c.drawRect(rect.left, rect.top, rect.left + w * 0.45f, rect.top + h * 0.54f, p)
            }
            "australia" -> {
                p.color = 0xFF00008B.toInt(); c.drawRect(rect, p)
                p.color = Color.WHITE; c.drawRect(rect.left, rect.top + h * 0.2f, rect.left + w * 0.45f, rect.top + h * 0.34f, p)
                c.drawRect(rect.left + w * 0.18f, rect.top, rect.left + w * 0.27f, rect.top + h * 0.54f, p)
                p.color = 0xFFFF0000.toInt(); c.drawRect(rect.left, rect.top + h * 0.23f, rect.left + w * 0.45f, rect.top + h * 0.31f, p)
                c.drawRect(rect.left + w * 0.2f, rect.top, rect.left + w * 0.25f, rect.top + h * 0.54f, p)
            }
            else -> {
                p.color = 0xFFE10600.toInt(); c.drawRect(rect, p)
            }
        }
        c.restoreToCount(save)
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
            color = 0x44FFFFFF
        }
        c.drawRoundRect(rect, 4f, 4f, border)
    }

    /** Sleek aerodynamic side-profile F1 car illustration tinted with the constructor's color */
    private fun drawStylizedF1Car(c: Canvas, cx: Float, cy: Float, color: Int) {
        val baseY = cy + 36f
        val leftX = cx - 190f
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        val accent = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = 0xFFFFFFFF.toInt(); alpha = 60 }
        val carbon = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = 0xFF141414.toInt() }
        val tire = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = 0xFF121212.toInt() }
        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = 0xFF3A3A3A.toInt(); style = Paint.Style.STROKE; strokeWidth = 4f }
        val hub = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

        // Ground shadow
        c.drawOval(RectF(leftX + 10f, baseY - 4f, leftX + 370f, baseY + 12f), Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.BLACK; alpha = 95
        })

        // Floor / diffuser
        c.drawRoundRect(RectF(leftX + 68f, baseY - 20f, leftX + 322f, baseY - 6f), 4f, 4f, carbon)

        // Rear wing + endplate
        val rearWing = Path().apply {
            moveTo(leftX + 324f, baseY - 20f)
            lineTo(leftX + 344f, baseY - 82f)
            lineTo(leftX + 372f, baseY - 82f)
            lineTo(leftX + 366f, baseY - 60f)
            lineTo(leftX + 342f, baseY - 20f)
            close()
        }
        c.drawPath(rearWing, carbon)
        c.drawRoundRect(RectF(leftX + 344f, baseY - 84f, leftX + 374f, baseY - 72f), 4f, 4f, body)

        // Main chassis / engine cover / sharkfin / nose cone
        val chassis = Path().apply {
            moveTo(leftX + 18f, baseY - 16f) // nose tip
            quadTo(leftX + 64f, baseY - 34f, leftX + 128f, baseY - 42f) // sloping nose
            lineTo(leftX + 168f, baseY - 42f) // cockpit edge
            lineTo(leftX + 196f, baseY - 72f) // airbox front
            lineTo(leftX + 228f, baseY - 74f) // airbox top
            lineTo(leftX + 318f, baseY - 68f) // sharkfin top
            lineTo(leftX + 336f, baseY - 34f) // rear taper
            lineTo(leftX + 326f, baseY - 14f)
            lineTo(leftX + 74f, baseY - 14f)
            close()
        }
        c.drawPath(chassis, body)

        // Subtle sidepod aero highlight
        val sidepod = Path().apply {
            moveTo(leftX + 150f, baseY - 34f)
            quadTo(leftX + 235f, baseY - 48f, leftX + 310f, baseY - 26f)
            lineTo(leftX + 280f, baseY - 18f)
            lineTo(leftX + 148f, baseY - 18f)
            close()
        }
        c.drawPath(sidepod, accent)

        // Cockpit + driver helmet + halo
        c.drawOval(RectF(leftX + 170f, baseY - 64f, leftX + 198f, baseY - 40f), Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.WHITE; alpha = 230
        })
        val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = 0xFF1A1A1A.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 6f
            strokeCap = Paint.Cap.ROUND
        }
        c.drawLine(leftX + 132f, baseY - 42f, leftX + 188f, baseY - 62f, halo)
        c.drawLine(leftX + 188f, baseY - 62f, leftX + 206f, baseY - 54f, halo)

        // Front wing
        c.drawRoundRect(RectF(leftX + 6f, baseY - 16f, leftX + 58f, baseY - 4f), 5f, 5f, carbon)
        c.drawRoundRect(RectF(leftX + 4f, baseY - 26f, leftX + 30f, baseY - 6f), 4f, 4f, body)

        // Rear wheel
        val rwX = leftX + 302f
        val rwY = baseY - 26f
        c.drawCircle(rwX, rwY, 32f, tire)
        c.drawCircle(rwX, rwY, 17f, rim)
        c.drawCircle(rwX, rwY, 7f, hub)

        // Front wheel
        val fwX = leftX + 86f
        val fwY = baseY - 24f
        c.drawCircle(fwX, fwY, 28f, tire)
        c.drawCircle(fwX, fwY, 15f, rim)
        c.drawCircle(fwX, fwY, 6f, hub)
    }

    private fun drawCircuitOutline(c: Canvas, cx: Float, cy: Float, color: Int, raceName: String = "", size: Float = 104f) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = if (size > 140f) 5.2f else 4.2f
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        val pts = if (raceName.isNotBlank()) MediaCache.loadCircuitPoints(raceName) else null
        if (!pts.isNullOrEmpty()) {
            val left = cx - size / 2f
            val top = cy - size / 2f
            val path = Path()
            pts.forEachIndexed { idx, (nx, ny) ->
                val x = left + nx * size
                val y = top + ny * size
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            c.drawPath(path, p)
            return
        }
        val path = Path().apply {
            moveTo(cx - 58f, cy + 18f)
            lineTo(cx - 36f, cy - 24f)
            lineTo(cx + 26f, cy - 28f)
            lineTo(cx + 58f, cy + 4f)
            lineTo(cx + 16f, cy + 26f)
            close()
        }
        c.drawPath(path, p)
    }

    private fun findDriver(snapshot: F1Snapshot, query: String?): DriverInfo? {
        if (query.isNullOrBlank()) return snapshot.drivers.firstOrNull()
        val q = query.trim()
        return snapshot.drivers.firstOrNull { it.id.equals(q, ignoreCase = true) }
            ?: snapshot.drivers.firstOrNull {
                it.familyName.equals(q, ignoreCase = true) ||
                    it.code.equals(q, ignoreCase = true) ||
                    it.id.contains(q, ignoreCase = true)
            }
            ?: snapshot.drivers.firstOrNull()
    }

    private fun findTeam(snapshot: F1Snapshot, query: String?): TeamInfo? {
        if (query.isNullOrBlank()) return snapshot.teams.firstOrNull()
        val q = query.trim()
        return snapshot.teams.firstOrNull { it.id.equals(q, ignoreCase = true) }
            ?: snapshot.teams.firstOrNull {
                it.shortName.equals(q, ignoreCase = true) ||
                    it.name.contains(q, ignoreCase = true) ||
                    it.id.contains(q, ignoreCase = true)
            }
            ?: snapshot.teams.firstOrNull()
    }

    private fun blendAlpha(rgb: Int, alphaByte: Int): Int =
        (rgb and 0x00FFFFFF) or (alphaByte shl 24)

    private fun computeCountdown(isoUtc: String?): Triple<Long, Long, Long> {
        if (isoUtc.isNullOrBlank()) return Triple(0, 0, 0)
        return runCatching {
            val target = Instant.parse(isoUtc)
            val diff = Duration.between(Instant.now(), target)
            if (diff.isNegative) Triple(0L, 0L, 0L)
            else {
                val days = diff.toDays()
                val hrs = diff.toHours() % 24
                val mins = diff.toMinutes() % 60
                Triple(days, hrs, mins)
            }
        }.getOrDefault(Triple(0, 0, 0))
    }

    private fun formatSessionTime(isoUtc: String, use24h: Boolean): String = runCatching {
        val instant = Instant.parse(isoUtc)
        val local = instant.atZone(ZoneId.systemDefault()).toLocalTime()
        val pattern = if (use24h) "HH:mm" else "h:mm a"
        local.format(DateTimeFormatter.ofPattern(pattern, Locale.US))
    }.getOrDefault("--:--")
}
