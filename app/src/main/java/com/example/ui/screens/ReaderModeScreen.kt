package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ReaderTheme
import com.example.ui.components.AetherBadgeChip
import com.example.ui.theme.AetherCyan

@Composable
fun ReaderModeScreen(
    title: String,
    body: String,
    theme: ReaderTheme,
    fontSizeSp: Float,
    onChangeTheme: (ReaderTheme) -> Unit,
    onChangeFontSize: (Float) -> Unit,
    onSummarize: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)
    val bg = when (theme) {
        ReaderTheme.OBSIDIAN -> Color(0xFF0A0F1A)
        ReaderTheme.SEPIA -> Color(0xFFF4ECD8)
        ReaderTheme.PAPER -> Color(0xFFFAFAFC)
    }
    val fg = when (theme) {
        ReaderTheme.OBSIDIAN -> Color(0xFFE7ECF8)
        ReaderTheme.SEPIA -> Color(0xFF3E301F)
        ReaderTheme.PAPER -> Color(0xFF1A202C)
    }

    Surface(modifier = modifier.fillMaxSize(), color = bg) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AetherBadgeChip(label = "Тёмная", tint = if (theme == ReaderTheme.OBSIDIAN) AetherCyan else fg.copy(alpha = 0.6f), onClick = { onChangeTheme(ReaderTheme.OBSIDIAN) })
                AetherBadgeChip(label = "Сепия", tint = if (theme == ReaderTheme.SEPIA) Color(0xFFB45309) else fg.copy(alpha = 0.6f), onClick = { onChangeTheme(ReaderTheme.SEPIA) })
                AetherBadgeChip(label = "Бумага", tint = if (theme == ReaderTheme.PAPER) Color(0xFF0891B2) else fg.copy(alpha = 0.6f), onClick = { onChangeTheme(ReaderTheme.PAPER) })
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { onChangeFontSize(-1.5f) }) {
                    Icon(Icons.Rounded.TextDecrease, contentDescription = "Уменьшить шрифт", tint = fg)
                }
                IconButton(onClick = { onChangeFontSize(1.5f) }) {
                    Icon(Icons.Rounded.TextIncrease, contentDescription = "Увеличить шрифт", tint = fg)
                }
                IconButton(onClick = onSummarize) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "AI Сводка", tint = AetherCyan)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = fg)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = fg,
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = body,
                    color = fg.copy(alpha = 0.92f),
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.6f).sp,
                )
                Spacer(Modifier.height(40.dp))
            }
        }
    }
}
