package ru.moistranicy.app.data.reader

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Ссылка из OPDS: rel, адрес (уже абсолютный) и тип. */
data class OpdsLink(val rel: String, val href: String, val type: String)

/** Запись каталога: раздел (ведёт в другую ленту) или книга (есть ссылки на скачивание). */
data class OpdsEntry(
    val title: String,
    val author: String,
    val summary: String,
    val links: List<OpdsLink>,
) {
    /** Ссылка на вложенную ленту (раздел каталога). */
    val navigation: OpdsLink? get() = links.firstOrNull { it.type.contains("atom+xml") && !it.rel.contains("acquisition") }
        ?: links.firstOrNull { it.type.contains("opds-catalog") }

    /** Файлы книги, которые умеет открыть читалка (FB2, FB2.ZIP, EPUB), — лучшие первыми. */
    val downloads: List<OpdsLink> get() = links
        .filter { it.rel.contains("acquisition") || it.type.contains("fb2") || it.type.contains("epub") }
        .filter { Opds.formatOf(it) != null }
        .sortedBy { listOf("FB2", "FB2.ZIP", "EPUB").indexOf(Opds.formatOf(it)) }

    val cover: String? get() = links.firstOrNull { it.rel.contains("thumbnail") }?.href
        ?: links.firstOrNull { it.rel.contains("opds-spec.org/image") || it.rel.contains("cover") }?.href
}

data class OpdsFeed(
    val url: String,
    val title: String,
    val entries: List<OpdsEntry>,
    val next: String?,
    /** Шаблон поиска с {searchTerms}, если каталог его даёт. */
    val searchTemplate: String?,
)

/** Сохранённый каталог: адрес и (необязательно) логин с паролем. */
data class OpdsCatalog(
    val title: String,
    val url: String,
    val user: String = "",
    val password: String = "",
    /** Избранный: в нём ищет ссылка «Найти в OPDS» из карточки книги. */
    val favorite: Boolean = false,
)

/**
 * OPDS-каталоги: только форма, без готовых ссылок. Пользователь сам вводит адрес своего каталога
 * (домашняя библиотека, Calibre, сервер книжного магазина), мы читаем Atom-ленты и скачиваем FB2/EPUB в читалку.
 */
object Opds {
    private lateinit var store: File

    fun init(context: Context) {
        store = File(context.filesDir, "opds.json")
    }

