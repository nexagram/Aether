package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.UUID

enum class SpaceId(val label: String, val accentHex: Long) {
    PERSONAL("Личное", 0xFF22D3EE),
    WORK("Работа", 0xFF818CF8),
    MEDIA("Медиа", 0xFF34D399),
    PRIVATE("Приватный", 0xFFC084FC),
}

enum class SearchEngine(val label: String, val queryUrl: String) {
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q="),
    GOOGLE("Google", "https://www.google.com/search?q="),
    BRAVE("Brave Search", "https://search.brave.com/search?q="),
    STARTPAGE("Startpage", "https://www.startpage.com/do/search?q="),
}

enum class DohProvider(val label: String, val endpoint: String) {
    CLOUDFLARE("Cloudflare 1.1.1.1", "https://cloudflare-dns.com/dns-query"),
    QUAD9("Quad9", "https://dns.quad9.net/dns-query"),
    ADGUARD("AdGuard DNS", "https://dns.adguard-dns.com/dns-query"),
    SYSTEM("Системный DNS", ""),
}

enum class ActiveOverlay {
    NONE,
    TABS,
    COMMAND_PALETTE,
    EXTENSIONS,
    VAULT,
    AI_ASSISTANT,
    READER_MODE,
    SETTINGS,
    MENU,
}

enum class ReaderTheme {
    OBSIDIAN,
    SEPIA,
    PAPER,
}

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val url: String = "",
    val title: String = "Новая вкладка",
    val spaceId: SpaceId = SpaceId.PERSONAL,
    val privateTab: Boolean = false,
    val pinned: Boolean = false,
    val hibernated: Boolean = false,
    val desktopMode: Boolean = false,
    val progress: Int = 0,
    val loading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val blockedCount: Int = 0,
    val httpsActive: Boolean = true,
    val lastAccessedMs: Long = System.currentTimeMillis(),
)

data class BookmarkItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val spaceId: SpaceId = SpaceId.PERSONAL,
    val pinned: Boolean = false,
)

data class HistoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val visitedAtMs: Long = System.currentTimeMillis(),
)

data class ExtensionScript(
    val id: String,
    val name: String,
    val description: String,
    val matchHost: String,
    val code: String,
    val enabled: Boolean = true,
    val builtIn: Boolean = false,
)

data class LocalVaultEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val domain: String,
    val username: String,
    val ciphertext: String,
    val iv: String,
    val strengthScore: Int,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val syncedToCloud: Boolean = false,
)

data class PrivacyStats(
    val adsBlocked: Int = 0,
    val trackersBlocked: Int = 0,
    val httpsUpgrades: Int = 0,
    val memorySavedMb: Int = 0,
)

data class BrowserSettings(
    val darkTheme: Boolean = true,
    val oneHandedMode: Boolean = true,
    val verticalTabs: Boolean = true,
    val tvMode: Boolean = false,
    val kioskMode: Boolean = false,
    val cleanStreamEnabled: Boolean = true,
    val adBlockEnabled: Boolean = true,
    val httpsOnly: Boolean = true,
    val fingerprintShield: Boolean = true,
    val memorySaver: Boolean = true,
    val energySaver: Boolean = false,
    val dohProvider: DohProvider = DohProvider.CLOUDFLARE,
    val searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO,
)

data class TvQuickTile(
    val id: String,
    val title: String,
    val subtitle: String,
    val url: String,
    val accentHex: Long,
    val badge: String,
)

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val fromUser: Boolean,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis(),
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

// --- Firestore Models (@Keep, @IgnoreExtraProperties, @DocumentId, no `is`-prefixed Booleans) ---

@Keep
@IgnoreExtraProperties
data class SyncProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String? = null,
    val darkTheme: Boolean = true,
    val oneHandedMode: Boolean = true,
    val adBlockEnabled: Boolean = true,
    val httpsOnly: Boolean = true,
    val fingerprintShield: Boolean = true,
    val memorySaver: Boolean = true,
    val energySaver: Boolean = false,
    val dohProvider: String = DohProvider.CLOUDFLARE.name,
    val searchEngine: String = SearchEngine.DUCKDUCKGO.name,
    val verticalTabs: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VaultEntryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val domain: String = "",
    val username: String = "",
    val ciphertext: String = "",
    val iv: String = "",
    val strengthScore: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class HandoffTabDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val url: String = "",
    val deviceLabel: String = "",
    val spaceId: String = SpaceId.PERSONAL.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SyncedBookmarkDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val url: String = "",
    val spaceId: String = SpaceId.PERSONAL.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SyncedScriptDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val matchHost: String = "*",
    val code: String = "",
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

val DEFAULT_QUICK_BOOKMARKS = listOf(
    BookmarkItem("bm_yt", "YouTube", "https://m.youtube.com", SpaceId.MEDIA, pinned = true),
    BookmarkItem("bm_gh", "GitHub", "https://github.com", SpaceId.WORK, pinned = true),
    BookmarkItem("bm_wiki", "Википедия", "https://ru.wikipedia.org", SpaceId.PERSONAL, pinned = true),
    BookmarkItem("bm_tw", "Twitch", "https://m.twitch.tv", SpaceId.MEDIA, pinned = true),
    BookmarkItem("bm_rd", "Reddit", "https://www.reddit.com", SpaceId.PERSONAL, pinned = true),
    BookmarkItem("bm_hn", "Hacker News", "https://news.ycombinator.com", SpaceId.WORK, pinned = true),
    BookmarkItem("bm_mdn", "MDN Docs", "https://developer.mozilla.org", SpaceId.WORK, pinned = true),
    BookmarkItem("bm_ddg", "DuckDuckGo", "https://duckduckgo.com", SpaceId.PERSONAL, pinned = true),
)

val DEFAULT_TV_TILES = listOf(
    TvQuickTile("tv_yt", "YouTube", "Видео с Clean Stream", "https://www.youtube.com/tv", 0xFFEF4444, "TV"),
    TvQuickTile("tv_twitch", "Twitch", "Прямые трансляции", "https://m.twitch.tv", 0xFF9146FF, "LIVE"),
    TvQuickTile("tv_wiki", "Википедия", "Свободная энциклопедия", "https://ru.wikipedia.org", 0xFF22D3EE, "READ"),
    TvQuickTile("tv_gh", "GitHub", "Open-source проекты", "https://github.com/explore", 0xFF818CF8, "DEV"),
    TvQuickTile("tv_archive", "Internet Archive", "Фильмы и книги", "https://archive.org", 0xFF34D399, "FREE"),
    TvQuickTile("tv_reddit", "Reddit", "Сообщества и новости", "https://www.reddit.com", 0xFFF97316, "FEED"),
    TvQuickTile("tv_hn", "Hacker News", "Технологические новости", "https://news.ycombinator.com", 0xFFFBBF24, "NEWS"),
    TvQuickTile("tv_ddg", "DuckDuckGo", "Приватный поиск", "https://duckduckgo.com", 0xFF38BDF8, "FIND"),
)
