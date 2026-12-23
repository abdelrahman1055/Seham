package com.sihamalislam.quran.core.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import com.sihamalislam.quran.app.di.AppContainer
import com.sihamalislam.quran.core.design.i18n.LocalAppStrings
import com.sihamalislam.quran.core.design.i18n.stringsFor
import com.sihamalislam.quran.core.design.theme.SihamTheme
import com.sihamalislam.quran.core.design.theme.rememberEffectiveThemeMode
import com.sihamalislam.quran.core.domain.model.AppLanguage
import com.sihamalislam.quran.core.domain.model.ReadingPreferences
import com.sihamalislam.quran.features.audio.AudioScreen
import com.sihamalislam.quran.features.audio.AudioViewModel
import com.sihamalislam.quran.features.home.HomeScreen
import com.sihamalislam.quran.features.home.HomeViewModel
import com.sihamalislam.quran.features.home.SurahsScreen
import com.sihamalislam.quran.features.memorization.MemorizationScreen
import com.sihamalislam.quran.features.memorization.MemorizationViewModel
import com.sihamalislam.quran.features.prayer.domain.model.PrayerPreferences
import com.sihamalislam.quran.features.quran.ModernReaderScreen
import com.sihamalislam.quran.features.quran.ModernReaderViewModel
import com.sihamalislam.quran.features.search.SearchScreen
import com.sihamalislam.quran.features.search.SearchViewModel
import com.sihamalislam.quran.features.settings.SettingsScreen
import com.sihamalislam.quran.features.settings.SettingsViewModel

