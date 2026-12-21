package com.widgetify.app.updates

import android.app.DownloadManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.widgetify.app.BuildConfig
import com.widgetify.app.MainActivity
import com.widgetify.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

object UpdateChecker {
    const val GITHUB_OWNER = "Abaymelethil"
    const val GITHUB_REPO = "widgetify"
    const val GITHUB_REPO_URL = "https://github.com/Abaymelethil/widgetify"
    const val DEVELOPER_NAME = "Abay"
    const val DEVELOPER_EMAIL = "abay@astermail.org"

    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    sealed class CheckResult {
        data object RepoNotConfigured : CheckResult()
        data class UpToDate(val currentVersion: String) : CheckResult()
        data class UpdateAvailable(
            val latestVersion: String,
            val releaseNotes: String,
            val apkUrl: String,
            val releasePageUrl: String
        ) : CheckResult()
        data class Error(val message: String) : CheckResult()
    }

    private const val PREFS_NAME = "widgetify_updates"
    private const val KEY_LAST_CHECK = "last_check_millis"
    private const val CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L

    fun shouldAutoCheck(context: Context): Boolean {
        val last = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_CHECK, 0L)
        return (System.currentTimeMillis() - last) >= CHECK_INTERVAL_MS
    }

    fun markChecked(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply()
    }

    private const val UPDATE_CHANNEL_ID = "app_updates"

    fun showUpdateNotification(context: Context, latestVersion: String, releaseNotes: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            UPDATE_CHANNEL_ID,
            "App Updates",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notifies when a new version of Widgetify is available"
        }
        manager.createNotificationChannel(channel)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            8800,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val body = releaseNotes.ifBlank { "Tap to open Widgetify and install the latest update." }
        val notif = NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setColor(0xFFE10600.toInt())
            .setContentTitle("Widgetify v$latestVersion is available")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(8800, notif) }
    }

    suspend fun checkForUpdates(): CheckResult = withContext(Dispatchers.IO) {
        if (GITHUB_REPO.isBlank()) {
            return@withContext CheckResult.RepoNotConfigured
        }
        try {
            val apiUrl = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
            val req = Request.Builder()
                .url(apiUrl)
                .header("Accept", "application/vnd.github+json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext CheckResult.Error("GitHub returned HTTP ${resp.code}")
                }
                val body = resp.body?.string() ?: return@withContext CheckResult.Error("Empty response")
                val root = json.parseToJsonElement(body).jsonObject
                val tag = root["tag_name"]?.jsonPrimitive?.contentOrNull?.removePrefix("v")?.trim()
                    ?: return@withContext CheckResult.Error("No release tag found")
                val notes = root["body"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val htmlUrl = root["html_url"]?.jsonPrimitive?.contentOrNull
                    ?: "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"

                val apkUrl = root["assets"]?.jsonArray
                    ?.firstOrNull { asset ->
                        val name = asset.jsonObject["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        name.endsWith(".apk", ignoreCase = true)
                    }?.jsonObject?.get("browser_download_url")?.jsonPrimitive?.contentOrNull
                    ?: htmlUrl

                val current = BuildConfig.VERSION_NAME.removePrefix("v").trim()
                if (isNewerVersion(tag, current)) {
                    CheckResult.UpdateAvailable(tag, notes, apkUrl, htmlUrl)
                } else {
                    CheckResult.UpToDate(current)
                }
            }
        } catch (e: Exception) {
            CheckResult.Error(e.message ?: "Failed to check for updates")
        }
    }

    private fun isNewerVersion(remote: String, local: String): Boolean {
        val rParts = remote.split(".").map { it.toIntOrNull() ?: 0 }
        val lParts = local.split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r > l
        }
        return false
    }

    fun downloadAndInstallApk(context: Context, apkUrl: String, version: String) {
        if (!apkUrl.endsWith(".apk", ignoreCase = true)) {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return
        }
        val fileName = "widgetify-$version.apk"
        val request = DownloadManager.Request(Uri.parse(apkUrl))
            .setTitle("Widgetify $version")
            .setDescription("Downloading update...")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            .setMimeType("application/vnd.android.package-archive")

        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val downloadId = dm.enqueue(request)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
                if (id != downloadId) return
                runCatching { ctx.applicationContext.unregisterReceiver(this) }
                val apkUri = dm.getUriForDownloadedFile(downloadId) ?: return
                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(apkUri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                runCatching { ctx.startActivity(installIntent) }
            }
        }

        ContextCompat.registerReceiver(
            context.applicationContext,
            receiver,
            IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
            ContextCompat.RECEIVER_EXPORTED
        )
    }
}
