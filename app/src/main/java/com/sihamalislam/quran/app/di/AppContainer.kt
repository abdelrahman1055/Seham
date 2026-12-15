package com.sihamalislam.quran.app.di

import android.content.Context
import com.sihamalislam.quran.core.data.integrity.AndroidQuranAssetSource
import com.sihamalislam.quran.core.data.integrity.QuranIntegrityVerifier
import com.sihamalislam.quran.core.data.preferences.ReadingPreferencesRepository
import com.sihamalislam.quran.core.data.repository.QuranRepository
import com.sihamalislam.quran.core.data.tafsir.AndroidTafsirAssetSource
import com.sihamalislam.quran.core.data.tafsir.TafsirRepository
import com.sihamalislam.quran.core.database.SihamDatabase
import com.sihamalislam.quran.features.audio.data.AudioPreferencesRepository
import com.sihamalislam.quran.features.audio.data.QuranAudioDownloadManager
import com.sihamalislam.quran.features.audio.player.QuranAudioController
import com.sihamalislam.quran.features.memorization.data.MemorizationRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: SihamDatabase by lazy {
        SihamDatabase.build(appContext)
    }

    val integrityVerifier: QuranIntegrityVerifier by lazy {
        QuranIntegrityVerifier(
            assetSource = AndroidQuranAssetSource(appContext.assets)
        )
    }

    val quranRepository: QuranRepository by lazy {
        QuranRepository(
            quranDao = database.quranDao(),
            verifier = integrityVerifier
        )
    }

    val tafsirRepository: TafsirRepository by lazy {
        TafsirRepository(
            assetSource = AndroidTafsirAssetSource(appContext.assets)
        )
    }

    val preferencesRepository: ReadingPreferencesRepository by lazy {
        ReadingPreferencesRepository(appContext)
    }

    val audioPreferencesRepository: AudioPreferencesRepository by lazy {
        AudioPreferencesRepository(appContext)
    }

    val audioDownloadManager: QuranAudioDownloadManager by lazy {
        QuranAudioDownloadManager(
            context = appContext,
            quranDao = database.quranDao()
        )
    }

    val audioController: QuranAudioController by lazy {
        QuranAudioController(
            context = appContext,
            quranRepository = quranRepository,
            audioPreferencesRepository = audioPreferencesRepository,
            downloadManager = audioDownloadManager,
            readingPreferencesRepository = preferencesRepository
        )
    }

    val memorizationRepository: MemorizationRepository by lazy {
        MemorizationRepository(
            memorizationDao = database.memorizationDao()
        )
    }
}
