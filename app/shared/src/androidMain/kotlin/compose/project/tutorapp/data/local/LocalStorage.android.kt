package compose.project.tutorapp.data.local

import android.content.Context
import android.content.SharedPreferences

private lateinit var preferences: SharedPreferences

fun initializeAppStorage(context: Context) {
    preferences = context.applicationContext.getSharedPreferences("peer_tutor", Context.MODE_PRIVATE)
}

actual object LocalStorage : AppStorage {
    private fun storage(): SharedPreferences {
        check(::preferences.isInitialized) { "Initialize app storage before starting the app." }
        return preferences
    }

    actual override fun get(key: String): String? = storage().getString(key, null)

    actual override fun put(key: String, value: String) {
        check(storage().edit().putString(key, value).commit()) { "Could not save app data." }
    }

    actual override fun remove(key: String) {
        check(storage().edit().remove(key).commit()) { "Could not remove app data." }
    }
}
