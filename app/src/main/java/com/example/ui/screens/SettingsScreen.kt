package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BrowserSettings
import com.example.data.model.DohProvider
import com.example.data.model.SearchEngine
import com.example.ui.components.AetherBadgeChip
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherEmerald
import com.example.ui.theme.AetherIndigo
import com.example.ui.theme.AetherRose

@Composable
fun SettingsScreen(
    settings: BrowserSettings,
    signedIn: Boolean,
    userEmail: String?,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onSyncNow: () -> Unit,
    onClearData: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Настройки Aether", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onClose, modifier = Modifier.testTag("close_settings_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Account & Cross-Device Cloud Sync
                item {
                    SectionCard(title = "Аккаунт и E2EE-синхронизация", icon = Icons.Rounded.AccountCircle, tint = AetherCyan) {
                        if (signedIn) {
                            Text(
                                text = "Вход выполнен: ${userEmail ?: "Google Account"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AetherEmerald,
                            )
                            Text(
                                text = "Вкладки Handoff, настройки, закладки, скрипты и зашифрованный сейф синхронизируются через Firestore.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(onClick = onSyncNow, modifier = Modifier.testTag("settings_sync_now_btn")) {
                                    Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Синхронизировать")
                                }
                                OutlinedButton(onClick = onSignOutClick, modifier = Modifier.testTag("settings_signout_btn")) {
                                    Text("Выйти")
                                }
                            }
                        } else {
                            Text(
                                text = "Войдите через Google, чтобы включить Handoff, облачный сейф паролей и синхронизацию настроек между устройствами.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(onClick = onSignInClick, modifier = Modifier.testTag("settings_signin_google_btn")) {
                                Text("Войти через Google")
                            }
                        }
                    }
                }

                // Interface & UX
                item {
                    SectionCard(title = "Интерфейс и адаптивность", icon = Icons.Rounded.Palette, tint = AetherIndigo) {
                        ToggleRow("Тёмная тема (Obsidian)", "Высокий контраст для AMOLED и OLED", settings.darkTheme) {
                            onUpdateSettings { s -> s.copy(darkTheme = it) }
                        }
                        ToggleRow("Режим одной руки", "Адресная строка внизу экрана", settings.oneHandedMode) {
                            onUpdateSettings { s -> s.copy(oneHandedMode = it) }
                        }
                        ToggleRow("Вертикальные вкладки", "Боковая панель в стиле Arc на планшетах", settings.verticalTabs) {
                            onUpdateSettings { s -> s.copy(verticalTabs = it) }
                        }
                        ToggleRow("TV-режим (Android TV / Google TV)", "Крупный интерфейс под пульт ДУ", settings.tvMode) {
                            onUpdateSettings { s -> s.copy(tvMode = it) }
                        }
                    }
                }

                // Privacy & Security
                item {
                    SectionCard(title = "Приватность и безопасность", icon = Icons.Rounded.Security, tint = AetherEmerald) {
                        ToggleRow("Блокировка рекламы и трекеров", "Фильтрация рекламных и аналитических доменов", settings.adBlockEnabled) {
                            onUpdateSettings { s -> s.copy(adBlockEnabled = it) }
                        }
                        ToggleRow("HTTPS-Only Mode", "Автоматический переход с HTTP на HTTPS", settings.httpsOnly) {
                            onUpdateSettings { s -> s.copy(httpsOnly = it) }
                        }
                        ToggleRow("Защита от fingerprinting", "Do Not Track, GPC и маскирование метрик", settings.fingerprintShield) {
                            onUpdateSettings { s -> s.copy(fingerprintShield = it) }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("DNS-over-HTTPS (профиль)", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            DohProvider.entries.forEach { doh ->
                                AetherBadgeChip(
                                    label = doh.name.lowercase().replaceFirstChar { it.uppercase() },
                                    tint = if (settings.dohProvider == doh) AetherEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                    onClick = { onUpdateSettings { s -> s.copy(dohProvider = doh) } },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Поисковая система", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SearchEngine.entries.forEach { eng ->
                                AetherBadgeChip(
                                    label = eng.name.take(6).lowercase().replaceFirstChar { it.uppercase() },
                                    tint = if (settings.searchEngine == eng) AetherCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                    onClick = { onUpdateSettings { s -> s.copy(searchEngine = eng) } },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                // Performance & TV
                item {
                    SectionCard(title = "Производительность и TV", icon = Icons.Rounded.Memory, tint = AetherCyan) {
                        ToggleRow("Memory Saver", "Выгружать фоновые вкладки из памяти", settings.memorySaver) {
                            onUpdateSettings { s -> s.copy(memorySaver = it) }
                        }
                        ToggleRow("Энергоэффективный режим", "Приостановка таймеров и автозапуска медиа", settings.energySaver) {
                            onUpdateSettings { s -> s.copy(energySaver = it) }
                        }
                        ToggleRow("Clean Stream (видеосайты)", "Убирает рекламные оверлеи и автопропуск", settings.cleanStreamEnabled) {
                            onUpdateSettings { s -> s.copy(cleanStreamEnabled = it) }
                        }
                        OutlinedButton(onClick = onClearData, modifier = Modifier.testTag("clear_data_button")) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = AetherRose, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Очистить историю и счётчики", color = AetherRose)
                        }
                    }
                }

                // Architecture & Open-Source Roadmap
                item {
                    SectionCard(title = "Aether Open-Source · Roadmap", icon = Icons.Rounded.Info, tint = AetherIndigo) {
                        Text(
                            text = "Лицензия: BSD-3-Clause / Apache 2.0",
                            style = MaterialTheme.typography.labelMedium,
                            color = AetherCyan,
                        )
                        Text(
                            text = "Эта сборка: Android (телефоны/планшеты) + встроенный Android TV Leanback режим (WebView + Jetpack Compose + Firebase AI Logic & Firestore).\n\nRoadmap кроссплатформенного проекта:\n• P0 (готово в APK): Spaces, Split View, Command Palette, Shield, Userscripts, E2EE Vault, AI-ассистент, Handoff, TV & Kiosk Mode.\n• P1 (Android TV отдельная сборка): Leanback Channels & Home Recommendations.\n• P2 (Desktop): Windows / macOS / Linux клиент на Chromium/Rust с MV3 расширениями и CMake/GN сборкой.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: ImageVector,
    tint: Color,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
