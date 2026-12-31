@file:OptIn(ExperimentalMaterial3Api::class)

package ru.moistranicy.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import ru.moistranicy.app.data.AuthorHit
import ru.moistranicy.app.data.Book
import ru.moistranicy.app.data.FantLab
import ru.moistranicy.app.data.Page
import ru.moistranicy.app.data.Typos
import ru.moistranicy.app.data.YandexBooks
import ru.moistranicy.app.data.isHiddenType

/** Постраничная загрузка результатов. */
class PagedState<T>(private val loader: suspend (query: String, page: Int) -> Page<T>) {
    var items by mutableStateOf<List<T>>(emptyList())
    var hasMore by mutableStateOf(false)
    var loading by mutableStateOf(false)
    var loadingMore by mutableStateOf(false)
    var error by mutableStateOf<Throwable?>(null)
    var loadedQuery by mutableStateOf<String?>(null)
    private var page = 1
    private var job: Job? = null

    fun search(scope: CoroutineScope, query: String) {
        job?.cancel()
        job = scope.launch {
            loading = true; error = null; items = emptyList(); hasMore = false; page = 1
            try {
                val p = loader(query, 1)
                items = p.items; hasMore = p.hasMore; loadedQuery = query
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e; loadedQuery = query
            } finally {
                loading = false
            }
        }
    }

    fun more(scope: CoroutineScope) {
        val q = loadedQuery ?: return
        if (loadingMore || !hasMore) return
        scope.launch {
            loadingMore = true
            try {
                val p = loader(q, page + 1)
                page += 1
                items = items + p.items
                hasMore = p.hasMore && p.items.isNotEmpty()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                hasMore = false
            } finally {
                loadingMore = false
            }
        }
    }
}

/** Состояние поиска живёт, пока открыто приложение. */
private object SearchHolder {
    var query by mutableStateOf("")
    /** Показаны все найденные авторы (иначе — первые несколько). */
    var allAuthors by mutableStateOf(false)
    var works = PagedState<Book> { q, p -> FantLab.searchWorks(q, p) }
    var authors = PagedState<AuthorHit> { q, p -> FantLab.searchAuthors(q, p) }
    /** Запасной поиск по Яндекс Книгам, если на FantLab ничего нет. */
    var yandex = PagedState<Book> { q, p -> YandexBooks.search(q, p) }
    /** Меняется при сбросе — поле ввода получает фокус. */
    var resetNonce by mutableIntStateOf(0)
    /** Пользователь набирает текст (показываем подсказки авторов). */
    var typing by mutableStateOf(false)
    /** «Возможно, вы имели в виду …» для запроса didYouMeanFor. */
    var didYouMean by mutableStateOf<String?>(null)
    var didYouMeanFor by mutableStateOf<String?>(null)
}

/** Полный сброс поиска (повторное нажатие на вкладку «Поиск»). */
fun resetSearch() {
    SearchHolder.query = ""
    SearchHolder.allAuthors = false
    SearchHolder.works = PagedState { q, p -> FantLab.searchWorks(q, p) }
    SearchHolder.authors = PagedState { q, p -> FantLab.searchAuthors(q, p) }
    SearchHolder.yandex = PagedState { q, p -> YandexBooks.search(q, p) }
    SearchHolder.typing = false
    SearchHolder.didYouMean = null
    SearchHolder.didYouMeanFor = null
    SearchHolder.resetNonce++
}

