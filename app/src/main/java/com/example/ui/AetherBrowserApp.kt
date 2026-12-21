package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.AetherCloudRepository
import com.example.data.model.ActiveOverlay
import com.example.data.model.BrowserTab
import com.example.data.model.HandoffTabDoc
import com.example.data.model.LocalVaultEntry
import com.example.data.model.SpaceId
import com.example.engine.PrivacyShield
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.signOutGoogle
import com.example.ui.components.AetherOmnibox
import com.example.ui.components.AetherWebViewPane
import com.example.ui.components.TabCounterBadge
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.BrowserMenuSheet
import com.example.ui.screens.CommandPaletteDialog
import com.example.ui.screens.ExtensionsScreen
import com.example.ui.screens.ReaderModeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StartPage
import com.example.ui.screens.TabSwitcherScreen
import com.example.ui.screens.TvModeScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherEmerald
import com.example.ui.theme.AetherTheme
import com.example.ui.viewmodel.AetherCloudViewModel
import com.example.ui.viewmodel.AetherViewModel
import com.example.ui.viewmodel.SyncState
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

@Composable
fun AetherBrowserApp(
    initialUrl: String?,
    onEnterPip: () -> Unit,
    browserVm: AetherViewModel = viewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val uiState by browserVm.state.collectAsStateWithLifecycle()
    val webCommand by browserVm.webCommand.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val isFirebaseReady = remember(context) {
        runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
    }
    var currentUser by remember {
        mutableStateOf(if (isFirebaseReady) runCatching { Firebase.auth.currentUser }.getOrNull() else null)
    }

    DisposableEffect(isFirebaseReady) {
        if (!isFirebaseReady) {
            onDispose { }
        } else {
            val auth = Firebase.auth
            val listener = FirebaseAuth.AuthStateListener { a -> currentUser = a.currentUser }
            auth.addAuthStateListener(listener)
            onDispose { auth.removeAuthStateListener(listener) }
        }
    }

    LaunchedEffect(isFirebaseReady) {
        if (isFirebaseReady) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = runCatching { Firebase.auth.currentUser }.getOrNull() },
                onUnauthenticated = { },
                scope = scope,
            )
        }
    }

    LaunchedEffect(initialUrl) {
        if (!initialUrl.isNullOrBlank()) {
            browserVm.navigateTo(initialUrl)
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        browserVm.clearStatus()
    }

    val startInteractiveSignIn: () -> Unit = {
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                currentUser = if (isFirebaseReady) runCatching { Firebase.auth.currentUser }.getOrNull() else null
                browserVm.showStatus("Вход выполнен: синхронизация включена")
            },
            onAuthError = { err -> browserVm.showStatus(err) },
            scope = scope,
            onAuthCancelled = { browserVm.showStatus("Вход отменён") },
        )
    }

    AetherTheme(darkTheme = uiState.settings.darkTheme) {
        val uid = currentUser?.uid
        if (!uid.isNullOrBlank()) {
            key(uid) {
                val cloudVm: AetherCloudViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            AetherCloudViewModel(
                                userId = uid,
                                repository = AetherCloudRepository(context.applicationContext),
                            )
                        }
                    },
                )
                val handoffState by cloudVm.handoffTabs.collectAsStateWithLifecycle()
                val cloudVaultState by cloudVm.cloudVault.collectAsStateWithLifecycle()
                val syncMsg by cloudVm.syncMessage.collectAsStateWithLifecycle()

                LaunchedEffect(syncMsg) {
                    val m = syncMsg ?: return@LaunchedEffect
                    browserVm.showStatus(m)
                    cloudVm.clearSyncMessage()
                }

                val handoffList = (handoffState as? SyncState.Ready)?.items.orEmpty()
                val mergedVault = remember(uiState.vaultEntries, cloudVaultState) {
                    val cloudItems = (cloudVaultState as? SyncState.Ready)?.items.orEmpty().map { doc ->
                        LocalVaultEntry(
                            id = doc.id,
                            title = doc.title,
                            domain = doc.domain,
                            username = doc.username,
                            ciphertext = doc.ciphertext,
                            iv = doc.iv,
                            strengthScore = doc.strengthScore.toInt(),
                            syncedToCloud = true,
                        )
                    }
                    val cloudIds = cloudItems.map { it.id }.toSet()
                    val localOnly = uiState.vaultEntries.filterNot { it.id in cloudIds }
                    cloudItems + localOnly
                }

                BrowserShellContent(
                    uiState = uiState,
                    webCommand = webCommand,
                    signedIn = true,
                    userEmail = currentUser?.email,
                    handoffTabs = handoffList,
                    vaultEntries = mergedVault,
                    snackbarHostState = snackbarHostState,
                    browserVm = browserVm,
                    onSignInClick = startInteractiveSignIn,
                    onSignOutClick = {
                        signOutGoogle(credentialManager, scope) {
                            currentUser = null
                            browserVm.showStatus("Вы вышли из аккаунта")
                        }
                    },
                    onSyncNow = {
                        cloudVm.syncProfile(uiState.settings, currentUser?.displayName)
                    },
                    onHandoffPush = {
                        val tab = uiState.activeTab
                        if (tab.url.isNotBlank()) {
                            cloudVm.pushHandoff(tab.title, tab.url, tab.spaceId, uiState.settings.tvMode)
                        } else {
                            browserVm.showStatus("Сначала откройте сайт для передачи в Handoff")
                        }
                    },
                    onVaultAdded = { entry -> cloudVm.uploadVaultEntry(entry) },
                    onVaultDeleted = { id -> cloudVm.deleteVaultEntry(id) },
                    onBookmarkAdded = { bm -> cloudVm.uploadBookmark(bm.id, bm.title, bm.url, bm.spaceId) },
                    onScriptAdded = { sc -> cloudVm.uploadScript(sc.id, sc.name, sc.matchHost, sc.code, sc.enabled) },
                    onEnterPip = onEnterPip,
                )
            }
        } else {
            BrowserShellContent(
                uiState = uiState,
                webCommand = webCommand,
                signedIn = false,
                userEmail = null,
                handoffTabs = emptyList(),
                vaultEntries = uiState.vaultEntries,
                snackbarHostState = snackbarHostState,
                browserVm = browserVm,
                onSignInClick = startInteractiveSignIn,
                onSignOutClick = { },
                onSyncNow = startInteractiveSignIn,
                onHandoffPush = {
                    browserVm.showStatus("Войдите через Google в Настройках для Handoff")
                    browserVm.openOverlay(ActiveOverlay.SETTINGS)
                },
                onVaultAdded = { },
                onVaultDeleted = { },
                onBookmarkAdded = { },
                onScriptAdded = { },
                onEnterPip = onEnterPip,
            )
        }
    }
}

