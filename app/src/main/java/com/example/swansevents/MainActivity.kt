
package com.example.swansevents

import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    private lateinit var eventAdapter: EventAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_home)

        // Handle system bars and screen insets.
        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { view, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }

        // Find the RecyclerView.
        val eventList = findViewById<RecyclerView>(
            R.id.eventList
        )

        // Create and attach the adapter.
        eventAdapter = EventAdapter()
        eventList.adapter = eventAdapter

        // Retrieve live events from Data Thistle.
        DataThistleApi.searchEvents(
            query = "events in Swansea",

            onSuccess = { events ->

                eventAdapter.updateEvents(events)

                if (events.isEmpty()) {
                    Toast.makeText(
                        this,
                        "No events found.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },

            onError = { error ->

                Toast.makeText(
                    this,
                    "Failed to load events: $error",
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }
}
