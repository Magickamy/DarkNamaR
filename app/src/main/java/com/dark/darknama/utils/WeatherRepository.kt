package com.dark.darknama.utils

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class WeatherInfo(val temperature: Int, val code: Int, val isDay: Boolean, val city: String?) {
    /** A compact emoji for the WMO weather code. */
    val emoji: String get() = when (code) {
        0 -> if (isDay) "☀️" else "🌙"
        1, 2 -> if (isDay) "🌤️" else "☁️"
        3 -> "☁️"
        45, 48 -> "🌫️"
        in 51..57 -> "🌦️"
        in 61..67, in 80..82 -> "🌧️"
        in 71..77, 85, 86 -> "❄️"
        in 95..99 -> "⛈️"
        else -> "🌡️"
    }
}

/**
 * Current weather for the launcher, with no API key: the TV's rough location comes from its
 * public IP address (ipwho.is) and the conditions from Open-Meteo. Both are cached, so the
 * network is touched at most every 30 minutes (and the location once a day).
 */
object WeatherRepository {
    private const val PREFS = "launcher_weather"
    private const val WEATHER_TTL_MS = 30 * 60 * 1000L
    private const val LOCATION_TTL_MS = 24 * 60 * 60 * 1000L

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .callTimeout(10, TimeUnit.SECONDS)
        .build()

    fun cached(context: Context): WeatherInfo? {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!p.contains("temp")) return null
        return WeatherInfo(p.getInt("temp", 0), p.getInt("code", 0), p.getBoolean("day", true),
            p.getString("city", null))
    }

    /** Returns fresh data when the cache is stale, otherwise the cached value; null if neither. */
    fun refresh(context: Context): WeatherInfo? {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - p.getLong("weather_at", 0L) < WEATHER_TTL_MS) return cached(context)

        var lat = p.getFloat("lat", Float.NaN)
        var lon = p.getFloat("lon", Float.NaN)
        var city = p.getString("city", null)
        if (lat.isNaN() || lon.isNaN() || now - p.getLong("location_at", 0L) > LOCATION_TTL_MS) {
            val found = locate()
            if (found != null) {
                lat = found.first; lon = found.second; city = found.third
                p.edit().putFloat("lat", lat).putFloat("lon", lon).putString("city", city)
                    .putLong("location_at", now).apply()
            }
        }
        if (lat.isNaN() || lon.isNaN()) return cached(context)

        val body = get("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,weather_code,is_day&timezone=auto") ?: return cached(context)
        return try {
            val current = JSONObject(body).getJSONObject("current")
            val info = WeatherInfo(
                temperature = Math.round(current.getDouble("temperature_2m")).toInt(),
                code = current.getInt("weather_code"),
                isDay = current.optInt("is_day", 1) == 1,
                city = city)
            p.edit().putInt("temp", info.temperature).putInt("code", info.code)
                .putBoolean("day", info.isDay).putString("city", city)
                .putLong("weather_at", now).apply()
            info
        } catch (_: Exception) {
            cached(context)
        }
    }

    private fun locate(): Triple<Float, Float, String?>? {
        get("https://ipwho.is/")?.let { json ->
            try {
                val o = JSONObject(json)
                if (o.optBoolean("success", false)) {
                    return Triple(o.getDouble("latitude").toFloat(), o.getDouble("longitude").toFloat(),
                        o.optString("city").ifBlank { null })
                }
            } catch (_: Exception) { }
        }
        get("http://ip-api.com/json/?fields=status,lat,lon,city")?.let { json ->
            try {
                val o = JSONObject(json)
                if (o.optString("status") == "success") {
                    return Triple(o.getDouble("lat").toFloat(), o.getDouble("lon").toFloat(),
                        o.optString("city").ifBlank { null })
                }
            } catch (_: Exception) { }
        }
        return null
    }

    private fun get(url: String): String? = try {
        client.newCall(Request.Builder().url(url).build()).execute().use {
            if (it.isSuccessful) it.body?.string() else null
        }
    } catch (_: Exception) {
        null
    }
}
