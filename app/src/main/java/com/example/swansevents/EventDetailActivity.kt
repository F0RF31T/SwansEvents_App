
package com.example.swansevents

import android.content.Intent
import org.json.JSONObject
import android.net.Uri
import android.widget.Button
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.chip.Chip
import java.text.SimpleDateFormat
import java.util.Locale
import android.widget.Toast
import kotlin.collections.arrayListOf

class EventDetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_event_detail)

        // Retrieve the selected event's information.
        val eventName = intent.getStringExtra("event_name") ?: "Event"
        val eventId = intent.getStringExtra("event_id") ?: ""
        val eventVenue = intent.getStringExtra("event_venue") ?: "Venue unavailable"
        val eventTown = intent.getStringExtra("event_town") ?: ""
        val eventDate = intent.getStringExtra("event_date") ?: ""
        val eventTags = intent.getStringArrayListExtra("event_tags") ?: arrayListOf()
        // Access locally saved events.
        val sharedPreferences = getSharedPreferences(
            "saved_events",
            MODE_PRIVATE
        )

        val saveButton = findViewById<ImageButton>(R.id.saveButton)

        // Check whether this event is already bookmarked.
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

        val savedEventIds = sharedPreferences
            .getStringSet("saved_event_ids", emptySet())
            ?.toMutableSet() ?: mutableSetOf()

        val savedEventData = sharedPreferences
            .getStringSet("saved_event_data", emptySet())
            ?.toMutableSet() ?: mutableSetOf()

        updateBookmarkAppearance(eventId in savedEventIds)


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
                // Remove the event from saved events.
                savedEventIds.remove(eventId)

                savedEventData.removeAll { savedData ->
                    JSONObject(savedData).optString("eventId") == eventId
                }

            } else {
                // Create and store the event details.
                savedEventIds.add(eventId)

                val eventData = JSONObject().apply {
                    put("eventId", eventId)
                    put("name", eventName)
                    put("venue", eventVenue)
                    put("town", eventTown)
                    put("startTime", eventDate)
                    put("endTime", "")

                    put("latitude", intent.getDoubleExtra("event_latitude", 0.0))
                    put("longitude", intent.getDoubleExtra("event_longitude", 0.0))

                    put("tags", org.json.JSONArray(eventTags))
                }

                savedEventData.add(eventData.toString())
            }

            // Save both IDs and event details.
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


        // Display the event information.
        findViewById<TextView>(R.id.detailEventTitle).text = eventName

        findViewById<TextView>(R.id.detailEventVenue).text =
            if (eventTown.isNotBlank()) {
                "$eventVenue, $eventTown"
            } else {
                eventVenue
            }

        findViewById<TextView>(R.id.detailEventDate).text =
            formatDate(eventDate)

        findViewById<Chip>(R.id.detailEventCategory).text =
            eventTags.take(2).joinToString(" · ").ifBlank { "Event" }

        // Return to the home screen.
        findViewById<ImageButton>(R.id.backButton).setOnClickListener {
            finish()
        }

        // Open Google Maps with directions to the event.
        val latitude = intent.getDoubleExtra("event_latitude", 0.0)
        val longitude = intent.getDoubleExtra("event_longitude", 0.0)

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