@Composable
private fun BrowserShellContent(
    uiState: com.example.ui.viewmodel.BrowserUiState,
    webCommand: Pair<Long, AetherViewModel.WebCommand>?,
    signedIn: Boolean,
    userEmail: String?,
    handoffTabs: List<HandoffTabDoc>,
    vaultEntries: List<LocalVaultEntry>,
    snackbarHostState: SnackbarHostState,
    browserVm: AetherViewModel,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onSyncNow: () -> Unit,
    onHandoffPush: () -> Unit,
    onVaultAdded: (LocalVaultEntry) -> Unit,
    onVaultDeleted: (String) -> Unit,
    onBookmarkAdded: (com.example.data.model.BookmarkItem) -> Unit,
    onScriptAdded: (com.example.data.model.ExtensionScript) -> Unit,
    onEnterPip: () -> Unit,
) {
    val context = LocalContext.current
    val activeTab = uiState.activeTab

    BackHandler(enabled = activeTab.canGoBack && uiState.activeOverlay == ActiveOverlay.NONE && !uiState.settings.kioskMode) {
        browserVm.goBack()
    }

    val shareCurrentUrl: () -> Unit = {
        val url = activeTab.url
        if (url.isNotBlank()) {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, url)
            }
            context.startActivity(Intent.createChooser(send, "Поделиться ссылкой"))
        } else {
            browserVm.showStatus("Нет открытой ссылки")
        }
    }

    // Dedicated Android TV / Google TV 10-foot interface
    if (uiState.settings.tvMode) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = Color(0xFF050811),
        ) { innerPadding ->
            TvModeScreen(
                tab = activeTab,
                settings = uiState.settings,
                extensions = uiState.extensions,
                command = webCommand,
                onCommandHandled = browserVm::consumeWebCommand,
                onNavigate = { browserVm.navigateTo(it) },
                onHome = { browserVm.navigateTo("") },
                onBack = browserVm::goBack,
                onReload = browserVm::reload,
                onToggleCleanStream = {
                    val cleanExt = uiState.extensions.firstOrNull { it.id == "ext_clean_stream" }
                    if (cleanExt != null) browserVm.toggleExtension(cleanExt.id)
                },
                onToggleKiosk = { browserVm.updateSettings { s -> s.copy(kioskMode = !s.kioskMode) } },
                onEnterPip = onEnterPip,
                onExitTvMode = { browserVm.updateSettings { s -> s.copy(tvMode = false, kioskMode = false) } },
                onPageStarted = { browserVm.onWebPageStarted(activeTab.id, it) },
                onPageFinished = { url, title, back, fwd -> browserVm.onWebPageFinished(activeTab.id, url, title, back, fwd) },
                onProgressChanged = { browserVm.onWebProgress(activeTab.id, it) },
                onRequestBlocked = { browserVm.onRequestBlocked(activeTab.id, it) },
                onReaderExtracted = browserVm::onReaderExtracted,
                onAiExtracted = browserVm::onAiPageExtracted,
                onScreenshotShared = browserVm::showStatus,
                modifier = Modifier.padding(innerPadding),
            )
        }
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val isExpanded = maxWidth >= 720.dp
            val useVerticalSidebar = isExpanded && uiState.settings.verticalTabs

            Row(modifier = Modifier.fillMaxSize()) {
                // Arc-style Vertical Sidebar on tablets / foldables / wide windows
                if (useVerticalSidebar) {
                    ArcVerticalSidebar(
                        tabs = uiState.tabs,
                        activeTabId = uiState.activeTabId,
                        activeSpace = uiState.activeSpace,
                        onSelectSpace = browserVm::selectSpace,
                        onSelectTab = browserVm::selectTab,
                        onCloseTab = browserVm::closeTab,
                        onNewTab = { browserVm.createNewTab() },
                        onOpenOverlay = browserVm::openOverlay,
                        onToggleSplit = { browserVm.toggleSplitView() },
                        onEnableTv = { browserVm.updateSettings { s -> s.copy(tvMode = true) } },
                    )
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // Top Omnibox when one-handed mode is OFF or on wide screens
                    if (!uiState.settings.oneHandedMode || isExpanded) {
                        TopOmniboxRow(
                            tab = activeTab,
                            isExpanded = isExpanded,
                            onBack = browserVm::goBack,
                            onForward = browserVm::goForward,
                            onReload = browserVm::reload,
                            onHome = { browserVm.navigateTo("") },
                            onSubmitUrl = { browserVm.navigateTo(it) },
                            onOpenMenu = { browserVm.openOverlay(ActiveOverlay.MENU) },
                            onOpenAi = { browserVm.openOverlay(ActiveOverlay.AI_ASSISTANT) },
                            onOpenCommand = { browserVm.openOverlay(ActiveOverlay.COMMAND_PALETTE) },
                            onOpenTabs = { browserVm.openOverlay(ActiveOverlay.TABS) },
                            tabsCount = uiState.tabs.size,
                        )
                    }

                    if (activeTab.loading && activeTab.progress in 1..99) {
                        LinearProgressIndicator(
                            progress = { activeTab.progress / 100f },
                            color = AetherCyan,
                            trackColor = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp),
                        )
                    }

                    // Main viewport (Single or Split View)
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        val secondary = uiState.secondaryTab
                        if (uiState.splitViewEnabled && secondary != null) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                BrowserPaneContent(
                                    tab = activeTab,
                                    uiState = uiState,
                                    handoffTabs = handoffTabs,
                                    signedIn = signedIn,
                                    command = webCommand,
                                    browserVm = browserVm,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                )
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .fillMaxHeight()
                                        .background(AetherCyan.copy(alpha = 0.55f)),
                                )
                                BrowserPaneContent(
                                    tab = secondary,
                                    uiState = uiState,
                                    handoffTabs = handoffTabs,
                                    signedIn = signedIn,
                                    command = null,
                                    browserVm = browserVm,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                )
                            }
                        } else {
                            BrowserPaneContent(
                                tab = activeTab,
                                uiState = uiState,
                                handoffTabs = handoffTabs,
                                signedIn = signedIn,
                                command = webCommand,
                                browserVm = browserVm,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    // One-Handed Bottom Omnibox + Navigation Dock (Phone)
                    if (!isExpanded) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 6.dp,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.navigationBars),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                if (uiState.settings.oneHandedMode) {
                                    AetherOmnibox(
                                        currentUrl = activeTab.url,
                                        httpsActive = activeTab.httpsActive,
                                        blockedCount = activeTab.blockedCount,
                                        privateTab = activeTab.privateTab,
                                        onSubmit = { browserVm.navigateTo(it) },
                                        onShieldClick = { browserVm.openOverlay(ActiveOverlay.MENU) },
                                    )
                                    Spacer(Modifier.height(4.dp))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IconButton(
                                        onClick = browserVm::goBack,
                                        enabled = activeTab.canGoBack,
                                        modifier = Modifier.testTag("dock_back_btn"),
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                                    }
                                    IconButton(
                                        onClick = { browserVm.navigateTo("") },
                                        modifier = Modifier.testTag("dock_home_btn"),
                                    ) {
                                        Icon(Icons.Rounded.Home, contentDescription = "Главная")
                                    }
                                    TabCounterBadge(
                                        count = uiState.tabs.size,
                                        onClick = { browserVm.openOverlay(ActiveOverlay.TABS) },
                                    )
                                    IconButton(
                                        onClick = { browserVm.openOverlay(ActiveOverlay.AI_ASSISTANT) },
                                        modifier = Modifier.testTag("dock_ai_btn"),
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "Aether AI", tint = AetherCyan)
                                    }
                                    IconButton(
                                        onClick = { browserVm.openOverlay(ActiveOverlay.MENU) },
                                        modifier = Modifier.testTag("dock_menu_btn"),
                                    ) {
                                        Icon(Icons.Rounded.Menu, contentDescription = "Меню")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Full-screen overlays
            when (uiState.activeOverlay) {
                ActiveOverlay.TABS -> TabSwitcherScreen(
                    tabs = uiState.tabs,
                    activeTabId = uiState.activeTabId,
                    activeSpace = uiState.activeSpace,
                    onSelectSpace = browserVm::selectSpace,
                    onSelectTab = browserVm::selectTab,
                    onCloseTab = browserVm::closeTab,
                    onTogglePin = browserVm::togglePinTab,
                    onNewTab = { isPrivate -> browserVm.createNewTab(privateTab = isPrivate) },
                    onHibernateBackground = browserVm::hibernateBackgroundTabs,
                    onSplitWith = { partnerId -> browserVm.toggleSplitView(partnerId) },
                    onClose = browserVm::closeOverlay,
                )
                ActiveOverlay.VAULT -> VaultScreen(
                    entries = vaultEntries,
                    signedIn = signedIn,
                    userEmail = userEmail,
                    onAddEntry = { title, domain, user, pass ->
                        val created = browserVm.addVaultCredential(title, domain, user, pass)
                        onVaultAdded(created)
                    },
                    onDeleteEntry = { id ->
                        browserVm.deleteVaultCredential(id)
                        onVaultDeleted(id)
                    },
                    onSignInClick = onSignInClick,
                    onToast = browserVm::showStatus,
                    onClose = browserVm::closeOverlay,
                )
                ActiveOverlay.EXTENSIONS -> ExtensionsScreen(
                    extensions = uiState.extensions,
                    onToggleExtension = browserVm::toggleExtension,
                    onAddCustomScript = { name, host, code ->
                        val created = browserVm.addCustomScript(name, host, code)
                        onScriptAdded(created)
                    },
                    onDeleteCustomScript = browserVm::deleteCustomScript,
                    onClose = browserVm::closeOverlay,
                )
                ActiveOverlay.AI_ASSISTANT -> AiAssistantScreen(
                    currentUrl = activeTab.url,
                    messages = uiState.aiMessages,
                    aiState = uiState.aiState,
                    onQuickAction = { mode -> browserVm.askAiOnCurrentPage(mode) },
                    onSendMessage = { prompt ->
                        if (activeTab.url.isNotBlank()) {
                            browserVm.askAiOnCurrentPage("custom", prompt)
                        } else {
                            browserVm.sendAiPrompt(prompt)
                        }
                    },
                    onClearChat = browserVm::clearAiChat,
                    onClose = browserVm::closeOverlay,
                )
                ActiveOverlay.READER_MODE -> ReaderModeScreen(
                    title = uiState.readerTitle,
                    body = uiState.readerBody,
                    theme = uiState.readerTheme,
                    fontSizeSp = uiState.readerFontSizeSp,
                    onChangeTheme = browserVm::updateReaderTheme,
                    onChangeFontSize = browserVm::updateReaderFontSize,
                    onSummarize = { browserVm.askAiOnCurrentPage("summarize") },
                    onClose = browserVm::closeOverlay,
                )
                ActiveOverlay.SETTINGS -> SettingsScreen(
                    settings = uiState.settings,
                    signedIn = signedIn,
                    userEmail = userEmail,
                    onUpdateSettings = browserVm::updateSettings,
                    onSignInClick = onSignInClick,
                    onSignOutClick = onSignOutClick,
                    onSyncNow = onSyncNow,
                    onClearData = browserVm::clearHistoryAndStats,
                    onClose = browserVm::closeOverlay,
                )
                ActiveOverlay.COMMAND_PALETTE -> CommandPaletteDialog(
                    tabs = uiState.tabs,
                    bookmarks = uiState.bookmarks,
                    onDismiss = browserVm::closeOverlay,
                    onNavigate = { browserVm.navigateTo(it) },
                    onSelectTab = browserVm::selectTab,
                    onOpenOverlay = browserVm::openOverlay,
                    onToggleSplit = { browserVm.toggleSplitView() },
                    onToggleTvMode = { browserVm.updateSettings { s -> s.copy(tvMode = true) } },
                    onReaderMode = browserVm::requestReaderMode,
                )
                ActiveOverlay.MENU -> BrowserMenuSheet(
                    tab = activeTab,
                    stats = uiState.stats,
                    signedIn = signedIn,
                    splitActive = uiState.splitViewEnabled,
                    onDismiss = browserVm::closeOverlay,
                    onOpenOverlay = browserVm::openOverlay,
                    onReload = browserVm::reload,
                    onToggleBookmark = {
                        val added = browserVm.toggleBookmarkCurrent()
                        if (added != null) onBookmarkAdded(added)
                    },
                    onHandoffPush = onHandoffPush,
                    onShareUrl = shareCurrentUrl,
                    onScreenshot = browserVm::requestScreenshot,
                    onReaderMode = browserVm::requestReaderMode,
                    onToggleDesktop = browserVm::toggleDesktopMode,
                    onToggleSplit = { browserVm.toggleSplitView() },
                    onToggleTvMode = { browserVm.updateSettings { s -> s.copy(tvMode = true) } },
                    onEnterPip = onEnterPip,
                )
                ActiveOverlay.NONE -> Unit
            }
        }
    }
}

