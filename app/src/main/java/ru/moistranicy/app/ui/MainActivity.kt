@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ru.moistranicy.app.ui

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color as CColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import android.Manifest
import android.content.Intent
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import android.os.Build
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import ru.moistranicy.app.data.AuthorStats
import ru.moistranicy.app.data.KnownAuthors
import ru.moistranicy.app.data.RecBlock
import ru.moistranicy.app.data.Account
import ru.moistranicy.app.data.SyncManager
import ru.moistranicy.app.data.SocialSync
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import ru.moistranicy.app.data.CycleCheckWorker
import ru.moistranicy.app.data.CycleRepository
import ru.moistranicy.app.data.Notifier
import ru.moistranicy.app.data.ReadStatus
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ru.moistranicy.app.data.AppPrefs
import ru.moistranicy.app.data.ShelfRepository

val NoInsets = WindowInsets(0, 0, 0, 0)

/** Высота нижней «капсулы» вместе с отступом снизу (без системной панели навигации). */
val BAR_HEIGHT = 84.dp

/** Сколько места снизу занимает «капсула»: на столько списки отступают от низа экрана. */
val LocalBarSpace = androidx.compose.runtime.compositionLocalOf { 0.dp }

@Composable
fun barSpace(): androidx.compose.ui.unit.Dp = LocalBarSpace.current

/** Счётчики «сбросов» вкладок: экраны прокручиваются к началу, когда значение меняется. */
object TabReset {
    val nonces = mutableStateMapOf<String, Int>()
    fun bump(route: String) { nonces[route] = (nonces[route] ?: 0) + 1 }
}

class MainActivity : ComponentActivity() {
    /** Вкладка, которую нужно открыть (например, из уведомления). */
    private val openRequest = mutableStateOf<String?>(null)
    /** Файл книги, открытый через «Открыть с помощью» — импортируем в читалку. */
    private val importUri = mutableStateOf<android.net.Uri?>(null)

    private fun takeBook(i: Intent?) {
        if (i?.action == Intent.ACTION_VIEW && i.data != null) importUri.value = i.data
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppPrefs.init(applicationContext)
        ShelfRepository.init(applicationContext)
        CycleRepository.init(applicationContext)
        ru.moistranicy.app.data.LangCache.init(applicationContext)
        ru.moistranicy.app.data.reader.Library.init(applicationContext)
        ru.moistranicy.app.data.reader.Opds.init(applicationContext)
        ru.moistranicy.app.data.reader.ReaderPrefs.init(applicationContext)
        ru.moistranicy.app.data.reader.ReadingStats.init(applicationContext)
        AuthorStats.init(applicationContext)
        KnownAuthors.init(applicationContext)
        RecBlock.init(applicationContext)
        Account.init(applicationContext)
        SocialSync.init(applicationContext)
        SyncManager.syncInBackground()
        CycleRepository.refreshOutdatedInBackground()
        CycleRepository.checkLanguagesInBackground()
        ShelfRepository.repairSeriesInBackground()
        SocialSync.pushInBackground()
        Notifier.ensureChannel(applicationContext)
        CycleCheckWorker.schedule(applicationContext)
        openRequest.value = intent?.getStringExtra(Notifier.EXTRA_OPEN)
        takeBook(intent)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                val dark = isAppDark()
                DisposableEffect(dark) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                        navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    )
                    onDispose {}
                }
                AppRoot(openRequest.value, { openRequest.value = null }, importUri.value) { importUri.value = null }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        KnownAuthors.flush()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openRequest.value = intent.getStringExtra(Notifier.EXTRA_OPEN)
        takeBook(intent)
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector?, val res: Int? = null)

private val tabs = listOf(
    Tab("shelf", "Полка", null, ru.moistranicy.app.R.drawable.ic_bookshelf),
    Tab("recs", "Рекомендации", Icons.Filled.ThumbUp),
    Tab("search", "Поиск", Icons.Filled.Search),
    Tab("profile", "Профиль", Icons.Filled.Person),
)

