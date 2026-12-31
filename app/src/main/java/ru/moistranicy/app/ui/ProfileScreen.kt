@file:OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package ru.moistranicy.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Checkbox
import ru.moistranicy.app.data.Importer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ru.moistranicy.app.BuildConfig
import androidx.compose.ui.graphics.Color
import ru.moistranicy.app.data.AppPrefs
import ru.moistranicy.app.data.FONT_SCALES
import ru.moistranicy.app.data.OPTIONAL_TYPES
import ru.moistranicy.app.data.ThemeMode
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import ru.moistranicy.app.data.ReadStatus
import ru.moistranicy.app.data.ShelfRepository
import java.util.Calendar
import java.util.Locale
import ru.moistranicy.app.R
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Alignment
import androidx.compose.material3.Icon
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign

@Composable
fun ProfileScreen(
    onBook: (String) -> Unit,
    onUser: (String) -> Unit = {},
    onPeople: () -> Unit = {},
    onShelf: (ReadStatus) -> Unit = {},
    onAuthor: (String) -> Unit = {},
    onGenre: (String) -> Unit = {},
    onOpds: () -> Unit = {},
) {
    val shelf by ShelfRepository.entries.collectAsState()
    val all = shelf.values
    // «Читаю» считаем так же, как на полке: вместе с книгами-файлами читалки
    val libraryState by ru.moistranicy.app.data.reader.Library.books.collectAsState()
    val readingCount = remember(shelf, libraryState) { ru.moistranicy.app.data.reader.Library.readingCount(shelf) }
    val year = Calendar.getInstance().get(Calendar.YEAR)
    val readThisYear = all.count { e ->
        e.status == ReadStatus.READ && e.finishedAt?.let { yearOf(it) == year } == true
    }
    val rated = all.mapNotNull { it.rating }
    val avg = if (rated.isEmpty()) null else rated.average()
    val topAuthors = all.filter { it.status == ReadStatus.READ }
        .flatMap { it.book.authors.map { a -> a.name } }
        .groupingBy { it }.eachCount()
        .entries.sortedByDescending { it.value }.take(5)
    val nightSeconds = ru.moistranicy.app.data.reader.ReadingStats.nightSeconds
    val achievements = remember(shelf, libraryState, nightSeconds) {
        ru.moistranicy.app.data.Achievements.evaluate(shelf, libraryState, nightSeconds)
    }
    var showInfo by remember { mutableStateOf(false) }

    Scaffold(contentWindowInsets = NoInsets, topBar = { AppTopBar("Мой профиль") }) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = barSpace()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AccountCard()
            SocialCard(onUser = onUser, onPeople = onPeople)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Версия приложения ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).padding(start = 4.dp),
                )
                IconButton(onClick = { showInfo = true }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Filled.Info,
                        contentDescription = "О программе",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Прочитано по месяцам — последние 12 месяцев, текущий справа
            val readEntries = all.filter { it.status == ReadStatus.READ }
            MonthlyStats(readEntries.mapNotNull { it.finishedAt }, undated = readEntries.count { it.finishedAt == null })

            // Счётчики по статусам одной строкой
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ru.moistranicy.app.data.VISIBLE_STATUSES.forEach { s ->
                    val value = (if (s == ReadStatus.READING) readingCount else all.count { it.status == s }).toString()
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { onShelf(s) },
                    ) {
                        StatTile(s.title, value)
                    }
                }
            }

            AchievementsCard(achievements, onGenre = onGenre)

            // любимые жанры — одной строкой через «|», сколько поместится
            val genres = favoriteGenres(all.filter { it.status == ReadStatus.READ })
            if (genres.isNotEmpty()) {
                Card {
                    Text("Любимые жанры", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    GenresLine(genres)
                }
            }

            // облако любимых авторов (бывшая вкладка «Авторы»)
            Text("Любимые авторы", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 4.dp))
            AuthorsCloudCard(onAuthor = onAuthor, modifier = Modifier.fillMaxWidth().height(380.dp))

            SettingsCard()
            Spacer(Modifier.height(16.dp))
        }
    }
    if (showInfo) {
        AlertDialog(
            onDismissRequest = { showInfo = false },
            title = { Text("О программе") },
            text = {
                Column {
                    Text("МоиСтраницы — трекер прочитанных книг и читалка.")
                    Spacer(Modifier.height(6.dp))
                    Text("Версия ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    Text("Данные хранятся в вашем Яндекс Диске: Приложения → МоиСтраницы.", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(6.dp))
                    Text("Данные о книгах: FantLab (fantlab.ru) и Яндекс Книги. Полка хранится только на этом телефоне.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { showInfo = false }) { Text("Закрыть") } },
        )
    }
}

@Composable
private fun SettingsCard() {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)).padding(12.dp),
    ) {
        Text("Настройки", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Размер шрифта", style = MaterialTheme.typography.titleSmall)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FONT_SCALES.forEachIndexed { i, (label, scale) ->
                        val selected = AppPrefs.fontScale == scale
                        Text(
                            "А",
                            fontSize = (15 + i * 4).sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { AppPrefs.saveFontScale(scale) }
                                .semantics { contentDescription = "Шрифт: $label" }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Column {
                Text("Тема", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    listOf(ThemeMode.SYSTEM, ThemeMode.DARK, ThemeMode.LIGHT).forEach { m ->
                        val selected = AppPrefs.theme == m
                        val tint = if (selected) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        Box(
                            Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { AppPrefs.saveTheme(m) }
                                .semantics { contentDescription = "Тема: " + m.title },
                            contentAlignment = Alignment.Center,
                        ) {
                            when (m) {
                                ThemeMode.SYSTEM -> Text("А", fontSize = 20.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, color = tint)
                                ThemeMode.DARK -> Icon(painterResource(R.drawable.ic_moon), null, tint = tint, modifier = Modifier.size(22.dp))
                                ThemeMode.LIGHT -> Icon(painterResource(R.drawable.ic_sun), null, tint = tint, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("Показывать в приложении", style = MaterialTheme.typography.titleSmall)
        // флажки в два столбика
        val half = (OPTIONAL_TYPES.size + 1) / 2
        Row(Modifier.fillMaxWidth()) {
            listOf(OPTIONAL_TYPES.take(half), OPTIONAL_TYPES.drop(half)).forEach { col ->
                Column(Modifier.weight(1f)) {
                    col.forEach { (type, label) ->
                        val shown = type !in AppPrefs.hiddenTypes
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { AppPrefs.setTypeHidden(type, shown) },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = shown,
                                onCheckedChange = { AppPrefs.setTypeHidden(type, shown) },
                                modifier = Modifier.size(36.dp),
                            )
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
        Text(
            "Антологии и сборники не показываются: в них те же книги, что и в библиографии.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        ImportButton()
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) { content() }
}

@Composable
private fun StatTile(label: String, value: String) {
    Card {
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun yearOf(millis: Long): Int =
    Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.YEAR)


private val MONTHS = listOf("янв", "фев", "мар", "апр", "май", "июн", "июл", "авг", "сен", "окт", "ноя", "дек")

/** Столбики «прочитано за месяц» за последние 12 месяцев; текущий месяц — справа и синий. */
@Composable
private fun MonthlyStats(finished: List<Long>, undated: Int = 0) {
    val now = Calendar.getInstance()
    val curKey = now.get(Calendar.YEAR) * 12 + now.get(Calendar.MONTH)
    val counts = IntArray(12)
    val cal = Calendar.getInstance()
    for (t in finished) {
        cal.timeInMillis = t
        val k = cal.get(Calendar.YEAR) * 12 + cal.get(Calendar.MONTH)
        val idx = 11 - (curKey - k)
        if (idx in 0..11) counts[idx]++
    }
    val max = counts.maxOrNull()?.coerceAtLeast(1) ?: 1
    val avg = counts.sum() / 12f
    val barBlue = Color(0xFF3F7FE0)
    val lineOrange = Color(0xFFE67E22)
    val gap = 4.dp
    Card {
        Text("Прочитано за год: ${counts.sum()}", style = MaterialTheme.typography.titleMedium)
        if (undated > 0) {
            Text(
                "Ещё ${undated} без даты прочтения — в столбики не входят",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            for (i in 0 until 12) {
                Box(Modifier.weight(1f).height(14.dp), contentAlignment = Alignment.BottomCenter) {
                    if (counts[i] > 0) {
                        Text(
                            counts[i].toString(),
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            color = barBlue,
                        )
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(86.dp)) {
            Row(
                Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.Bottom,
            ) {
                for (i in 0 until 12) {
                    Box(
                        Modifier.weight(1f).fillMaxHeight(),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height((86f * counts[i] / max).coerceAtLeast(3f).dp)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(if (counts[i] == 0) MaterialTheme.colorScheme.surfaceVariant else barBlue),
                        )
                    }
                }
            }
            Canvas(Modifier.matchParentSize()) {
                val y = size.height * (1f - (avg / max).coerceIn(0f, 1f))
                drawLine(
                    color = lineOrange,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            for (i in 0 until 12) {
                val monthIndex = ((curKey - (11 - i)) % 12 + 12) % 12
                val current = i == 11
                Text(
                    MONTHS[monthIndex],
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    color = if (current) barBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}


/** «Импорт прочитанных книг»: инструкция, выбор файла, ход и итог импорта. */
@Composable
private fun ImportButton() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var open by remember { mutableStateOf(false) }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) Importer.start(context, uri) }
    // список ненайденных книг — в файл, чтобы пользователь знал, что не импортировалось
    val saver = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri)?.use { it.write(Importer.notFoundText().toByteArray()) }
        }
    }
    androidx.compose.material3.OutlinedButton(
        onClick = { Importer.reset(); open = true },
        modifier = Modifier.fillMaxWidth(),
        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Text("Импорт прочитанных книг из файла", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    }
    if (!open) return
    androidx.compose.material3.AlertDialog(
        onDismissRequest = { open = false },
        title = { Text("Импорт прочитанных книг") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                val msg = Importer.message
                when {
                    Importer.running -> {
                        Text("Ищу книги на FantLab: ${Importer.done} из ${Importer.total}…")
                        Spacer(Modifier.height(8.dp))
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { if (Importer.total == 0) 0f else Importer.done.toFloat() / Importer.total },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Отмечено: ${Importer.added}. Можно закрыть окно — импорт продолжится.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    msg != null -> {
                        Text(msg)
                        val miss = Importer.notFound
                        if (miss.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text("Не нашлись:", style = MaterialTheme.typography.titleSmall)
                            androidx.compose.material3.OutlinedButton(onClick = { saver.launch("не_найдены.txt") }) {
                                Text("Скачать список ненайденных (${miss.size})")
                            }
                            Spacer(Modifier.height(4.dp))
                            miss.take(30).forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            if (miss.size > 30) Text("…и ещё ${miss.size - 30} — полный список в файле", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    else -> {
                        Text("Подойдёт текстовый файл (.txt, .csv) или таблица Excel (.xlsx).")
                        Spacer(Modifier.height(8.dp))
                        Text("Текстовый файл — одна книга в строке:", fontWeight = FontWeight.SemiBold)
                        Text("Сергей Лукьяненко Ночной дозор", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(6.dp))
                        Text("Таблица — два столбца: автор и название:", fontWeight = FontWeight.SemiBold)
                        Text("Сергей Лукьяненко | Ночной дозор", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "В .txt и .csv столбцы можно разделять табуляцией или точкой с запятой. " +
                                "Книги ищутся на FantLab и отмечаются прочитанными без даты и оценки.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (!Importer.running) {
                androidx.compose.material3.TextButton(onClick = {
                    picker.launch(
                        arrayOf(
                            "text/*",
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            "application/vnd.ms-excel",
                            "application/octet-stream",
                        ),
                    )
                }) { Text(if (Importer.message == null) "Загрузить файл" else "Загрузить ещё файл") }
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = { open = false }) { Text("Закрыть") }
        },
    )
}


/** Жанры через « | » — ровно столько, сколько помещается в одну строку. */
@Composable
private fun GenresLine(genres: List<String>) {
    val style = MaterialTheme.typography.bodyLarge.copy(color = Coral)
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        val maxPx = constraints.maxWidth
        val line = remember(genres, maxPx, style) {
            var acc = ""
            for (g in genres) {
                val next = if (acc.isEmpty()) g else "$acc | $g"
                if (measurer.measure(next, style).size.width > maxPx) break
                acc = next
            }
            acc.ifEmpty { genres.first() }
        }
        Text(line, style = style, maxLines = 1)
    }
}
