package ru.moistranicy.app.data

import ru.moistranicy.app.R
import ru.moistranicy.app.data.reader.LibBook

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val iconRes: Int,
    val target: Int,
    val progress: Int,
    val earned: Boolean,
    val genreKey: String? = null,
    val imageUrl: String? = null,
)

private data class GenreSpec(
    val key: String,
    val title: String,
    val keywords: List<String>,
    val iconRes: Int,
)

private const val MEDIA = "https://raw.githubusercontent.com/osterinw-ops/oistranicy/bot-state/bot/media/"

private val GENRES = listOf(
    GenreSpec("fantasy", "Фантастика", listOf("фантаст", "фэнтези"), R.drawable.ic_theme_rocket_launch),
    GenreSpec("romance", "Романтика", listOf("романтик", "любовн"), R.drawable.ic_theme_favorite),
    GenreSpec("detective", "Детектив", listOf("детектив"), R.drawable.ic_theme_search),
    GenreSpec("tragedy", "Трагедия", listOf("трагед"), R.drawable.ic_theme_skull),
    GenreSpec("comedy", "Комедия и сатира", listOf("комед", "сатир", "юмор"), R.drawable.ic_theme_sports_esports),
    GenreSpec("thriller", "Триллер", listOf("триллер"), R.drawable.ic_theme_psychology),
    GenreSpec("adventure", "Приключения", listOf("приключ"), R.drawable.ic_theme_explore),
    GenreSpec("horror", "Ужасы", listOf("ужас", "хоррор"), R.drawable.ic_theme_skull),
    GenreSpec("historical", "Исторический роман", listOf("историческ"), R.drawable.ic_theme_castle),
    GenreSpec("military", "Военная проза", listOf("военн"), R.drawable.ic_theme_military_tech),
    GenreSpec("realism", "Реализм", listOf("реализм"), R.drawable.ic_theme_location_city),
    GenreSpec("postmodern", "Постмодернизм", listOf("постмодерн"), R.drawable.ic_theme_auto_awesome),
    GenreSpec("utopia", "Утопия и антиутопия", listOf("утопи", "антиутоп"), R.drawable.ic_theme_auto_awesome),
    GenreSpec("cyberpunk", "Киберпанк и стимпанк", listOf("киберпанк", "стимпанк"), R.drawable.ic_theme_memory),
    GenreSpec("fairy", "Сказки", listOf("сказк", "сказан"), R.drawable.ic_theme_child_care),
    GenreSpec("comics", "Комиксы", listOf("комикс"), R.drawable.ic_theme_menu_book),
    GenreSpec("myths", "Мифы и легенды", listOf("миф", "легенд"), R.drawable.ic_theme_auto_awesome),
)

object Achievements {
    private fun yearOf(b: Book): Int? = b.year?.trim()?.take(4)?.toIntOrNull()

    private fun pages(b: LibBook): Int = (b.total / 1800L).toInt().coerceAtLeast(1)

    private fun matchGenre(b: Book, key: String): Boolean {
        val spec = GENRES.firstOrNull { it.key == key } ?: return false
        val gs = b.genres.map { it.lowercase() }
        return gs.any { g -> spec.keywords.any { g.contains(it) } }
    }

