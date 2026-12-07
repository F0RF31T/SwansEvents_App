package com.example.swansevents

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.util.Log

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_home)
        DataThistleApi.searchEvents(
            query = "events in Swansea",
            onSuccess = { events ->
                Log.d("DataThistle", "Events received: ${events.size}")

                events.forEach { event ->
                    Log.d(
                        "DataThistle",
                        "${event.name} | ${event.venue} | ${event.startTime}"
                    )
                }
            },
            onError = { error ->
                Log.e("DataThistle", "API request failed: $error")
            }
        )
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }
}