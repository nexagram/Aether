package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BrowserTab
import com.example.data.model.SpaceId
import com.example.engine.PrivacyShield
import com.example.ui.components.AetherBadgeChip
import com.example.ui.components.AetherGradientButton
import com.example.ui.components.SpacePillStrip
import com.example.ui.theme.AetherAmber
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherEmerald
import com.example.ui.theme.AetherIndigo

@Composable
fun TabSwitcherScreen(
    tabs: List<BrowserTab>,
    activeTabId: String,
    activeSpace: SpaceId,
    onSelectSpace: (SpaceId) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onNewTab: (privateTab: Boolean) -> Unit,
    onHibernateBackground: () -> Unit,
    onSplitWith: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)
    val visibleTabs = tabs.filter { it.spaceId == activeSpace }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "Вкладки · ${activeSpace.label}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Всего открыто: ${tabs.size} · в пространстве: ${visibleTabs.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AetherBadgeChip(
                        label = "Сон",
                        icon = Icons.Rounded.Memory,
                        tint = AetherIndigo,
                        onClick = onHibernateBackground,
                        modifier = Modifier.testTag("hibernate_tabs_button"),
                    )
                    IconButton(onClick = onClose, modifier = Modifier.testTag("close_tab_switcher")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                    }
                }
            }

            SpacePillStrip(
                activeSpace = activeSpace,
                onSelectSpace = onSelectSpace,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(14.dp))

            // Tab cards grid
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 164.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(visibleTabs, key = { it.id }) { tab ->
                    val isActive = tab.id == activeTabId
                    val accent = Color(tab.spaceId.accentHex)
                    Surface(
                        modifier = Modifier
                            .height(172.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onSelectTab(tab.id) }
                            .testTag("tab_card_${tab.id}"),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            width = if (isActive) 2.dp else 1.dp,
                            color = if (isActive) accent else MaterialTheme.colorScheme.outlineVariant,
                        ),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = if (tab.hibernated) Icons.Rounded.Bedtime else Icons.Rounded.Public,
                                        contentDescription = null,
                                        tint = if (tab.hibernated) AetherAmber else accent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = tab.title.ifBlank { "Новая вкладка" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(onClick = { onCloseTab(tab.id) }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Закрыть вкладку",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.copy(alpha = 0.08f))
                                    .padding(10.dp),
                            ) {
                                Column {
                                    Text(
                                        text = PrivacyShield.displayHost(tab.url),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    if (tab.hibernated) {
                                        Text(
                                            text = "Выгружена (Memory Saver)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AetherAmber,
                                        )
                                    } else if (tab.blockedCount > 0) {
                                        Text(
                                            text = "Щит: -${tab.blockedCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AetherEmerald,
                                        )
                                    } else if (tab.privateTab) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = accent, modifier = Modifier.size(12.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Приватная", style = MaterialTheme.typography.labelSmall, color = accent)
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(onClick = { onTogglePin(tab.id) }) {
                                    Icon(
                                        Icons.Rounded.PushPin,
                                        contentDescription = "Закрепить",
                                        tint = if (tab.pinned) AetherCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                if (!isActive) {
                                    IconButton(onClick = { onSplitWith(tab.id) }) {
                                        Icon(
                                            Icons.Rounded.VerticalSplit,
                                            contentDescription = "Открыть в Split View",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom creation bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AetherGradientButton(
                    text = "Новая вкладка",
                    icon = Icons.Rounded.Add,
                    onClick = { onNewTab(activeSpace == SpaceId.PRIVATE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("new_tab_button"),
                )
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onNewTab(true) }
                        .testTag("new_private_tab_button"),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, Color(0xFFC084FC).copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFC084FC)),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Инкогнито",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFC084FC),
                        )
                    }
                }
            }
        }
    }
}