    fun evaluate(
        shelf: Map<String, ShelfEntry>,
        library: Map<String, LibBook>,
        nightSeconds: Long,
    ): List<Achievement> {
        val read = shelf.values.filter { it.status == ReadStatus.READ }
        val readLib = library.values.filter { it.finished }
        val maxPages = readLib.maxOfOrNull { pages(it) } ?: 0
        val fastBig = library.values.any { b ->
            if (!b.finished) return@any false
            val sh = b.linkedId?.let { shelf[it] }
            val start = sh?.startedAt ?: b.addedAt
            val end = sh?.finishedAt ?: b.openedAt
            pages(b) >= 300 && sh?.status == ReadStatus.READ && end > start && end - start <= 24L * 3600L * 1000L
        }
        val oldCount = read.count { (yearOf(it.book) ?: 9999) < 2000 }
        val hunger = read.count { it.book.seriesName?.lowercase()?.contains("голодные игры") == true }
        val proust = read.count {
            it.book.seriesName?.lowercase()?.contains("в поисках утраченного времени") == true ||
                it.book.authors.any { a -> a.name.lowercase().contains("пруст") }
        }

        val list = mutableListOf<Achievement>()
        fun add(
            id: String,
            title: String,
            description: String,
            iconRes: Int,
            target: Int,
            progress: Int,
            genreKey: String? = null,
            imageUrl: String? = null,
        ) {
            val p = progress.coerceAtLeast(0)
            list += Achievement(id, title, description, iconRes, target, p, p >= target, genreKey, imageUrl)
        }

        add("read_1", "Первая книга", "Прочитать первую книгу", R.drawable.ic_theme_menu_book, 1, read.size)
        add("read_50", "Полсотни", "Прочитать 50 книг", R.drawable.ic_theme_local_fire_department, 50, read.size, null, MEDIA + "1797687437_AQAD_ShrGz_6OEl-.jpg")
        add("read_100", "Сотня", "Прочитать 100 книг", R.drawable.ic_theme_local_fire_department, 100, read.size, null, MEDIA + "1797687439_AQAD_ihrGz_6OEl-.jpg")
        add("read_500", "Пятьсот", "Прочитать 500 книг", R.drawable.ic_theme_local_fire_department, 500, read.size, null, MEDIA + "1797754816_AQADLCRrGz_6QEl-.jpg")
        add("oldschool", "ОлдСкул", "Прочитать 50 книг, изданных до 2000 года", R.drawable.ic_theme_history_edu, 50, oldCount)
        add("giant", "Книжный гигант", "Прочитать книгу объёмом больше 5000 страниц", R.drawable.ic_theme_science, 5000, maxPages.coerceAtMost(5000))
        add("fast_big", "За сутки", "Прочитать в читалке книгу больше 300 страниц за 24 часа", R.drawable.ic_theme_rocket_launch, 1, if (fastBig) 1 else 0)
        add("hungry_games", "Сойка-пересмешница", "Прочитать цикл «Голодные игры»", R.drawable.ic_theme_favorite, 3, hunger)
        add("night", "Ночной хулиган", "100 часов чтения в читалке с 22:00 до 6:00", R.drawable.ic_theme_dark_mode, 100, (nightSeconds / 3600).toInt())
        add("proust", "Самый длинный роман", "Прочитать цикл «В поисках утраченного времени» Марселя Пруста", R.drawable.ic_theme_menu_book, 7, proust)

        GENRES.forEach { g ->
            val count = read.count { matchGenre(it.book, g.key) }
            val img = when (g.key) {
                "fantasy" -> MEDIA + "1797754819_AQADiiRrGz_6QEl-.jpg"
                "romance" -> MEDIA + "1797754822_AQADiyRrGz_6QEl-.jpg"
                "horror" -> MEDIA + "1797777727_AQADLSVrGz_6OEl-.jpg"
                "detective" -> MEDIA + "1797777729_AQADLiVrGz_6QEl-.jpg"
                else -> null
            }
            add("genre_${g.key}", "50 книг: ${g.title}", "Прочитать 50 книг в жанре «${g.title}»", g.iconRes, 50, count, g.key, img)
        }
        return list.sortedWith(compareByDescending<Achievement> { it.earned }.thenBy { it.id })
    }

    fun forBook(
        book: Book,
        shelf: Map<String, ShelfEntry>,
        library: Map<String, LibBook>,
        nightSeconds: Long,
    ): List<Achievement> {
        if (book.isCycle) return emptyList()
        val pending = evaluate(shelf, library, nightSeconds).filter { !it.earned }
        val file = library.values.firstOrNull { it.linkedId == book.id }
        val yr = yearOf(book)
        return pending.filter { a ->
            when {
                a.genreKey != null -> matchGenre(book, a.genreKey)
                a.id.startsWith("read_") -> true
                a.id == "oldschool" -> yr != null && yr < 2000
                a.id == "hungry_games" -> book.seriesName?.lowercase()?.contains("голодные игры") == true
                a.id == "proust" -> book.seriesName?.lowercase()?.contains("в поисках утраченного времени") == true ||
                    book.authors.any { au -> au.name.lowercase().contains("пруст") }
                a.id == "night" -> true
                a.id == "fast_big" -> file != null && pages(file) >= 300
                a.id == "giant" -> file != null && pages(file) >= 5000
                else -> false
            }
        }.take(8)
    }
}
