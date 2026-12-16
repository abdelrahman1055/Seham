package com.sihamalislam.quran.core.navigation

import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object SurahsRoute

@Serializable
data class ReaderRoute(
    val surahNumber: Int = 1,
    val ayahNumber: Int = 1
)

@Serializable
data object SearchRoute

@Serializable
data object AudioRoute

@Serializable
data object MemorizationRoute

@Serializable
data object SettingsRoute

@Serializable
data object PrayerTimesRoute

@Serializable
data object QiblaRoute

@Serializable
data object AdhkarRoute

@Serializable
data object TasbeehRoute
