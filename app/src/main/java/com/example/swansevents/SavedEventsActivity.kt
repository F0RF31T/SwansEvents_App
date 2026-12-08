
package com.example.swansevents

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.json.JSONObject

class SavedEventsActivity : AppCompatActivity() {

    private lateinit var eventAdapter: EventAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_saved_events)

        val savedEventList = findViewById<RecyclerView>(
            R.id.savedEventList
        )

        val emptyMessage = findViewById<TextView>(
            R.id.emptySavedMessage
        )

        savedEventList.layoutManager = LinearLayoutManager(this)

        eventAdapter = EventAdapter()
        savedEventList.adapter = eventAdapter

        eventAdapter.onEventClick = { event ->

            val intent = Intent(this, EventDetailActivity::class.java).apply {
                putExtra("event_id", event.eventId)
                putExtra("event_name", event.name)
                putExtra("event_venue", event.venue)
                putExtra("event_town", event.town)
                putExtra("event_date", event.startTime)
                putExtra("event_image_url", event.imageUrl)
                putExtra("event_latitude", event.latitude ?: 0.0)
                putExtra("event_longitude", event.longitude ?: 0.0)
                putStringArrayListExtra(
                    "event_tags",
                    ArrayList(event.tags)
                )
            }

            startActivity(intent)
        }

        loadSavedEvents(emptyMessage)

        val bottomNav = findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(
            R.id.bottomNav
        )

        bottomNav.selectedItemId = R.id.nav_saved

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    finish()
                    true
                }

                R.id.nav_saved -> true

                R.id.nav_schedule -> {
                    startActivity(
                        Intent(this, ScheduleActivity::class.java)
                    )
                    true
                }

                R.id.nav_profile -> {
                    startActivity(
                        Intent(this, ProfileActivity::class.java)
                    )
                    true
                }

                else -> false
            }
        }
    }

    private fun loadSavedEvents(emptyMessage: TextView) {

        val sharedPreferences = AccountStorage.getPreferences(
            this,
            "saved_events"
        )

        val savedData = sharedPreferences.getStringSet(
            "saved_event_data",
            emptySet()
        ) ?: emptySet()

        val savedEvents = savedData.mapNotNull { jsonString ->

            try {
                val json = JSONObject(jsonString)

                val tagsJson = json.optJSONArray("tags")
                val tags = mutableListOf<String>()

                if (tagsJson != null) {
                    for (i in 0 until tagsJson.length()) {
                        tags.add(tagsJson.getString(i))
                    }
                }

                Event(
                    eventId = json.optString("eventId"),
                    name = json.optString("name"),
                    tags = tags,
                    venue = json.optString("venue"),
                    town = json.optString("town"),
                    startTime = json.optString("startTime"),
                    endTime = json.optString("endTime"),
                    latitude = json.optDouble("latitude").takeIf { it != 0.0 },
                    longitude = json.optDouble("longitude").takeIf { it != 0.0 },
                    imageUrl = json.optString("imageUrl").takeIf { it.isNotBlank() }
                )

            } catch (e: Exception) {
                null
            }
        }

        eventAdapter.updateEvents(savedEvents)

        emptyMessage.visibility = if (savedEvents.isEmpty()) {
            View.VISIBLE
        } else {
            View.GONE
        }
    }

    override fun onResume() {
        super.onResume()

        if (::eventAdapter.isInitialized) {
            loadSavedEvents(findViewById(R.id.emptySavedMessage))
        }
    }
}
