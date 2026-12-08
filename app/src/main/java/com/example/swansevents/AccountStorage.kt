
package com.example.swansevents

import android.content.Context
import android.content.SharedPreferences
import com.google.firebase.auth.FirebaseAuth

object AccountStorage {

    fun getPreferences(
        context: Context,
        storageName: String
    ): SharedPreferences {

        val userId = FirebaseAuth.getInstance().currentUser?.uid
            ?: throw IllegalStateException("No signed-in user")

        val userPreferences = context.getSharedPreferences(
            "${storageName}_$userId",
            Context.MODE_PRIVATE
        )

        val migrationPreferences = context.getSharedPreferences(
            "account_storage_migrations_$userId",
            Context.MODE_PRIVATE
        )

        val migrationKey = "migrated_$storageName"

        if (!migrationPreferences.getBoolean(migrationKey, false)) {

            val oldPreferences = context.getSharedPreferences(
                storageName,
                Context.MODE_PRIVATE
            )

            if (userPreferences.all.isEmpty() && oldPreferences.all.isNotEmpty()) {

                val editor = userPreferences.edit()

                for ((key, value) in oldPreferences.all) {
                    when (value) {
                        is String -> editor.putString(key, value)
                        is Boolean -> editor.putBoolean(key, value)
                        is Int -> editor.putInt(key, value)
                        is Long -> editor.putLong(key, value)
                        is Float -> editor.putFloat(key, value)
                        is Set<*> -> {
                            val stringSet = value.filterIsInstance<String>().toSet()
                            editor.putStringSet(key, stringSet)
                        }
                    }
                }

                editor.apply()
            }

            migrationPreferences.edit()
                .putBoolean(migrationKey, true)
                .apply()
        }

        return userPreferences
    }
}
