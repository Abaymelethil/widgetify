package com.widgetify.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

@Serializable
data class RemoteNotificationsConfig(
    val qualy: List<String> = emptyList(),
    val race: List<String> = emptyList(),
    val sprint: List<String> = emptyList(),
    val sq: List<String> = emptyList()
)

@Serializable
data class RemoteConfig(
    val configVersion: Int = 3,
    val weatherLeadDays: Int = 3,
    val previewDriverId: String = "max_verstappen",
    val previewTeamId: String = "mercedes",
    val carUrlTemplate: String = "https://media.formula1.com/image/upload/c_lfill,w_720/q_auto/v1740000001/common/f1/2026/{slug}/2026{slug}carright.webp",
    val circuitUrlTemplate: String = "https://raw.githubusercontent.com/bacinger/f1-circuits/master/circuits/{slug}.geojson",
    val notifications: RemoteNotificationsConfig = RemoteNotificationsConfig()
)

object RemoteConfigManager {
    private const val PREFS = "widgetify_remote_config"
    private const val KEY_JSON = "config_json"
    private const val CONFIG_URL = "https://raw.githubusercontent.com/Abaymelethil/widgetify/main/remote-config.json"

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var cached: RemoteConfig? = null

    fun get(context: Context): RemoteConfig {
        cached?.let { return it }
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_JSON, null)
        val parsed = if (!raw.isNullOrBlank()) {
            runCatching { json.decodeFromString<RemoteConfig>(raw) }.getOrNull()
        } else null
        return (parsed ?: RemoteConfig()).also { cached = it }
    }

    suspend fun refresh(context: Context): RemoteConfig = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder().url(CONFIG_URL).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext get(context)
                val body = resp.body?.string() ?: return@withContext get(context)
                val parsed = json.decodeFromString<RemoteConfig>(body)
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().putString(KEY_JSON, body).apply()
                cached = parsed
                parsed
            }
        } catch (_: Exception) {
            get(context)
        }
    }
}
