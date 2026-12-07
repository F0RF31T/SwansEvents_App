
package com.example.swansevents

import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.textfield.TextInputLayout

class MainActivity : AppCompatActivity() {

    private lateinit var eventAdapter: EventAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_home)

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

        val eventList = findViewById<RecyclerView>(
            R.id.eventList
        )

        eventAdapter = EventAdapter()
        eventList.adapter = eventAdapter

        // Connect category chips to event filtering.
        val categoryChipGroup = findViewById<ChipGroup>(
            R.id.categoryChipGroup
        )

        categoryChipGroup.setOnCheckedStateChangeListener { group, checkedIds ->

            if (checkedIds.isNotEmpty()) {
                val selectedChip = group.findViewById<Chip>(
                    checkedIds[0]
                )

                eventAdapter.filterByCategory(
                    selectedChip.text.toString()
                )
            }
        }

        // Load the initial Swansea events.
        loadEvents("events in Swansea")

        // Configure the search bar.
        val searchLayout = findViewById<TextInputLayout>(
            R.id.searchLayout
        )

        searchLayout.editText?.setOnEditorActionListener {
                _, actionId, _ ->

            if (actionId == EditorInfo.IME_ACTION_SEARCH) {

                val searchTerm = searchLayout.editText
                    ?.text
                    ?.toString()
                    ?.trim()
                    .orEmpty()

                val query = if (searchTerm.isBlank()) {
                    "events in Swansea"
                } else {
                    "$searchTerm in Swansea"
                }

                loadEvents(query)

                // Hide the keyboard.
                val keyboard = getSystemService(
                    Context.INPUT_METHOD_SERVICE
                ) as InputMethodManager

                keyboard.hideSoftInputFromWindow(
                    searchLayout.windowToken,
                    0
                )

                true
            } else {
                false
            }
        }
    }

    private fun loadEvents(query: String) {

        DataThistleApi.searchEvents(
            query = query,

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
