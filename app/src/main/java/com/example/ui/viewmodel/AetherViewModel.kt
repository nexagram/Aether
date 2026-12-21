package com.example.ui.viewmodel

import android.app.Application
import android.content.res.Configuration
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AetherAiRepository
import com.example.data.model.ActiveOverlay
import com.example.data.model.AiChatMessage
import com.example.data.model.AiUiState
import com.example.data.model.BookmarkItem
import com.example.data.model.BrowserSettings
import com.example.data.model.BrowserTab
import com.example.data.model.DEFAULT_QUICK_BOOKMARKS
import com.example.data.model.ExtensionScript
import com.example.data.model.HistoryEntry
import com.example.data.model.LocalVaultEntry
import com.example.data.model.PrivacyStats
import com.example.data.model.ReaderTheme
import com.example.data.model.SpaceId
import com.example.engine.AetherPreferences
import com.example.engine.CryptoVault
import com.example.engine.PrivacyShield
import com.example.engine.UserscriptEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

private const val TAG = "AetherViewModel"

data class BrowserUiState(
    val tabs: List<BrowserTab> = listOf(BrowserTab(spaceId = SpaceId.PERSONAL)),
    val activeTabId: String = "",
    val secondaryTabId: String? = null,
    val splitViewEnabled: Boolean = false,
    val activeSpace: SpaceId = SpaceId.PERSONAL,
    val settings: BrowserSettings = BrowserSettings(),
    val stats: PrivacyStats = PrivacyStats(),
    val bookmarks: List<BookmarkItem> = DEFAULT_QUICK_BOOKMARKS,
    val history: List<HistoryEntry> = emptyList(),
    val extensions: List<ExtensionScript> = UserscriptEngine.builtInExtensions,
    val vaultEntries: List<LocalVaultEntry> = emptyList(),
    val activeOverlay: ActiveOverlay = ActiveOverlay.NONE,
    val readerTitle: String = "",
    val readerBody: String = "",
    val readerTheme: ReaderTheme = ReaderTheme.OBSIDIAN,
    val readerFontSizeSp: Float = 17f,
    val aiMessages: List<AiChatMessage> = emptyList(),
    val aiState: AiUiState = AiUiState.Idle,
    val statusMessage: String? = null,
    val isTelevisionDevice: Boolean = false,
) {
    val activeTab: BrowserTab
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()

    val secondaryTab: BrowserTab?
        get() = secondaryTabId?.let { id -> tabs.firstOrNull { it.id == id } }

    val spaceTabs: List<BrowserTab>
        get() = tabs.filter { it.spaceId == activeSpace }
}

class AetherViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AetherPreferences(application)
    private val aiRepository = AetherAiRepository()

    private val initialTab = BrowserTab(spaceId = SpaceId.PERSONAL)
    private val isTvHardware =
        (application.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK) ==
            Configuration.UI_MODE_TYPE_TELEVISION

    private val _state = MutableStateFlow(
        BrowserUiState(
            tabs = listOf(initialTab),
            activeTabId = initialTab.id,
            settings = BrowserSettings(tvMode = isTvHardware),
            isTelevisionDevice = isTvHardware,
        ),
    )
    val state: StateFlow<BrowserUiState> = _state.asStateFlow()

    // Triggers for WebView imperative commands
    private val _webCommand = MutableStateFlow<Pair<Long, WebCommand>?>(null)
    val webCommand: StateFlow<Pair<Long, WebCommand>?> = _webCommand.asStateFlow()

    sealed interface WebCommand {
        data object GoBack : WebCommand
        data object GoForward : WebCommand
        data object Reload : WebCommand
        data object ExtractForReader : WebCommand
        data class ExtractForAi(val mode: String, val userPrompt: String? = null) : WebCommand
        data object CaptureScreenshot : WebCommand
    }

    init {
        viewModelScope.launch {
            prefs.settingsFlow.collect { loaded ->
                _state.update { current ->
                    current.copy(
                        settings = loaded.copy(
                            tvMode = if (current.isTelevisionDevice) true else loaded.tvMode,
                            kioskMode = current.settings.kioskMode,
                        ),
                    )
                }
            }
        }
        viewModelScope.launch {
            val savedVault = prefs.loadLocalVault()
            if (savedVault.isNotEmpty()) {
                _state.update { it.copy(vaultEntries = savedVault) }
            }
        }
    }

    private fun emitWebCommand(cmd: WebCommand) {
        _webCommand.value = System.nanoTime() to cmd
    }

    fun consumeWebCommand() {
        _webCommand.value = null
    }

    fun goBack() = emitWebCommand(WebCommand.GoBack)
    fun goForward() = emitWebCommand(WebCommand.GoForward)
    fun reload() = emitWebCommand(WebCommand.Reload)
    fun requestScreenshot() = emitWebCommand(WebCommand.CaptureScreenshot)
    fun requestReaderMode() = emitWebCommand(WebCommand.ExtractForReader)

    fun showStatus(message: String) {
        _state.update { it.copy(statusMessage = message) }
    }

    fun clearStatus() {
        _state.update { it.copy(statusMessage = null) }
    }

    fun openOverlay(overlay: ActiveOverlay) {
        _state.update { it.copy(activeOverlay = overlay) }
    }

    fun closeOverlay() {
        _state.update { it.copy(activeOverlay = ActiveOverlay.NONE) }
    }

    fun selectSpace(spaceId: SpaceId) {
        _state.update { s ->
            val existing = s.tabs.firstOrNull { it.spaceId == spaceId }
            if (existing != null) {
                s.copy(activeSpace = spaceId, activeTabId = existing.id)
            } else {
                val created = BrowserTab(
                    spaceId = spaceId,
                    privateTab = spaceId == SpaceId.PRIVATE,
                )
                s.copy(
                    tabs = s.tabs + created,
                    activeSpace = spaceId,
                    activeTabId = created.id,
                )
            }
        }
    }

    fun createNewTab(url: String = "", spaceId: SpaceId = _state.value.activeSpace, privateTab: Boolean = spaceId == SpaceId.PRIVATE) {
        val normalized = if (url.isNotBlank()) {
            PrivacyShield.resolveOmniboxInput(
                url,
                _state.value.settings.searchEngine.queryUrl,
                _state.value.settings.httpsOnly,
            )
        } else {
            ""
        }
        val tab = BrowserTab(
            url = normalized,
            title = if (normalized.isBlank()) "Новая вкладка" else PrivacyShield.displayHost(normalized),
            spaceId = spaceId,
            privateTab = privateTab,
            httpsActive = normalized.isBlank() || normalized.startsWith("https://", ignoreCase = true),
        )
        _state.update {
            it.copy(
                tabs = it.tabs + tab,
                activeTabId = tab.id,
                activeSpace = spaceId,
                activeOverlay = ActiveOverlay.NONE,
            )
        }
    }

    fun selectTab(tabId: String) {
        _state.update { s ->
            val target = s.tabs.firstOrNull { it.id == tabId } ?: return@update s
            val now = System.currentTimeMillis()
            val updatedTabs = s.tabs.map { tab ->
                when {
                    tab.id == tabId -> tab.copy(hibernated = false, lastAccessedMs = now)
                    s.settings.memorySaver && tab.id != s.secondaryTabId && tab.url.isNotBlank() &&
                        !tab.pinned && !tab.hibernated && s.tabs.count { !it.hibernated && it.url.isNotBlank() } >= 4 -> {
                        tab.copy(hibernated = true)
                    }
                    else -> tab
                }
            }
            val freedMb = if (updatedTabs.count { it.hibernated } > s.tabs.count { it.hibernated }) 85 else 0
            s.copy(
                tabs = updatedTabs,
                activeTabId = target.id,
                activeSpace = target.spaceId,
                activeOverlay = ActiveOverlay.NONE,
                stats = s.stats.copy(memorySavedMb = s.stats.memorySavedMb + freedMb),
            )
        }
    }

    fun hibernateBackgroundTabs() {
        _state.update { s ->
            var count = 0
            val updated = s.tabs.map { tab ->
                if (tab.id != s.activeTabId && tab.id != s.secondaryTabId && !tab.hibernated && tab.url.isNotBlank()) {
                    count++
                    tab.copy(hibernated = true)
                } else {
                    tab
                }
            }
            s.copy(
                tabs = updated,
                stats = s.stats.copy(memorySavedMb = s.stats.memorySavedMb + count * 85),
                statusMessage = if (count > 0) "Выгружено вкладок: $count (~${count * 85} МБ)" else "Фоновых активных вкладок нет",
            )
        }
    }

    fun closeTab(tabId: String) {
        _state.update { s ->
            val remaining = s.tabs.filterNot { it.id == tabId }
            if (remaining.isEmpty()) {
                val fresh = BrowserTab(spaceId = s.activeSpace)
                s.copy(tabs = listOf(fresh), activeTabId = fresh.id, secondaryTabId = null)
            } else {
                val nextActive = if (s.activeTabId == tabId) {
                    remaining.firstOrNull { it.spaceId == s.activeSpace }?.id ?: remaining.last().id
                } else {
                    s.activeTabId
                }
                val nextSecondary = if (s.secondaryTabId == tabId) null else s.secondaryTabId
                s.copy(
                    tabs = remaining,
                    activeTabId = nextActive,
                    secondaryTabId = nextSecondary,
                    splitViewEnabled = s.splitViewEnabled && nextSecondary != null,
                )
            }
        }
    }

    fun togglePinTab(tabId: String) {
        _state.update { s ->
            s.copy(tabs = s.tabs.map { if (it.id == tabId) it.copy(pinned = !it.pinned) else it })
        }
    }

    fun toggleSplitView(partnerTabId: String? = null) {
        _state.update { s ->
            if (s.splitViewEnabled && partnerTabId == null) {
                s.copy(splitViewEnabled = false, secondaryTabId = null)
            } else {
                val chosenId = partnerTabId ?: s.tabs.firstOrNull { it.id != s.activeTabId }?.id
                if (chosenId != null) {
                    s.copy(splitViewEnabled = true, secondaryTabId = chosenId, activeOverlay = ActiveOverlay.NONE)
                } else {
                    val second = BrowserTab(
                        url = "https://ru.wikipedia.org",
                        title = "Википедия",
                        spaceId = s.activeSpace,
                    )
                    s.copy(
                        tabs = s.tabs + second,
                        secondaryTabId = second.id,
                        splitViewEnabled = true,
                        activeOverlay = ActiveOverlay.NONE,
                    )
                }
            }
        }
    }

    fun navigateTo(input: String, tabId: String = _state.value.activeTabId) {
        val currentSettings = _state.value.settings
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            _state.update { s ->
                s.copy(
                    tabs = s.tabs.map {
                        if (it.id == tabId) it.copy(url = "", title = "Новая вкладка", loading = false, progress = 0) else it
                    },
                )
            }
            return
        }
        val upgradeCheck = if (trimmed.startsWith("http://", ignoreCase = true)) {
            PrivacyShield.upgradeUrl(trimmed, currentSettings.httpsOnly)
        } else {
            null
        }
        val resolved = PrivacyShield.resolveOmniboxInput(
            trimmed,
            currentSettings.searchEngine.queryUrl,
            currentSettings.httpsOnly,
        )
        _state.update { s ->
            s.copy(
                tabs = s.tabs.map {
                    if (it.id == tabId) {
                        it.copy(
                            url = resolved,
                            title = PrivacyShield.displayHost(resolved),
                            loading = true,
                            progress = 12,
                            hibernated = false,
                            httpsActive = resolved.startsWith("https://", ignoreCase = true),
                        )
                    } else {
                        it
                    }
                },
                stats = if (upgradeCheck?.second == true) {
                    s.stats.copy(httpsUpgrades = s.stats.httpsUpgrades + 1)
                } else {
                    s.stats
                },
                activeOverlay = ActiveOverlay.NONE,
            )
        }
    }

    fun onWebPageStarted(tabId: String, url: String) {
        _state.update { s ->
            s.copy(
                tabs = s.tabs.map {
                    if (it.id == tabId) {
                        it.copy(
                            url = url,
                            loading = true,
                            httpsActive = url.startsWith("https://", ignoreCase = true),
                        )
                    } else {
                        it
                    }
                },
            )
        }
    }

    fun onWebPageFinished(tabId: String, url: String, title: String, canGoBack: Boolean, canGoForward: Boolean) {
        _state.update { s ->
            val targetTab = s.tabs.firstOrNull { it.id == tabId }
            val recordHistory = targetTab != null && !targetTab.privateTab && url.startsWith("http")
            val nextHistory = if (recordHistory) {
                val entry = HistoryEntry(
                    title = title.ifBlank { PrivacyShield.displayHost(url) },
                    url = url,
                )
                (listOf(entry) + s.history.filterNot { it.url == url }).take(60)
            } else {
                s.history
            }
            s.copy(
                tabs = s.tabs.map {
                    if (it.id == tabId) {
                        it.copy(
                            url = url,
                            title = title.ifBlank { PrivacyShield.displayHost(url) },
                            loading = false,
                            progress = 100,
                            canGoBack = canGoBack,
                            canGoForward = canGoForward,
                            httpsActive = url.startsWith("https://", ignoreCase = true),
                        )
                    } else {
                        it
                    }
                },
                history = nextHistory,
            )
        }
    }

    fun onWebProgress(tabId: String, progress: Int) {
        _state.update { s ->
            s.copy(
                tabs = s.tabs.map {
                    if (it.id == tabId) it.copy(progress = progress, loading = progress < 100) else it
                },
            )
        }
    }

    fun onRequestBlocked(tabId: String, kind: PrivacyShield.BlockResult) {
        if (kind == PrivacyShield.BlockResult.ALLOW) return
        _state.update { s ->
            s.copy(
                tabs = s.tabs.map {
                    if (it.id == tabId) it.copy(blockedCount = it.blockedCount + 1) else it
                },
                stats = when (kind) {
                    PrivacyShield.BlockResult.AD -> s.stats.copy(adsBlocked = s.stats.adsBlocked + 1)
                    PrivacyShield.BlockResult.TRACKER -> s.stats.copy(trackersBlocked = s.stats.trackersBlocked + 1)
                    PrivacyShield.BlockResult.ALLOW -> s.stats
                },
            )
        }
    }

    fun toggleDesktopMode() {
        _state.update { s ->
            s.copy(
                tabs = s.tabs.map {
                    if (it.id == s.activeTabId) it.copy(desktopMode = !it.desktopMode) else it
                },
            )
        }
        emitWebCommand(WebCommand.Reload)
    }

    fun updateSettings(transform: (BrowserSettings) -> BrowserSettings) {
        val next = transform(_state.value.settings)
        _state.update { it.copy(settings = next) }
        viewModelScope.launch { prefs.saveSettings(next) }
    }

    fun toggleBookmarkCurrent(): BookmarkItem? {
        val tab = _state.value.activeTab
        if (tab.url.isBlank()) {
            showStatus("Откройте сайт, чтобы добавить в закладки.")
            return null
        }
        val exists = _state.value.bookmarks.any { it.url == tab.url }
        return if (exists) {
            _state.update { s -> s.copy(bookmarks = s.bookmarks.filterNot { it.url == tab.url }) }
            showStatus("Удалено из закладок")
            null
        } else {
            val item = BookmarkItem(
                title = tab.title.ifBlank { PrivacyShield.displayHost(tab.url) },
                url = tab.url,
                spaceId = tab.spaceId,
            )
            _state.update { s -> s.copy(bookmarks = listOf(item) + s.bookmarks) }
            showStatus("Добавлено в закладки")
            item
        }
    }

    fun clearHistoryAndStats() {
        _state.update {
            it.copy(
                history = emptyList(),
                stats = PrivacyStats(),
                statusMessage = "История и счётчики очищены",
            )
        }
    }

    // --- Extensions / Userscripts ---

    fun toggleExtension(id: String) {
        _state.update { s ->
            val updated = s.extensions.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
            val cleanEnabled = updated.firstOrNull { it.id == UserscriptEngine.EXT_CLEAN_STREAM }?.enabled ?: s.settings.cleanStreamEnabled
            s.copy(
                extensions = updated,
                settings = s.settings.copy(cleanStreamEnabled = cleanEnabled),
            )
        }
        emitWebCommand(WebCommand.Reload)
    }

    fun addCustomScript(name: String, matchHost: String, code: String): ExtensionScript {
        val script = ExtensionScript(
            id = "usr_${UUID.randomUUID().toString().take(8)}",
            name = name.trim().ifEmpty { "UserScript" },
            description = "Пользовательский JS/CSS скрипт для ${matchHost.ifBlank { "*" }}",
            matchHost = matchHost.trim().ifEmpty { "*" },
            code = code,
            enabled = true,
            builtIn = false,
        )
        _state.update { it.copy(extensions = it.extensions + script) }
        showStatus("Расширение «${script.name}» добавлено")
        return script
    }

    fun deleteCustomScript(id: String) {
        _state.update { s -> s.copy(extensions = s.extensions.filterNot { it.id == id && !it.builtIn }) }
    }

    // --- Encrypted Password Vault ---

    fun addVaultCredential(title: String, domain: String, username: String, plaintextPassword: String): LocalVaultEntry {
        val encrypted = CryptoVault.encrypt(plaintextPassword)
        val entry = LocalVaultEntry(
            title = title.trim().ifEmpty { domain.trim().ifEmpty { "Запись" } },
            domain = domain.trim().lowercase().ifEmpty { "site" },
            username = username.trim(),
            ciphertext = encrypted.ciphertextBase64,
            iv = encrypted.ivBase64,
            strengthScore = CryptoVault.evaluateStrength(plaintextPassword),
        )
        val next = listOf(entry) + _state.value.vaultEntries
        _state.update { it.copy(vaultEntries = next, statusMessage = "Пароль зашифрован (AES-256-GCM)") }
        viewModelScope.launch { prefs.saveLocalVault(next) }
        return entry
    }

    fun deleteVaultCredential(id: String) {
        val next = _state.value.vaultEntries.filterNot { it.id == id }
        _state.update { it.copy(vaultEntries = next) }
        viewModelScope.launch { prefs.saveLocalVault(next) }
    }

    // --- Reader Mode ---

    fun onReaderExtracted(rawJson: String) {
        val parsed = runCatching {
            val clean = if (rawJson.startsWith("\"") && rawJson.endsWith("\"")) {
                JSONObject("{\"v\":$rawJson}").getString("v")
            } else {
                rawJson
            }
            val obj = JSONObject(clean)
            obj.optString("title", "Статья") to obj.optString("text", "")
        }.getOrNull()
        val title = parsed?.first?.ifBlank { _state.value.activeTab.title } ?: _state.value.activeTab.title
        val text = parsed?.second.orEmpty().ifBlank {
            "Не удалось автоматически извлечь текст статьи. Убедитесь, что страница полностью загружена."
        }
        _state.update {
            it.copy(
                readerTitle = title,
                readerBody = text,
                activeOverlay = ActiveOverlay.READER_MODE,
            )
        }
    }

    fun updateReaderTheme(theme: ReaderTheme) {
        _state.update { it.copy(readerTheme = theme) }
    }

    fun updateReaderFontSize(delta: Float) {
        _state.update { it.copy(readerFontSizeSp = (it.readerFontSizeSp + delta).coerceIn(13f, 26f)) }
    }

    // --- Aether AI Assistant (Firebase AI Logic) ---

    fun askAiOnCurrentPage(mode: String, customPrompt: String? = null) {
        val tab = _state.value.activeTab
        if (tab.url.isNotBlank()) {
            emitWebCommand(WebCommand.ExtractForAi(mode, customPrompt))
        } else {
            val fallback = customPrompt ?: when (mode) {
                "security" -> "Объясни, как Aether защищает приватность пользователя с помощью DoH, HTTPS-Only и anti-fingerprinting."
                else -> "Расскажи кратко о ключевых возможностях браузера Aether."
            }
            sendAiPrompt(fallback)
        }
    }

    fun onAiPageExtracted(mode: String, customPrompt: String?, rawJson: String) {
        val tab = _state.value.activeTab
        val parsed = runCatching {
            val clean = if (rawJson.startsWith("\"") && rawJson.endsWith("\"")) {
                JSONObject("{\"v\":$rawJson}").getString("v")
            } else {
                rawJson
            }
            val obj = JSONObject(clean)
            obj.optString("title", tab.title) to obj.optString("text", "").take(4500)
        }.getOrNull()
        val pageTitle = parsed?.first ?: tab.title
        val pageText = parsed?.second.orEmpty()

        val prompt = when (mode) {
            "summarize" -> "Сделай краткую структурированную сводку (3-5 пунктов) следующей веб-страницы:\nЗаголовок: $pageTitle\nURL: ${tab.url}\nТекст:\n$pageText"
            "translate" -> "Переведи ключевой смысл следующей страницы на русский язык:\nЗаголовок: $pageTitle\nТекст:\n$pageText"
            "security" -> "Оцени потенциальные риски безопасности и приватности для сайта:\nURL: ${tab.url}\nЗаголовок: $pageTitle\nHTTPS активен: ${tab.httpsActive}\nЗаблокировано трекеров/рекламы: ${tab.blockedCount}"
            else -> "${customPrompt ?: "Ответь по странице."}\n\nКонтекст страницы ($pageTitle, ${tab.url}):\n$pageText"
        }
        val displayLabel = when (mode) {
            "summarize" -> "Сводка: $pageTitle"
            "translate" -> "Перевод: $pageTitle"
            "security" -> "Проверка безопасности: ${PrivacyShield.displayHost(tab.url)}"
            else -> customPrompt ?: "Вопрос по странице"
        }
        sendAiPrompt(prompt = prompt, displayUserText = displayLabel)
    }

    fun sendAiPrompt(prompt: String, displayUserText: String = prompt) {
        if (prompt.isBlank()) return
        val userMsg = AiChatMessage(fromUser = true, text = displayUserText)
        _state.update {
            it.copy(
                aiMessages = it.aiMessages + userMsg,
                aiState = AiUiState.Loading,
                activeOverlay = ActiveOverlay.AI_ASSISTANT,
            )
        }
        viewModelScope.launch {
            try {
                val fullReply = aiRepository.streamReply(prompt) { accumulated ->
                    _state.update { it.copy(aiState = AiUiState.Streaming(accumulated)) }
                }
                if (fullReply.isNotBlank()) {
                    _state.update {
                        it.copy(
                            aiMessages = it.aiMessages + AiChatMessage(fromUser = false, text = fullReply),
                            aiState = AiUiState.Success(fullReply),
                        )
                    }
                } else {
                    _state.update { it.copy(aiState = AiUiState.Error("Модель вернула пустой ответ.")) }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI request timed out", e)
                _state.update { it.copy(aiState = AiUiState.Error("Превышено время ожидания ответа AI. Попробуйте ещё раз.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI generation failed", e)
                _state.update {
                    it.copy(aiState = AiUiState.Error(e.localizedMessage ?: "Ошибка обращения к Aether AI."))
                }
            }
        }
    }

    fun clearAiChat() {
        _state.update { it.copy(aiMessages = emptyList(), aiState = AiUiState.Idle) }
    }
}