fun NavHostController.openBook(id: String) = navigate("book/$id")
fun NavHostController.openAuthor(id: String) = navigate("author/$id")
fun NavHostController.openUser(id: String) = navigate("user/$id")

@Composable
fun AppRoot(
    openRequest: String?,
    onOpenHandled: () -> Unit,
    importUri: android.net.Uri? = null,
    onImportHandled: () -> Unit = {},
) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    // вкладка, на которой пользователь сейчас (в том числе на вложенных экранах)
    var currentTab by remember { mutableStateOf("shelf") }
    LaunchedEffect(route) {
        val r = route
        if (r != null && tabs.any { it.route == r }) currentTab = r
    }
    val cycles by CycleRepository.cycles.collectAsState()
    val newCount = cycles.values.sumOf { it.newIds.size }
    val context = LocalContext.current

    fun goTab(r: String) {
        val top = nav.currentBackStackEntry?.destination?.route
        // с вложенного экрана (читалка, OPDS) не сохраняем его в стек вкладки,
        // иначе при возврате на вкладку он откроется снова
        val fromNested = top != null && tabs.none { it.route == top }
        nav.navigate(r) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = !fromNested }
            launchSingleTop = true
            restoreState = !fromNested
        }
    }

    LaunchedEffect(openRequest) {
        if (openRequest == "cycles") {
            ShelfUi.tab = ReadStatus.WANT.ordinal
            goTab("shelf")
            currentTab = "shelf"
        }
        // служебные переходы (используются при съёмке скриншотов): tab:<вкладка>, shelf:<статус>, book:<id>, author:<id>
        when {
            openRequest == null -> {}
            openRequest.startsWith("tab:") -> openRequest.removePrefix("tab:").let { goTab(it); currentTab = it }
            openRequest.startsWith("shelf:") -> {
                ReadStatus.entries.firstOrNull { it.name == openRequest.removePrefix("shelf:") }?.let { ShelfUi.tab = it.ordinal }
                goTab("shelf"); currentTab = "shelf"
            }
            openRequest.startsWith("book:") -> nav.openBook(openRequest.removePrefix("book:"))
            openRequest.startsWith("author:") -> nav.openAuthor(openRequest.removePrefix("author:"))
            openRequest.startsWith("route:") -> nav.navigate(openRequest.removePrefix("route:"))
        }
        if (openRequest != null) onOpenHandled()
    }

    // книга, открытая через «Открыть с помощью», — в библиотеку и сразу в читалку
    var importError by remember { mutableStateOf<String?>(null) }
    val importScope = androidx.compose.runtime.rememberCoroutineScope()
    LaunchedEffect(importUri) {
        val u = importUri ?: return@LaunchedEffect
        // импорт — в своей корутине: сброс importUri не должен его отменять
        importScope.launch {
            try {
                val b = ru.moistranicy.app.data.reader.BookImporter.import(context, u)
                nav.navigate("reader/${b.id}")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                importError = e.message ?: "Не удалось открыть книгу"
            }
        }
        onImportHandled()
    }
    importError?.let { msg ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { importError = null },
            title = { Text("Книга не открылась") },
            text = { Text(msg) },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { importError = null }) { Text("Понятно") } },
        )
    }
    /** Кнопка-логотип: последняя книга на месте остановки, без книг — библиотека. */
    fun openReader() {
        ReaderUi.menu = false
        val last = ru.moistranicy.app.data.reader.Library.lastOpened()
            ?: ru.moistranicy.app.data.reader.Library.books.value.values.maxByOrNull { it.addedAt }
        nav.navigate(if (last != null) "reader/${last.id}" else "library") { launchSingleTop = true }
    }
    val inReader = route?.startsWith("reader/") == true

    // Разрешение на уведомления спрашиваем, когда появился первый отслеживаемый цикл
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val hasCycles = cycles.isNotEmpty()
    LaunchedEffect(hasCycles) {
        if (hasCycles && Build.VERSION.SDK_INT >= 33 && !Notifier.canNotify(context)) {
            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    CompositionLocalProvider(LocalOpenProfile provides null) { // соцфункции пока отключены
    Scaffold(
        contentWindowInsets = NoInsets,
    ) { pad ->
        // нижняя «капсула» висит поверх страницы: по бокам и сквозь неё видно содержимое,
        // а списки получают отступ снизу barSpace(), чтобы последние строки не прятались под ней
        val showBar = !inReader || ReaderUi.menu
        val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        CompositionLocalProvider(LocalBarSpace provides if (showBar) BAR_HEIGHT + navInset else 0.dp) {
        Box(Modifier.fillMaxSize()) {
        // свайп влево / вправо на главных разделах переключает соседний раздел (Полка ↔ Авторы ↔ …);
        // горизонтальные прокрутки и звёзды оценки внутри экранов забирают жест себе раньше
        val swipeTab = tabs.indexOfFirst { it.route == route }
        val swipeModifier = if (swipeTab < 0) Modifier else Modifier.pointerInput(swipeTab) {
            val threshold = 72.dp.toPx()
            var total = 0f
            detectHorizontalDragGestures(
                onDragStart = { total = 0f },
                onDragEnd = {
                    val target = when {
                        total <= -threshold -> swipeTab + 1
                        total >= threshold -> swipeTab - 1
                        else -> -1
                    }
                    tabs.getOrNull(target)?.let { t -> goTab(t.route); currentTab = t.route }
                },
            ) { change, dx ->
                change.consume()
                total += dx
            }
        }
        // переход между главными разделами — сдвигом в сторону соседнего раздела;
        // остальные экраны (книга, автор…) появляются плавным проявлением
        fun tabIdx(r: String?) = tabs.indexOfFirst { it.route == r }
        fun dir(from: String?, to: String?): Int {
            val a = tabIdx(from); val b = tabIdx(to)
            return if (a < 0 || b < 0 || a == b) 0 else if (b > a) 1 else -1
        }
        val slide = androidx.compose.animation.core.tween<androidx.compose.ui.unit.IntOffset>(260)
        val fade = androidx.compose.animation.core.tween<Float>(200)
        NavHost(
            nav, startDestination = "shelf", modifier = Modifier.padding(top = pad.calculateTopPadding()).then(swipeModifier),
            enterTransition = {
                when (val d = dir(initialState.destination.route, targetState.destination.route)) {
                    0 -> androidx.compose.animation.fadeIn(fade)
                    else -> androidx.compose.animation.slideInHorizontally(slide) { w -> d * w }
                }
            },
            exitTransition = {
                when (val d = dir(initialState.destination.route, targetState.destination.route)) {
                    0 -> androidx.compose.animation.fadeOut(fade)
                    else -> androidx.compose.animation.slideOutHorizontally(slide) { w -> -d * w }
                }
            },
            popEnterTransition = { androidx.compose.animation.fadeIn(fade) },
            popExitTransition = { androidx.compose.animation.fadeOut(fade) },
        ) {
            composable("shelf") {
                ShelfScreen(
                    onBook = { nav.openBook(it) },
                    onAuthor = { nav.openAuthor(it) },
                    onSearch = { goTab("search"); currentTab = "search" },
                    onRead = { nav.navigate("reader/$it") },
                    onOpds = { nav.navigate("opds") },
                )
            }
            composable("opds") {
                OpdsScreen(onBack = { nav.popBackStack() }, onOpenBook = { id -> nav.navigate("reader/$id") })
            }
            composable("opds/search/{q}?a={a}") { e ->
                OpdsScreen(
                    onBack = { nav.popBackStack() },
                    onOpenBook = { id -> nav.navigate("reader/$id") },
                    initialQuery = e.arguments?.getString("q"),
                    initialAuthor = e.arguments?.getString("a"),
                )
            }
            composable("library") {
                LibraryScreen(
                    onBack = { nav.popBackStack() },
                    onOpen = { id -> nav.navigate("reader/$id") { popUpTo("library") { inclusive = true } } },
                )
            }
            composable("reader/{id}") { e ->
                ReaderScreen(
                    bookId = e.arguments?.getString("id").orEmpty(),
                    onBack = { nav.popBackStack() },
                    onLibrary = { nav.navigate("library") },
                    onShelfBook = { nav.openBook(it) },
                )
            }
            composable("authors") {
                AuthorsCloudScreen(
                    onAuthor = { nav.openAuthor(it) },
                    onGenre = {
                        showRecsForGenre(it)
                        goTab("recs")
                    },
                )
            }
            composable("recs") { RecommendationsScreen(onBook = { nav.openBook(it) }) }
            composable("feed") {
                FeedScreen(
                    onBook = { nav.openBook(it) },
                    onUser = { nav.openUser(it) },
                    onPeople = { nav.navigate("people") },
                    onProfile = { nav.navigate("profile") },
                )
            }
            composable("people") { PeopleScreen(onBack = { nav.popBackStack() }, onUser = { nav.openUser(it) }) }
            composable("user/{id}") { e ->
                UserScreen(
                    id = e.arguments?.getString("id").orEmpty(),
                    onBack = { nav.popBackStack() },
                    onBook = { nav.openBook(it) },
                    onUser = { nav.openUser(it) },
                )
            }
            composable("search") {
                SearchScreen(onBook = { nav.openBook(it) }, onAuthor = { nav.openAuthor(it) })
            }
            composable("profile") {
                ProfileScreen(
                    onBook = { nav.openBook(it) },
                    onUser = { nav.openUser(it) },
                    onPeople = { nav.navigate("people") },
                    onAuthor = { nav.openAuthor(it) },
                    onGenre = {
                        showRecsForGenre(it)
                        goTab("recs")
                    },
                    onOpds = { nav.navigate("opds") },
                    onShelf = { st ->
                        ShelfUi.tab = st.ordinal
                        goTab("shelf")
                        currentTab = "shelf"
                    },
                )
            }
            composable("book/{id}") { e ->
                BookScreen(
                    id = e.arguments?.getString("id").orEmpty(),
                    onBack = { nav.popBackStack() },
                    onBook = { nav.openBook(it) },
                    onAuthor = { nav.openAuthor(it) },
                    onRead = { nav.navigate("reader/$it") },
                    onOpdsSearch = { q, a -> nav.navigate("opds/search/" + android.net.Uri.encode(q) + "?a=" + android.net.Uri.encode(a)) },
                )
            }
            composable("author/{id}") { e ->
                AuthorScreen(
                    id = e.arguments?.getString("id").orEmpty(),
                    onBack = { nav.popBackStack() },
                    onBook = { nav.openBook(it) },
                )
            }
        }
        Box(Modifier.align(Alignment.BottomCenter)) {
            if (!inReader || ReaderUi.menu) {
                fun onTab(t: Tab) {
                    val same = currentTab == t.route
                    currentTab = t.route
                    if (same) {
                        // повторное нажатие: сбросить вкладку к начальной странице
                        when (t.route) {
                            "search" -> resetSearch()
                            "shelf" -> ShelfUi.reset()
                            "recs" -> resetRecsFilters()
                        }
                        TabReset.bump(t.route)
                        nav.navigate(t.route) {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = false }
                            launchSingleTop = true
                            restoreState = false
                        }
                    } else {
                        goTab(t.route)
                    }
                }
                FloatingTabBar(
                    selected = currentTab,
                    newCount = newCount,
                    onTab = ::onTab,
                    onReader = { openReader() },
                )
            }
        }
        }
        }
    }
    }
}