@Composable
private fun BrowserPaneContent(
    tab: BrowserTab,
    uiState: com.example.ui.viewmodel.BrowserUiState,
    handoffTabs: List<HandoffTabDoc>,
    signedIn: Boolean,
    command: Pair<Long, AetherViewModel.WebCommand>?,
    browserVm: AetherViewModel,
    modifier: Modifier = Modifier,
) {
    if (tab.url.isBlank()) {
        StartPage(
            activeSpace = tab.spaceId,
            bookmarks = uiState.bookmarks,
            handoffTabs = handoffTabs,
            stats = uiState.stats,
            signedIn = signedIn,
            darkTheme = uiState.settings.darkTheme,
            onSelectSpace = browserVm::selectSpace,
            onNavigate = { browserVm.navigateTo(it, tab.id) },
            onOpenOverlay = browserVm::openOverlay,
            onEnableTvMode = { browserVm.updateSettings { s -> s.copy(tvMode = true) } },
            modifier = modifier,
        )
    } else {
        AetherWebViewPane(
            tab = tab,
            settings = uiState.settings,
            extensions = uiState.extensions,
            command = command,
            onCommandHandled = browserVm::consumeWebCommand,
            onPageStarted = { browserVm.onWebPageStarted(tab.id, it) },
            onPageFinished = { url, title, back, fwd ->
                browserVm.onWebPageFinished(tab.id, url, title, back, fwd)
            },
            onProgressChanged = { browserVm.onWebProgress(tab.id, it) },
            onRequestBlocked = { browserVm.onRequestBlocked(tab.id, it) },
            onReaderExtracted = browserVm::onReaderExtracted,
            onAiExtracted = browserVm::onAiPageExtracted,
            onScreenshotShared = browserVm::showStatus,
            modifier = modifier,
        )
    }
}

