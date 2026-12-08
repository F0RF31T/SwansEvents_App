package com.example.swansevents

import android.content.Context
import android.content.SharedPreferences
import com.google.firebase.auth.FirebaseAuth

object AccountStorage {

    private const val MIGRATION_FILE = "account_storage_migration"
    private const val MIGRATION_KEY = "legacy_data_migrated"

    private val legacyFiles = listOf(
        "saved_events",
        "booked_events",
        "user_profile"
    )

    fun getPreferences(
        context: Context,
        storageName: String
    ): SharedPreferences {

        val appContext = context.applicationContext

        val userId = FirebaseAuth.getInstance().currentUser?.uid
            ?: throw IllegalStateException("No signed-in user")

        migrateLegacyData(appContext, userId)

        return appContext.getSharedPreferences(
            "${storageName}_$userId",
            Context.MODE_PRIVATE
        )
    }

    private fun migrateLegacyData(
        context: Context,
        userId: String
    ) {
        val migrationPreferences = context.getSharedPreferences(
            MIGRATION_FILE,
            Context.MODE_PRIVATE
        )

        if (migrationPreferences.getBoolean(MIGRATION_KEY, false)) {
            return
        }

        for (fileName in legacyFiles) {

            val oldPreferences = context.getSharedPreferences(
                fileName,
                Context.MODE_PRIVATE
            )

            val newPreferences = context.getSharedPreferences(
                "${fileName}_$userId",
                Context.MODE_PRIVATE
            )

            val editor = newPreferences.edit()

            for ((key, value) in oldPreferences.all) {

                // Preserve any data already stored for this account.
                if (newPreferences.contains(key)) {
                    continue
                }

                when (value) {
                    is String -> editor.putString(key, value)
                    is Boolean -> editor.putBoolean(key, value)
                    is Int -> editor.putInt(key, value)
                    is Long -> editor.putLong(key, value)
                    is Float -> editor.putFloat(key, value)
                    is Set<*> -> {
                        editor.putStringSet(
                            key,
                            value.filterIsInstance<String>().toSet()
                        )
                    }
                }
            }

            // Complete each file's migration before marking it finished.
            editor.commit()
        }

        migrationPreferences.edit()
            .putBoolean(MIGRATION_KEY, true)
            .commit()
    }
}
