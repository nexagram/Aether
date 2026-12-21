package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BrowserSettings
import com.example.data.model.BrowserTab
import com.example.data.model.DEFAULT_TV_TILES
import com.example.data.model.ExtensionScript
import com.example.data.model.TvQuickTile
import com.example.engine.PrivacyShield
import com.example.ui.components.AetherBadgeChip
import com.example.ui.components.AetherWebViewPane
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherEmerald
import com.example.ui.theme.AetherIndigo
import com.example.ui.viewmodel.AetherViewModel

@Composable
fun TvModeScreen(
    tab: BrowserTab,
    settings: BrowserSettings,
    extensions: List<ExtensionScript>,
    command: Pair<Long, AetherViewModel.WebCommand>?,
    onCommandHandled: () -> Unit,
    onNavigate: (String) -> Unit,
    onHome: () -> Unit,
    onBack: () -> Unit,
    onReload: () -> Unit,
    onToggleCleanStream: () -> Unit,
    onToggleKiosk: () -> Unit,
    onEnterPip: () -> Unit,
    onExitTvMode: () -> Unit,
    onPageStarted: (String) -> Unit,
    onPageFinished: (String, String, Boolean, Boolean) -> Unit,
    onProgressChanged: (Int) -> Unit,
    onRequestBlocked: (PrivacyShield.BlockResult) -> Unit,
    onReaderExtracted: (String) -> Unit,
    onAiExtracted: (String, String?, String) -> Unit,
    onScreenshotShared: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var urlDialogOpen by remember { mutableStateOf(false) }
    var urlDraft by remember { mutableStateOf("") }

    if (settings.kioskMode && tab.url.isNotBlank()) {
        // Kiosk / Digital Signage Mode: full-screen edge-to-edge web view with minimal corner exit chip
        Box(modifier = modifier.fillMaxSize()) {
            AetherWebViewPane(
                tab = tab,
                settings = settings,
                extensions = extensions,
                command = command,
                onCommandHandled = onCommandHandled,
                onPageStarted = onPageStarted,
                onPageFinished = onPageFinished,
                onProgressChanged = onProgressChanged,
                onRequestBlocked = onRequestBlocked,
                onReaderExtracted = onReaderExtracted,
                onAiExtracted = onAiExtracted,
                onScreenshotShared = onScreenshotShared,
                modifier = Modifier.fillMaxSize(),
            )
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onToggleKiosk),
                color = Color(0xFF070B14).copy(alpha = 0.72f),
                border = BorderStroke(1.dp, AetherCyan.copy(alpha = 0.5f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Выйти из киоска", tint = AetherCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Выход из киоска", style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }
        return
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (tab.url.isBlank()) {
            Image(
                painter = painterResource(id = R.drawable.img_aether_tv_hero_1797875115057),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF050811).copy(alpha = 0.94f),
                                Color(0xFF050811).copy(alpha = 0.74f),
                                Color(0xFF050811).copy(alpha = 0.45f),
                            ),
                        ),
                    ),
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // 10-foot D-pad friendly top bar
            Surface(
                color = Color(0xFF070B14).copy(alpha = if (tab.url.isBlank()) 0.55f else 0.96f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.Tv, contentDescription = null, tint = AetherCyan, modifier = Modifier.size(26.dp))
                    Text(
                        text = "AETHER TV",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                    )
                    Spacer(Modifier.width(8.dp))

                    if (tab.url.isNotBlank()) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("tv_back_btn")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад", tint = Color.White)
                        }
                        IconButton(onClick = onReload, modifier = Modifier.testTag("tv_reload_btn")) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Обновить", tint = Color.White)
                        }
                        IconButton(onClick = onHome, modifier = Modifier.testTag("tv_home_btn")) {
                            Icon(Icons.Rounded.Home, contentDescription = "Домой", tint = AetherCyan)
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    AetherBadgeChip(
                        label = if (settings.cleanStreamEnabled) "Clean Stream ON" else "Clean Stream OFF",
                        icon = Icons.Rounded.Shield,
                        tint = if (settings.cleanStreamEnabled) AetherEmerald else Color(0xFF94A3C4),
                        onClick = onToggleCleanStream,
                        modifier = Modifier.testTag("tv_clean_stream_chip"),
                    )

                    AetherBadgeChip(
                        label = "Адрес",
                        icon = Icons.Rounded.Search,
                        tint = AetherCyan,
                        onClick = {
                            urlDraft = tab.url
                            urlDialogOpen = true
                        },
                        modifier = Modifier.testTag("tv_url_chip"),
                    )

                    if (tab.url.isNotBlank()) {
                        IconButton(onClick = onEnterPip, modifier = Modifier.testTag("tv_pip_btn")) {
                            Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "Картинка в картинке", tint = Color.White)
                        }
                        IconButton(onClick = onToggleKiosk, modifier = Modifier.testTag("tv_kiosk_btn")) {
                            Icon(Icons.Rounded.Fullscreen, contentDescription = "Режим киоска", tint = Color.White)
                        }
                    }

                    AetherBadgeChip(
                        label = "Обычный режим",
                        tint = AetherIndigo,
                        onClick = onExitTvMode,
                        modifier = Modifier.testTag("tv_exit_chip"),
                    )
                }
            }

            if (tab.url.isBlank()) {
                // Big Leanback 10-foot tile grid
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 28.dp, vertical = 20.dp),
                ) {
                    Text(
                        text = "Большой экран. Без лишнего шума.",
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Фокусная навигация с пульта ДУ · Clean Stream · PiP и режим киоска",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFF94A3C4),
                    )
                    Spacer(Modifier.height(22.dp))

                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 180.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        items(DEFAULT_TV_TILES, key = { it.id }) { tile ->
                            TvFocusableTile(
                                tile = tile,
                                onClick = { onNavigate(tile.url) },
                            )
                        }
                    }
                }
            } else {
                AetherWebViewPane(
                    tab = tab,
                    settings = settings,
                    extensions = extensions,
                    command = command,
                    onCommandHandled = onCommandHandled,
                    onPageStarted = onPageStarted,
                    onPageFinished = onPageFinished,
                    onProgressChanged = onProgressChanged,
                    onRequestBlocked = onRequestBlocked,
                    onReaderExtracted = onReaderExtracted,
                    onAiExtracted = onAiExtracted,
                    onScreenshotShared = onScreenshotShared,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    if (urlDialogOpen) {
        AlertDialog(
            onDismissRequest = { urlDialogOpen = false },
            title = { Text("Открыть сайт на TV") },
            text = {
                OutlinedTextField(
                    value = urlDraft,
                    onValueChange = { urlDraft = it },
                    label = { Text("URL или запрос") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        urlDialogOpen = false
                        onNavigate(urlDraft)
                    },
                ) {
                    Text("Открыть")
                }
            },
            dismissButton = {
                TextButton(onClick = { urlDialogOpen = false }) { Text("Отмена") }
            },
        )
    }
}

@Composable
private fun TvFocusableTile(
    tile: TvQuickTile,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.05f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 360f),
        label = "tv_tile_scale",
    )
    val accent = Color(tile.accentHex)

    Surface(
        modifier = Modifier
            .scale(scale)
            .height(126.dp)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("tv_tile_${tile.id}"),
        shape = RoundedCornerShape(22.dp),
        color = if (focused) Color(0xFF172542) else Color(0xFF0E1629).copy(alpha = 0.88f),
        border = BorderStroke(
            width = if (focused) 2.5.dp else 1.dp,
            color = if (focused) AetherCyan else accent.copy(alpha = 0.35f),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accent.copy(alpha = 0.22f),
            ) {
                Text(
                    text = tile.badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            Column {
                Text(
                    text = tile.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = tile.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF94A3C4),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