/**
 * Нижняя панель-«капсула»: висит над страницей (чуть прозрачная), без подписей.
 * Выбранный раздел подсвечивается фоном, который раздвигается от центра к краям.
 * По центру — круглая кнопка читалки, чуть выше капсулы. Вошли в Яндекс — вместо значка профиля аватар.
 */
@Composable
private fun FloatingTabBar(selected: String?, newCount: Int, onTab: (Tab) -> Unit, onReader: () -> Unit) {
    val dark = isAppDark()
    val barColor = (if (dark) CColor(0xFF242130) else CColor.White).copy(alpha = 0.9f)
    val border = if (dark) CColor(0x22FFFFFF) else CColor(0x14000000)
    val pill = androidx.compose.foundation.shape.RoundedCornerShape(50)
    val circle = androidx.compose.foundation.shape.CircleShape
    val avatar = ru.moistranicy.app.data.Account.avatarUrl.takeIf { ru.moistranicy.app.data.Account.isLoggedIn }
    Box(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp).padding(bottom = 8.dp).height(BAR_HEIGHT - 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.fillMaxWidth().height(60.dp)
                .shadow(6.dp, pill, ambientColor = CColor(0x33000000), spotColor = CColor(0x33000000))
                .clip(pill).background(barColor)
                .border(1.dp, border, pill)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { i, t ->
                if (i == 2) Spacer(Modifier.width(78.dp))
                val on = selected == t.route
                // фон выбранного раздела раздвигается от центра к краям
                val grow by androidx.compose.animation.core.animateFloatAsState(
                    if (on) 1f else 0f,
                    androidx.compose.animation.core.tween(280, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                    label = "tabBg",
                )
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val pressScale by androidx.compose.animation.core.animateFloatAsState(
                    if (pressed) 0.82f else 1f,
                    androidx.compose.animation.core.tween(110),
                    label = "tabPress",
                )
                val selectScale by androidx.compose.animation.core.animateFloatAsState(
                    if (on) 1.08f else 1f,
                    androidx.compose.animation.core.spring(dampingRatio = 0.45f, stiffness = 500f),
                    label = "tabSelect",
                )
                Box(
                    Modifier.weight(1f).fillMaxHeight()
                        .clickable(interactionSource = interaction, indication = null) { onTab(t) }
                        .semantics { contentDescription = t.label },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.size(width = 58.dp, height = 42.dp)
                            .graphicsLayer { scaleX = grow; alpha = grow }
                            .clip(pill)
                            .background(Violet.copy(alpha = if (dark) 0.32f else 0.16f)),
                    )
                    val tint = if (on) Violet else MaterialTheme.colorScheme.onSurfaceVariant
                    val icon: @Composable () -> Unit = {
                        when {
                            t.route == "profile" && avatar != null -> coil.compose.AsyncImage(
                                avatar, null, contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                modifier = Modifier.size(28.dp).clip(circle)
                                    .border(if (on) 2.dp else 0.dp, if (on) Violet else CColor.Transparent, circle),
                            )
                            t.res != null -> Icon(androidx.compose.ui.res.painterResource(t.res), null, tint = tint, modifier = Modifier.size(25.dp))
                            else -> Icon(t.icon!!, null, tint = tint, modifier = Modifier.size(25.dp))
                        }
                    }
                    Box(Modifier.graphicsLayer { scaleX = pressScale * selectScale; scaleY = pressScale * selectScale }) {
                        if (t.route == "shelf" && newCount > 0) BadgedBox(badge = { Badge { Text("$newCount") } }) { icon() } else icon()
                    }
                }
            }
        }
        // кнопка читалки: фиолетовый круг с книгой в белом ободке, чуть выше капсулы
        Box(
            Modifier.size(70.dp)
                .shadow(8.dp, circle, ambientColor = CColor(0x40000000), spotColor = CColor(0x40000000))
                .clip(circle).background(CColor.White)
                .clickable(onClick = onReader)
                .semantics { contentDescription = "Читалка" },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(60.dp).clip(circle)) {
                androidx.compose.foundation.Image(
                    androidx.compose.ui.res.painterResource(ru.moistranicy.app.R.drawable.ic_launcher_background), null,
                    modifier = Modifier.matchParentSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                )
                androidx.compose.foundation.Image(
                    androidx.compose.ui.res.painterResource(ru.moistranicy.app.R.drawable.ic_launcher_foreground), null,
                    modifier = Modifier.matchParentSize().scale(1.45f), contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                )
            }
        }
    }
}
