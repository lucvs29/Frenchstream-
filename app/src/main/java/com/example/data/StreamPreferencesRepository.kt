package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.streamTvDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "streamtv_preferences"
)

data class BookmarkItem(
    val title: String,
    val url: String,
    val isBuiltIn: Boolean = false
)

data class StreamSettings(
    val homeUrl: String = DEFAULT_HOME_URL,
    val adBlockEnabled: Boolean = true,
    val strictPopupBlock: Boolean = true,
    val cosmeticFilterEnabled: Boolean = true,
    val desktopMode: Boolean = true,
    val pointerMode: Boolean = true,
    val cursorSpeed: Float = 1.0f,
    val totalBlockedLifetime: Long = 0L,
    val customBlockedDomains: Set<String> = emptySet(),
    val whitelistedDomains: Set<String> = emptySet(),
    val bookmarks: List<BookmarkItem> = defaultBookmarks(DEFAULT_HOME_URL)
) {
    companion object {
        const val DEFAULT_HOME_URL = "https://www.french-stream.net"

        fun defaultBookmarks(baseUrl: String): List<BookmarkItem> {
            val cleanBase = baseUrl.trimEnd('/')
            return listOf(
                BookmarkItem("Accueil French-Stream", cleanBase, isBuiltIn = true),
                BookmarkItem("Films Streaming", "$cleanBase/xfsearch/films/", isBuiltIn = true),
                BookmarkItem("Séries Streaming", "$cleanBase/s-streaming/", isBuiltIn = true),
                BookmarkItem("Animes & Mangas", "$cleanBase/animes/", isBuiltIn = true),
                BookmarkItem("Box Office / Nouveautés", "$cleanBase/xfsearch/2025/", isBuiltIn = true)
            )
        }
    }
}

class StreamPreferencesRepository(private val context: Context) {

    private object Keys {
        val HOME_URL = stringPreferencesKey("home_url")
        val ADBLOCK_ENABLED = booleanPreferencesKey("adblock_enabled")
        val STRICT_POPUP_BLOCK = booleanPreferencesKey("strict_popup_block")
        val COSMETIC_FILTER = booleanPreferencesKey("cosmetic_filter")
        val DESKTOP_MODE = booleanPreferencesKey("desktop_mode")
        val POINTER_MODE = booleanPreferencesKey("pointer_mode")
        val CURSOR_SPEED = floatPreferencesKey("cursor_speed")
        val TOTAL_BLOCKED_LIFETIME = longPreferencesKey("total_blocked_lifetime")
        val CUSTOM_BLOCKED_DOMAINS = stringSetPreferencesKey("custom_blocked_domains")
        val WHITELISTED_DOMAINS = stringSetPreferencesKey("whitelisted_domains")
        val USER_BOOKMARKS = stringSetPreferencesKey("user_bookmarks")
    }

    val settingsFlow: Flow<StreamSettings> = context.streamTvDataStore.data.map { prefs ->
        val homeUrl = prefs[Keys.HOME_URL]?.takeIf { it.isNotBlank() }
            ?: StreamSettings.DEFAULT_HOME_URL
        val userBookmarks = (prefs[Keys.USER_BOOKMARKS] ?: emptySet())
            .mapNotNull { encoded ->
                val parts = encoded.split("|||", limit = 2)
                if (parts.size == 2) BookmarkItem(parts[0], parts[1], isBuiltIn = false) else null
            }
            .sortedBy { it.title.lowercase() }

        StreamSettings(
            homeUrl = homeUrl,
            adBlockEnabled = prefs[Keys.ADBLOCK_ENABLED] ?: true,
            strictPopupBlock = prefs[Keys.STRICT_POPUP_BLOCK] ?: true,
            cosmeticFilterEnabled = prefs[Keys.COSMETIC_FILTER] ?: true,
            desktopMode = prefs[Keys.DESKTOP_MODE] ?: true,
            pointerMode = prefs[Keys.POINTER_MODE] ?: true,
            cursorSpeed = prefs[Keys.CURSOR_SPEED] ?: 1.0f,
            totalBlockedLifetime = prefs[Keys.TOTAL_BLOCKED_LIFETIME] ?: 0L,
            customBlockedDomains = prefs[Keys.CUSTOM_BLOCKED_DOMAINS] ?: emptySet(),
            whitelistedDomains = prefs[Keys.WHITELISTED_DOMAINS] ?: emptySet(),
            bookmarks = StreamSettings.defaultBookmarks(homeUrl) + userBookmarks
        )
    }

