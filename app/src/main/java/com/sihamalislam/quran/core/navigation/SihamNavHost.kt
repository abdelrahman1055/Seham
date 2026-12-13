package com.sihamalislam.quran.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.sihamalislam.quran.app.di.AppContainer
import com.sihamalislam.quran.core.design.i18n.LocalAppStrings
import com.sihamalislam.quran.core.design.i18n.stringsFor
import com.sihamalislam.quran.core.design.theme.SihamTheme
import com.sihamalislam.quran.core.domain.model.AppLanguage
import com.sihamalislam.quran.core.domain.model.ReadingPreferences
import com.sihamalislam.quran.features.audio.AudioScreen
import com.sihamalislam.quran.features.audio.AudioViewModel
import com.sihamalislam.quran.features.home.HomeScreen
import com.sihamalislam.quran.features.home.HomeViewModel
import com.sihamalislam.quran.features.memorization.MemorizationScreen
import com.sihamalislam.quran.features.memorization.MemorizationViewModel
import com.sihamalislam.quran.features.quran.ModernReaderScreen
import com.sihamalislam.quran.features.quran.ModernReaderViewModel
import com.sihamalislam.quran.features.search.SearchScreen
import com.sihamalislam.quran.features.search.SearchViewModel
import com.sihamalislam.quran.features.settings.SettingsScreen
import com.sihamalislam.quran.features.settings.SettingsViewModel

@Composable
fun SihamAlIslamRoot(
    appContainer: AppContainer,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val preferences by appContainer.preferencesRepository.preferences
        .collectAsStateWithLifecycle(initialValue = ReadingPreferences())
    val layoutDirection = if (preferences.appLanguage == AppLanguage.ENGLISH) {
        LayoutDirection.Ltr
    } else {
        LayoutDirection.Rtl
    }
    val appStrings = stringsFor(preferences.appLanguage)

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppStrings provides appStrings
    ) {
        SihamTheme(themeMode = preferences.themeMode) {
            NavHost(
                navController = navController,
                startDestination = HomeRoute,
                modifier = modifier
            ) {
                composable<HomeRoute> {
                    val homeViewModel: HomeViewModel = viewModel(
                        factory = HomeViewModel.Factory(
                            quranRepository = appContainer.quranRepository,
                            preferencesRepository = appContainer.preferencesRepository,
                            memorizationRepository = appContainer.memorizationRepository
                        )
                    )
                    HomeScreen(
                        viewModel = homeViewModel,
                        onOpenReader = { surah, ayah ->
                            navController.navigate(ReaderRoute(surahNumber = surah, ayahNumber = ayah))
                        },
                        onOpenSearch = {
                            navController.navigate(SearchRoute)
                        },
                        onOpenAudio = {
                            navController.navigate(AudioRoute)
                        },
                        onOpenMemorization = {
                            navController.navigate(MemorizationRoute)
                        },
                        onOpenSettings = {
                            navController.navigate(SettingsRoute)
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
                            preferencesRepository = appContainer.preferencesRepository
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
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable<SettingsRoute> {
                    val appContext = LocalContext.current.applicationContext
                    val settingsViewModel: SettingsViewModel = viewModel(
                        factory = SettingsViewModel.Factory(
                            appContext = appContext,
                            preferencesRepository = appContainer.preferencesRepository
                        )
                    )
                    SettingsScreen(
                        viewModel = settingsViewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
