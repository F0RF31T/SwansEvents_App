
package com.example.swansevents

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.chip.ChipGroup
import com.google.android.material.chip.Chip
import android.widget.Toast
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import android.widget.TextView

class ProfileActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)
        val profileEmail = findViewById<TextView>(R.id.profileEmail)
        val logoutButton = findViewById<MaterialButton>(R.id.logoutButton)

        profileEmail.text = FirebaseAuth.getInstance().currentUser?.email
            ?: "No account email found"

        logoutButton.setOnClickListener {
            FirebaseAuth.getInstance().signOut()

            Toast.makeText(this, "You have been logged out", Toast.LENGTH_SHORT).show()

            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        val interestChipGroup = findViewById<ChipGroup>(
            R.id.interestChipGroup
        )

        val preferences = AccountStorage.getPreferences(
            this,
            "user_profile"
        )

        val savedInterests = preferences.getStringSet(
            "user_interests",
            emptySet()
        ) ?: emptySet()

        for (i in 0 until interestChipGroup.childCount) {
            val chip = interestChipGroup.getChildAt(i) as Chip
            chip.isChecked = chip.text.toString() in savedInterests
        }

        interestChipGroup.setOnCheckedStateChangeListener { group, checkedIds ->

            val selectedInterests = checkedIds.map { id ->
                group.findViewById<Chip>(id).text.toString()
            }.toSet()

            preferences.edit()
                .putStringSet("user_interests", selectedInterests)
                .apply()
        }

        val bottomNav = findViewById<BottomNavigationView>(
            R.id.profileNav
        )

        bottomNav.selectedItemId = R.id.nav_profile

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home, R.id.nav_search -> {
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

                R.id.nav_schedule -> {
                    startActivity(
                        Intent(this, ScheduleActivity::class.java)
                    )
                    true
                }

                R.id.nav_profile -> true

                else -> false
            }
        }
    }
}
