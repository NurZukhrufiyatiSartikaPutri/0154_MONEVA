package com.example.moneva

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.moneva.ui.navigation.MonevaNavHost
import com.example.moneva.ui.theme.MONEVATheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as MonevaApplication).container
        setContent {
            MONEVATheme {
                MonevaNavHost(container = appContainer)
            }
        }
    }
}
