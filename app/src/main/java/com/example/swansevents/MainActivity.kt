
package com.example.swansevents

import android.Manifest
import android.annotation.SuppressLint
import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.RecyclerView
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private var selectedLocation = "Swansea"

    private lateinit var eventAdapter: EventAdapter
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private val locationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->

            val granted =
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
                        permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true

            if (granted) {
                getDeviceLocation()
            } else {
                Toast.makeText(
                    this,
                    "Location permission denied. Showing $selectedLocation events.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (FirebaseAuth.getInstance().currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        enableEdgeToEdge()
        setContentView(R.layout.activity_home)

        fusedLocationClient =
            LocationServices.getFusedLocationProviderClient(this)

        // Restore the previously selected location.
        val locationPreferences = AccountStorage.getPreferences(
            this,
            "user_profile"
        )

        selectedLocation = locationPreferences.getString(
            "selected_location",
            "Swansea"
        ) ?: "Swansea"

        val manuallySelected = locationPreferences.getBoolean(
            "manual_location_selected",
            false
        )

        val locationText = findViewById<TextView>(R.id.locationText)
        locationText.text = "$selectedLocation, UK"

        // Allow users to choose a location manually.
        locationText.setOnClickListener {

            val locationInput = EditText(this).apply {
                setText(selectedLocation)
                hint = "Enter a city or location"
                setSelection(text.length)
            }

            AlertDialog.Builder(this)
                .setTitle("Choose location")
                .setView(locationInput)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Use location") { _, _ ->

                    val newLocation =
                        locationInput.text.toString().trim()

                    if (newLocation.isNotBlank()) {

                        selectedLocation = newLocation

                        // Remember the manually selected location.
                        locationPreferences.edit()
                            .putString("selected_location", selectedLocation)
                            .putBoolean("manual_location_selected", true)
                            .apply()

                        locationText.text = "$selectedLocation, UK"

                        loadEvents("events in $selectedLocation")
                    }
                }
                .show()
        }

        // Configure date filters.
        val filterButton =
            findViewById<android.widget.ImageButton>(R.id.filterButton)

        filterButton.setOnClickListener {

            val options = arrayOf(
                "Choose a date",
                "Clear date filter"
            )

            AlertDialog.Builder(this)
                .setTitle("Filter events")
                .setItems(options) { _, which ->

                    when (which) {

                        0 -> {
                            val calendar = Calendar.getInstance()

                            DatePickerDialog(
                                this,
                                { _, year, month, dayOfMonth ->

                                    val selectedCalendar =
                                        Calendar.getInstance().apply {
                                            set(year, month, dayOfMonth)
                                        }

                                    val formattedDate =
                                        SimpleDateFormat(
                                            "yyyy-MM-dd",
                                            Locale.UK
                                        ).format(selectedCalendar.time)

                                    eventAdapter.filterByDate(formattedDate)
                                },
                                calendar.get(Calendar.YEAR),
                                calendar.get(Calendar.MONTH),
                                calendar.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        }

                        1 -> eventAdapter.filterByDate(null)
                    }
                }
                .show()
        }

        // Handle system window insets.
        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { view, insets ->

            val systemBars =
                insets.getInsets(WindowInsetsCompat.Type.systemBars())

            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }

        // Set up event list.
        val eventList = findViewById<RecyclerView>(R.id.eventList)

        eventAdapter = EventAdapter()
        eventList.adapter = eventAdapter

        loadPreferredCategories()

        // Open event details when an event is selected.
        eventAdapter.onEventClick = { event ->

            val intent =
                Intent(this, EventDetailActivity::class.java).apply {

                    putExtra("event_id", event.eventId)
                    putExtra("event_name", event.name)
                    putExtra("event_venue", event.venue)
                    putExtra("event_town", event.town)
                    putExtra("event_date", event.startTime)
                    putExtra("event_image_url", event.imageUrl)
                    putExtra("event_category", event.category)
                    putExtra("event_description", event.description)

                    putExtra(
                        "event_latitude",
                        event.latitude ?: 0.0
                    )

                    putExtra(
                        "event_longitude",
                        event.longitude ?: 0.0
                    )

                    putStringArrayListExtra(
                        "event_tags",
                        ArrayList(event.tags)
                    )
                }

            startActivity(intent)
        }

        // Connect category chips to event filtering.
        val categoryChipGroup =
            findViewById<ChipGroup>(R.id.categoryChipGroup)

        categoryChipGroup.setOnCheckedStateChangeListener { group, checkedIds ->

            if (checkedIds.isNotEmpty()) {

                val selectedChip =
                    group.findViewById<Chip>(checkedIds[0])

                eventAdapter.filterByCategory(
                    selectedChip.text.toString()
                )
            }
        }

        // Load events using the restored location.
        loadEvents("events in $selectedLocation")

        // Configure search bar.
        val searchLayout =
            findViewById<TextInputLayout>(R.id.searchLayout)

        searchLayout.editText?.setOnEditorActionListener { _, actionId, _ ->

            if (actionId == EditorInfo.IME_ACTION_SEARCH) {

                val searchTerm = searchLayout.editText
                    ?.text
                    ?.toString()
                    ?.trim()
                    .orEmpty()

                val query = if (searchTerm.isBlank()) {
                    "events in $selectedLocation"
                } else {
                    "$searchTerm in $selectedLocation"
                }

                loadEvents(query)

                // Hide keyboard.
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

        // Configure bottom navigation.
        val bottomNav =
            findViewById<BottomNavigationView>(R.id.bottomNav)

        bottomNav.selectedItemId = R.id.nav_home

        bottomNav.setOnItemSelectedListener { item ->

            when (item.itemId) {

                R.id.nav_home -> true

                R.id.nav_schedule -> {
                    startActivity(
                        Intent(this, ScheduleActivity::class.java)
                    )
                    true
                }

                R.id.nav_saved -> {
                    startActivity(
                        Intent(this, SavedEventsActivity::class.java)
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

        // Only detect device location if the user has not
        // previously chosen a location manually.
        if (!manuallySelected) {

            if (hasLocationPermission()) {
                getDeviceLocation()
            } else {
                locationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    )
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()

        if (::eventAdapter.isInitialized) {

            loadPreferredCategories()

            findViewById<BottomNavigationView>(
                R.id.bottomNav
            ).selectedItemId = R.id.nav_home
        }
    }

    // Check whether either location permission is available.
    private fun hasLocationPermission(): Boolean {

        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||

                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
    }

    // Load events from Data Thistle.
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

    // Load the user's preferred event categories.
    private fun loadPreferredCategories() {

        val preferences = AccountStorage.getPreferences(
            this,
            "user_profile"
        )

        val preferredCategories = preferences.getStringSet(
            "user_interests",
            emptySet()
        )?.toSet() ?: emptySet()

        eventAdapter.setPreferredCategories(
            preferredCategories
        )
    }

    // Retrieve the device's current location.
    @SuppressLint("MissingPermission")
    private fun getDeviceLocation() {

        if (!hasLocationPermission()) return

        try {

            fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                CancellationTokenSource().token
            ).addOnSuccessListener { location ->

                if (location != null) {
                    resolveDeviceLocation(location)
                } else {
                    getLastKnownLocation()
                }

            }.addOnFailureListener {
                getLastKnownLocation()
            }

        } catch (e: SecurityException) {

            Toast.makeText(
                this,
                "Location permission is required.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Fall back to the last known device location.
    @SuppressLint("MissingPermission")
    private fun getLastKnownLocation() {

        if (!hasLocationPermission()) return

        try {

            fusedLocationClient.lastLocation
                .addOnSuccessListener { location ->

                    if (location != null) {
                        resolveDeviceLocation(location)
                    } else {

                        Toast.makeText(
                            this,
                            "Location unavailable. Please choose a city manually.",
                            Toast.LENGTH_LONG
                        ).show()
                    }

                }.addOnFailureListener {

                    Toast.makeText(
                        this,
                        "Unable to access location. Please choose a city manually.",
                        Toast.LENGTH_LONG
                    ).show()
                }

        } catch (e: SecurityException) {

            Toast.makeText(
                this,
                "Location permission is required.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Convert device coordinates into a UK city.
    private fun resolveDeviceLocation(location: Location) {

        val executor = Executors.newSingleThreadExecutor()

        executor.execute {

            try {

                @Suppress("DEPRECATION")
                val addresses = Geocoder(
                    this,
                    Locale.UK
                ).getFromLocation(
                    location.latitude,
                    location.longitude,
                    1
                )

                val address = addresses?.firstOrNull()

                val city =
                    address?.locality
                        ?: address?.subAdminArea

                val countryCode = address?.countryCode

                runOnUiThread {

                    if (countryCode != "GB") {

                        Toast.makeText(
                            this,
                            "Device location is outside the UK. Showing Swansea events.",
                            Toast.LENGTH_LONG
                        ).show()

                        return@runOnUiThread
                    }

                    if (!city.isNullOrBlank()) {

                        selectedLocation = city

                        // Persist the automatically detected location too.
                        AccountStorage.getPreferences(
                            this,
                            "user_profile"
                        ).edit()
                            .putString("selected_location", selectedLocation)
                            .apply()

                        findViewById<TextView>(
                            R.id.locationText
                        ).text = "$selectedLocation, UK"

                        loadEvents("events in $selectedLocation")

                    } else {

                        Toast.makeText(
                            this,
                            "Couldn't identify your city. Please choose manually.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

            } catch (e: Exception) {

                runOnUiThread {

                    Toast.makeText(
                        this,
                        "Couldn't determine your city. Please choose manually.",
                        Toast.LENGTH_LONG
                    ).show()
                }

            } finally {
                executor.shutdown()
            }
        }
    }
}
