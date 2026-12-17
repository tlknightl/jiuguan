package com.sillytavern.viewer

import android.content.SharedPreferences
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * 自定义酒馆站点书签数据模型（完全由用户自定义备注标签与地址，不含预设分类标签）。
 */
data class TavernBookmark(
    val id: String,
    val label: String,
    val url: String,
    val accountUser: String = ""
)

/**
 * 持久化管理多个酒馆站点书签，并与传统 `server_url` 键值保持向后兼容。
 */
object TavernBookmarkStore {
    const val KEY_BOOKMARKS_JSON = "tavern_bookmarks_json"
    const val KEY_ACTIVE_BOOKMARK_ID = "active_tavern_bookmark_id"
    private const val KEY_LEGACY_SERVER_URL = "server_url"

    fun deriveNeutralHostLabel(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return "未命名站点"
        val parsed = runCatching { Uri.parse(trimmed) }.getOrNull()
        val host = parsed?.host?.trim().orEmpty()
        if (host.isNotEmpty()) {
            val port = parsed?.port ?: -1
            return if (port > 0) "$host:$port" else host
        }
        return trimmed
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .ifBlank { trimmed }
            .take(24)
    }

    fun displayLabel(bookmark: TavernBookmark): String {
        return bookmark.label.trim().ifEmpty { deriveNeutralHostLabel(bookmark.url) }
    }

    fun loadBookmarks(prefs: SharedPreferences): MutableList<TavernBookmark> {
        val list = mutableListOf<TavernBookmark>()
        val hasStoredKey = prefs.contains(KEY_BOOKMARKS_JSON)
        val rawJson = prefs.getString(KEY_BOOKMARKS_JSON, null)
        if (!rawJson.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(rawJson)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim().ifEmpty { UUID.randomUUID().toString() }
                    val url = obj.optString("url").trim()
                    if (url.isEmpty()) continue
                    val label = obj.optString("label").trim()
                    val accountUser = obj.optString("accountUser").trim()
                    list.add(TavernBookmark(id = id, label = label, url = url, accountUser = accountUser))
                }
            }
        }

        // 从 1.3.x 升级上来时，自动把旧的单一地址迁移为第一条书签（不强加预设名称）
        if (!hasStoredKey && list.isEmpty()) {
            val legacyUrl = prefs.getString(KEY_LEGACY_SERVER_URL, null)?.trim().orEmpty()
            if (legacyUrl.isNotEmpty()) {
                val migrated = TavernBookmark(
                    id = UUID.randomUUID().toString(),
                    label = deriveNeutralHostLabel(legacyUrl),
                    url = legacyUrl
                )
                list.add(migrated)
                saveBookmarks(prefs, list)
                prefs.edit().putString(KEY_ACTIVE_BOOKMARK_ID, migrated.id).apply()
            }
        }
        return list
    }

    fun saveBookmarks(prefs: SharedPreferences, list: List<TavernBookmark>) {
        val arr = JSONArray()
        for (item in list) {
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("label", item.label)
                put("url", item.url)
                put("accountUser", item.accountUser)
            })
        }
        prefs.edit().putString(KEY_BOOKMARKS_JSON, arr.toString()).apply()
    }

    fun getActiveBookmark(prefs: SharedPreferences, list: List<TavernBookmark>): TavernBookmark? {
        if (list.isEmpty()) return null
        val activeId = prefs.getString(KEY_ACTIVE_BOOKMARK_ID, null)?.trim().orEmpty()
        if (activeId.isNotEmpty()) {
            list.firstOrNull { it.id == activeId }?.let { return it }
        }
        val legacyUrl = prefs.getString(KEY_LEGACY_SERVER_URL, null)?.trim().orEmpty()
        if (legacyUrl.isNotEmpty()) {
            list.firstOrNull { it.url.equals(legacyUrl, ignoreCase = true) }?.let { return it }
        }
        return list.first()
    }

    fun setActiveBookmark(prefs: SharedPreferences, bookmark: TavernBookmark) {
        prefs.edit()
            .putString(KEY_ACTIVE_BOOKMARK_ID, bookmark.id)
            .putString(KEY_LEGACY_SERVER_URL, bookmark.url)
            .apply()
    }

    fun ensureBookmarkForUrl(
        prefs: SharedPreferences,
        label: String,
        normalizedUrl: String,
        accountUser: String = ""
    ): TavernBookmark {
        val list = loadBookmarks(prefs)
        val existingByUrl = list.firstOrNull { it.url.equals(normalizedUrl, ignoreCase = true) }
        val target = if (existingByUrl != null) {
            val updated = existingByUrl.copy(
                label = label.trim().ifEmpty { existingByUrl.label },
                accountUser = accountUser.trim()
            )
            val idx = list.indexOfFirst { it.id == existingByUrl.id }
            if (idx >= 0) list[idx] = updated
            updated
        } else {
            val created = TavernBookmark(
                id = UUID.randomUUID().toString(),
                label = label.trim(),
                url = normalizedUrl,
                accountUser = accountUser.trim()
            )
            list.add(created)
            created
        }
        saveBookmarks(prefs, list)
        setActiveBookmark(prefs, target)
        return target
    }

    fun upsertBookmark(
        prefs: SharedPreferences,
        existingId: String?,
        label: String,
        normalizedUrl: String,
        accountUser: String,
        setAsActive: Boolean
    ): TavernBookmark {
        val list = loadBookmarks(prefs)
        val target = if (!existingId.isNullOrBlank()) {
            val idx = list.indexOfFirst { it.id == existingId }
            val updated = TavernBookmark(
                id = existingId,
                label = label.trim(),
                url = normalizedUrl,
                accountUser = accountUser.trim()
            )
            if (idx >= 0) list[idx] = updated else list.add(updated)
            updated
        } else {
            val created = TavernBookmark(
                id = UUID.randomUUID().toString(),
                label = label.trim(),
                url = normalizedUrl,
                accountUser = accountUser.trim()
            )
            list.add(created)
            created
        }
        saveBookmarks(prefs, list)
        if (setAsActive || list.size == 1) {
            setActiveBookmark(prefs, target)
        }
        return target
    }

    fun deleteBookmark(prefs: SharedPreferences, bookmarkId: String): TavernBookmark? {
        val list = loadBookmarks(prefs)
        val activeBefore = prefs.getString(KEY_ACTIVE_BOOKMARK_ID, null)
        list.removeAll { it.id == bookmarkId }
        saveBookmarks(prefs, list)
        val nextActive = if (activeBefore == bookmarkId) list.firstOrNull() else getActiveBookmark(prefs, list)
        if (nextActive != null) {
            setActiveBookmark(prefs, nextActive)
        } else {
            prefs.edit().remove(KEY_ACTIVE_BOOKMARK_ID).apply()
        }
        return nextActive
    }

    fun clearAccountBinding(prefs: SharedPreferences, deletedUsername: String) {
        val list = loadBookmarks(prefs)
        var changed = false
        for (i in list.indices) {
            if (list[i].accountUser.equals(deletedUsername, ignoreCase = true)) {
                list[i] = list[i].copy(accountUser = "")
                changed = true
            }
        }
        if (changed) {
            saveBookmarks(prefs, list)
        }
    }
}