    fun catalogs(): List<OpdsCatalog> = runCatching {
        val a = JSONArray(store.readText())
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            OpdsCatalog(o.optString("title"), o.getString("url"), o.optString("user"), o.optString("password"), o.optBoolean("favorite"))
        }
    }.getOrDefault(emptyList())

    fun saveCatalogs(list: List<OpdsCatalog>) {
        val a = JSONArray()
        list.forEach { c -> a.put(JSONObject().put("title", c.title).put("url", c.url).put("user", c.user).put("password", c.password).put("favorite", c.favorite)) }
        runCatching { store.writeText(a.toString()) }
    }

    /** Каталог для поиска из карточки книги: отмеченный звёздочкой, а если каталог один — он. */
    fun favorite(): OpdsCatalog? = catalogs().let { all -> all.firstOrNull { it.favorite } ?: all.singleOrNull() }

    /** Ошибка по-русски и коротко. */
    fun humanError(e: Throwable): String = when (e) {
        is java.net.UnknownHostException -> "Нет интернета или неверный адрес каталога"
        is java.net.SocketTimeoutException -> "Каталог не отвечает, попробуйте позже"
        is java.net.ConnectException -> "Не удалось подключиться к каталогу"
        is javax.net.ssl.SSLException -> "Ошибка защищённого соединения с каталогом"
        is java.net.MalformedURLException -> "Неверный адрес каталога"
        is org.xmlpull.v1.XmlPullParserException -> "По этому адресу нет OPDS-каталога"
        is IOException -> e.message?.takeIf { m -> m.any { it in 'а'..'я' || it in 'А'..'Я' } } ?: "Ошибка сети"
        is IllegalArgumentException -> "Каталог дал неверную ссылку"
        else -> "Что-то пошло не так (${e.javaClass.simpleName})"
    }

    /** Страница списка — по 100 записей: догружаем следующие части ленты, пока не наберём. */
    suspend fun loadPage(url: String, cat: OpdsCatalog, size: Int = 100): OpdsFeed {
        var feed = load(url, cat)
        var guard = 0
        while (feed.entries.size < size && feed.next != null && guard++ < 10) {
            val more = runCatching { load(feed.next!!, cat) }.getOrNull() ?: break
            feed = feed.copy(entries = feed.entries + more.entries, next = more.next)
        }
        return feed
    }

    private fun norm(t: String) = t.lowercase().replace('ё', 'е')
        .replace(Regex("[^\\p{L}\\p{N} ]"), " ").replace(Regex("\\s+"), " ").trim()

    /** Все записи ленты вместе со следующими страницами (до limit страниц). */
    private suspend fun loadAll(url: String, cat: OpdsCatalog, limit: Int = 6): OpdsFeed {
        var f = load(url, cat); var n = 1
        while (f.next != null && n++ < limit) {
            val more = runCatching { load(f.next!!, cat) }.getOrNull() ?: break
            f = f.copy(entries = f.entries + more.entries, next = more.next)
        }
        return f
    }

    /**
     * Поиск «как человек»: каталог → «По авторам» → первая буква фамилии → следующие буквы →
     * папка автора → нужная книга. Каждый шаг сообщается в step (что открыли и какую ленту видим).
     */
    suspend fun findByAuthor(
        cat: OpdsCatalog,
        author: String,
        title: String?,
        step: (String, OpdsFeed?) -> Unit,
    ): OpdsFeed {
        val words = norm(author).split(' ').filter { it.length > 1 }
        if (words.isEmpty()) throw IOException("Не указан автор")
        val surname = words.last()
        val given = words.dropLast(1)
        step("Открываю каталог «${cat.title}»", null)
        val root = load(cat.url, cat)
        step("Каталог открыт", root)
        val section = root.entries.firstOrNull { it.navigation != null && norm(it.title).contains("автор") }
            ?: throw IOException("В каталоге нет раздела «По авторам»")
        step("Раздел «${section.title}»", null)
        var feed = loadAll(section.navigation!!.href, cat)
        step("Ищу фамилию «${surname.replaceFirstChar { it.uppercase() }}»", feed)

        // Автор должен совпадать по фамилии и имени (и отчеству, если оно есть в запросе):
        // иначе раньше нужного автора находится однофамилец.
        fun isAuthor(e: OpdsEntry): Boolean {
            val t = norm(e.title).split(' ')
            return surname in t && given.all { it in t }
        }
        val authorFeeds = mutableListOf<OpdsFeed>()
        for (depth in 0 until 15) {
            val navs = feed.entries.filter { it.navigation != null }
            val hits = navs.filter { isAuthor(it) }
            if (hits.isNotEmpty()) {
                // одинаковые ФИО могут быть у разных папок — книгу ищем во всех по очереди
                for (hit in hits) {
                    step("Нашёл автора «${hit.title}»", null)
                    val f = loadAll(hit.navigation!!.href, cat, 3)
                    step("Папка автора «${hit.title}»", f)
                    authorFeeds.add(f)
                }
                break
            }
            // буквы: «А» → «Аз» → «Ази»… — берём самый длинный префикс фамилии
            val pref = navs.mapNotNull { e ->
                val t = norm(e.title).replace(Regex("\\s*\\d+$"), "").replace(" ", "")
                if (t.isNotEmpty() && surname.startsWith(t)) e to t.length else null
            }.maxByOrNull { it.second }?.first
                ?: navs.firstOrNull { norm(it.title).startsWith(surname) }
                ?: throw IOException("Автор «$author» в каталоге не найден")
            step("Открываю «${pref.title}»", null)
            feed = loadAll(pref.navigation!!.href, cat)
            step("Внутри «${pref.title}»", feed)
            if (navs.size == 1 && norm(pref.title).startsWith(surname)) { authorFeeds.add(feed); break }
        }
        if (authorFeeds.isEmpty()) throw IOException("Автор «$author» в каталоге не найден")
        if (title.isNullOrBlank()) return authorFeeds.first()

        // в папке автора: книги прямо здесь или в подпапках («Книги по алфавиту», «Все книги»…)
        val want = norm(title)
        fun match(e: OpdsEntry) = e.downloads.isNotEmpty() && norm(e.title).let { it.contains(want) || want.contains(it) && it.length > 3 }
        for (af in authorFeeds) {
            af.entries.filter(::match).takeIf { it.isNotEmpty() }?.let { return af.copy(title = "«$title»", entries = it, next = null) }
            val subs = af.entries.filter { it.navigation != null }
                .sortedByDescending { e -> norm(e.title).let { t -> listOf("алфавит", "все", "книги", "без серии").count { t.contains(it) } } }
                .take(6)
            for (sub in subs) {
                step("Смотрю «${sub.title}»", null)
                val f = runCatching { loadAll(sub.navigation!!.href, cat, 100) }.getOrNull() ?: continue
                step("Ищу «$title» в «${sub.title}»", f)
                val found = f.entries.filter(::match)
                if (found.isNotEmpty()) return f.copy(title = "«$title»", entries = found, next = null)
            }
        }
        step("Книга «$title» не найдена — показываю папку автора", authorFeeds.first())
        return authorFeeds.first()
    }

    fun formatOf(l: OpdsLink): String? {
        val t = l.type.lowercase(); val h = l.href.lowercase().substringBefore('?')
        return when {
            t.contains("fb2+zip") || t.contains("fb2.zip") || h.endsWith(".fb2.zip") || (h.contains("/fb2") && t.contains("zip")) -> "FB2.ZIP"
            t.contains("fb2") || h.endsWith(".fb2") -> "FB2"
            t.contains("epub") || h.endsWith(".epub") -> "EPUB"
            else -> null
        }
    }

    /** Пробелы и кириллица в адресах каталогов: кодируем всё, что нельзя слать как есть (% не трогаем). */
    fun safeUrl(u: String): String {
        val sb = StringBuilder()
        for (ch in u) {
            if (ch.code in 0x21..0x7E && ch !in "\"<>\\^`{|}") sb.append(ch)
            else ch.toString().toByteArray(Charsets.UTF_8).forEach { b -> sb.append('%').append("%02X".format(b.toInt() and 0xFF)) }
        }
        return sb.toString()
    }

    private fun open(url: String, cat: OpdsCatalog): HttpURLConnection {
        var current = safeUrl(url)
        repeat(5) {
            val c = URL(current).openConnection() as HttpURLConnection
            c.connectTimeout = 15000; c.readTimeout = 30000
            c.instanceFollowRedirects = false
            c.setRequestProperty("User-Agent", "MoiStranicy/1.0 (Android)")
            if (cat.user.isNotEmpty()) {
                val token = Base64.encodeToString("${cat.user}:${cat.password}".toByteArray(), Base64.NO_WRAP)
                c.setRequestProperty("Authorization", "Basic $token")
            }
            val code = c.responseCode
            if (code in 300..399) {
                val loc = c.getHeaderField("Location") ?: throw IOException("Каталог перенаправил без адреса")
                current = safeUrl(URL(URL(current), loc).toString())
                c.disconnect()
                return@repeat
            }
            if (code == 401 || code == 403) throw IOException("Каталог требует логин и пароль (или они неверны)")
            if (code == 404) throw IOException("Каталог не найден по этому адресу")
            if (code >= 500) throw IOException("Каталог временно не работает")
            if (code !in 200..299) throw IOException("Каталог ответил ошибкой $code")
            return c
        }
        throw IOException("Слишком много перенаправлений")
    }

    suspend fun load(url: String, cat: OpdsCatalog): OpdsFeed = withContext(Dispatchers.IO) {
        val c = open(url, cat)
        try {
            val real = c.url.toString()
            val feed = c.inputStream.use { parse(it, real) }
            // ссылка поиска может вести на описание OpenSearch — достаём из него шаблон
            val search = feed.searchTemplate?.let { s ->
                if (s.contains("{searchTerms}")) s else runCatching { openSearchTemplate(s, cat) }.getOrNull()
            }
            feed.copy(searchTemplate = search)
        } finally {
            c.disconnect()
        }
    }

    fun searchUrl(template: String, query: String): String =
        template.replace("{searchTerms}", URLEncoder.encode(query, "UTF-8"))
            .replace(Regex("\\{[^}]*\\?}"), "")

    private fun openSearchTemplate(url: String, cat: OpdsCatalog): String? {
        val c = open(url, cat)
        try {
            val p = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }.newPullParser()
            c.inputStream.use { input ->
                p.setInput(input, null)
                var best: String? = null
                while (p.next() != XmlPullParser.END_DOCUMENT) {
                    if (p.eventType == XmlPullParser.START_TAG && p.name == "Url") {
                        val t = p.getAttributeValue(null, "type").orEmpty()
                        val tpl = p.getAttributeValue(null, "template") ?: continue
                        val abs = URL(URL(c.url.toString()), tpl).toString().replace("%7B", "{").replace("%7D", "}")
                        if (t.contains("atom") || best == null) best = abs
                    }
                }
                return best
            }
        } finally {
            c.disconnect()
        }
    }

    /** Разбор Atom-ленты OPDS. */
    private fun parse(input: InputStream, base: String): OpdsFeed {
        val p = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }.newPullParser()
        p.setInput(input, null)
        fun abs(h: String) = runCatching { URL(URL(base), h).toString() }.getOrDefault(h)

        var feedTitle = ""
        var next: String? = null
        var search: String? = null
        val entries = mutableListOf<OpdsEntry>()

        var inEntry = false
        var inAuthor = false
        var title = ""; var author = StringBuilder(); var summary = ""
        var links = mutableListOf<OpdsLink>()
        var text = StringBuilder()
        var depthText = false

        while (p.next() != XmlPullParser.END_DOCUMENT) {
            when (p.eventType) {
                XmlPullParser.START_TAG -> {
                    if (!depthText) text = StringBuilder()
                    when (p.name) {
                        "entry" -> { inEntry = true; title = ""; author = StringBuilder(); summary = ""; links = mutableListOf() }
                        "author" -> inAuthor = true
                        "link" -> {
                            val rel = p.getAttributeValue(null, "rel").orEmpty()
                            val href = p.getAttributeValue(null, "href") ?: ""
                            val type = p.getAttributeValue(null, "type").orEmpty()
                            if (href.isNotEmpty()) {
                                if (inEntry) links += OpdsLink(rel, abs(href), type)
                                else when {
                                    rel == "next" -> next = abs(href)
                                    rel == "search" && (search == null || type.contains("atom")) -> search = abs(href)
                                }
                            }
                        }
                        "content", "summary" -> depthText = true
                    }
                }
                XmlPullParser.TEXT -> text.append(p.text)
                XmlPullParser.END_TAG -> {
                    val t = text.toString().trim()
                    when (p.name) {
                        "title" -> if (inEntry) title = t else if (feedTitle.isEmpty()) feedTitle = t
                        "name" -> if (inEntry && inAuthor && t.isNotEmpty()) { if (author.isNotEmpty()) author.append(", "); author.append(t) }
                        "author" -> inAuthor = false
                        "content", "summary" -> {
                            if (inEntry && summary.isEmpty()) summary = t.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()
                            depthText = false
                        }
                        "entry" -> {
                            inEntry = false
                            entries += OpdsEntry(title.ifEmpty { "Без названия" }, author.toString(), summary, links.toList())
                        }
                    }
                    if (!depthText) text = StringBuilder()
                }
            }
        }
        return OpdsFeed(base, feedTitle, entries, next, search)
    }

    /** Скачать файл книги во временную папку; дальше его импортирует читалка. */
    suspend fun download(context: Context, link: OpdsLink, cat: OpdsCatalog): File = withContext(Dispatchers.IO) {
        val c = open(link.href, cat)
        try {
            val ext = when (formatOf(link)) { "EPUB" -> "epub"; "FB2.ZIP" -> "fb2.zip"; else -> "fb2" }
            val dir = File(context.cacheDir, "opds").apply { mkdirs() }
            val f = File(dir, "book_${System.currentTimeMillis()}.$ext")
            c.inputStream.use { i -> f.outputStream().use { i.copyTo(it) } }
            f
        } finally {
            c.disconnect()
        }
    }
}
