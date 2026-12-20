package com.widgetify.app.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.widgetify.app.data.F1Repository
import com.widgetify.app.data.F1Snapshot
import com.widgetify.app.data.RemoteConfig
import com.widgetify.app.data.RemoteConfigManager
import com.widgetify.app.data.WidgetConfig
import com.widgetify.app.data.WidgetTheme
import com.widgetify.app.widgets.WidgetRenderer
import com.widgetify.app.widgets.driver.DriverWidgetReceiver
import com.widgetify.app.widgets.lastrace.LastRaceWidgetReceiver
import com.widgetify.app.widgets.nextrace.NextRoundWidgetReceiver
import com.widgetify.app.widgets.team.TeamWidgetReceiver
import com.widgetify.app.widgets.transparent.TransparentCountdownWidgetReceiver
import com.widgetify.app.widgets.transparent.TransparentDriverWidgetReceiver
import com.widgetify.app.widgets.transparent.TransparentTeamWidgetReceiver
import com.widgetify.app.widgets.wcc.WccWidgetReceiver
import com.widgetify.app.widgets.wdc.WdcWidgetReceiver

private data class WidgetItemSpec(
    val title: String,
    val description: String,
    val receiverClass: Class<*>,
    val previewType: PreviewType
)

private enum class PreviewType {
    DRIVER, TEAM, NEXT_RACE, LAST_SESSION, WCC, WDC, TRANS_DRIVER, TRANS_TEAM, TRANS_RACE
}

