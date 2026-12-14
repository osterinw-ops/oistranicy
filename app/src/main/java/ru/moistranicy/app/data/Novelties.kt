package ru.moistranicy.app.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.util.Calendar

/**
 * Новинки для «Моего поиска»: 5 любых новых книг из раздела новинок издательств FantLab,
 * без привязки к полке. Набор случайный и меняется при каждом запуске приложения.
 */
object Novelties {
    var books by mutableStateOf<List<Book>?>(null)
        private set
    private var loading = false

    suspend fun load() {
        if (books != null || loading) return
        loading = true
        try {
            val now = Calendar.getInstance()
            val year = now.get(Calendar.YEAR)
            // в январе ещё показываем прошлогодние новинки
            val allowedYears = if (now.get(Calendar.MONTH) == Calendar.JANUARY) setOf(year, year - 1) else setOf(year)
            val shelf = ShelfRepository.entries.value
            val ids = runCatching { FantLab.pubnewsWorkIds() }.getOrDefault(emptyList())
                .filter { shelf[it]?.status != ReadStatus.READ }
                .shuffled().take(12)
            val found = coroutineScope {
                ids.map { id -> async { runCatching { FantLab.work(id).book }.getOrNull() } }.awaitAll()
            }.filterNotNull().filter { !isHiddenType(it.workType) && !it.isCycle }
            books = found
                .filter { it.year?.trim()?.toIntOrNull() in allowedYears }
                .shuffled()
                .take(5)
        } finally {
            loading = false
        }
    }
}