@Composable
fun SearchScreen(onBook: (String) -> Unit, onAuthor: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val nonce = SearchHolder.resetNonce
    LaunchedEffect(nonce) {
        if (nonce > 0) runCatching { focusRequester.requestFocus() }
    }

    fun run() {
        val q = SearchHolder.query.trim()
        if (q.length < 2) return
        focus.clearFocus()
        SearchHolder.typing = false
        SearchHolder.allAuthors = false
        SearchHolder.didYouMean = null
        SearchHolder.didYouMeanFor = null
        SearchHolder.yandex = PagedState { query2, page -> YandexBooks.search(query2, page) }
        SearchHolder.authors.search(scope, q)
        SearchHolder.works.search(scope, q)
    }

    Scaffold(contentWindowInsets = NoInsets, topBar = { AppTopBar("Мой поиск") }) { pad ->
        Column(Modifier.padding(pad)) {
            OutlinedTextField(
                value = SearchHolder.query,
                onValueChange = { SearchHolder.query = it; SearchHolder.typing = true },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).focusRequester(focusRequester),
                placeholder = { Text("Название книги или автор") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = {
                    if (SearchHolder.query.isNotEmpty()) {
                        IconButton(onClick = { SearchHolder.query = "" }) { Icon(Icons.Filled.Clear, "Очистить") }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { run() }),
            )
            // подсказки авторов при наборе (в т. ч. с исправлением раскладки и опечаток)
            val q = SearchHolder.query.trim()
            val hints = remember(q) {
                if (q.length < 3) emptyList() else {
                    val layout = Typos.fixLayout(q)
                    val base = Typos.suggestKnown(layout ?: q, 5).map { it.first }
                    (listOfNotNull(layout) + base).distinct().filter { !it.equals(q, true) }.take(5)
                }
            }
            if (SearchHolder.typing && hints.isNotEmpty()) {
                Column(Modifier.padding(bottom = 4.dp)) {
                    hints.forEach { h ->
                        Text(
                            h,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { SearchHolder.query = h; run() }
                                .padding(horizontal = 20.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            val works = SearchHolder.works
            val authors = SearchHolder.authors
            val doneEmpty = !works.loading && !authors.loading && works.loadedQuery != null &&
                works.items.none { !isHiddenType(it.workType) } && authors.items.isEmpty()
            LaunchedEffect(doneEmpty, works.loadedQuery) {
                val lq = works.loadedQuery
                if (doneEmpty && lq != null && SearchHolder.didYouMeanFor != lq) {
                    SearchHolder.didYouMeanFor = lq
                    SearchHolder.didYouMean = null
                    SearchHolder.didYouMean = Typos.didYouMean(lq)
                }
            }
            val dym = SearchHolder.didYouMean
            if (doneEmpty && dym != null && SearchHolder.didYouMeanFor == works.loadedQuery) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Text("Возможно, вы имели в виду: ", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        dym,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { SearchHolder.query = dym; run() },
                    )
                }
            }

            AllResults(::run, onBook, onAuthor)
        }
    }
}

/** Одна страница результатов: сначала авторы (первые несколько, «Показать всех»), затем книги. */
@Composable
private fun AllResults(retry: () -> Unit, onBook: (String) -> Unit, onAuthor: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val works = SearchHolder.works
    val authors = SearchHolder.authors
    val yandex = SearchHolder.yandex
    val books = works.items.filter { !isHiddenType(it.workType) }
    val werr = works.error
    val fantlabLoading = works.loading || authors.loading
    val fantlabEmpty = !fantlabLoading && books.isEmpty() && authors.items.isEmpty()
    val fallbackQuery = works.loadedQuery ?: authors.loadedQuery ?: SearchHolder.query.trim()
    LaunchedEffect(fantlabEmpty, works.loadedQuery, authors.loadedQuery, yandex.loadedQuery) {
        if (fantlabEmpty && fallbackQuery.length >= 2 && yandex.loadedQuery == null && !yandex.loading) {
            yandex.search(scope, fallbackQuery)
        }
    }
    when {
        fantlabLoading && works.loadedQuery == null && authors.loadedQuery == null -> Loading()
        works.loadedQuery == null && authors.loadedQuery == null && !fantlabLoading -> {
            // до поиска — 5 новинок этого года (NEW); при каждом запуске приложения набор новый
            LaunchedEffect(Unit) { runCatching { ru.moistranicy.app.data.Novelties.load() } }
            val news = ru.moistranicy.app.data.Novelties.books
            if (news.isNullOrEmpty()) CenterMessage(
                "Найдите книгу или автора и добавьте книги на полку.\n\nПоиск идёт по базе FantLab, " +
                    "а если там ничего не найдено — по Яндекс Книгам.",
            ) else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp + barSpace())) {
                item { SearchSectionTitle("Новинки") }
                items(news, key = { "n:" + it.id }) { b -> BookRow(b) { onBook(b.id) }; RowDivider() }
                item {
                    Text(
                        "Свежие новинки издательств с FantLab. При каждом запуске приложения — другие.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
        else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp + barSpace())) {
            if (authors.items.isNotEmpty()) {
                item { SearchSectionTitle("Авторы") }
                val shown = if (SearchHolder.allAuthors) authors.items else authors.items.take(3)
                items(shown, key = { "a:" + it.id }) { h -> AuthorRow(h) { onAuthor(h.id) }; RowDivider() }
                if (!SearchHolder.allAuthors && authors.items.size > shown.size) {
                    item {
                        Text(
                            "Показать всех авторов (${authors.items.size}${if (authors.hasMore) "+" else ""})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxWidth().clickable { SearchHolder.allAuthors = true }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        )
                    }
                } else if (SearchHolder.allAuthors && authors.hasMore) {
                    item { LoadMoreFooter(authors.loadingMore) { authors.more(scope) } }
                }
            } else if (authors.loading) {
                item { LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) }
            }
            item { SearchSectionTitle("Книги") }
            when {
                works.loading -> item { LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) }
                books.isNotEmpty() -> {
                    items(books, key = { "b:" + it.id }) { b -> BookRow(b) { onBook(b.id) }; RowDivider() }
                    if (works.hasMore) item { LoadMoreFooter(works.loadingMore) { works.more(scope) } }
                }
                else -> {
                    if (werr != null) {
                        item {
                            Text(
                                errorText(werr),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            )
                        }
                    }
                    when {
                        yandex.loading || yandex.loadedQuery == null -> item {
                            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                Text(
                                    "На FantLab ничего не найдено. Ищу в Яндекс Книгах…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(Modifier.fillMaxWidth())
                            }
                        }
                        yandex.error != null -> item {
                            Row(
                                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            ) {
                                Text(
                                    "Не удалось найти в Яндекс Книгах: " + errorText(yandex.error!!),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    "Повторить",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.clickable { yandex.search(scope, fallbackQuery) }.padding(6.dp),
                                )
                            }
                        }
                        yandex.items.isEmpty() -> item {
                            Text(
                                "Ничего не найдено ни на FantLab, ни в Яндекс Книгах",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                        else -> {
                            item { SearchSectionTitle("Яндекс Книги") }
                            items(yandex.items, key = { "y:" + it.id }) { b -> BookRow(b) { onBook(b.id) }; RowDivider() }
                            if (yandex.hasMore) item { LoadMoreFooter(yandex.loadingMore) { yandex.more(scope) } }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
    )
}
