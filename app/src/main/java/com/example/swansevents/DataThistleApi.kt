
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

                // Display events immediately, without waiting for details.
                mainHandler.post {
                    onSuccess(events)
                }

                // Retrieve images and descriptions in the background.
                imageExecutor.execute {
                    val updatedEvents = events.map { event ->
                        val details = fetchEventDetails(event.eventId)

                        event.copy(
                            imageUrl = details.first ?: event.imageUrl,
                            description = details.second.ifBlank {
                                event.description
                            }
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

    /**
     * Retrieves an event's image and description using its individual
     * Data Thistle event endpoint.
     */
    private fun fetchEventDetails(eventId: String): Pair<String?, String> {

        if (eventId.isBlank()) {
            return Pair(null, "")
        }

        val token = BuildConfig.DATATHISTLE_TOKEN

        val url = URL(
            "$BASE_URL/event/$eventId?fields=images,description"
        )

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

            val statusCode = connection.responseCode

            if (statusCode !in 200..299) {
                return Pair(null, "")
            }

            val response = connection.inputStream
                .bufferedReader()
                .use { it.readText() }

            val root = JSONObject(response)

            // Handle either a direct event object or a wrapped response.
            val event = root.optJSONObject("event") ?: root

            // Extract the first available event image.
            val images = event.optJSONArray("images")

            val imageUrl = images
                ?.optJSONObject(0)
                ?.optString("url")
                ?.takeIf { it.isNotBlank() }

            // Extract the organiser-provided description.
            val description = event
                .optString("description", "")
                .trim()

            Pair(imageUrl, description)

        } catch (e: Exception) {
            Pair(null, "")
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
                        name = item.optString(
                            "name",
                            "Untitled event"
                        ),
                        category = item.optString("category", ""),
                        description = item.optString(
                            "description",
                            ""
                        ).trim(),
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
