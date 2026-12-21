package com.widgetify.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.widgetify.app.BuildConfig
import com.widgetify.app.data.F1Repository
import com.widgetify.app.data.WidgetPrefs
import com.widgetify.app.notifications.RaceNotificationHelper
import com.widgetify.app.updates.UpdateChecker
import com.widgetify.app.widgets.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreTab(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showAbout by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var alertsEnabled by remember { mutableStateOf(RaceNotificationHelper.isEnabled(context)) }
    var doubleTapSettings by remember { mutableStateOf(WidgetPrefs.isDoubleTapSettingsEnabled(context)) }
    var targetAppLabel by remember { mutableStateOf(RaceNotificationHelper.getTargetLabel(context)) }
    var targetAppPkg by remember { mutableStateOf(RaceNotificationHelper.getTargetPackage(context)) }
    var showAppPicker by remember { mutableStateOf(false) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var availableUpdate by remember { mutableStateOf<UpdateChecker.CheckResult.UpdateAvailable?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(WidgetifyColors.BgDark),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "hdr_more") {
            Text(
                text = "MORE",
                fontFamily = WidgetifyFonts.Display,
                color = WidgetifyColors.TextPrimary,
                fontSize = 18.sp,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        item(key = "sync_now") {
            MoreActionCard(
                icon = Icons.Outlined.Refresh,
                title = "Sync F1 Data Now",
                subtitle = "Refresh standings, schedule, and track weather",
                trailing = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                onClick = {
                    Toast.makeText(context, "Syncing live F1 data...", Toast.LENGTH_SHORT).show()
                    scope.launch {
                        val snapshot = F1Repository.refreshFromNetwork(context)
                        WidgetUpdater.updateAllWidgets(context)
                        RaceNotificationHelper.scheduleNextRaceAlerts(context, snapshot)
                        Toast.makeText(context, "All widgets updated!", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "WIDGETS",
                fontFamily = WidgetifyFonts.Display,
                color = WidgetifyColors.TextSecondary,
                fontSize = 11.5.sp,
                letterSpacing = 0.3.sp
            )
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = WidgetifyColors.SurfaceDark
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TouchApp,
                        contentDescription = null,
                        tint = WidgetifyColors.TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Double-tap for settings",
                            fontFamily = WidgetifyFonts.DisplayAlt,
                            fontWeight = FontWeight.Bold,
                            color = WidgetifyColors.TextPrimary,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Double-tap a widget to open its customize screen",
                            fontFamily = WidgetifyFonts.Body,
                            color = WidgetifyColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                    Switch(
                        checked = doubleTapSettings,
                        onCheckedChange = { checked ->
                            doubleTapSettings = checked
                            WidgetPrefs.setDoubleTapSettingsEnabled(context, checked)
                            WidgetUpdater.updateAllWidgets(context)
                        },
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
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "RACE ALERTS",
                fontFamily = WidgetifyFonts.Display,
                color = WidgetifyColors.TextSecondary,
                fontSize = 11.5.sp,
                letterSpacing = 0.3.sp
            )
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = WidgetifyColors.SurfaceDark
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = null,
                        tint = WidgetifyColors.TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Session Notifications",
                            fontFamily = WidgetifyFonts.DisplayAlt,
                            fontWeight = FontWeight.Bold,
                            color = WidgetifyColors.TextPrimary,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "5m before Quali, Sprint Quali, Sprint & GP",
                            fontFamily = WidgetifyFonts.Body,
                            color = WidgetifyColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                    Switch(
                        checked = alertsEnabled,
                        onCheckedChange = { checked ->
                            alertsEnabled = checked
                            RaceNotificationHelper.setEnabled(context, checked)
                            RaceNotificationHelper.scheduleNextRaceAlerts(
                                context,
                                F1Repository.getCachedSnapshot(context)
                            )
                        },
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
        }

        item {
            MoreActionCard(
                icon = Icons.AutoMirrored.Outlined.OpenInNew,
                title = "Open App on Tap",
                subtitle = targetAppLabel,
                trailing = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                onClick = { showAppPicker = true }
            )
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "UPDATES",
                fontFamily = WidgetifyFonts.Display,
                color = WidgetifyColors.TextSecondary,
                fontSize = 11.5.sp,
                letterSpacing = 0.3.sp
            )
        }

        item {
            MoreActionCard(
                icon = Icons.Outlined.SystemUpdate,
                title = "Check for Updates",
                subtitle = if (checkingUpdate) "Checking GitHub releases..." else "Current version: ${BuildConfig.VERSION_NAME}",
                trailing = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                onClick = {
                    if (checkingUpdate) return@MoreActionCard
                    checkingUpdate = true
                    scope.launch {
                        val result = UpdateChecker.checkForUpdates()
                        checkingUpdate = false
                        when (result) {
                            UpdateChecker.CheckResult.RepoNotConfigured -> {
                                Toast.makeText(
                                    context,
                                    "GitHub repo not linked yet — add it in UpdateChecker.kt once pushed",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                            is UpdateChecker.CheckResult.UpToDate -> {
                                Toast.makeText(context, "You're up to date (v${result.currentVersion})", Toast.LENGTH_SHORT).show()
                            }
                            is UpdateChecker.CheckResult.UpdateAvailable -> {
                                UpdateChecker.showUpdateNotification(
                                    context,
                                    result.latestVersion,
                                    result.releaseNotes
                                )
                                availableUpdate = result
                            }
                            is UpdateChecker.CheckResult.Error -> {
                                Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            )
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "ABOUT",
                fontFamily = WidgetifyFonts.Display,
                color = WidgetifyColors.TextSecondary,
                fontSize = 11.5.sp,
                letterSpacing = 0.3.sp
            )
        }

        item {
            MoreActionCard(
                icon = Icons.Outlined.Info,
                title = "About",
                subtitle = "Open-source F1 widget suite by ${UpdateChecker.DEVELOPER_NAME}",
                trailing = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                onClick = { showAbout = true }
            )
        }

        item {
            MoreActionCard(
                icon = Icons.AutoMirrored.Outlined.List,
                title = "Privacy policy",
                subtitle = "Click to read",
                trailing = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                onClick = { showPrivacy = true }
            )
        }

        item {
            MoreActionCard(
                icon = Icons.Outlined.Layers,
                title = "Version",
                subtitle = BuildConfig.VERSION_NAME,
                trailing = null,
                onClick = {}
            )
        }
    }

    if (showAppPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var installedApps by remember { mutableStateOf<List<RaceNotificationHelper.InstalledApp>?>(null) }
        LaunchedEffect(Unit) {
            installedApps = withContext(Dispatchers.IO) {
                RaceNotificationHelper.listLaunchableApps(context)
            }
        }
        ModalBottomSheet(
            onDismissRequest = { showAppPicker = false },
            sheetState = sheetState,
            containerColor = WidgetifyColors.SurfaceDark
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.75f)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = "Open App on Notification Tap",
                    fontFamily = WidgetifyFonts.DisplayAlt,
                    fontWeight = FontWeight.Bold,
                    color = WidgetifyColors.TextPrimary,
                    fontSize = 17.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                )
                val list = installedApps
                if (list == null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            color = WidgetifyColors.F1Red,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Loading installed apps...",
                            fontFamily = WidgetifyFonts.Body,
                            color = WidgetifyColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "__default__") {
                            val isDefault = targetAppPkg == null
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        targetAppPkg = null
                                        targetAppLabel = "Widgetify (default)"
                                        RaceNotificationHelper.setTargetApp(context, null, null)
                                        showAppPicker = false
                                    },
                                color = if (isDefault) Color(0xFF3A1212) else WidgetifyColors.SurfaceElevated
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "Widgetify (default)",
                                        fontFamily = WidgetifyFonts.DisplayAlt,
                                        fontWeight = FontWeight.Bold,
                                        color = WidgetifyColors.TextPrimary,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "Opens this app when tapped",
                                        fontFamily = WidgetifyFonts.Body,
                                        color = WidgetifyColors.TextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                        items(list, key = { it.packageName }) { app ->
                            val isSelected = app.packageName == targetAppPkg
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        targetAppPkg = app.packageName
                                        targetAppLabel = app.label
                                        RaceNotificationHelper.setTargetApp(context, app.packageName, app.label)
                                        showAppPicker = false
                                        Toast.makeText(context, "Notifications will open ${app.label}", Toast.LENGTH_SHORT).show()
                                    },
                                color = if (isSelected) Color(0xFF3A1212) else WidgetifyColors.SurfaceElevated
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = app.label,
                                        fontFamily = WidgetifyFonts.DisplayAlt,
                                        fontWeight = FontWeight.Bold,
                                        color = WidgetifyColors.TextPrimary,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = app.packageName,
                                        fontFamily = WidgetifyFonts.Body,
                                        color = WidgetifyColors.TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    availableUpdate?.let { update ->
        AlertDialog(
            onDismissRequest = { availableUpdate = null },
            containerColor = WidgetifyColors.SurfaceDark,
            titleContentColor = WidgetifyColors.TextPrimary,
            textContentColor = WidgetifyColors.TextSecondary,
            title = {
                Text(
                    "Update Available — v${update.latestVersion}",
                    fontFamily = WidgetifyFonts.DisplayAlt,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    update.releaseNotes.ifBlank { "A newer version of Widgetify is ready to install." },
                    fontFamily = WidgetifyFonts.Body
                )
            },
            dismissButton = {
                TextButton(onClick = { availableUpdate = null }) {
                    Text("Later", color = WidgetifyColors.TextSecondary, fontFamily = WidgetifyFonts.Body)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    availableUpdate = null
                    UpdateChecker.downloadAndInstallApk(context, update.apkUrl, update.latestVersion)
                    Toast.makeText(context, "Downloading Widgetify v${update.latestVersion}...", Toast.LENGTH_SHORT).show()
                }) {
                    Text("Download", color = WidgetifyColors.F1Red, fontFamily = WidgetifyFonts.Body, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            containerColor = WidgetifyColors.SurfaceDark,
            titleContentColor = WidgetifyColors.TextPrimary,
            textContentColor = WidgetifyColors.TextSecondary,
            title = { Text("About Widgetify", fontFamily = WidgetifyFonts.Display, fontSize = 15.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Widgetify is an open-source Formula 1 home screen & lockscreen widget suite powered by live Jolpica-F1 & Open-Meteo data.",
                        fontFamily = WidgetifyFonts.Body,
                        color = WidgetifyColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    AboutInfoRow(label = "Developer", value = UpdateChecker.DEVELOPER_NAME, onClick = null)
                    AboutInfoRow(
                        label = "GitHub",
                        value = "github.com/${UpdateChecker.GITHUB_OWNER}/${UpdateChecker.GITHUB_REPO}",
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(UpdateChecker.GITHUB_REPO_URL))
                                )
                            }
                        }
                    )
                    AboutInfoRow(
                        label = "Email",
                        value = UpdateChecker.DEVELOPER_EMAIL,
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Email", UpdateChecker.DEVELOPER_EMAIL))
                            Toast.makeText(context, "Copied email", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAbout = false }) {
                    Text("Close", color = WidgetifyColors.F1Red, fontFamily = WidgetifyFonts.Body, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showPrivacy) {
        AlertDialog(
            onDismissRequest = { showPrivacy = false },
            containerColor = WidgetifyColors.SurfaceDark,
            titleContentColor = WidgetifyColors.TextPrimary,
            textContentColor = WidgetifyColors.TextSecondary,
            title = { Text("Privacy Policy", fontFamily = WidgetifyFonts.Display, fontSize = 15.sp) },
            text = {
                Text(
                    "Widgetify is open source and collects zero personal data, analytics, or telemetry. All widget preferences are stored locally on your device.",
                    fontFamily = WidgetifyFonts.Body
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacy = false }) {
                    Text("Close", color = WidgetifyColors.F1Red, fontFamily = WidgetifyFonts.Body, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun AboutInfoRow(label: String, value: String, onClick: (() -> Unit)?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = label.uppercase(),
            fontFamily = WidgetifyFonts.Display,
            color = WidgetifyColors.TextSecondary,
            fontSize = 10.sp,
            letterSpacing = 0.4.sp
        )
        Text(
            text = value,
            fontFamily = WidgetifyFonts.Body,
            color = if (onClick != null) WidgetifyColors.TextPrimary else WidgetifyColors.TextPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun MoreActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailing: ImageVector?,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = WidgetifyColors.SurfaceDark
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = WidgetifyColors.TextPrimary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontFamily = WidgetifyFonts.DisplayAlt,
                    fontWeight = FontWeight.Bold,
                    color = WidgetifyColors.TextPrimary,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    fontFamily = WidgetifyFonts.Body,
                    color = WidgetifyColors.TextSecondary,
                    fontSize = 13.sp
                )
            }
            if (trailing != null) {
                Icon(
                    imageVector = trailing,
                    contentDescription = null,
                    tint = WidgetifyColors.TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
