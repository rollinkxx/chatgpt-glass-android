package com.rollinkxx.chatgptglass.activity

import android.content.Context
import android.content.SharedPreferences

/** Categories are fixed native events; callers must never pass page content or URLs. */
internal enum class ActivityCategory {
    WEB_PAGE_LOADING,
    WEB_PAGE_LOADED,
    NETWORK_ERROR,
    TLS_ERROR,
    RENDERER_RECOVERED,
    DOWNLOAD_ENQUEUED,
    MICROPHONE_GRANTED,
    MICROPHONE_DENIED,
    CACHE_CLEARED,
    SESSION_CLEARED
}

internal data class ActivityLogEntry(
    val id: Long,
    val timestampMillis: Long,
    val category: ActivityCategory,
    val title: String,
    val detail: String
)

internal object ActivityHistoryCodec {
    fun encode(entry: ActivityLogEntry): String = listOf(
        entry.id.toString(),
        entry.timestampMillis.toString(),
        entry.category.name,
        escape(entry.title),
        escape(entry.detail)
    ).joinToString("|")

    fun decode(record: String): ActivityLogEntry? {
        val parts = record.split('|', limit = 5)
        if (parts.size != 5) return null
        val id = parts[0].toLongOrNull()?.takeIf { it >= 0L } ?: return null
        val timestamp = parts[1].toLongOrNull()?.takeIf { it >= 0L } ?: return null
        val category = runCatching { ActivityCategory.valueOf(parts[2]) }.getOrNull() ?: return null
        val title = unescape(parts[3]) ?: return null
        val detail = unescape(parts[4]) ?: return null
        return ActivityLogEntry(id, timestamp, category, title, detail)
    }

    private fun escape(value: String): String = buildString(value.length) {
        value.forEach { character ->
            when (character) {
                '%' -> append("%25")
                '|' -> append("%7C")
                '\r' -> append("%0D")
                '\n' -> append("%0A")
                else -> append(character)
            }
        }
    }

    private fun unescape(value: String): String? = buildString(value.length) {
        var index = 0
        while (index < value.length) {
            val character = value[index]
            if (character != '%') {
                append(character)
                index++
                continue
            }
            if (index + 2 >= value.length) return null
            when (value.substring(index + 1, index + 3)) {
                "25" -> append('%')
                "7C" -> append('|')
                "0D" -> append('\r')
                "0A" -> append('\n')
                else -> return null
            }
            index += 3
        }
    }
}

internal class ActivityHistoryRepository(context: Context) {
    private val preferences: SharedPreferences = context.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    @Synchronized
    fun record(category: ActivityCategory, title: String, detail: String) {
        val nextId = (preferences.getLong(KEY_NEXT_ID, 0L) + 1L).coerceAtLeast(1L)
        val entry = ActivityLogEntry(
            id = nextId,
            timestampMillis = System.currentTimeMillis(),
            category = category,
            title = title.take(MAX_TITLE_LENGTH),
            detail = detail.take(MAX_DETAIL_LENGTH)
        )
        val editor = preferences.edit()
            .putLong(KEY_NEXT_ID, nextId)
            .putString(eventKey(nextId), ActivityHistoryCodec.encode(entry))

        val retainedIds = preferences.all.keys
            .asSequence()
            .filter { it.startsWith(EVENT_PREFIX) }
            .mapNotNull { key ->
                (preferences.all[key] as? String)?.let(ActivityHistoryCodec::decode)
            }
            .plus(entry)
            .sortedByDescending { it.id }
            .take(MAX_ENTRIES)
            .mapTo(mutableSetOf()) { it.id }

        preferences.all.keys
            .filter { it.startsWith(EVENT_PREFIX) }
            .forEach { key ->
                val id = key.removePrefix(EVENT_PREFIX).toLongOrNull()
                if (id == null || id !in retainedIds) editor.remove(key)
            }
        editor.apply()
    }

    @Synchronized
    fun recent(limit: Int = MAX_ENTRIES): List<ActivityLogEntry> {
        if (limit <= 0) return emptyList()
        return preferences.all.entries
            .asSequence()
            .filter { it.key.startsWith(EVENT_PREFIX) }
            .mapNotNull { (_, value) -> (value as? String)?.let(ActivityHistoryCodec::decode) }
            .sortedWith(compareByDescending<ActivityLogEntry> { it.id }.thenByDescending { it.timestampMillis })
            .take(limit.coerceAtMost(MAX_ENTRIES))
            .toList()
    }

    @Synchronized
    fun clear() {
        val editor = preferences.edit().remove(KEY_NEXT_ID)
        preferences.all.keys
            .filter { it.startsWith(EVENT_PREFIX) }
            .forEach(editor::remove)
        editor.apply()
    }

    private fun eventKey(id: Long) = "$EVENT_PREFIX$id"

    private companion object {
        const val PREFERENCES_NAME = "chatgpt_glass_activity_history"
        const val KEY_NEXT_ID = "next_id"
        const val EVENT_PREFIX = "event_"
        const val MAX_ENTRIES = 100
        const val MAX_TITLE_LENGTH = 80
        const val MAX_DETAIL_LENGTH = 240
    }
}
