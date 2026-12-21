package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.ActiveOverlay
import com.example.data.model.BookmarkItem
import com.example.data.model.BrowserTab
import com.example.engine.PrivacyShield

private data class PaletteAction(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onRun: () -> Unit,
)

@Composable
fun CommandPaletteDialog(
    tabs: List<BrowserTab>,
    bookmarks: List<BookmarkItem>,
    onDismiss: () -> Unit,
    onNavigate: (String) -> Unit,
    onSelectTab: (String) -> Unit,
    onOpenOverlay: (ActiveOverlay) -> Unit,
    onToggleSplit: () -> Unit,
    onToggleTvMode: () -> Unit,
    onReaderMode: () -> Unit,
) {
    var query by remember { mutableStateOf("") }

    val baseActions = remember {
        listOf(
            PaletteAction("ai", "Aether AI — Спросить ассистента", "Сводка, перевод, разбор страницы", Icons.Rounded.AutoAwesome) {
                onDismiss(); onOpenOverlay(ActiveOverlay.AI_ASSISTANT)
            },
            PaletteAction("vault", "Открыть сейф паролей", "AES-256-GCM и генератор", Icons.Rounded.VpnKey) {
                onDismiss(); onOpenOverlay(ActiveOverlay.VAULT)
            },
            PaletteAction("ext", "Менеджер расширений", "Clean Stream, Nocturne Dark, JS", Icons.Rounded.Extension) {
                onDismiss(); onOpenOverlay(ActiveOverlay.EXTENSIONS)
            },
            PaletteAction("reader", "Режим чтения", "Очистить статью от лишнего", Icons.Rounded.MenuBook) {
                onDismiss(); onReaderMode()
            },
            PaletteAction("split", "Разделённый экран (Split View)", "Две вкладки рядом", Icons.Rounded.VerticalSplit) {
                onDismiss(); onToggleSplit()
            },
            PaletteAction("tv", "Переключить TV-режим", "Интерфейс для пульта ДУ", Icons.Rounded.Tv) {
                onDismiss(); onToggleTvMode()
            },
            PaletteAction("settings", "Настройки и архитектура", "Приватность, DoH, Roadmap", Icons.Rounded.Settings) {
                onDismiss(); onOpenOverlay(ActiveOverlay.SETTINGS)
            },
        )
    }

    val allItems = remember(query, tabs, bookmarks) {
        val q = query.trim().lowercase()
        val tabItems = tabs.map { t ->
            PaletteAction("tab_${t.id}", t.title, "Вкладка · ${PrivacyShield.displayHost(t.url)}", Icons.Rounded.Public) {
                onDismiss(); onSelectTab(t.id)
            }
        }
        val bmItems = bookmarks.map { b ->
            PaletteAction("bm_${b.id}", b.title, "Закладка · ${PrivacyShield.displayHost(b.url)}", Icons.Rounded.Bookmark) {
                onDismiss(); onNavigate(b.url)
            }
        }
        val combined = baseActions + tabItems + bmItems
        if (q.isEmpty()) combined else combined.filter {
            it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .testTag("command_palette_dialog"),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Команда, вкладка, сайт или поиск…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("command_palette_input"),
                )
                Spacer(Modifier.height(12.dp))

                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (query.isNotBlank()) {
                        item {
                            PaletteRow(
                                title = "Перейти или искать: «$query»",
                                subtitle = "Открыть в текущей вкладке",
                                icon = Icons.Rounded.Search,
                                onClick = {
                                    onDismiss()
                                    onNavigate(query)
                                },
                            )
                        }
                    }
                    items(allItems, key = { it.id }) { item ->
                        PaletteRow(
                            title = item.title,
                            subtitle = item.subtitle,
                            icon = item.icon,
                            onClick = item.onRun,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaletteRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
