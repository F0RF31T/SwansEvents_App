
package com.example.swansevents

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import coil.load
import com.google.android.material.chip.Chip
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale

class EventDetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_event_detail)

        // Retrieve selected event information.
        val eventName = intent.getStringExtra("event_name") ?: "Event"
        val eventId = intent.getStringExtra("event_id") ?: ""
        val eventVenue = intent.getStringExtra("event_venue")
            ?: "Venue unavailable"
        val eventTown = intent.getStringExtra("event_town") ?: ""
        val eventDate = intent.getStringExtra("event_date") ?: ""
        val eventCategory = intent.getStringExtra("event_category") ?: ""
        val eventDescription = intent.getStringExtra("event_description") ?: ""
        val eventImageUrl = intent.getStringExtra("event_image_url")
        val eventTags = intent.getStringArrayListExtra("event_tags")
            ?: arrayListOf()

        val latitude = intent.getDoubleExtra("event_latitude", 0.0)
        val longitude = intent.getDoubleExtra("event_longitude", 0.0)

        val sharedPreferences = AccountStorage.getPreferences(
            this,
            "saved_events"
        )

        val saveButton = findViewById<ImageButton>(R.id.saveButton)

        // Update bookmark appearance.
        fun updateBookmarkAppearance(isSaved: Boolean) {
            saveButton.setColorFilter(
                getColor(
                    if (isSaved) R.color.primary
                    else R.color.on_surface
                )
            )

            saveButton.contentDescription =
                if (isSaved) "Remove saved event"
                else "Save event"
        }

        // Display event-day weather.
        loadEventWeather(latitude, longitude, eventDate)

        // Open-Meteo attribution and licence links.
        findViewById<TextView>(R.id.weatherAttribution).setOnClickListener {
            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://open-meteo.com/")
                )
            )
        }

        findViewById<TextView>(R.id.weatherLicence).setOnClickListener {
            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://creativecommons.org/licenses/by/4.0/")
                )
            )
        }

        // Handle booking confirmation.
        val scheduleButton = findViewById<Button>(R.id.scheduleButton)

        scheduleButton.setOnClickListener {

            if (eventId.isBlank()) {
                Toast.makeText(
                    this,
                    "Unable to add this event.",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            AlertDialog.Builder(this)
                .setTitle("Confirm booking")
                .setMessage(
                    "Have you already booked tickets for this event?"
                )
                .setNegativeButton("Not yet", null)
                .setPositiveButton("Yes, I've booked") { _, _ ->

                    val bookedPreferences = AccountStorage.getPreferences(
                        this,
                        "booked_events"
                    )

                    val bookedIds = bookedPreferences
                        .getStringSet("booked_event_ids", emptySet())
                        ?.toMutableSet() ?: mutableSetOf()

                    val bookedData = bookedPreferences
                        .getStringSet("booked_event_data", emptySet())
                        ?.toMutableSet() ?: mutableSetOf()

                    if (eventId in bookedIds) {
                        Toast.makeText(
                            this,
                            "This event is already in your schedule.",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@setPositiveButton
                    }

                    bookedIds.add(eventId)

                    val eventData = JSONObject().apply {
                        put("eventId", eventId)
                        put("name", eventName)
                        put("venue", eventVenue)
                        put("town", eventTown)
                        put("startTime", eventDate)
                        put("endTime", "")
                        put("imageUrl", eventImageUrl ?: "")
                        put("latitude", latitude)
                        put("longitude", longitude)
                        put("tags", org.json.JSONArray(eventTags))
                    }

                    bookedData.add(eventData.toString())

                    bookedPreferences.edit()
                        .putStringSet("booked_event_ids", bookedIds)
                        .putStringSet("booked_event_data", bookedData)
                        .apply()

                    EventReminderScheduler.scheduleReminders(
                        this,
                        eventId,
                        eventName,
                        eventDate
                    )

                    Toast.makeText(
                        this,
                        "Event added to your schedule!",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                .show()
        }

        // Load saved event information.
        val savedEventIds = sharedPreferences
            .getStringSet("saved_event_ids", emptySet())
            ?.toMutableSet() ?: mutableSetOf()

        val savedEventData = sharedPreferences
            .getStringSet("saved_event_data", emptySet())
            ?.toMutableSet() ?: mutableSetOf()

        updateBookmarkAppearance(eventId in savedEventIds)

        // Save or remove the event.
        saveButton.setOnClickListener {

            if (eventId.isBlank()) {
                Toast.makeText(
                    this,
                    "Unable to save this event.",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            val isSaved = eventId in savedEventIds

            if (isSaved) {
                savedEventIds.remove(eventId)

                savedEventData.removeAll { savedData ->
                    JSONObject(savedData).optString("eventId") == eventId
                }

            } else {
                savedEventIds.add(eventId)

                val eventData = JSONObject().apply {
                    put("eventId", eventId)
                    put("name", eventName)
                    put("venue", eventVenue)
                    put("town", eventTown)
                    put("startTime", eventDate)
                    put("endTime", "")
                    put("imageUrl", eventImageUrl ?: "")
                    put("latitude", latitude)
                    put("longitude", longitude)
                    put("tags", org.json.JSONArray(eventTags))
                }

                savedEventData.add(eventData.toString())
            }

            sharedPreferences.edit()
                .putStringSet("saved_event_ids", savedEventIds)
                .putStringSet("saved_event_data", savedEventData)
                .apply()

            updateBookmarkAppearance(!isSaved)

            Toast.makeText(
                this,
                if (isSaved) "Event removed from saved events"
                else "Event saved",
                Toast.LENGTH_SHORT
            ).show()
        }

        // Display event information.
        findViewById<ImageView>(R.id.detailEventImage).load(eventImageUrl) {
            crossfade(true)
        }

        findViewById<TextView>(R.id.detailEventTitle).text = eventName

        findViewById<TextView>(R.id.detailEventVenue).text =
            if (eventTown.isNotBlank()) {
                "$eventVenue, $eventTown"
            } else {
                eventVenue
            }

        findViewById<TextView>(R.id.detailEventDate).text =
            formatDate(eventDate)

        findViewById<com.google.android.material.chip.Chip>(R.id.detailEventCategory).text =
            eventCategory.ifBlank {
                eventTags.take(2).joinToString(" · ").ifBlank { "Event" }
            }

        findViewById<TextView>(R.id.detailEventDescription).text =
            eventDescription.ifBlank {
                "More information about this event hasn't been provided by the organiser."
            }

        // Share event details.
        findViewById<ImageButton>(R.id.shareButton).setOnClickListener {

            val venue = if (eventTown.isNotBlank()) {
                "$eventVenue, $eventTown"
            } else {
                eventVenue
            }

            val shareText = """
                Check out this event: $eventName

                Date: ${formatDate(eventDate)}
                Venue: $venue

                Found on SwansEvents.
            """.trimIndent()

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, eventName)
                putExtra(Intent.EXTRA_TEXT, shareText)
            }

            startActivity(
                Intent.createChooser(shareIntent, "Share event")
            )
        }

        // Return to home screen.
        findViewById<ImageButton>(R.id.backButton).setOnClickListener {
            finish()
        }

        // Open Google Maps with directions.
        val destination = if (latitude != 0.0 && longitude != 0.0) {
            "$latitude,$longitude"
        } else {
            listOf(eventVenue, eventTown)
                .filter { it.isNotBlank() }
                .joinToString(", ")
        }

        findViewById<Button>(R.id.directionsButton).setOnClickListener {
            val mapsUri = Uri.parse(
                "https://www.google.com/maps/dir/?api=1&destination=${Uri.encode(destination)}"
            )

            startActivity(Intent(Intent.ACTION_VIEW, mapsUri))
        }
    }

    private fun loadEventWeather(
        latitude: Double,
        longitude: Double,
        eventDate: String
    ) {
        val status = findViewById<TextView>(R.id.weatherStatus)
        val details = findViewById<View>(R.id.weatherDetails)

        status.text = "Checking event-day forecast..."
        details.visibility = View.GONE

        WeatherApi.getEventWeather(
            latitude = latitude,
            longitude = longitude,
            eventDate = eventDate,

            onSuccess = { weather ->

                status.text = "Forecast for your event"
                details.visibility = View.VISIBLE

                findViewById<TextView>(
                    R.id.weatherDescription
                ).text = weather.description

                findViewById<TextView>(
                    R.id.weatherTemperature
                ).text = String.format(
                    Locale.UK,
                    "High: %.1f°C    Low: %.1f°C",
                    weather.maxTemperature,
                    weather.minTemperature
                )

                findViewById<TextView>(
                    R.id.weatherRain
                ).text = "Chance of rain: ${weather.precipitationChance}%"

                findViewById<TextView>(
                    R.id.weatherAdvice
                ).text = when {
                    weather.precipitationChance >= 60 ->
                        "Consider bringing an umbrella or waterproof jacket."

                    weather.maxTemperature <= 10 ->
                        "Dress warmly for your event."

                    weather.maxTemperature >= 25 ->
                        "Stay hydrated and dress comfortably."

                    else ->
                        "Check the forecast again closer to your event."
                }
            },

            onError = { message ->
                status.text = message
                details.visibility = View.GONE
            }
        )
    }

    private fun formatDate(dateTime: String): String {
        return try {
            val datePart = dateTime.substringBefore(" ")
            val timePart = dateTime.substringAfter(" ").take(5)

            val parsedDate = SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.UK
            ).parse(datePart)

            val formattedDate = SimpleDateFormat(
                "EEEE d MMMM yyyy",
                Locale.UK
            ).format(parsedDate!!)

            "$formattedDate · $timePart"

        } catch (e: Exception) {
            dateTime
        }
    }
}
