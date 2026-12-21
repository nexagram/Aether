package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ActiveOverlay
import com.example.data.model.BookmarkItem
import com.example.data.model.HandoffTabDoc
import com.example.data.model.PrivacyStats
import com.example.data.model.SpaceId
import com.example.engine.PrivacyShield
import com.example.ui.components.AetherBadgeChip
import com.example.ui.components.SpacePillStrip
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherEmerald
import com.example.ui.theme.AetherIndigo
import com.example.ui.theme.PrivateViolet

@Composable
fun StartPage(
    activeSpace: SpaceId,
    bookmarks: List<BookmarkItem>,
    handoffTabs: List<HandoffTabDoc>,
    stats: PrivacyStats,
    signedIn: Boolean,
    darkTheme: Boolean,
    onSelectSpace: (SpaceId) -> Unit,
    onNavigate: (String) -> Unit,
    onOpenOverlay: (ActiveOverlay) -> Unit,
    onEnableTvMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPrivate = activeSpace == SpaceId.PRIVATE
    val accent = Color(activeSpace.accentHex)

    Box(modifier = modifier.fillMaxSize()) {
        if (darkTheme) {
            Image(
                painter = painterResource(id = R.drawable.img_aether_nebula_1797875115008),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alpha = if (isPrivate) 0.42f else 0.78f,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF070B14).copy(alpha = 0.65f),
                                Color(0xFF070B14).copy(alpha = 0.45f),
                                if (isPrivate) Color(0xFF140D26).copy(alpha = 0.92f) else Color(0xFF070B14).copy(alpha = 0.94f),
                            ),
                        ),
                    ),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.background,
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            ),
                        ),
                    ),
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Brand header + Quick TV Mode pill
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0B1020)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.app_icon_aether_1797875114619),
                                contentDescription = "Aether",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Aether",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = if (isPrivate) "Усиленный приватный режим" else "Быстрый. Приватный. Твой.",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isPrivate) PrivateViolet else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    AetherBadgeChip(
                        label = "TV",
                        icon = Icons.Rounded.Tv,
                        tint = AetherCyan,
                        onClick = onEnableTvMode,
                        modifier = Modifier.testTag("start_tv_mode_chip"),
                    )
                }
            }

            // Spaces strip (Arc-style)
            item {
                SpacePillStrip(
                    activeSpace = activeSpace,
                    onSelectSpace = onSelectSpace,
                )
            }

            // Live Privacy Shield & Memory stats hero card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (darkTheme) 0.78f else 0.95f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        StatMetric(
                            value = (stats.adsBlocked + stats.trackersBlocked).toString(),
                            label = "Заблокировано",
                            icon = Icons.Rounded.Shield,
                            tint = AetherEmerald,
                            modifier = Modifier.weight(1f),
                        )
                        StatMetric(
                            value = stats.httpsUpgrades.toString(),
                            label = "HTTPS апгрейдов",
                            icon = Icons.Rounded.Lock,
                            tint = AetherCyan,
                            modifier = Modifier.weight(1f),
                        )
                        StatMetric(
                            value = "${stats.memorySavedMb} МБ",
                            label = "Память",
                            icon = Icons.Rounded.Memory,
                            tint = AetherIndigo,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Quick Access grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Быстрый доступ",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        AetherBadgeChip(
                            label = "Команды",
                            icon = Icons.Rounded.Search,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { onOpenOverlay(ActiveOverlay.COMMAND_PALETTE) },
                            modifier = Modifier.testTag("start_command_palette_chip"),
                        )
                    }

                    val displayItems = bookmarks.take(8)
                    val rows = displayItems.chunked(4)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                rowItems.forEach { item ->
                                    QuickSiteTile(
                                        bookmark = item,
                                        onClick = { onNavigate(item.url) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(4 - rowItems.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // AI Assistant & Power Tools row
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, AetherCyan.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    AetherCyan.copy(alpha = 0.16f),
                                    AetherIndigo.copy(alpha = 0.18f),
                                ),
                            ),
                        )
                        .clickable { onOpenOverlay(ActiveOverlay.AI_ASSISTANT) }
                        .testTag("start_ai_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(AetherCyan.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = AetherCyan,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Спроси Aether AI",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "Сводка страниц, перевод, объяснения и проверка ссылок",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Quick utility cards: Extensions + Password Vault
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    UtilityTile(
                        title = "Расширения",
                        subtitle = "Clean Stream & JS",
                        icon = Icons.Rounded.Extension,
                        tint = AetherIndigo,
                        onClick = { onOpenOverlay(ActiveOverlay.EXTENSIONS) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("start_extensions_card"),
                    )
                    UtilityTile(
                        title = "Сейф паролей",
                        subtitle = "AES-256-GCM",
                        icon = Icons.Rounded.VpnKey,
                        tint = AetherEmerald,
                        onClick = { onOpenOverlay(ActiveOverlay.VAULT) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("start_vault_card"),
                    )
                }
            }

            // Handoff cross-device continuation section
            if (handoffTabs.isNotEmpty() || signedIn) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Devices,
                                contentDescription = null,
                                tint = AetherCyan,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Продолжить (Handoff)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        if (handoffTabs.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Отправляйте открытые страницы между телефоном, планшетом и TV из меню браузера.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        } else {
                            handoffTabs.take(3).forEach { tab ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onNavigate(tab.url) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            Icons.Rounded.Public,
                                            contentDescription = null,
                                            tint = AetherCyan,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = tab.title.ifBlank { PrivacyShield.displayHost(tab.url) },
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onBackground,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${tab.deviceLabel} · ${PrivacyShield.displayHost(tab.url)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun StatMetric(
    value: String,
    label: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun QuickSiteTile(
    bookmark: BookmarkItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = Color(bookmark.spaceId.accentHex)
    val monogram = bookmark.title.take(1).uppercase()
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = monogram,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
            }
            Spacer(Modifier.height(7.dp))
            Text(
                text = bookmark.title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun UtilityTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}
