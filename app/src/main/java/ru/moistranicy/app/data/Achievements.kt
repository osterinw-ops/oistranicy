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
    val quote: String? = null,
)

private data class GenreSpec(
    val key: String,
    val title: String,
    val keywords: List<String>,
    val iconRes: Int,
    val imageUrl: String?,
    val quote: String?,
    val description: String,
)

private const val MEDIA = "https://raw.githubusercontent.com/osterinw-ops/oistranicy/bot-state/bot/media/"

private val GENRES = listOf(
    GenreSpec(
        "fantasy", "Фантастика", listOf("фантаст", "фэнтези"), R.drawable.ic_theme_rocket_launch,
        MEDIA + "1797804073_AQADrzZrG62RQEl-.jpg",
        "«Будущее уже здесь — просто оно неравномерно распределено.» — Уильям Гибсон",
        "Ты не просто читаешь про другие миры — ты возвращаешься из них с вопросами к этому. Корабль, пустыня, далёкая станция — не побег, а способ увидеть свой день яснее. Достаточно, чтобы отличить хорошую историю от декорации.",
    ),
    GenreSpec(
        "romance", "Романтика", listOf("романтик", "любовн"), R.drawable.ic_theme_favorite,
        MEDIA + "1797804078_AQADsjZrG62RQEl-.jpg",
        "«Любовь — это когда чужой финал становится твоим» — Анна Гавальда.",
        "Не коллекционер тропов: тот, кто знает, чем кончается «враги — возлюбленные», и всё равно открывает первую главу. От притворства не устают — от честности. Чужой финал оставлял след — не потому что их много, а потому что каждый раз снова поверил.",
    ),
    GenreSpec(
        "detective", "Детектив", listOf("детектив"), R.drawable.ic_theme_search,
        MEDIA + "1797804068_AQADrDZrG62RQEl-.jpg",
        null,
        "Прочитать 50 книг в жанре «Детектив».",
    ),
    GenreSpec(
        "tragedy", "Трагедия", listOf("трагед"), R.drawable.ic_theme_skull,
        null, null, "Прочитать 50 книг в жанре «Трагедия».",
    ),
    GenreSpec(
        "comedy", "Комедия", listOf("комед", "сатир", "юмор"), R.drawable.ic_theme_sports_esports,
        MEDIA + "1798489270_AQAD5SZrG8ogkUl-.jpg",
        "«Комедия — это когда смешно не от шутки, а от правды» — Михаил Жванецкий.",
        "Прочитал не ради острот — ради момента, когда герой сказал ровно то, что ты сам думал, и стало смешно не от строки, а от узнавания. Страница не уговаривает улыбнуться — она попадает в то, что и так было смешным, просто никто не называл вслух. От такого не устают. От такого смеются снова.",
    ),
    GenreSpec(
        "thriller", "Триллер", listOf("триллер"), R.drawable.ic_theme_psychology,
        null, null, "Прочитать 50 книг в жанре «Триллер».",
    ),
    GenreSpec(
        "adventure", "Приключения", listOf("приключ"), R.drawable.ic_theme_explore,
        MEDIA + "1798182772_AQAD4iBrG3AucUl-.jpg",
        "«Приключение — это не путь, а тот, кто идёт рядом» — Джек Лондон.",
        "Знаешь, чем кончается карта, — и всё равно разворачиваешь её снова. Шагнул за край не потому, что надо, а потому что тропа позвала. Чужой след на чужой земле оставил свой — потому что иначе не вышло. От попутчиков не устают. От дороги — тем более.",
    ),
    GenreSpec(
        "horror", "Ужасы", listOf("ужас", "хоррор"), R.drawable.ic_theme_skull,
        MEDIA + "1797804075_AQADsDZrG62RQEl-.jpg",
        "«Ужас не в том, что в темноте. А в том, что темнота знает тебя по имени» — Стивен Кинг.",
        "Ночь не кончалась — смех панночки катился до околицы. Клоун ждал на крыльце, дверь подалась сама. Кошмар на улице Вязов точил когти не торопясь. Капля холодного пота упала на последнюю страницу. «Конец», выдохнул ты. Но тишина в ночи уже зовёт тебя.",
    ),
    GenreSpec(
        "historical", "История", listOf("историческ"), R.drawable.ic_theme_castle,
        null,
        "«История не учит — она просто не прощает тех, кто её не читал» — Валентин Пикуль.",
        "Грозный брал Казань — ты стоял в проломе, у самой бойницы, куда ядро легло первым. Мушкетёры скакали за подвесками — ты держал повод, в трактире у заставы. Пётр рубил окно на север — ты стоял рядом и точил ему топор. Великие двигали державы в строке учебника. Ты был в самой гуще.",
    ),
    GenreSpec(
        "military", "Обойма", listOf("военн"), R.drawable.ic_theme_military_tech,
        MEDIA + "1798489267_AQAD5CZrG8ogkUl-.jpg",
        "«Война не кончается, когда смолкают пушки. Она кончается, когда перестают сниться те, кто не вернулся» — Василь Быков.",
        "И снова крики «ура», и ты бежишь под оркестр артиллерии, в самой гуще, где земля встаёт на дыбы и не ложится. Мужество, отвага и честь — не слова на бумаге, а то, с чем поднимаются из окопа, когда приказ уже не слышен, а встать надо. За того, кто бежит слева и не оглядывается. Война в грохоте не живёт. Она живёт в шаге, который взяли вперёд и не вернули назад.",
    ),
    GenreSpec(
        "realism", "Реализм", listOf("реализм"), R.drawable.ic_theme_location_city,
        null, null, "Прочитать 50 книг в жанре «Реализм».",
    ),
    GenreSpec(
        "postmodern", "Сноска", listOf("постмодерн"), R.drawable.ic_theme_auto_awesome,
        MEDIA + "1798182775_AQAD5CBrG3AucUl-.jpg",
        "«Постмодернизм — это когда автор умер, а читатель остался с рукописью, в которой ничего не сказано» — Ролан Барт.",
        "Герой вышел из главы, зашёл в сноску, не вернулся; сюжет не оборвался, а отказался быть сюжетом, как отказываются от имени, когда имя больше ничего не значит. Последняя страница — первая, просто напечатана с конца: дочитав, ты не завершил, а начал, и начинать это — не твоё. Автор не умер. Он перестал отвечать за тот кусок текста, который ты принял за себя, — кусок от него отстал и теперь идёт рядом, без имени, но не без шага. См. сноску. Сноски нет.",
    ),
    GenreSpec(
        "utopia", "Утопия и антиутопия", listOf("утопи", "антиутоп"), R.drawable.ic_theme_auto_awesome,
        null, null, "Прочитать 50 книг в жанре «Утопия и антиутопия».",
    ),
    GenreSpec(
        "cyberpunk", "Неон", listOf("киберпанк", "стимпанк"), R.drawable.ic_theme_memory,
        MEDIA + "1798305081_AQADXylrG3AugUl-.jpg",
        "«Будущее уже здесь — просто оно не освещено» — Уильям Гибсон.",
        "Дождь на стекле, реклама глючит третий такт, в переулке пахнет озоном и перегретым железом. Герой не герой — у него просроченный чип, чужой долг и один звонок, который не сбросили. Между строкой кода и краем кадра — тишина, в которой выбирают не по программе. Не по сети. По себе. Неон не гаснет. Тот, кто остался живым под ним, — тем более.",
    ),
    GenreSpec(
        "fairy", "Сказка", listOf("сказк", "сказан"), R.drawable.ic_theme_child_care,
        MEDIA + "1797962203_AQADYytrG6AoUEl-.jpg",
        "«Сказка — ложь, да в ней намёк» — Александр Пушкин.",
        "Лес за околицей не тёмный — он ждёт. Печка не греет — она говорит, когда к ней повернёшься не с той стороны. Герой не дурак — он просто шёл не туда, куда велели, а туда, где тропа сама под ноги легла. Яблоко не катится — оно ведёт. Кощей не бессмертный — он просто забыл, что иглу можно сломать не мечом. Сказка не кончается на последней строке. Она ложится рядом и дышит.",
    ),
    GenreSpec(
        "comics", "Комиксы", listOf("комикс"), R.drawable.ic_theme_menu_book,
        null,
        "«Комикс — это когда молчание между кадрами говорит громче слов» — Алан Мур.",
        "Яркость не в красках — в том, как кадр бьёт сразу, без разбега: обложка, цвет, ударная строка в пузыре. Прочитал не потому что надо — потому что страница не отпускает, пока не глянул следующий разворот. История горит с первой панели. Дочитать — уже не выбор, а то, что случается само.",
    ),
)

