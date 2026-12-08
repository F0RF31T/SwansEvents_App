package com.example.swansevents

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth

class ProfileActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        val profileEmail = findViewById<TextView>(R.id.profileEmail)
        val logoutButton = findViewById<MaterialButton>(R.id.logoutButton)
        val changePasswordButton = findViewById<MaterialButton>(
            R.id.changePasswordButton
        )
        val deleteAccountButton = findViewById<MaterialButton>(
            R.id.deleteAccountButton
        )

        profileEmail.text = FirebaseAuth.getInstance().currentUser?.email
            ?: "No account email found"

        changePasswordButton.setOnClickListener {
            showChangePasswordDialog()
        }

        deleteAccountButton.setOnClickListener {
            showDeleteAccountDialog()
        }

        logoutButton.setOnClickListener {
            FirebaseAuth.getInstance().signOut()

            Toast.makeText(
                this,
                "You have been logged out",
                Toast.LENGTH_SHORT
            ).show()

            val intent = Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
            }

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

    private fun showChangePasswordDialog() {
        val user = FirebaseAuth.getInstance().currentUser
        val email = user?.email

        if (user == null || email == null) {
            Toast.makeText(
                this,
                "No signed-in account found",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val currentPasswordInput = EditText(this).apply {
            hint = "Current password"
            inputType = InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

        val newPasswordInput = EditText(this).apply {
            hint = "New password"
            inputType = InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

        val confirmPasswordInput = EditText(this).apply {
            hint = "Confirm new password"
            inputType = InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

        val fields = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val padding = (20 * resources.displayMetrics.density).toInt()
            setPadding(padding, 0, padding, 0)
            addView(currentPasswordInput)
            addView(newPasswordInput)
            addView(confirmPasswordInput)
        }

        AlertDialog.Builder(this)
            .setTitle("Change password")
            .setView(fields)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Update") { _, _ ->
                val currentPassword = currentPasswordInput.text.toString()
                val newPassword = newPasswordInput.text.toString()
                val confirmPassword = confirmPasswordInput.text.toString()

                when {
                    currentPassword.isBlank() ||
                            newPassword.isBlank() ||
                            confirmPassword.isBlank() -> {
                        Toast.makeText(
                            this,
                            "Fill in all password fields",
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                    newPassword.length < 6 -> {
                        Toast.makeText(
                            this,
                            "New password must be at least 6 characters",
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                    newPassword != confirmPassword -> {
                        Toast.makeText(
                            this,
                            "New passwords do not match",
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                    else -> {
                        val credential = EmailAuthProvider.getCredential(
                            email,
                            currentPassword
                        )

                        user.reauthenticate(credential)
                            .addOnSuccessListener {
                                user.updatePassword(newPassword)
                                    .addOnSuccessListener {
                                        Toast.makeText(
                                            this,
                                            "Password updated",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                    .addOnFailureListener { error ->
                                        Toast.makeText(
                                            this,
                                            error.localizedMessage
                                                ?: "Could not update password",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                            }
                            .addOnFailureListener {
                                Toast.makeText(
                                    this,
                                    "Current password is incorrect",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                    }
                }
            }
            .show()
    }

    private fun showDeleteAccountDialog() {
        val user = FirebaseAuth.getInstance().currentUser
        val email = user?.email

        if (user == null || email == null) {
            Toast.makeText(
                this,
                "No signed-in account found",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val passwordInput = EditText(this).apply {
            hint = "Current password"
            inputType = InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

        val padding = (20 * resources.displayMetrics.density).toInt()
        val inputContainer = LinearLayout(this).apply {
            setPadding(padding, 0, padding, 0)
            addView(
                passwordInput,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }

        AlertDialog.Builder(this)
            .setTitle("Delete account?")
            .setMessage(
                "This permanently deletes your account and removes its saved events, " +
                        "schedule and interests from this device. This cannot be undone."
            )
            .setView(inputContainer)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                val password = passwordInput.text.toString()

                if (password.isBlank()) {
                    Toast.makeText(
                        this,
                        "Enter your current password",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setPositiveButton
                }

                val userId = user.uid
                val credential = EmailAuthProvider.getCredential(email, password)

                user.reauthenticate(credential)
                    .addOnSuccessListener {
                        // Cancel reminders while this account is still signed in.
                        val bookedPreferences = getSharedPreferences(
                            "booked_events_$userId",
                            MODE_PRIVATE
                        )

                        val bookedEventIds = bookedPreferences
                            .getStringSet("booked_event_ids", emptySet())
                            .orEmpty()

                        bookedEventIds.forEach { eventId ->
                            EventReminderScheduler.cancelReminders(
                                this,
                                eventId
                            )
                        }

                        user.delete()
                            .addOnSuccessListener {
                                listOf(
                                    "saved_events_$userId",
                                    "booked_events_$userId",
                                    "user_profile_$userId"
                                ).forEach { preferenceName ->
                                    getSharedPreferences(
                                        preferenceName,
                                        MODE_PRIVATE
                                    ).edit().clear().apply()
                                }

                                FirebaseAuth.getInstance().signOut()

                                Toast.makeText(
                                    this,
                                    "Account deleted",
                                    Toast.LENGTH_LONG
                                ).show()

                                val intent = Intent(
                                    this,
                                    LoginActivity::class.java
                                ).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                            Intent.FLAG_ACTIVITY_CLEAR_TASK
                                }

                                startActivity(intent)
                                finish()
                            }
                            .addOnFailureListener { error ->
                                Toast.makeText(
                                    this,
                                    error.localizedMessage
                                        ?: "Could not delete account",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                    }
                    .addOnFailureListener {
                        Toast.makeText(
                            this,
                            "Current password is incorrect",
                            Toast.LENGTH_LONG
                        ).show()
                    }
            }
            .show()
    }
}