package com.sihamalislam.quran.app

import android.app.Application
import com.sihamalislam.quran.app.di.AppContainer

class SihamAlIslamApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
