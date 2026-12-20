package com.widgetify.app.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.widgetify.app.MainActivity
import com.widgetify.app.R
import com.widgetify.app.data.F1Snapshot
import com.widgetify.app.data.RemoteConfigManager
import java.time.Instant

object RaceNotificationHelper {
    private const val PREFS_NAME = "widgetify_notifications"
    private const val KEY_ENABLED = "alerts_enabled"
    private const val KEY_TARGET_PKG = "target_app_pkg"
    private const val KEY_TARGET_LABEL = "target_app_label"
    private const val KEY_TEST_INDEX = "test_copy_index"

    const val CHANNEL_ID = "race_session_alerts"
    const val ACTION_SESSION_ALERT = "com.widgetify.app.ACTION_SESSION_ALERT"
    private const val LEAD_MINUTES_MILLIS = 5L * 60L * 1000L

    private val allowedSessions = listOf("SQ", "SPRINT", "QUALY", "RACE")

    private val qualyLines = listOf(
        "Stopwatch is primed! Qualifying goes green in 5 minutes — grab your seat.",
        "5 minutes to Q1! Who's finding the wall and who's taking pole?",
        "Purple sectors incoming — Qualifying starts in 5 minutes. Don't blink!",
        "Tires warming, tempers rising. Qualifying starts in 5 minutes."
    )

    private val raceLines = listOf(
        "It's almost lights out and away we go! Grand Prix starts in 5 minutes.",
        "5 minutes to formation lap! Strategists are already sweating.",
        "Engine roar in 5! Grand Prix is about to begin — lock in.",
        "One turn 1 away from chaos. Lights out in 5 minutes!"
    )

    private val sprintLines = listOf(
        "Short, sharp, chaotic — the Sprint starts in 5 minutes!",
        "5 minutes until Sprint lights out. Elbows out!",
        "No time to save tires — Sprint begins in 5 minutes."
    )

    private val sprintQualyLines = listOf(
        "No margin for error — Sprint Qualifying starts in 5 minutes!",
        "5 minutes to SQ1! Blink and you'll miss pole.",
        "One-shot pace mode activated. Sprint Quali in 5 minutes!"
    )

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun getTargetPackage(context: Context): String? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TARGET_PKG, null)

    fun getTargetLabel(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TARGET_LABEL, null) ?: "Widgetify (default)"

    fun setTargetApp(context: Context, packageName: String?, label: String?) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_TARGET_PKG, packageName)
            .putString(KEY_TARGET_LABEL, label)
            .apply()
    }

    fun createChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Race Session Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "5-minute alerts before Qualifying, Sprint Quali, Sprint, and Grand Prix (no practices)"
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    private fun pickBody(context: Context, shortName: String): String {
        val remote = RemoteConfigManager.get(context).notifications
        return when (shortName) {
            "QUALY" -> remote.qualy.ifEmpty { qualyLines }.random()
            "RACE" -> remote.race.ifEmpty { raceLines }.random()
            "SPRINT" -> remote.sprint.ifEmpty { sprintLines }.random()
            "SQ" -> remote.sq.ifEmpty { sprintQualyLines }.random()
            else -> "Session starts in 5 minutes!"
        }
    }

    private fun sessionTitle(shortName: String): String = when (shortName) {
        "QUALY" -> "Qualifying"
        "RACE" -> "Grand Prix"
        "SPRINT" -> "Sprint"
        "SQ" -> "Sprint Qualifying"
        else -> shortName
    }

    fun showSessionNotification(
        context: Context,
        raceName: String,
        flagEmoji: String,
        shortName: String,
        isTest: Boolean = false
    ) {
        createChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val targetPkg = getTargetPackage(context)
        val launchIntent = targetPkg?.let { pkg ->
            context.packageManager.getLaunchIntentForPackage(pkg)
        } ?: Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        val contentIntent = PendingIntent.getActivity(
            context,
            shortName.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "$raceName $flagEmoji • ${sessionTitle(shortName)} in 5m"
        val body = pickBody(context, shortName)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setColor(0xFFE10600.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        val notifId = if (isTest) 9001 else (raceName + shortName).hashCode()
        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        }
    }

    private val testRaces = listOf(
        "Monaco" to "\uD83C\uDDF2\uD83C\uDDE8",
        "Britain" to "\uD83C\uDDEC\uD83C\uDDE7",
        "Japan" to "\uD83C\uDDEF\uD83C\uDDF5",
        "Italy" to "\uD83C\uDDEE\uD83C\uDDF9",
        "São Paulo" to "\uD83C\uDDE7\uD83C\uDDF7"
    )

    fun sendTestNotification(context: Context, raceName: String?, flagEmoji: String?): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val idx = prefs.getInt(KEY_TEST_INDEX, 0)
        val shortName = allowedSessions[idx % allowedSessions.size]
        val (sampleRace, sampleFlag) = if (raceName.isNullOrBlank() || raceName.equals("Testing", ignoreCase = true)) {
            testRaces[idx % testRaces.size]
        } else {
            raceName to (flagEmoji ?: "\uD83C\uDFC1")
        }
        prefs.edit().putInt(KEY_TEST_INDEX, idx + 1).apply()
        showSessionNotification(context, sampleRace, sampleFlag, shortName, isTest = true)
        return "$sampleRace • ${sessionTitle(shortName)}"
    }

    fun scheduleNextRaceAlerts(context: Context, snapshot: F1Snapshot) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Cancel existing alarms for the 4 alertable session types
        allowedSessions.forEachIndexed { idx, _ ->
            val cancelIntent = Intent(context, RaceNotificationReceiver::class.java).apply {
                action = ACTION_SESSION_ALERT
            }
            val pi = PendingIntent.getBroadcast(
                context,
                5000 + idx,
                cancelIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pi)
        }

        if (!isEnabled(context)) return
        val race = snapshot.nextRace ?: return
        val nowMillis = System.currentTimeMillis()

        race.sessions.filter { it.shortName in allowedSessions }.forEachIndexed { idx, session ->
            val startMillis = runCatching { Instant.parse(session.isoUtc).toEpochMilli() }.getOrNull() ?: return@forEachIndexed
            val triggerAt = startMillis - LEAD_MINUTES_MILLIS
            if (triggerAt <= nowMillis) return@forEachIndexed

            val intent = Intent(context, RaceNotificationReceiver::class.java).apply {
                action = ACTION_SESSION_ALERT
                putExtra("race_name", race.raceName)
                putExtra("flag_emoji", race.flagEmoji)
                putExtra("short_name", session.shortName)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                5000 + idx,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    data class InstalledApp(val label: String, val packageName: String)

    fun listLaunchableApps(context: Context): List<InstalledApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(intent, 0)
        return resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                val label = info.loadLabel(pm).toString().ifBlank { pkg }
                InstalledApp(label, pkg)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }
}

class RaceNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != RaceNotificationHelper.ACTION_SESSION_ALERT) return
        if (!RaceNotificationHelper.isEnabled(context)) return
        val raceName = intent.getStringExtra("race_name") ?: "Formula 1"
        val flag = intent.getStringExtra("flag_emoji") ?: "🏁"
        val shortName = intent.getStringExtra("short_name") ?: "RACE"
        RaceNotificationHelper.showSessionNotification(context, raceName, flag, shortName, isTest = false)
    }
}
