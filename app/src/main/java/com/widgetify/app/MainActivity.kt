package com.widgetify.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import android.widget.Toast
import com.widgetify.app.data.F1Repository
import com.widgetify.app.data.RemoteConfigManager
import com.widgetify.app.notifications.RaceNotificationHelper
import com.widgetify.app.ui.MoreTab
import com.widgetify.app.ui.WidgetifyColors
import com.widgetify.app.ui.WidgetifyFonts
import com.widgetify.app.ui.WidgetifyTheme
import com.widgetify.app.ui.WidgetsTab
import com.widgetify.app.updates.UpdateChecker
import com.widgetify.app.widgets.WidgetUpdater

class MainActivity : ComponentActivity() {
    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        RaceNotificationHelper.createChannel(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            WidgetifyTheme {
                val context = LocalContext.current
                var pendingUpdate by remember {
                    mutableStateOf<UpdateChecker.CheckResult.UpdateAvailable?>(null)
                }
                var previewRefreshKey by remember { mutableIntStateOf(0) }

                LaunchedEffect(Unit) {
                    RemoteConfigManager.refresh(applicationContext)
                    val snapshot = F1Repository.refreshFromNetwork(applicationContext)
                    WidgetUpdater.updateAllWidgets(applicationContext)
                    RaceNotificationHelper.scheduleNextRaceAlerts(applicationContext, snapshot)
                    previewRefreshKey++

                    if (UpdateChecker.shouldAutoCheck(applicationContext)) {
                        UpdateChecker.markChecked(applicationContext)
                        val result = UpdateChecker.checkForUpdates()
                        if (result is UpdateChecker.CheckResult.UpdateAvailable) {
                            UpdateChecker.showUpdateNotification(
                                applicationContext,
                                result.latestVersion,
                                result.releaseNotes
                            )
                            pendingUpdate = result
                        }
                    }
                }

                WidgetifyMainScreen(previewRefreshKey = previewRefreshKey)

                pendingUpdate?.let { update ->
                    AlertDialog(
                        onDismissRequest = { pendingUpdate = null },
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
                            TextButton(onClick = { pendingUpdate = null }) {
                                Text("Later", color = WidgetifyColors.TextSecondary, fontFamily = WidgetifyFonts.Body)
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                pendingUpdate = null
                                UpdateChecker.downloadAndInstallApk(context, update.apkUrl, update.latestVersion)
                                Toast.makeText(context, "Downloading Widgetify v${update.latestVersion}...", Toast.LENGTH_SHORT).show()
                            }) {
                                Text("Update now", color = WidgetifyColors.F1Red, fontFamily = WidgetifyFonts.Body, fontWeight = FontWeight.Bold)
                            }
                        }
                    )
                }
            }
        }
    }
}

private data class NavTab(val label: String, val icon: ImageVector)

@Composable
private fun WidgetifyMainScreen(previewRefreshKey: Int = 0) {
    val tabs = remember {
        listOf(
            NavTab("Widgets", Icons.Outlined.GridView),
            NavTab("More", Icons.Outlined.MoreHoriz)
        )
    }
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(WidgetifyColors.BgDark)
            .statusBarsPadding(),
        containerColor = WidgetifyColors.BgDark,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WidgetifyColors.NavBarBg)
                    .navigationBarsPadding()
                    .padding(vertical = 10.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { index, tab ->
                    val selected = selectedTab == index
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { selectedTab = index }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) WidgetifyColors.NavPill else Color.Transparent)
                                .padding(horizontal = 20.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (selected) WidgetifyColors.TextPrimary else WidgetifyColors.TextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tab.label,
                            fontFamily = com.widgetify.app.ui.WidgetifyFonts.DisplayAlt,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) WidgetifyColors.TextPrimary else WidgetifyColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            0 -> WidgetsTab(Modifier.padding(innerPadding), refreshKey = previewRefreshKey)
            else -> MoreTab(Modifier.padding(innerPadding))
        }
    }
}
