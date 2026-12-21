package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ActiveOverlay
import com.example.data.model.BrowserTab
import com.example.data.model.PrivacyStats
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherEmerald
import com.example.ui.theme.AetherIndigo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserMenuSheet(
    tab: BrowserTab,
    stats: PrivacyStats,
    signedIn: Boolean,
    splitActive: Boolean,
    onDismiss: () -> Unit,
    onOpenOverlay: (ActiveOverlay) -> Unit,
    onReload: () -> Unit,
    onToggleBookmark: () -> Unit,
    onHandoffPush: () -> Unit,
    onShareUrl: () -> Unit,
    onScreenshot: () -> Unit,
    onReaderMode: () -> Unit,
    onToggleDesktop: () -> Unit,
    onToggleSplit: () -> Unit,
    onToggleTvMode: () -> Unit,
    onEnterPip: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Live Shield Strip
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AetherEmerald.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, AetherEmerald.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = AetherEmerald, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Aether Shield: реклама −${stats.adsBlocked}, трекеры −${stats.trackersBlocked}, HTTPS +${stats.httpsUpgrades}",
                        style = MaterialTheme.typography.labelLarge,
                        color = AetherEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Primary Tools Grid
            val row1 = listOf(
                MenuAction("bookmark", "В закладки", Icons.Rounded.BookmarkAdd, AetherCyan) { onDismiss(); onToggleBookmark() },
                MenuAction("reader", "Чтение", Icons.Rounded.MenuBook, AetherIndigo) { onDismiss(); onReaderMode() },
                MenuAction("ai", "Aether AI", Icons.Rounded.AutoAwesome, AetherCyan) { onDismiss(); onOpenOverlay(ActiveOverlay.AI_ASSISTANT) },
                MenuAction("reload", "Обновить", Icons.Rounded.Refresh, MaterialTheme.colorScheme.onSurface) { onDismiss(); onReload() },
            )
            val row2 = listOf(
                MenuAction("vault", "Пароли", Icons.Rounded.VpnKey, AetherEmerald) { onDismiss(); onOpenOverlay(ActiveOverlay.VAULT) },
                MenuAction("ext", "Расширения", Icons.Rounded.Extension, AetherIndigo) { onDismiss(); onOpenOverlay(ActiveOverlay.EXTENSIONS) },
                MenuAction("split", if (splitActive) "Выкл. Split" else "Split View", Icons.Rounded.VerticalSplit, AetherCyan) { onDismiss(); onToggleSplit() },
                MenuAction("tv", "TV-режим", Icons.Rounded.Tv, AetherCyan) { onDismiss(); onToggleTvMode() },
            )
            val row3 = listOf(
                MenuAction("handoff", if (signedIn) "В Handoff" else "Handoff", Icons.Rounded.Devices, AetherIndigo) { onDismiss(); onHandoffPush() },
                MenuAction("shot", "Скриншот", Icons.Rounded.Screenshot, MaterialTheme.colorScheme.onSurface) { onDismiss(); onScreenshot() },
                MenuAction("desktop", if (tab.desktopMode) "Моб. сайт" else "ПК версия", Icons.Rounded.Computer, MaterialTheme.colorScheme.onSurface) { onDismiss(); onToggleDesktop() },
                MenuAction("pip", "PiP", Icons.Rounded.PictureInPictureAlt, MaterialTheme.colorScheme.onSurface) { onDismiss(); onEnterPip() },
            )
            val row4 = listOf(
                MenuAction("cmd", "Команды", Icons.Rounded.Search, AetherCyan) { onDismiss(); onOpenOverlay(ActiveOverlay.COMMAND_PALETTE) },
                MenuAction("share", "Поделиться", Icons.Rounded.Share, MaterialTheme.colorScheme.onSurface) { onDismiss(); onShareUrl() },
                MenuAction("settings", "Настройки", Icons.Rounded.Settings, AetherIndigo) { onDismiss(); onOpenOverlay(ActiveOverlay.SETTINGS) },
            )

            listOf(row1, row2, row3, row4).forEach { actions ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    actions.forEach { action ->
                        MenuTile(action = action, modifier = Modifier.weight(1f))
                    }
                    repeat(4 - actions.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

private data class MenuAction(
    val tag: String,
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit,
)

@Composable
private fun MenuTile(action: MenuAction, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = action.onClick)
            .testTag("menu_${action.tag}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(action.icon, contentDescription = action.label, tint = action.tint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(5.dp))
            Text(
                text = action.label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
