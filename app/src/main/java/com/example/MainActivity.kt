package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.sihamalislam.quran.app.SihamAlIslamApplication
import com.sihamalislam.quran.core.navigation.SihamAlIslamRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as SihamAlIslamApplication).container
        setContent {
            SihamAlIslamRoot(appContainer = container)
        }
    }
}
