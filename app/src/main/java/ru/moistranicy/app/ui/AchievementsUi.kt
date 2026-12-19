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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.moistranicy.app.data.Achievement

@Composable
fun AchievementBadge(
    achievement: Achievement,
    earned: Boolean,
    size: Dp = 56.dp,
    onClick: (() -> Unit)? = null,
) {
    val tint = if (earned) Violet else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    Box(
        Modifier.size(size).clip(CircleShape)
            .background(if (earned) Violet.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .then(if (earned) Modifier.border(2.dp, Violet, CircleShape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(achievement.iconRes),
            contentDescription = achievement.title,
            tint = tint,
            modifier = Modifier.size(size * 0.52f),
        )
    }
}

@Composable
fun AchievementsCard(achievements: List<Achievement>) {
    var expanded by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Achievement?>(null) }
    Card {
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
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            shown.forEach { a ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(72.dp)) {
                    AchievementBadge(a, a.earned, 56.dp) { selected = a }
                    Text(
                        a.title,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        color = if (a.earned) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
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
    selected?.let { a ->
        AlertDialog(
            onDismissRequest = { selected = null },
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
            confirmButton = { TextButton(onClick = { selected = null }) { Text("Закрыть") } },
        )
    }
}
