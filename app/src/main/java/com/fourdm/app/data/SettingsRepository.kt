package com.fourdm.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private val conflictPolicyKey = stringPreferencesKey("conflict_policy")
    private val quickActionKey = stringPreferencesKey("browser_quick_action")
    private val bookmarksKey = stringPreferencesKey("browser_bookmarks")
    private val historyKey = stringPreferencesKey("browser_history")

    private val preferences: Flow<Preferences> = context.dataStore.data
        .catch { throwable ->
            if (throwable is IOException) emit(emptyPreferences()) else throw throwable
        }

    val themeMode: Flow<String> = preferences.map { values ->
        values[themeKey] ?: THEME_SYSTEM
    }

    val conflictPolicy: Flow<ConflictPolicy> = preferences.map { values ->
        val stored = values[conflictPolicyKey] ?: ConflictPolicy.RENAME.name
        runCatching { ConflictPolicy.valueOf(stored) }.getOrDefault(ConflictPolicy.RENAME)
    }

    val browserQuickAction: Flow<BrowserQuickAction> = preferences.map { values ->
        BrowserQuickAction.fromStorage(values[quickActionKey])
    }

    val bookmarks: Flow<List<Bookmark>> = preferences.map { values ->
        parseBookmarks(values[bookmarksKey])
    }

    val history: Flow<List<HistoryEntry>> = preferences.map { values ->
        parseHistory(values[historyKey])
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { values ->
            values[themeKey] = mode
        }
    }

    suspend fun setConflictPolicy(policy: ConflictPolicy) {
        context.dataStore.edit { values ->
            values[conflictPolicyKey] = policy.name
        }
    }

    suspend fun setBrowserQuickAction(action: BrowserQuickAction) {
        context.dataStore.edit { values ->
            values[quickActionKey] = action.storageValue
        }
    }

    suspend fun toggleBookmark(url: String, title: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isEmpty()) return
        context.dataStore.edit { values ->
            val current = parseBookmarks(values[bookmarksKey]).toMutableList()
            val existing = current.indexOfFirst { it.url == cleanUrl }
            if (existing >= 0) {
                current.removeAt(existing)
            } else {
                current.add(
                    0,
                    Bookmark(
                        url = cleanUrl,
                        title = title.trim().ifBlank { cleanUrl },
                    ),
                )
            }
            values[bookmarksKey] = encodeBookmarks(current.take(MAX_BOOKMARKS))
        }
    }

    suspend fun removeBookmark(url: String) {
        context.dataStore.edit { values ->
            val current = parseBookmarks(values[bookmarksKey]).filterNot { it.url == url }
            values[bookmarksKey] = encodeBookmarks(current)
        }
    }

    suspend fun recordVisit(url: String, title: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isEmpty()) return
        context.dataStore.edit { values ->
            val now = System.currentTimeMillis()
            val current = parseHistory(values[historyKey])
                .filterNot { it.url == cleanUrl }
                .toMutableList()
            current.add(
                0,
                HistoryEntry(
                    url = cleanUrl,
                    title = title.trim().ifBlank { cleanUrl },
                    visitedAt = now,
                ),
            )
            values[historyKey] = encodeHistory(current.take(MAX_HISTORY))
        }
    }

    suspend fun removeHistory(url: String) {
        context.dataStore.edit { values ->
            val current = parseHistory(values[historyKey]).filterNot { it.url == url }
            values[historyKey] = encodeHistory(current)
        }
    }

    suspend fun clearHistory() {
        context.dataStore.edit { values -> values.remove(historyKey) }
    }

    private fun parseBookmarks(raw: String?): List<Bookmark> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val url = item.optString("url").trim()
                    if (url.isBlank()) continue
                    add(
                        Bookmark(
                            url = url,
                            title = item.optString("title").trim().ifBlank { url },
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeBookmarks(bookmarks: List<Bookmark>): String {
        val array = JSONArray()
        bookmarks.forEach { bookmark ->
            array.put(
                JSONObject()
                    .put("url", bookmark.url)
                    .put("title", bookmark.title),
            )
        }
        return array.toString()
    }

    private fun parseHistory(raw: String?): List<HistoryEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val url = item.optString("url").trim()
                    if (url.isBlank()) continue
                    add(
                        HistoryEntry(
                            url = url,
                            title = item.optString("title").trim().ifBlank { url },
                            visitedAt = item.optLong("visitedAt"),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeHistory(entries: List<HistoryEntry>): String {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(
                JSONObject()
                    .put("url", entry.url)
                    .put("title", entry.title)
                    .put("visitedAt", entry.visitedAt),
            )
        }
        return array.toString()
    }

    companion object {
        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"
        private const val MAX_BOOKMARKS = 200
        private const val MAX_HISTORY = 300
    }
}
