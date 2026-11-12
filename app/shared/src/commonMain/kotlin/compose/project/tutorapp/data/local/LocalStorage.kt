package compose.project.tutorapp.data.local

interface AppStorage {
    fun get(key: String): String?
    fun put(key: String, value: String)
    fun remove(key: String)
}

expect object LocalStorage : AppStorage {
    override fun get(key: String): String?
    override fun put(key: String, value: String)
    override fun remove(key: String)
}

internal object RecordCodec {
    fun encode(values: List<String>): String = buildString {
        values.forEach { value ->
            append(value.length)
            append(':')
            append(value)
        }
    }

    fun decode(value: String): List<String>? {
        val result = mutableListOf<String>()
        var index = 0
        while (index < value.length) {
            val separator = value.indexOf(':', index)
            if (separator < 0) return null
            val length = value.substring(index, separator).toIntOrNull() ?: return null
            if (length < 0) return null
            val start = separator + 1
            if (length > value.length - start) return null
            val end = start + length
            result += value.substring(start, end)
            index = end
        }
        return result
    }

    fun encodeRecords(records: List<List<String>>): String = encode(records.map(::encode))

    fun decodeRecords(value: String?, fieldCount: Int): List<List<String>> {
        if (value == null) return emptyList()
        return decode(value).orEmpty().mapNotNull { record ->
            decode(record)?.takeIf { it.size == fieldCount }
        }
    }
}