object Achievements {
    private fun yearOf(b: Book): Int? = b.year?.trim()?.take(4)?.toIntOrNull()

    private fun pages(b: LibBook): Int = (b.total / 1800L).toInt().coerceAtLeast(1)

    private fun matchGenre(b: Book, key: String): Boolean {
        val spec = GENRES.firstOrNull { it.key == key } ?: return false
        val gs = b.genres.map { it.lowercase() }
        return gs.any { g -> spec.keywords.any { g.contains(it) } }
    }

    private fun isDune(b: Book): Boolean =
        b.seriesName?.lowercase()?.contains("дюн") == true || b.title.lowercase().contains("дюна")

    private fun isWitcher(b: Book): Boolean =
        b.seriesName?.lowercase()?.contains("ведьмак") == true ||
            b.authors.any { a -> a.name.lowercase().contains("сапковск") }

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
        val dune = read.count { isDune(it.book) }
        val witcher = read.count { isWitcher(it.book) }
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
            quote: String? = null,
        ) {
            val p = progress.coerceAtLeast(0)
            list += Achievement(id, title, description, iconRes, target, p, p >= target, genreKey, imageUrl, quote)
        }

        // Статистика
        add(
            "read_1", "Первая книга", "Прочитать первую книгу",
            R.drawable.ic_theme_menu_book, 1, read.size, null,
            MEDIA + "1798182770_AQAD4SBrG3AucUl-.jpg",
        )
        add(
            "read_50", "Полтина",
            "Пятьдесят книг — не рекорд и не гонка. Это пятьдесят раз, когда ты открывал первую страницу, не зная, что будет на последней. Пятьдесят миров, в которые ты вошёл с улицы — и вышел другим. Пятьдесят авторов, которые говорили с тобой, пока ты молчал.",
            R.drawable.ic_theme_local_fire_department, 50, read.size, null,
            MEDIA + "1797804076_AQADsTZrG62RQEl-.jpg",
            "«Читатель проживает тысячу жизней, прежде чем умрёт. Тот, кто не читает, — только одну.» — Джордж Р. Р. Мартин",
        )
        add(
            "read_100", "Сотня",
            "Сто книг — это не «много». Это точка, после которой ты перестаёшь считать. Ты не помнишь, какая была сорок седьмой, и не помнишь, на какой именно понял, что читаешь не ради галочки. Счётчик просто шёл — и дошёл.",
            R.drawable.ic_theme_local_fire_department, 100, read.size, null,
            MEDIA + "1797804070_AQADrTZrG62RQEl-.jpg",
            "«Человек, который не читает, не имеет преимущества перед тем, кто не умеет читать.» — Марк Твен",
        )
        add(
            "read_500", "Пятьсот",
            "Сначала ты читал, чтобы узнать, что дальше. Потом — чтобы дочитать. Потом перестал замечать, что читаешь: книга просто открыта, как окно, в которое давно не смотришь нарочно — оно есть, и свет идёт.",
            R.drawable.ic_theme_local_fire_department, 500, read.size, null,
            MEDIA + "1797804071_AQADrjZrG62RQEl-.jpg",
            "«Читая, я становлюсь тысячью людьми, а оставаясь собой, я — только один.» — Герман Гессе",
        )
        add("oldschool", "ОлдСкул", "Прочитать 50 книг, изданных до 2000 года", R.drawable.ic_theme_history_edu, 50, oldCount)

        // Жанры
        GENRES.forEach { g ->
            val count = read.count { matchGenre(it.book, g.key) }
            add(
                "genre_${g.key}", g.title, g.description, g.iconRes, 50, count,
                g.key, g.imageUrl, g.quote,
            )
        }

        // Мейнстрим
        add(
            "dune", "Хроники Дюны", "Выдаётся тому, кто прошёл весь путь — от «Дюны» 1965 года до «Песчаных червей Дюны» — не пропустив ни одного тома цикла «Хроники Дюны». Приурочена к выходу фильма «Дюна» в 2027 году — не как награда за просмотр, а как напоминание: кино покажет три часа из восьмидесяти лет истории. Ты видел остальное.",
            R.drawable.ic_theme_explore, 7, dune, null,
            MEDIA + "1797962205_AQADZCtrG6AoUEl-.jpg",
            "«Я уже видел будущее. Оно шепчет песком»",
        )
        add(
            "hungry_games", "Сойка-пересмешница", "Прочитать цикл «Голодные игры»",
            R.drawable.ic_theme_favorite, 3, hunger, null,
            MEDIA + "1797962207_AQADZitrG6AoUEl-.jpg",
        )
        add(
            "witcher", "Ведьмак", "Прочитать цикл «Ведьмак» Анджея Сапковского",
            R.drawable.ic_theme_castle, 7, witcher, null,
            MEDIA + "1798489264_AQAD4yZrG8ogkUl-.jpg",
        )

        // Рекорды
        add("fast_big", "За сутки", "Прочитать в читалке книгу больше 300 страниц за 24 часа", R.drawable.ic_theme_rocket_launch, 1, if (fastBig) 1 else 0)
        add("night", "Ночной хулиган", "100 часов чтения в читалке с 22:00 до 6:00", R.drawable.ic_theme_dark_mode, 100, (nightSeconds / 3600).toInt())
        add("giant", "Книжный гигант", "Прочитать книгу объёмом больше 5000 страниц", R.drawable.ic_theme_science, 5000, maxPages.coerceAtMost(5000))
        add("proust", "Самый длинный роман", "Прочитать цикл «В поисках утраченного времени» Марселя Пруста", R.drawable.ic_theme_menu_book, 7, proust)

        return list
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
                a.id == "dune" -> isDune(book)
                a.id == "witcher" -> isWitcher(book)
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
