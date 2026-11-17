package compose.project.tutorapp.data.local

import android.content.Context
import android.content.SharedPreferences

private var appContext: Context? = null
private lateinit var preferences: SharedPreferences

fun initializeAppStorage(context: Context) {
    appContext = context.applicationContext
    preferences = context.applicationContext.getSharedPreferences("peer_tutor", Context.MODE_PRIVATE)
}

fun getAppContext(): Context {
    check(appContext != null) { "App context not initialized." }
    return appContext!!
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
