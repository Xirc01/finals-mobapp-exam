package compose.project.tutorapp.data.local

import platform.Foundation.NSUserDefaults

actual object LocalStorage : AppStorage {
    actual override fun get(key: String): String? = NSUserDefaults.standardUserDefaults.stringForKey(key)

    actual override fun put(key: String, value: String) {
        NSUserDefaults.standardUserDefaults.setObject(value, forKey = key)
    }

    actual override fun remove(key: String) {
        NSUserDefaults.standardUserDefaults.removeObjectForKey(key)
    }
}
