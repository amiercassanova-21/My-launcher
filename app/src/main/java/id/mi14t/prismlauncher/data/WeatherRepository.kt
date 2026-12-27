package id.mi14t.prismlauncher.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class HourlyForecast(
    val hourLabel: String,
    val tempC: Int,
    val weatherCode: Int
)

data class WeatherState(
    val locationName: String = "Mendeteksi Lokasi...",
    val temperatureC: Int? = null,
    val conditionLabel: String = "Ketuk untuk perbarui",
    val weatherCode: Int = 2,
    val rainProbability: Int? = null,
    val aqi: Int? = null,
    val hourly: List<HourlyForecast> = emptyList(),
    val lastUpdatedEpoch: Long = 0L,
    val isLoading: Boolean = false
) {
    fun aqiLabel(): String {
        val value = aqi ?: return "AQI --"
        val status = when {
            value <= 50 -> "Baik"
            value <= 100 -> "Sedang"
            value <= 150 -> "Kurang Sehat"
            else -> "Tidak Sehat"
        }
        return "AQI $value · $status"
    }
}

/**
 * Fetches weather & AQI automatically based on the phone's current GPS/network location
 * using Open-Meteo (free, no API key required).
 */
class WeatherRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("prism_weather_cache", Context.MODE_PRIVATE)

    fun loadCached(): WeatherState {
        val temp = if (prefs.contains("temp")) prefs.getInt("temp", 0) else null
        val rain = if (prefs.contains("rain")) prefs.getInt("rain", 0) else null
        val aqi = if (prefs.contains("aqi")) prefs.getInt("aqi", 0) else null
        val hourlyRaw = prefs.getString("hourly", "") ?: ""
        val hourly = hourlyRaw.split("|").mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size == 4) {
                HourlyForecast(
                    hourLabel = "${parts[0]}:${parts[1]}",
                    tempC = parts[2].toIntOrNull() ?: return@mapNotNull null,
                    weatherCode = parts[3].toIntOrNull() ?: 2
                )
            } else null
        }
        return WeatherState(
            locationName = prefs.getString("location", "Lokasi Otomatis") ?: "Lokasi Otomatis",
            temperatureC = temp,
            conditionLabel = prefs.getString("condition", "Menunggu GPS") ?: "Menunggu GPS",
            weatherCode = prefs.getInt("code", 2),
            rainProbability = rain,
            aqi = aqi,
            hourly = hourly,
            lastUpdatedEpoch = prefs.getLong("updated", 0L)
        )
    }

    suspend fun fetchFromDeviceLocation(): WeatherState? = withContext(Dispatchers.IO) {
        val loc = getLastBestLocation() ?: return@withContext null
        val city = resolveCityName(loc.latitude, loc.longitude)

        val forecastJson = httpGet(
            "https://api.open-meteo.com/v1/forecast" +
                "?latitude=${loc.latitude}&longitude=${loc.longitude}" +
                "&current=temperature_2m,weather_code" +
                "&hourly=temperature_2m,weather_code,precipitation_probability" +
                "&forecast_days=1&timezone=auto"
        ) ?: return@withContext null

        val aqiJson = httpGet(
            "https://air-quality-api.open-meteo.com/v1/air-quality" +
                "?latitude=${loc.latitude}&longitude=${loc.longitude}" +
                "&current=us_aqi"
        )

        val parsed = parseWeather(city, forecastJson, aqiJson) ?: return@withContext null
        saveCache(parsed)
        parsed
    }

    @SuppressLint("MissingPermission")
    private fun getLastBestLocation(): Location? {
        return try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            providers.mapNotNull { provider ->
                try {
                    if (lm.isProviderEnabled(provider)) lm.getLastKnownLocation(provider) else null
                } catch (_: SecurityException) {
                    null
                }
            }.maxByOrNull { it.time }
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveCityName(lat: Double, lon: Double): String {
        return try {
            val geocoder = Geocoder(context, Locale("id", "ID"))
            val results = geocoder.getFromLocation(lat, lon, 1)
            val addr = results?.firstOrNull()
            addr?.subAdminArea ?: addr?.locality ?: addr?.adminArea ?: "Lokasi Saat Ini"
        } catch (_: Exception) {
            "Lokasi Saat Ini"
        }.uppercase(Locale.getDefault())
            .removePrefix("KABUPATEN ")
            .removePrefix("KOTA ")
            .trim()
    }

    private fun parseWeather(city: String, forecastRaw: String, aqiRaw: String?): WeatherState? {
        return try {
            val root = JSONObject(forecastRaw)
            val current = root.getJSONObject("current")
            val currentTemp = current.getDouble("temperature_2m").toInt()
            val code = current.getInt("weather_code")
            val currentTime = current.optString("time", "") // e.g. "2026-12-27T20:00"
            val currentHour = currentTime.substringAfter("T").substringBefore(":").toIntOrNull() ?: 12

            val hourlyObj = root.getJSONObject("hourly")
            val times = hourlyObj.getJSONArray("time")
            val temps = hourlyObj.getJSONArray("temperature_2m")
            val codes = hourlyObj.getJSONArray("weather_code")
            val probs = hourlyObj.getJSONArray("precipitation_probability")

            val upcoming = mutableListOf<HourlyForecast>()
            var rainNow: Int? = null
            for (i in 0 until times.length()) {
                val t = times.getString(i)
                val h = t.substringAfter("T").substringBefore(":").toIntOrNull() ?: continue
                if (h == currentHour) {
                    rainNow = probs.optInt(i, 0)
                }
                if (h > currentHour && upcoming.size < 3) {
                    upcoming.add(
                        HourlyForecast(
                            hourLabel = t.substringAfter("T").take(5),
                            tempC = temps.getDouble(i).toInt(),
                            weatherCode = codes.getInt(i)
                        )
                    )
                }
            }

            val aqiValue = aqiRaw?.let {
                try {
                    JSONObject(it).getJSONObject("current").optInt("us_aqi", 0).takeIf { v -> v > 0 }
                } catch (_: Exception) {
                    null
                }
            }

            WeatherState(
                locationName = city,
                temperatureC = currentTemp,
                conditionLabel = wmoCodeToIndonesian(code),
                weatherCode = code,
                rainProbability = rainNow,
                aqi = aqiValue,
                hourly = upcoming,
                lastUpdatedEpoch = System.currentTimeMillis(),
                isLoading = false
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun saveCache(state: WeatherState) {
        val editor = prefs.edit()
            .putString("location", state.locationName)
            .putString("condition", state.conditionLabel)
            .putInt("code", state.weatherCode)
            .putLong("updated", state.lastUpdatedEpoch)
            .putString(
                "hourly",
                state.hourly.joinToString("|") { "${it.hourLabel}:${it.tempC}:${it.weatherCode}" }
            )
        state.temperatureC?.let { editor.putInt("temp", it) }
        state.rainProbability?.let { editor.putInt("rain", it) }
        state.aqi?.let { editor.putInt("aqi", it) }
        editor.apply()
    }

    private fun httpGet(urlStr: String): String? {
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                requestMethod = "GET"
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else null
        } catch (_: Exception) {
            null
        }
    }

    private fun wmoCodeToIndonesian(code: Int): String = when (code) {
        0 -> "Cerah"
        1 -> "Sebagian Cerah"
        2 -> "Cerah Berawan"
        3 -> "Berawan"
        45, 48 -> "Berkabut"
        51, 53, 55 -> "Gerimis"
        61, 63 -> "Hujan Ringan"
        65 -> "Hujan Lebat"
        80, 81, 82 -> "Hujan Lokal"
        95, 96, 99 -> "Badai Petir"
        else -> "Berawan"
    }
}
