package com.example.ppoop8.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class GameTheme(
    val id: String,
    val name: String,
    val emoji: String,
    val description: String,
    val icon: ImageVector
)

val availableThemes = listOf(
    GameTheme(
        id = "roblox",
        name = "Роблокс",
        emoji = "🎮",
        description = "Факты о играх и петах в Roblox",
        icon = Icons.Default.VideogameAsset
    ),
    GameTheme(
        id = "games",
        name = "Игры",
        emoji = "🕹️",
        description = "Факты о видеоиграх",
        icon = Icons.Default.SportsEsports
    ),
    GameTheme(
        id = "animals",
        name = "Животные",
        emoji = "🐾",
        description = "Интересные факты о животных",
        icon = Icons.Default.Pets
    ),
    GameTheme(
        id = "geography",
        name = "География",
        emoji = "🌍",
        description = "Факты о странах и городах",
        icon = Icons.Default.Public
    ),
    GameTheme(
        id = "movies",
        name = "Фильмы",
        emoji = "🎬",
        description = "Факты о кино и сериалах",
        icon = Icons.Default.Movie
    ),
    GameTheme(
        id = "sports",
        name = "Спорт",
        emoji = "⚽",
        description = "Факты о спорте и атлетах",
        icon = Icons.Default.SportsSoccer
    ),
    GameTheme(
        id = "science",
        name = "Наука",
        emoji = "🔬",
        description = "Научные факты и открытия",
        icon = Icons.Default.Science
    ),
    GameTheme(
        id = "random",
        name = "Случайная тема",
        emoji = "🎲",
        description = "Факты на любую тему",
        icon = Icons.Default.Shuffle
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeSelectionScreen(
    onThemeSelected: (GameTheme) -> Unit,
    onBackClick: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Выбери тему") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            items(availableThemes) { theme ->
                ThemeCard(
                    theme = theme,
                    onClick = { onThemeSelected(theme) }
                )
            }
        }
    }
}

@Composable
fun ThemeCard(
    theme: GameTheme,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Emoji Icon
            Text(
                text = theme.emoji,
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.padding(end = 16.dp)
            )

            // Text Content
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = theme.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = theme.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Arrow Icon
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
