package com.widgetify.app.widgets

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.widgetify.app.data.DriverInfo
import com.widgetify.app.data.F1Repository
import com.widgetify.app.data.F1Snapshot
import com.widgetify.app.data.TeamInfo
import com.widgetify.app.data.WidgetConfig
import com.widgetify.app.data.WidgetPrefs
import com.widgetify.app.data.WidgetTheme
import com.widgetify.app.ui.WidgetifyColors
import com.widgetify.app.ui.WidgetifyTheme

data class ConfigScreenSpec(
    val needsDriver: Boolean = false,
    val needsTeam: Boolean = false,
    val showThemes: Boolean = true,
    val show24h: Boolean = false,
    val showCountdownToggle: Boolean = false,
    val showWeatherToggle: Boolean = false,
    val showFahrenheitToggle: Boolean = false,
    val showBackgroundToggle: Boolean = false,
    val showDarkFontToggle: Boolean = false
)

abstract class BaseWidgetConfigActivity : ComponentActivity() {
    abstract val spec: ConfigScreenSpec
    abstract fun renderWidget(config: WidgetConfig, snapshot: F1Snapshot): Bitmap

    open fun updatePlacedWidget(appWidgetId: Int) {
        WidgetUpdater.updateSingleWidget(this, appWidgetId, this::class.java, ::renderWidget)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        setResult(RESULT_CANCELED)
        val initial = WidgetPrefs.loadConfig(this, appWidgetId)
        val snapshot = F1Repository.getCachedSnapshot(this)

        setContent {
            WidgetifyTheme {
                CustomizeScreen(
                    spec = spec,
                    initial = initial,
                    snapshot = snapshot,
                    onSave = { updated ->
                        WidgetPrefs.saveConfig(this, updated)
                        updatePlacedWidget(appWidgetId)
                        val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        setResult(RESULT_OK, resultValue)
                        finish()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomizeScreen(
    spec: ConfigScreenSpec,
    initial: WidgetConfig,
    snapshot: F1Snapshot,
    onSave: (WidgetConfig) -> Unit
) {
    var config by remember { mutableStateOf(initial) }
    var showDriverPicker by remember { mutableStateOf(false) }
    var showTeamPicker by remember { mutableStateOf(false) }

    val selectedDriver: DriverInfo? = snapshot.drivers.firstOrNull { it.id == config.driverId }
    val selectedTeam: TeamInfo? = snapshot.teams.firstOrNull { it.id == config.teamId }

    val canSave = (!spec.needsDriver || selectedDriver != null) && (!spec.needsTeam || selectedTeam != null)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WidgetifyColors.BgDark)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "CUSTOMIZE",
                fontFamily = com.widgetify.app.ui.WidgetifyFonts.Display,
                color = WidgetifyColors.TextPrimary,
                fontSize = 18.sp,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(top = 12.dp, bottom = 24.dp)
            )

            if (spec.needsDriver) {
                SectionLabel("DRIVER SELECTION")
                Spacer(modifier = Modifier.height(10.dp))
                PickerCard(
                    text = selectedDriver?.let { "#${it.number}  ${it.givenName} ${it.familyName}  ${it.flagEmoji}" }
                        ?: "Not selected",
                    isPlaceholder = selectedDriver == null,
                    accentColor = selectedDriver?.let { Color(it.teamColorHex) },
                    onClick = { showDriverPicker = true }
                )
                Spacer(modifier = Modifier.height(24.dp))
            }

            if (spec.needsTeam) {
                SectionLabel("TEAM SELECTION")
                Spacer(modifier = Modifier.height(10.dp))
                PickerCard(
                    text = selectedTeam?.shortName ?: "Not selected",
                    isPlaceholder = selectedTeam == null,
                    accentColor = selectedTeam?.let { Color(it.colorHex) },
                    onClick = { showTeamPicker = true }
                )
                Spacer(modifier = Modifier.height(24.dp))
            }

            val hasSettings = spec.show24h || spec.showCountdownToggle || spec.showWeatherToggle ||
                spec.showFahrenheitToggle || spec.showBackgroundToggle || spec.showDarkFontToggle
            if (hasSettings) {
                SectionLabel("SETTINGS")
                Spacer(modifier = Modifier.height(8.dp))
                if (spec.show24h) {
                    SettingSwitchRow(
                        title = "24h format",
                        subtitle = "Toggle 12/24h format",
                        checked = config.use24h,
                        onCheckedChange = { config = config.copy(use24h = it) }
                    )
                }
                if (spec.showCountdownToggle) {
                    SettingSwitchRow(
                        title = "Show countdown",
                        subtitle = "Will show track layout if disabled",
                        checked = config.showCountdown,
                        onCheckedChange = { config = config.copy(showCountdown = it) }
                    )
                }
                if (spec.showWeatherToggle) {
                    SettingSwitchRow(
                        title = "Show weather",
                        subtitle = "Show weather for Qualifying and GP sessions",
                        checked = config.showWeather,
                        onCheckedChange = { config = config.copy(showWeather = it) }
                    )
                }
                if (spec.showFahrenheitToggle) {
                    SettingSwitchRow(
                        title = "Use Fahrenheit",
                        subtitle = "Show temperature in Fahrenheit",
                        checked = config.useFahrenheit,
                        onCheckedChange = { config = config.copy(useFahrenheit = it) }
                    )
                }
                if (spec.showBackgroundToggle) {
                    SettingSwitchRow(
                        title = "Show background",
                        subtitle = "Show a transparent background behind widget",
                        checked = config.showBackground,
                        onCheckedChange = { config = config.copy(showBackground = it) }
                    )
                }
                if (spec.showDarkFontToggle) {
                    SettingSwitchRow(
                        title = "Dark font",
                        subtitle = "Use a dark font, easier to read on a light wallpaper",
                        checked = config.darkFont,
                        onCheckedChange = { config = config.copy(darkFont = it) }
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            if (spec.showThemes) {
                SectionLabel("THEME SELECTION")
                Spacer(modifier = Modifier.height(12.dp))
                WidgetTheme.entries.forEach { theme ->
                    ThemeRadioRow(
                        theme = theme,
                        selected = config.theme == theme,
                        onClick = { config = config.copy(theme = theme) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = { onSave(config) },
            enabled = canSave,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = WidgetifyColors.F1Red,
                disabledContainerColor = Color(0xFF282828),
                contentColor = Color.White,
                disabledContentColor = Color(0xFF8E8E8E)
            )
        ) {
            Text("Save", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }

    if (showDriverPicker) {
        ModalBottomSheet(
            onDismissRequest = { showDriverPicker = false },
            containerColor = WidgetifyColors.SurfaceDark
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        "Select Driver",
                        color = WidgetifyColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                items(snapshot.drivers) { drv ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                config = config.copy(driverId = drv.id)
                                showDriverPicker = false
                            },
                        color = WidgetifyColors.SurfaceElevated
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(28.dp)
                                    .background(Color(drv.teamColorHex), RoundedCornerShape(2.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "#${drv.number}",
                                color = Color(drv.teamColorHex),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                modifier = Modifier.width(40.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${drv.givenName} ${drv.familyName} ${drv.flagEmoji}",
                                    color = WidgetifyColors.TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${drv.constructorName} • P${drv.position} (${drv.points} PTS)",
                                    color = WidgetifyColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    if (showTeamPicker) {
        ModalBottomSheet(
            onDismissRequest = { showTeamPicker = false },
            containerColor = WidgetifyColors.SurfaceDark
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        "Select Team",
                        color = WidgetifyColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                items(snapshot.teams) { team ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                config = config.copy(teamId = team.id)
                                showTeamPicker = false
                            },
                        color = WidgetifyColors.SurfaceElevated
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(5.dp)
                                    .height(28.dp)
                                    .background(Color(team.colorHex), RoundedCornerShape(2.dp))
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = team.shortName,
                                    color = WidgetifyColors.TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = "P${team.position} • ${team.points} PTS",
                                    color = WidgetifyColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        fontFamily = com.widgetify.app.ui.WidgetifyFonts.Display,
        color = Color(0xFFD0D0D0),
        fontSize = 11.5.sp,
        letterSpacing = 0.2.sp
    )
}

@Composable
private fun PickerCard(
    text: String,
    isPlaceholder: Boolean,
    accentColor: Color?,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF262626)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (accentColor != null) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Text(
                    text = text,
                    color = if (isPlaceholder) WidgetifyColors.TextSecondary else WidgetifyColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = if (isPlaceholder) FontWeight.Normal else FontWeight.SemiBold
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = WidgetifyColors.TextSecondary
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, color = WidgetifyColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, color = WidgetifyColors.TextSecondary, fontSize = 13.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = WidgetifyColors.F1Red,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFF2E2E2E),
                uncheckedBorderColor = Color(0xFF424242)
            )
        )
    }
}

@Composable
private fun ThemeRadioRow(
    theme: WidgetTheme,
    selected: Boolean,
    onClick: () -> Unit
) {
    val swatchColor = when (theme) {
        WidgetTheme.DEFAULT -> Color(0xFF3E3E3E)
        WidgetTheme.FORMULA_1 -> Color(0xFF1A1A1A)
        WidgetTheme.DARK -> Color(0xFF000000)
        WidgetTheme.LIGHT -> Color(0xFFEBEBEB)
        WidgetTheme.TRANSLUCENT -> Color(0xFF4A4A4A)
        WidgetTheme.TRANSPARENT -> Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .border(
                    width = if (selected) 2.5.dp else 1.5.dp,
                    color = if (selected) WidgetifyColors.F1Red else Color(0xFF4A4A4A),
                    shape = CircleShape
                )
                .padding(4.dp)
                .clip(CircleShape)
                .background(swatchColor)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = theme.label,
            color = WidgetifyColors.TextPrimary,
            fontSize = 16.sp
        )
    }
}