private data class BottomNavItem(
    val route: Any,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun SihamAlIslamRoot(
    appContainer: AppContainer,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val preferences by appContainer.preferencesRepository.preferences
        .collectAsStateWithLifecycle(initialValue = ReadingPreferences())
    // تفضيلات الصلاة تُقرأ هنا لأن الوضع الليلي التلقائي يعتمد على مواقيت المغرب والفجر.
    val prayerPreferences by appContainer.prayerPreferencesRepository.preferences
        .collectAsStateWithLifecycle(initialValue = PrayerPreferences())
    val appStrings = stringsFor(preferences.appLanguage)
    val layoutDirection = if (preferences.appLanguage == AppLanguage.ENGLISH) {
        LayoutDirection.Ltr
    } else {
        LayoutDirection.Rtl
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showBottomBar = currentDestination == null ||
        currentDestination.hasRoute<HomeRoute>() ||
        currentDestination.hasRoute<SurahsRoute>() ||
        currentDestination.hasRoute<MemorizationRoute>() ||
        currentDestination.hasRoute<SettingsRoute>()

    val bottomItems = listOf(
        BottomNavItem(HomeRoute, appStrings.navHome, Icons.Rounded.Home, "nav_tab_home"),
        BottomNavItem(SurahsRoute, appStrings.navSurahs, Icons.AutoMirrored.Rounded.MenuBook, "nav_tab_surahs"),
        BottomNavItem(MemorizationRoute, appStrings.navMemorization, Icons.Rounded.School, "nav_tab_memorization"),
        BottomNavItem(SettingsRoute, appStrings.navSettings, Icons.Rounded.Settings, "nav_tab_settings")
    )

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo<HomeRoute> {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppStrings provides appStrings
    ) {
        // المظهر الفعّال: الوضع التلقائي بين المغرب والفجر إن كان مفعّلاً والمظهر على «النظام»،
        // وإلا يبقى اختيار المستخدم اليدوي كما هو.
        SihamTheme(
            themeMode = rememberEffectiveThemeMode(
                themeMode = preferences.themeMode,
                prayerPreferences = prayerPreferences
            )
        ) {
            Scaffold(
                modifier = modifier.fillMaxSize(),
                contentWindowInsets = if (showBottomBar) WindowInsets.safeDrawing else WindowInsets(0, 0, 0, 0),
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    if (showBottomBar) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            modifier = Modifier.testTag("main_bottom_navigation_bar")
                        ) {
                            bottomItems.forEach { item ->
                                val selected = when (item.route) {
                                    is HomeRoute -> currentDestination?.hasRoute<HomeRoute>() == true || currentDestination == null
                                    is SurahsRoute -> currentDestination?.hasRoute<SurahsRoute>() == true
                                    is MemorizationRoute -> currentDestination?.hasRoute<MemorizationRoute>() == true
                                    is SettingsRoute -> currentDestination?.hasRoute<SettingsRoute>() == true
                                    else -> false
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(item.route) },
                                    modifier = Modifier.testTag(item.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )
                            }
                        }
                    }
                }
            ) { rootPadding ->
                NavHost(
                    navController = navController,
                    startDestination = HomeRoute,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(rootPadding),
                    enterTransition = { fadeIn(animationSpec = tween(200)) },
                    exitTransition = { fadeOut(animationSpec = tween(200)) },
                    popEnterTransition = { fadeIn(animationSpec = tween(200)) },
                    popExitTransition = { fadeOut(animationSpec = tween(200)) }
                ) {
                    composable<HomeRoute> {
                        val homeViewModel: HomeViewModel = viewModel(
                            factory = HomeViewModel.Factory(
                                quranRepository = appContainer.quranRepository,
                                preferencesRepository = appContainer.preferencesRepository,
                                memorizationRepository = appContainer.memorizationRepository
                            )
                        )
                        val appContext = LocalContext.current.applicationContext
                        val prayerViewModel: com.sihamalislam.quran.features.prayer.ui.PrayerTimesViewModel = viewModel(
                            factory = com.sihamalislam.quran.features.prayer.ui.PrayerTimesViewModel.Factory(
                                preferencesRepository = appContainer.prayerPreferencesRepository,
                                appContext = appContext
                            )
                        )
                        HomeScreen(
                            viewModel = homeViewModel,
                            prayerViewModel = prayerViewModel,
                            onOpenReader = { surah, ayah ->
                                navController.navigate(ReaderRoute(surahNumber = surah, ayahNumber = ayah))
                            },
                            onOpenSurahs = {
                                navigateTopLevel(SurahsRoute)
                            },
                            onOpenSearch = {
                                navController.navigate(SearchRoute)
                            },
                            onOpenAudio = {
                                navController.navigate(AudioRoute)
                            },
                            onOpenMemorization = {
                                navigateTopLevel(MemorizationRoute)
                            },
                            onOpenSettings = {
                                navigateTopLevel(SettingsRoute)
                            },
                            onOpenPrayerTimes = {
                                navController.navigate(PrayerTimesRoute)
                            },
                            onOpenQibla = {
                                navController.navigate(QiblaRoute)
                            },
                            onOpenAdhkar = {
                                navController.navigate(AdhkarRoute)
                            },
                            onOpenTasbeeh = {
                                navController.navigate(TasbeehRoute)
                            }
                        )
                    }

                    composable<SurahsRoute> {
                        val surahsViewModel: HomeViewModel = viewModel(
                            factory = HomeViewModel.Factory(
                                quranRepository = appContainer.quranRepository,
                                preferencesRepository = appContainer.preferencesRepository,
                                memorizationRepository = appContainer.memorizationRepository
                            )
                        )
                        SurahsScreen(
                            viewModel = surahsViewModel,
                            onNavigateBack = { navigateTopLevel(HomeRoute) },
                            onOpenReader = { surah, ayah ->
                                navController.navigate(ReaderRoute(surahNumber = surah, ayahNumber = ayah))
                            }
                        )
                    }

                    composable<ReaderRoute> { backStackEntry ->
                        val route = backStackEntry.toRoute<ReaderRoute>()
                        val readerViewModel: ModernReaderViewModel = viewModel(
                            key = "reader_${route.surahNumber}_${route.ayahNumber}",
                            factory = ModernReaderViewModel.Factory(
                                initialSurahNumber = route.surahNumber,
                                initialAyahNumber = route.ayahNumber,
                                quranRepository = appContainer.quranRepository,
                                preferencesRepository = appContainer.preferencesRepository,
                                audioController = appContainer.audioController,
                                tafsirRepository = appContainer.tafsirRepository
                            )
                        )
                        ModernReaderScreen(
                            viewModel = readerViewModel,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable<SearchRoute> {
                        val searchViewModel: SearchViewModel = viewModel(
                            factory = SearchViewModel.Factory(
                                quranRepository = appContainer.quranRepository
                            )
                        )
                        SearchScreen(
                            viewModel = searchViewModel,
                            onNavigateBack = { navController.popBackStack() },
                            onOpenResultInReader = { surah, ayah ->
                                navController.navigate(ReaderRoute(surahNumber = surah, ayahNumber = ayah))
                            }
                        )
                    }

                    composable<AudioRoute> {
                        val audioViewModel: AudioViewModel = viewModel(
                            factory = AudioViewModel.Factory(
                                quranRepository = appContainer.quranRepository,
                                audioController = appContainer.audioController,
                                downloadManager = appContainer.audioDownloadManager
                            )
                        )
                        AudioScreen(
                            viewModel = audioViewModel,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable<MemorizationRoute> {
                        val memorizationViewModel: MemorizationViewModel = viewModel(
                            factory = MemorizationViewModel.Factory(
                                quranRepository = appContainer.quranRepository,
                                memorizationRepository = appContainer.memorizationRepository,
                                audioPreferencesRepository = appContainer.audioPreferencesRepository,
                                audioController = appContainer.audioController
                            )
                        )
                        MemorizationScreen(
                            viewModel = memorizationViewModel,
                            onNavigateBack = {
                                if (!navController.popBackStack()) {
                                    navigateTopLevel(HomeRoute)
                                }
                            }
                        )
                    }

                    composable<SettingsRoute> {
                        val appContext = LocalContext.current.applicationContext
                        val settingsViewModel: SettingsViewModel = viewModel(
                            factory = SettingsViewModel.Factory(
                                appContext = appContext,
                                preferencesRepository = appContainer.preferencesRepository,
                                audioPreferencesRepository = appContainer.audioPreferencesRepository,
                                audioController = appContainer.audioController,
                                prayerPreferencesRepository = appContainer.prayerPreferencesRepository
                            )
                        )
                        SettingsScreen(
                            viewModel = settingsViewModel,
                            onNavigateBack = {
                                if (!navController.popBackStack()) {
                                    navigateTopLevel(HomeRoute)
                                }
                            }
                        )
                    }

                    composable<PrayerTimesRoute>(
                        deepLinks = listOf(
                            navDeepLink { uriPattern = "siham://prayer-times" }
                        )
                    ) {
                        val appContext = LocalContext.current.applicationContext
                        val prayerViewModel: com.sihamalislam.quran.features.prayer.ui.PrayerTimesViewModel = viewModel(
                            factory = com.sihamalislam.quran.features.prayer.ui.PrayerTimesViewModel.Factory(
                                preferencesRepository = appContainer.prayerPreferencesRepository,
                                appContext = appContext
                            )
                        )
                        com.sihamalislam.quran.features.prayer.ui.PrayerTimesScreen(
                            viewModel = prayerViewModel,
                            onNavigateBack = { navController.popBackStack() },
                            onOpenQibla = { navController.navigate(QiblaRoute) }
                        )
                    }

                    composable<QiblaRoute> {
                        val appContext = LocalContext.current.applicationContext
                        val qiblaViewModel: com.sihamalislam.quran.features.qibla.ui.QiblaViewModel = viewModel(
                            factory = com.sihamalislam.quran.features.qibla.ui.QiblaViewModel.Factory(
                                preferencesRepository = appContainer.prayerPreferencesRepository,
                                sensorManager = appContainer.qiblaSensorManager,
                                appContext = appContext
                            )
                        )
                        com.sihamalislam.quran.features.qibla.ui.QiblaScreen(
                            viewModel = qiblaViewModel,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable<AdhkarRoute> {
                        val adhkarViewModel: com.sihamalislam.quran.features.adhkar.ui.AdhkarViewModel = viewModel(
                            factory = com.sihamalislam.quran.features.adhkar.ui.AdhkarViewModel.Factory(
                                repository = appContainer.adhkarRepository
                            )
                        )
                        com.sihamalislam.quran.features.adhkar.ui.AdhkarScreen(
                            viewModel = adhkarViewModel,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable<TasbeehRoute> {
                        val tasbeehViewModel: com.sihamalislam.quran.features.tasbeeh.ui.TasbeehViewModel = viewModel(
                            factory = com.sihamalislam.quran.features.tasbeeh.ui.TasbeehViewModel.Factory(
                                repository = appContainer.tasbeehPreferencesRepository
                            )
                        )
                        com.sihamalislam.quran.features.tasbeeh.ui.TasbeehScreen(
                            viewModel = tasbeehViewModel,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