@Composable
private fun TopOmniboxRow(
    tab: BrowserTab,
    isExpanded: Boolean,
    tabsCount: Int,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onHome: () -> Unit,
    onSubmitUrl: (String) -> Unit,
    onOpenMenu: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenCommand: () -> Unit,
    onOpenTabs: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isExpanded) {
            IconButton(onClick = onBack, enabled = tab.canGoBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
            }
            IconButton(onClick = onForward, enabled = tab.canGoForward) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Вперёд")
            }
            IconButton(onClick = onReload) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Обновить")
            }
            IconButton(onClick = onHome) {
                Icon(Icons.Rounded.Home, contentDescription = "Главная")
            }
        }
        AetherOmnibox(
            currentUrl = tab.url,
            httpsActive = tab.httpsActive,
            blockedCount = tab.blockedCount,
            privateTab = tab.privateTab,
            onSubmit = onSubmitUrl,
            onShieldClick = onOpenMenu,
            modifier = Modifier.weight(1f),
        )
        if (isExpanded) {
            IconButton(onClick = onOpenCommand) {
                Icon(Icons.Rounded.Search, contentDescription = "Команды")
            }
            IconButton(onClick = onOpenAi) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = "Aether AI", tint = AetherCyan)
            }
            TabCounterBadge(count = tabsCount, onClick = onOpenTabs)
            IconButton(onClick = onOpenMenu) {
                Icon(Icons.Rounded.Menu, contentDescription = "Меню")
            }
        }
    }
}

