
package com.example.swansevents

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import org.json.JSONObject
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

class ScheduleActivity : AppCompatActivity() {

    private lateinit var scheduleAdapter: ScheduleAdapter

    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            if (isGranted) {
                // Notification permission granted.
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_schedule)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(
                Manifest.permission.POST_NOTIFICATIONS
            )
        }

        val scheduleList = findViewById<RecyclerView>(
            R.id.scheduleList
        )

        scheduleList.layoutManager = LinearLayoutManager(this)

        scheduleAdapter = ScheduleAdapter()
        scheduleList.adapter = scheduleAdapter

        scheduleAdapter.onRemoveBooking = { event ->

            AlertDialog.Builder(this)
                .setTitle("Remove booking?")
                .setMessage(
                    "Remove ${event.name} from your schedule?"
                )
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Remove") { _, _ ->

                    val preferences = AccountStorage.getPreferences(
                        this,
                        "booked_events"
                    )

                    val bookedIds = preferences
                        .getStringSet("booked_event_ids", emptySet())
                        ?.toMutableSet() ?: mutableSetOf()

                    val bookedData = preferences
                        .getStringSet("booked_event_data", emptySet())
                        ?.toMutableSet() ?: mutableSetOf()

                    bookedIds.remove(event.eventId)

                    bookedData.removeAll { jsonString ->
                        try {
                            JSONObject(jsonString)
                                .optString("eventId") == event.eventId
                        } catch (e: Exception) {
                            false
                        }
                    }

                    preferences.edit()
                        .putStringSet("booked_event_ids", bookedIds)
                        .putStringSet("booked_event_data", bookedData)
                        .apply()

                    EventReminderScheduler.cancelReminders(
                        this,
                        event.eventId
                    )

                    loadBookedEvents()
                }
                .show()
        }

        val bottomNav = findViewById<BottomNavigationView>(
            R.id.scheduleNav
        )

        bottomNav.selectedItemId = R.id.nav_schedule

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    startActivity(
                        Intent(this, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                        }
                    )
                    true
                }

                R.id.nav_saved -> {
                    startActivity(
                        Intent(this, SavedEventsActivity::class.java)
                    )
                    true
                }

                R.id.nav_schedule -> true

                R.id.nav_profile -> {
                    startActivity(
                        Intent(this, ProfileActivity::class.java)
                    )
                    true
                }

                else -> false
            }
        }

        loadBookedEvents()
    }

    private fun loadBookedEvents() {

        val preferences = AccountStorage.getPreferences(
            this,
            "booked_events"
        )

        val bookedData = preferences.getStringSet(
            "booked_event_data",
            emptySet()
        ) ?: emptySet()

        val bookedEvents = bookedData.mapNotNull { jsonString ->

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
                    longitude = json.optDouble("longitude").takeIf { it != 0.0 }
                )

            } catch (e: Exception) {
                null
            }
        }.sortedBy { it.startTime }

        scheduleAdapter.updateEvents(bookedEvents)

        val dayHeading = findViewById<TextView>(
            R.id.dayHeading
        )

        dayHeading.text = if (bookedEvents.isEmpty()) {
            "YOU HAVEN'T BOOKED ANY EVENTS YET"
        } else {
            "YOUR BOOKINGS"
        }
    }

    override fun onResume() {
        super.onResume()

        if (::scheduleAdapter.isInitialized) {
            loadBookedEvents()
        }
    }
}
