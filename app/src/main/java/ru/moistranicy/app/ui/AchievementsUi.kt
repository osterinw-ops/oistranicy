@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package ru.moistranicy.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import ru.moistranicy.app.data.Achievement

private fun badgeColors(a: Achievement): Pair<Color, Color> = when {
    a.genreKey == "fantasy" -> Color(0xFF6A5AE0) to Color(0xFF28C7FA)
    a.genreKey == "romance" -> Color(0xFFFF6FA5) to Color(0xFFFFB86B)
    a.genreKey == "detective" -> Color(0xFF3A6EA5) to Color(0xFF6ED6C4)
    a.genreKey == "tragedy" -> Color(0xFF5B4B8A) to Color(0xFFB06AB3)
    a.genreKey == "comedy" -> Color(0xFFFF9F43) to Color(0xFFFFE066)
    a.genreKey == "thriller" -> Color(0xFF3B2F63) to Color(0xFF8E6CEF)
    a.genreKey == "adventure" -> Color(0xFF2FA36B) to Color(0xFF9BE15D)
    a.genreKey == "horror" -> Color(0xFF2C2C3A) to Color(0xFF8E2A2A)
    a.genreKey == "historical" -> Color(0xFF9A6B3F) to Color(0xFFE0C097)
    a.genreKey == "military" -> Color(0xFF4E5D3A) to Color(0xFFA3B18A)
    a.genreKey == "realism" -> Color(0xFF4D6A8A) to Color(0xFF9FB8D1)
    a.genreKey == "postmodern" -> Color(0xFF7B4397) to Color(0xFFDC2430)
    a.genreKey == "utopia" -> Color(0xFF1D976C) to Color(0xFF93F9B9)
    a.genreKey == "cyberpunk" -> Color(0xFF0F2027) to Color(0xFF2C5364)
    a.genreKey == "fairy" -> Color(0xFFB06AB3) to Color(0xFF4568DC)
    a.genreKey == "comics" -> Color(0xFFFF512F) to Color(0xFFDD2476)
    a.genreKey == "myths" -> Color(0xFFAA4B6B) to Color(0xFF6B6B83)
    a.id == "read_50" -> Color(0xFF4A78E0) to Color(0xFF7ED6DF)
    a.id == "read_100" -> Color(0xFF7B42BC) to Color(0xFFFF5FA2)
    a.id == "read_500" -> Color(0xFFD4AF37) to Color(0xFFFFE066)
    a.id == "oldschool" -> Color(0xFF8E6E53) to Color(0xFFD7B899)
    a.id == "night" -> Color(0xFF0F1B4C) to Color(0xFF6A5ACD)
    a.id == "fast_big" -> Color(0xFFFF8008) to Color(0xFFFFC837)
    a.id == "hungry_games" -> Color(0xFFB24592) to Color(0xFFF15F79)
    a.id == "proust" -> Color(0xFF355C7D) to Color(0xFFC06C84)
    a.id == "giant" -> Color(0xFF3C8DAD) to Color(0xFFA8E6CF)
    else -> Color(0xFF7B6CF6) to Color(0xFFB79CFF)
}

@Composable
fun AchievementBadge(
    achievement: Achievement,
    earned: Boolean,
    size: Dp = 56.dp,
    onClick: (() -> Unit)? = null,
) {
    val (c1, c2) = badgeColors(achievement)
    val bg = if (earned) Brush.linearGradient(listOf(c1, c2))
    else Brush.linearGradient(listOf(Color(0xFFD7D7E2), Color(0xFFF1F1F6)))
    Box(
        Modifier.size(size).clip(CircleShape).background(bg)
            .border(if (earned) 2.dp else 1.dp, if (earned) c2.copy(alpha = 0.8f) else Color(0xFFC4C4D0), CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        val url = achievement.imageUrl
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = achievement.title,
                contentScale = ContentScale.Crop,
                colorFilter = if (earned) null else ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }),
                modifier = Modifier.fillMaxSize().clip(CircleShape),
            )
            if (!earned) {
                Box(Modifier.matchParentSize().clip(CircleShape).background(Color.White.copy(alpha = 0.22f)))
            }
        } else {
            Icon(
                painterResource(achievement.iconRes),
                contentDescription = achievement.title,
                tint = if (earned) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(size * 0.5f),
            )
        }
    }
}

@Composable
fun AchievementInfoDialog(a: Achievement, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(a.title) },
        text = {
            Column {
                Text(a.description)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (a.earned) "Получено" else "Прогресс: ${a.progress} / ${a.target}",
                    color = if (a.earned) Violet else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } },
    )
}

@Composable
fun AchievementsCard(achievements: List<Achievement>) {
    var expanded by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Achievement?>(null) }
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Ачивки", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(
                "${achievements.count { it.earned }} / ${achievements.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(10.dp))
        val shown = if (expanded) achievements else achievements.take(5)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            shown.forEach { a ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(78.dp)) {
                    AchievementBadge(a, a.earned, 56.dp) { selected = a }
                    Text(
                        a.title,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        color = if (a.earned) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    )
                }
            }
        }
        if (achievements.size > 5) {
            Spacer(Modifier.height(8.dp))
            Text(
                if (expanded) "Свернуть" else "Показать все (${achievements.size})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(vertical = 4.dp),
            )
        }
    }
    selected?.let { a -> AchievementInfoDialog(a) { selected = null } }
}
