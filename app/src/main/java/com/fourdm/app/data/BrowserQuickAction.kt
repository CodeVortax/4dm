package com.fourdm.app.data

/**
 * The configurable action shown in the browser's quick-action slot (the slot
 * that normally opens the tab switcher).
 */
enum class BrowserQuickAction(val storageValue: String) {
    TABS("tabs"),
    BOOKMARK("bookmark"),
    MORE("more"),
    DOWNLOADS("downloads"),
    ;

    companion object {
        fun fromStorage(value: String?): BrowserQuickAction =
            entries.firstOrNull { it.storageValue == value } ?: TABS
    }
}

data class Bookmark(
    val url: String,
    val title: String,
)

data class HistoryEntry(
    val url: String,
    val title: String,
    val visitedAt: Long,
)