@Composable
fun WidgetsTab(
    modifier: Modifier = Modifier,
    refreshKey: Int = 0
) {
    val context = LocalContext.current
    var showLockStarInfo by remember { mutableStateOf(false) }

    val (snapshot, remoteCfg) = remember(refreshKey) {
        WidgetRenderer.initFonts(context)
        F1Repository.getCachedSnapshot(context) to RemoteConfigManager.get(context)
    }

    val freeWidgets = remember {
        listOf(
            WidgetItemSpec("Driver widget", "Displays current driver standings and points", DriverWidgetReceiver::class.java, PreviewType.DRIVER),
            WidgetItemSpec("Team widget", "Displays current team standings and points", TeamWidgetReceiver::class.java, PreviewType.TEAM),
            WidgetItemSpec("Next race widget", "Countdown to next race with session timings", NextRoundWidgetReceiver::class.java, PreviewType.NEXT_RACE)
        )
    }
    val premiumWidgets = remember {
        listOf(
            WidgetItemSpec("Last session widget", "Previous session results (FP1,FP2,..) with timing or points", LastRaceWidgetReceiver::class.java, PreviewType.LAST_SESSION),
            WidgetItemSpec("WCC widget", "Detailed constructor championship standings with points", WccWidgetReceiver::class.java, PreviewType.WCC),
            WidgetItemSpec("WDC widget", "Detailed driver championship standings with points", WdcWidgetReceiver::class.java, PreviewType.WDC)
        )
    }
    val transparentWidgets = remember {
        listOf(
            WidgetItemSpec("Driver widget", "Minimalistic driver widget for lockscreen", TransparentDriverWidgetReceiver::class.java, PreviewType.TRANS_DRIVER),
            WidgetItemSpec("Team widget", "Minimalistic team widget for lockscreen", TransparentTeamWidgetReceiver::class.java, PreviewType.TRANS_TEAM),
            WidgetItemSpec("Next race widget", "Minimalistic race countdown for lockscreen", TransparentCountdownWidgetReceiver::class.java, PreviewType.TRANS_RACE)
        )
    }

    var thumbnails by remember { mutableStateOf<Map<PreviewType, ImageBitmap>>(emptyMap()) }

    LaunchedEffect(refreshKey, remoteCfg.previewDriverId, remoteCfg.previewTeamId) {
        val rendered = withContext(Dispatchers.Default) {
            val cfg = WidgetConfig(
                appWidgetId = -1,
                driverId = remoteCfg.previewDriverId,
                teamId = remoteCfg.previewTeamId,
                theme = WidgetTheme.DEFAULT,
                use24h = false,
                showCountdown = true,
                showWeather = true,
                useFahrenheit = false,
                showBackground = true,
                darkFont = false
            )
            PreviewType.entries.associateWith { type ->
                val full = when (type) {
                    PreviewType.DRIVER -> WidgetRenderer.renderDriverWidget(cfg, snapshot)
                    PreviewType.TEAM -> WidgetRenderer.renderTeamWidget(cfg, snapshot)
                    PreviewType.NEXT_RACE -> WidgetRenderer.renderNextRaceWidget(cfg, snapshot)
                    PreviewType.LAST_SESSION -> WidgetRenderer.renderLastSessionWidget(cfg, snapshot)
                    PreviewType.WCC -> WidgetRenderer.renderWccWidget(cfg, snapshot)
                    PreviewType.WDC -> WidgetRenderer.renderWdcWidget(cfg, snapshot)
                    PreviewType.TRANS_DRIVER -> WidgetRenderer.renderTransparentDriverWidget(cfg, snapshot)
                    PreviewType.TRANS_TEAM -> WidgetRenderer.renderTransparentTeamWidget(cfg, snapshot)
                    PreviewType.TRANS_RACE -> WidgetRenderer.renderTransparentCountdownWidget(cfg, snapshot)
                }
                val maxDim = 240f
                val scale = minOf(maxDim / full.width, maxDim / full.height, 1f)
                val scaled = if (scale < 1f) {
                    android.graphics.Bitmap.createScaledBitmap(
                        full,
                        (full.width * scale).toInt().coerceAtLeast(1),
                        (full.height * scale).toInt().coerceAtLeast(1),
                        true
                    ).also { full.recycle() }
                } else full
                scaled.asImageBitmap()
            }
        }
        thumbnails = rendered
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(WidgetifyColors.BgDark),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "hdr_widgets") {
            Text(
                text = "WIDGETS",
                fontFamily = WidgetifyFonts.Display,
                color = WidgetifyColors.TextPrimary,
                fontSize = 18.sp,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(top = 6.dp, bottom = 14.dp)
            )
        }

        item(key = "hdr_essential") {
            SectionHeader("ESSENTIAL WIDGETS")
        }
        items(freeWidgets.size, key = { "free_$it" }) { index ->
            val item = freeWidgets[index]
            WidgetCard(item = item, thumbnail = thumbnails[item.previewType]) {
                pinWidget(context, item.receiverClass)
            }
        }

        item(key = "hdr_standings") {
            Spacer(modifier = Modifier.height(14.dp))
            SectionHeader("STANDINGS & RESULTS")
        }
        items(premiumWidgets.size, key = { "prem_$it" }) { index ->
            val item = premiumWidgets[index]
            WidgetCard(item = item, thumbnail = thumbnails[item.previewType]) {
                pinWidget(context, item.receiverClass)
            }
        }

        item(key = "hdr_min") {
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MINIMALISTIC WIDGETS",
                        fontFamily = WidgetifyFonts.Display,
                        color = Color(0xFFD0D0D0),
                        fontSize = 11.5.sp,
                        letterSpacing = 0.2.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "(Made for Samsung Goodlock/LockStar)",
                        fontFamily = WidgetifyFonts.Body,
                        color = WidgetifyColors.TextSecondary,
                        fontSize = 14.sp
                    )
                }
                IconButton(onClick = { showLockStarInfo = true }) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Transparent widget info",
                        tint = WidgetifyColors.TextPrimary
                    )
                }
            }
        }
        items(transparentWidgets.size, key = { "min_$it" }) { index ->
            val item = transparentWidgets[index]
            WidgetCard(item = item, thumbnail = thumbnails[item.previewType]) {
                pinWidget(context, item.receiverClass)
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showLockStarInfo) {
        AlertDialog(
            onDismissRequest = { showLockStarInfo = false },
            containerColor = WidgetifyColors.SurfaceDark,
            titleContentColor = WidgetifyColors.TextPrimary,
            textContentColor = WidgetifyColors.TextSecondary,
            title = { Text("Transparent Lockscreen Widgets", fontFamily = WidgetifyFonts.Display, fontSize = 15.sp) },
            text = {
                Text(
                    "These minimalist transparent widgets are designed for Samsung Good Lock / LockStar and home screens. " +
                        "You can toggle the translucent background and switch between light or dark fonts in each widget's settings.",
                    fontFamily = WidgetifyFonts.Body
                )
            },
            confirmButton = {
                TextButton(onClick = { showLockStarInfo = false }) {
                    Text("Got it", color = WidgetifyColors.F1Red, fontFamily = WidgetifyFonts.Body, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        fontFamily = WidgetifyFonts.Display,
        color = Color(0xFFD0D0D0),
        fontSize = 11.5.sp,
        letterSpacing = 0.2.sp,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}

@Composable
private fun WidgetCard(
    item: WidgetItemSpec,
    thumbnail: ImageBitmap?,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = WidgetifyColors.SurfaceDark
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WidgetThumbnail(thumbnail = thumbnail)
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    fontFamily = WidgetifyFonts.DisplayAlt,
                    fontWeight = FontWeight.Bold,
                    color = WidgetifyColors.TextPrimary,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = item.description,
                    fontFamily = WidgetifyFonts.Body,
                    color = WidgetifyColors.TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 19.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.NorthEast,
                contentDescription = "Add widget",
                tint = WidgetifyColors.TextPrimary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun WidgetThumbnail(thumbnail: ImageBitmap?) {
    Box(
        modifier = Modifier
            .size(74.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF141414)),
        contentAlignment = Alignment.Center
    ) {
        if (thumbnail != null) {
            Image(
                bitmap = thumbnail,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private fun pinWidget(context: Context, receiverClass: Class<*>) {
    val manager = AppWidgetManager.getInstance(context)
    val provider = ComponentName(context, receiverClass)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
        manager.requestPinAppWidget(provider, null, null)
    } else {
        Toast.makeText(
            context,
            "Long-press your home screen and add Widgetify from the Widgets menu.",
            Toast.LENGTH_LONG
        ).show()
    }
}
