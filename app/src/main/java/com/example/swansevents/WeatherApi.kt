
package com.example.swansevents

import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.Executors

object WeatherApi {

    data class WeatherResult(
        val maxTemperature: Double,
        val minTemperature: Double,
        val precipitationChance: Int,
        val description: String
    )

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun getEventWeather(
        latitude: Double,
        longitude: Double,
        eventDate: String,
        onSuccess: (WeatherResult) -> Unit,
        onError: (String) -> Unit
    ) {
        val date = Regex("\\d{4}-\\d{2}-\\d{2}")
            .find(eventDate)?.value

        if (date == null) {
            onError("Unable to read the event date.")
            return
        }

        if (latitude == 0.0 && longitude == 0.0) {
            onError("Event location coordinates are unavailable.")
            return
        }

        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.UK).apply {
            isLenient = false
        }

        val targetDate = try {
            formatter.parse(date)
        } catch (e: Exception) {
            null
        }

        if (targetDate == null) {
            onError("Invalid event date.")
            return
        }

        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val eventCalendar = Calendar.getInstance().apply {
            time = targetDate
        }

        val todayCalendar = Calendar.getInstance().apply {
            time = today.time
        }

        val daysUntilEvent =
            ((eventCalendar.timeInMillis - todayCalendar.timeInMillis) /
                    (24 * 60 * 60 * 1000L)).toInt()

        if (daysUntilEvent < 0) {
            onError("This event has already taken place.")
            return
        }

        if (daysUntilEvent > 16) {
            onError("Forecast available closer to the event date.")
            return
        }

        executor.execute {
            var connection: HttpURLConnection? = null

            try {
                val apiUrl = URL(
                    "https://api.open-meteo.com/v1/forecast" +
                            "?latitude=$latitude" +
                            "&longitude=$longitude" +
                            "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max,weather_code" +
                            "&timezone=auto" +
                            "&start_date=$date" +
                            "&end_date=$date"
                )

                connection = apiUrl.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                    throw Exception("Weather service temporarily unavailable.")
                }

                val response = connection.inputStream
                    .bufferedReader()
                    .use { it.readText() }

                val daily = JSONObject(response).getJSONObject("daily")

                val result = WeatherResult(
                    maxTemperature = daily
                        .getJSONArray("temperature_2m_max")
                        .getDouble(0),

                    minTemperature = daily
                        .getJSONArray("temperature_2m_min")
                        .getDouble(0),

                    precipitationChance = daily
                        .getJSONArray("precipitation_probability_max")
                        .getInt(0),

                    description = getWeatherDescription(
                        daily.getJSONArray("weather_code").getInt(0)
                    )
                )

                mainHandler.post {
                    onSuccess(result)
                }

            } catch (e: Exception) {
                mainHandler.post {
                    onError(
                        e.message ?: "Unable to retrieve the weather forecast."
                    )
                }
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun getWeatherDescription(code: Int): String {
        return when (code) {
            0 -> "Clear sky"
            1 -> "Mainly clear"
            2 -> "Partly cloudy"
            3 -> "Overcast"
            45, 48 -> "Foggy"
            51, 53, 55 -> "Drizzle"
            56, 57 -> "Freezing drizzle"
            61, 63, 65 -> "Rain"
            66, 67 -> "Freezing rain"
            71, 73, 75 -> "Snow"
            77 -> "Snow grains"
            80, 81, 82 -> "Rain showers"
            85, 86 -> "Snow showers"
            95 -> "Thunderstorm"
            96, 99 -> "Thunderstorm with hail"
            else -> "Weather information unavailable"
        }
    }
}