@Composable
private fun ArcVerticalSidebar(
    tabs: List<BrowserTab>,
    activeTabId: String,
    activeSpace: SpaceId,
    onSelectSpace: (SpaceId) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: () -> Unit,
    onOpenOverlay: (ActiveOverlay) -> Unit,
    onToggleSplit: () -> Unit,
    onEnableTv: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .width(236.dp)
            .fillMaxHeight(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Space dots row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SpaceId.entries.forEach { space ->
                    val accent = Color(space.accentHex)
                    val selected = space == activeSpace
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectSpace(space) },
                        color = if (selected) accent.copy(alpha = 0.22f) else Color.Transparent,
                        border = if (selected) BorderStroke(1.dp, accent) else null,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(accent),
                            )
                        }
                    }
                }
            }

            Text(
                text = activeSpace.label,
                style = MaterialTheme.typography.titleSmall,
                color = Color(activeSpace.accentHex),
                modifier = Modifier.padding(horizontal = 6.dp),
            )

            // Tabs list
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(tabs.filter { it.spaceId == activeSpace }, key = { it.id }) { tab ->
                    val selected = tab.id == activeTabId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent)
                            .clickable { onSelectTab(tab.id) }
                            .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.Public,
                            contentDescription = null,
                            tint = if (selected) AetherCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = tab.title.ifBlank { PrivacyShield.displayHost(tab.url) },
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onCloseTab(tab.id) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Закрыть", modifier = Modifier.size(14.dp))
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onNewTab)
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = AetherCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Новая вкладка", style = MaterialTheme.typography.bodySmall, color = AetherCyan)
                    }
                }
            }

            // Bottom quick icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = { onOpenOverlay(ActiveOverlay.VAULT) }) {
                    Icon(Icons.Rounded.VpnKey, contentDescription = "Пароли", tint = AetherEmerald)
                }
                IconButton(onClick = { onOpenOverlay(ActiveOverlay.EXTENSIONS) }) {
                    Icon(Icons.Rounded.Extension, contentDescription = "Расширения")
                }
                IconButton(onClick = onToggleSplit) {
                    Icon(Icons.Rounded.VerticalSplit, contentDescription = "Split View", tint = AetherCyan)
                }
                IconButton(onClick = onEnableTv) {
                    Icon(Icons.Rounded.Tv, contentDescription = "TV-режим")
                }
                IconButton(onClick = { onOpenOverlay(ActiveOverlay.SETTINGS) }) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Настройки")
                }
            }
        }
    }
}
