package compose.project.tutorapp.data.local

import java.util.prefs.Preferences

private val preferences = Preferences.userRoot().node("compose/project/tutorapp")

actual object LocalStorage : AppStorage {
    actual override fun get(key: String): String? = preferences.get(key, null)

    actual override fun put(key: String, value: String) {
        preferences.put(key, value)
        preferences.flush()
    }

    actual override fun remove(key: String) {
        preferences.remove(key)
        preferences.flush()
    }
}