    suspend fun setHomeUrl(url: String) {
        val normalized = normalizeUrl(url)
        context.streamTvDataStore.edit { it[Keys.HOME_URL] = normalized }
    }

    suspend fun setAdBlockEnabled(enabled: Boolean) {
        context.streamTvDataStore.edit { it[Keys.ADBLOCK_ENABLED] = enabled }
    }

    suspend fun setStrictPopupBlock(enabled: Boolean) {
        context.streamTvDataStore.edit { it[Keys.STRICT_POPUP_BLOCK] = enabled }
    }

    suspend fun setCosmeticFilterEnabled(enabled: Boolean) {
        context.streamTvDataStore.edit { it[Keys.COSMETIC_FILTER] = enabled }
    }

    suspend fun setDesktopMode(enabled: Boolean) {
        context.streamTvDataStore.edit { it[Keys.DESKTOP_MODE] = enabled }
    }

    suspend fun setPointerMode(enabled: Boolean) {
        context.streamTvDataStore.edit { it[Keys.POINTER_MODE] = enabled }
    }

    suspend fun setCursorSpeed(speed: Float) {
        context.streamTvDataStore.edit { it[Keys.CURSOR_SPEED] = speed }
    }

    suspend fun incrementLifetimeBlocked(delta: Long = 1L) {
        context.streamTvDataStore.edit { prefs ->
            val current = prefs[Keys.TOTAL_BLOCKED_LIFETIME] ?: 0L
            prefs[Keys.TOTAL_BLOCKED_LIFETIME] = current + delta
        }
    }

    suspend fun addCustomBlockedDomain(domain: String) {
        val clean = cleanDomainInput(domain)
        if (clean.isEmpty()) return
        context.streamTvDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_BLOCKED_DOMAINS] ?: emptySet()
            val white = prefs[Keys.WHITELISTED_DOMAINS] ?: emptySet()
            prefs[Keys.CUSTOM_BLOCKED_DOMAINS] = current + clean
            prefs[Keys.WHITELISTED_DOMAINS] = white - clean
        }
    }

    suspend fun removeCustomBlockedDomain(domain: String) {
        context.streamTvDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_BLOCKED_DOMAINS] ?: emptySet()
            prefs[Keys.CUSTOM_BLOCKED_DOMAINS] = current - domain
        }
    }

    suspend fun addWhitelistedDomain(domain: String) {
        val clean = cleanDomainInput(domain)
        if (clean.isEmpty()) return
        context.streamTvDataStore.edit { prefs ->
            val current = prefs[Keys.WHITELISTED_DOMAINS] ?: emptySet()
            val blocked = prefs[Keys.CUSTOM_BLOCKED_DOMAINS] ?: emptySet()
            prefs[Keys.WHITELISTED_DOMAINS] = current + clean
            prefs[Keys.CUSTOM_BLOCKED_DOMAINS] = blocked - clean
        }
    }

    suspend fun removeWhitelistedDomain(domain: String) {
        context.streamTvDataStore.edit { prefs ->
            val current = prefs[Keys.WHITELISTED_DOMAINS] ?: emptySet()
            prefs[Keys.WHITELISTED_DOMAINS] = current - domain
        }
    }

    suspend fun addBookmark(title: String, url: String) {
        val cleanTitle = title.trim().ifEmpty { url }
        val cleanUrl = normalizeUrl(url)
        context.streamTvDataStore.edit { prefs ->
            val current = prefs[Keys.USER_BOOKMARKS] ?: emptySet()
            prefs[Keys.USER_BOOKMARKS] = current + "$cleanTitle|||$cleanUrl"
        }
    }

    suspend fun removeBookmark(bookmark: BookmarkItem) {
        if (bookmark.isBuiltIn) return
        val encoded = "${bookmark.title}|||${bookmark.url}"
        context.streamTvDataStore.edit { prefs ->
            val current = prefs[Keys.USER_BOOKMARKS] ?: emptySet()
            prefs[Keys.USER_BOOKMARKS] = current - encoded
        }
    }

    companion object {
        fun normalizeUrl(raw: String): String {
            val trimmed = raw.trim()
            return when {
                trimmed.isEmpty() -> StreamSettings.DEFAULT_HOME_URL
                trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
                trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
                else -> "https://www.french-stream.net/index.php?do=search&subaction=search&story=${
                    android.net.Uri.encode(trimmed)
                }"
            }
        }

        private fun cleanDomainInput(input: String): String {
            return input.trim()
                .lowercase()
                .removePrefix("https://")
                .removePrefix("http://")
                .substringBefore('/')
                .removePrefix("www.")
        }
    }
}
