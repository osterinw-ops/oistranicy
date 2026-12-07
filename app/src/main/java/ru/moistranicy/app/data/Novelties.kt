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
            val year = Calendar.getInstance().get(Calendar.YEAR)
            val shelf = ShelfRepository.entries.value
            val ids = runCatching { FantLab.pubnewsWorkIds() }.getOrDefault(emptyList())
                .filter { shelf[it]?.status != ReadStatus.READ }
                .shuffled().take(12)
            val found = coroutineScope {
                ids.map { id -> async { runCatching { FantLab.work(id).book }.getOrNull() } }.awaitAll()
            }.filterNotNull().filter { !isHiddenType(it.workType) && !it.isCycle }
            // сначала книги этого года (со значком NEW), остальные — если таких мало
            val (fresh, rest) = found.partition { it.year?.trim()?.toIntOrNull() == year }
            books = (fresh + rest).take(5)
        } finally {
            loading = false
        }
    }
}
