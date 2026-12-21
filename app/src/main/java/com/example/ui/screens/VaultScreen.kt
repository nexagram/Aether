package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LocalVaultEntry
import com.example.engine.CryptoVault
import com.example.ui.components.AetherBadgeChip
import com.example.ui.components.AetherGradientButton
import com.example.ui.theme.AetherAmber
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherEmerald
import com.example.ui.theme.AetherIndigo
import com.example.ui.theme.AetherRose

@Composable
fun VaultScreen(
    entries: List<LocalVaultEntry>,
    signedIn: Boolean,
    userEmail: String?,
    onAddEntry: (title: String, domain: String, username: String, password: String) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onSignInClick: () -> Unit,
    onToast: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var generatedPassword by remember { mutableStateOf(CryptoVault.generatePassword(20)) }
    val revealedMap = remember { mutableStateMapOf<String, Boolean>() }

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
                        text = "E2EE Сейф паролей",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = if (signedIn) "Синхронизация: ${userEmail ?: "Google"}" else "Локальное шифрование AES-256-GCM",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (signedIn) AetherEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.testTag("close_vault_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Hero crystal vault banner
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .clip(RoundedCornerShape(22.dp)),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_aether_vault_1797875115368),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(0xFF070B14).copy(alpha = 0.88f),
                                            Color(0xFF070B14).copy(alpha = 0.25f),
                                        ),
                                    ),
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "${entries.size} записей",
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color.White,
                            )
                            Text(
                                text = "Ключи хранятся в Android Keystore.\nПароли не отправляются в открытом виде.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1),
                            )
                            if (!signedIn) {
                                AetherBadgeChip(
                                    label = "Войти для E2EE Sync",
                                    tint = AetherCyan,
                                    onClick = onSignInClick,
                                    modifier = Modifier.testTag("vault_signin_chip"),
                                )
                            }
                        }
                    }
                }

                // Built-in password generator card
                item {
                    val strength = CryptoVault.evaluateStrength(generatedPassword)
                    val strengthColor = when {
                        strength >= 75 -> AetherEmerald
                        strength >= 45 -> AetherAmber
                        else -> AetherRose
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Генератор паролей", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Стойкость: $strength%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = strengthColor,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = generatedPassword,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AetherCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { generatedPassword = CryptoVault.generatePassword(20) },
                                    modifier = Modifier.testTag("regen_password_btn"),
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Сгенерировать заново")
                                }
                                IconButton(
                                    onClick = {
                                        copyToClipboard(context, "Aether Password", generatedPassword)
                                        onToast("Пароль скопирован")
                                    },
                                    modifier = Modifier.testTag("copy_gen_password_btn"),
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Скопировать")
                                }
                            }
                            LinearProgressIndicator(
                                progress = { strength / 100f },
                                color = strengthColor,
                                trackColor = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                        }
                    }
                }

                // Passkeys / WebAuthn note
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AetherIndigo.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, AetherIndigo.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = AetherIndigo, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Passkeys / WebAuthn поддерживаются через системный Android Credential Manager для совместимых сайтов.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Saved entries
                if (entries.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "Сейф пока пуст",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Добавьте первый логин и пароль — он будет зашифрован ключом AES-256-GCM.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(entries, key = { it.id }) { entry ->
                        val isRevealed = revealedMap[entry.id] == true
                        val decrypted = remember(entry.id, isRevealed) {
                            if (isRevealed) CryptoVault.decrypt(entry.ciphertext, entry.iv) else ""
                        }
                        val weak = entry.strengthScore < 45
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, if (weak) AetherAmber.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = entry.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (entry.syncedToCloud) {
                                                Spacer(Modifier.width(6.dp))
                                                Icon(Icons.Rounded.CloudDone, contentDescription = "Синхронизировано", tint = AetherEmerald, modifier = Modifier.size(15.dp))
                                            }
                                            if (weak) {
                                                Spacer(Modifier.width(6.dp))
                                                Icon(Icons.Rounded.Warning, contentDescription = "Слабый пароль", tint = AetherAmber, modifier = Modifier.size(15.dp))
                                            }
                                        }
                                        Text(
                                            text = "${entry.domain} · ${entry.username}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(onClick = { revealedMap[entry.id] = !isRevealed }) {
                                        Icon(
                                            if (isRevealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = "Показать пароль",
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val pw = CryptoVault.decrypt(entry.ciphertext, entry.iv)
                                            copyToClipboard(context, entry.title, pw)
                                            onToast("Пароль скопирован")
                                        },
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Скопировать")
                                    }
                                    IconButton(onClick = { onDeleteEntry(entry.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Удалить", tint = AetherRose)
                                    }
                                }
                                if (isRevealed) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = decrypted,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AetherCyan,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                AetherGradientButton(
                    text = "Добавить запись",
                    icon = Icons.Rounded.Add,
                    onClick = { showAddDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_vault_entry_button"),
                )
            }
        }
    }

    if (showAddDialog) {
        AddVaultEntryDialog(
            initialPassword = generatedPassword,
            onDismiss = { showAddDialog = false },
            onSave = { title, domain, user, pass ->
                onAddEntry(title, domain, user, pass)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun AddVaultEntryDialog(
    initialPassword: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var domain by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf(initialPassword) }
    val leaked = CryptoVault.isCommonLeak(password)
    val strength = CryptoVault.evaluateStrength(password)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новая запись в сейфе") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Название (например, GitHub)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = domain,
                    onValueChange = { domain = it },
                    label = { Text("Домен (github.com)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Логин / Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Пароль (стойкость $strength%)") },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { password = CryptoVault.generatePassword(20) }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Сгенерировать")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (leaked) {
                    Text(
                        text = "Внимание: слабый или распространённый пароль из баз утечек.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AetherRose,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, domain, username, password) },
                enabled = password.isNotBlank() && (title.isNotBlank() || domain.isNotBlank()),
            ) {
                Text("Зашифровать")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
}
