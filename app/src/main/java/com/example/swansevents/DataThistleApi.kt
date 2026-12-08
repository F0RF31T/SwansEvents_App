
package com.example.swansevents

import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

object DataThistleApi {

    private const val BASE_URL = "https://api.datathistle.com/v1"

    private val executor = Executors.newSingleThreadExecutor()
    private val imageExecutor = Executors.newFixedThreadPool(4)
    private val mainHandler = Handler(Looper.getMainLooper())

    fun searchEvents(
        query: String,
        onSuccess: (List<Event>) -> Unit,
        onError: (String) -> Unit
    ) {
        executor.execute {
            try {
                val token = BuildConfig.DATATHISTLE_TOKEN

                if (token.isBlank()) {
                    throw Exception("Data Thistle token is missing.")
                }

                val encodedQuery = java.net.URLEncoder.encode(
                    query,
                    "UTF-8"
                )

                val url = URL(
                    "$BASE_URL/search?query=$encodedQuery&limit=20&page=1"
                )

                val connection = url.openConnection() as HttpURLConnection

                val response: String

                try {
                    connection.requestMethod = "GET"
                    connection.connectTimeout = 15000
                    connection.readTimeout = 15000

                    connection.setRequestProperty(
                        "Authorization", "Bearer $token"
                    )
                    connection.setRequestProperty(
                        "Accept", "application/json"
                    )

                    val statusCode = connection.responseCode

                    val responseStream =
                        if (statusCode in 200..299) {
                            connection.inputStream
                        } else {
                            connection.errorStream
                        }

                    response = responseStream
                        ?.bufferedReader()
                        ?.use { it.readText() }
                        ?: ""

                    if (statusCode !in 200..299) {
                        throw Exception("API error $statusCode: $response")
                    }

                } finally {
                    connection.disconnect()
                }

                val events = parseEvents(response)

                // Display events immediately, without waiting for images.
                mainHandler.post {
                    onSuccess(events)
                }

                // Retrieve images separately in the background.
                imageExecutor.execute {
                    val updatedEvents = events.map { event ->
                        event.copy(
                            imageUrl = fetchEventImage(event.eventId)
                        )
                    }

                    mainHandler.post {
                        onSuccess(updatedEvents)
                    }
                }

            } catch (e: Exception) {
                mainHandler.post {
                    onError(e.message ?: "Unknown API error")
                }
            }
        }
    }

    private fun fetchEventImage(eventId: String): String? {
        if (eventId.isBlank()) return null

        val token = BuildConfig.DATATHISTLE_TOKEN

        val url = URL("$BASE_URL/event/$eventId?fields=images")
        val connection = url.openConnection() as HttpURLConnection

        return try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 15000
            connection.readTimeout = 15000

            connection.setRequestProperty(
                "Authorization", "Bearer $token"
            )
            connection.setRequestProperty(
                "Accept", "application/json"
            )

            if (connection.responseCode !in 200..299) {
                return null
            }

            val response = connection.inputStream
                .bufferedReader()
                .use { it.readText() }

            val images = JSONObject(response).optJSONArray("images")

            images?.optJSONObject(0)?.optString("url")
                ?.takeIf { it.isNotBlank() }

        } catch (e: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    private fun parseEvents(response: String): List<Event> {
        val trimmed = response.trim()

        val eventsArray = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            JSONObject(trimmed).optJSONArray("events")
                ?: JSONArray()
        }

        return buildList {
            for (i in 0 until eventsArray.length()) {
                val item = eventsArray.optJSONObject(i) ?: continue

                val tagsArray = item.optJSONArray("tags")
                    ?: JSONArray()

                val tags = (0 until tagsArray.length())
                    .mapNotNull { tagsArray.optString(it) }

                add(
                    Event(
                        eventId = item.optString(
                            "event_id",
                            item.optString("uuid")
                        ),
                        name = item.optString("name", "Untitled event"),
                        tags = tags,
                        venue = item.optString(
                            "place_name",
                            "Venue unavailable"
                        ),
                        town = item.optString("town", ""),
                        startTime = item.optString("start_ts", ""),
                        endTime = item.optString("end_ts", ""),
                        latitude = if (
                            item.has("lat") && !item.isNull("lat")
                        ) item.optDouble("lat") else null,
                        longitude = if (
                            item.has("lon") && !item.isNull("lon")
                        ) item.optDouble("lon") else null
                    )
                )
            }
        }
    }
}
