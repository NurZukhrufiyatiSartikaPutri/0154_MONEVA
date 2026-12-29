package com.example.moneva

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.example.moneva.ui.navigation.MonevaNavHost
import com.example.moneva.ui.theme.MONEVATheme

class MainActivity : ComponentActivity() {
    private val localNetworkPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestLocalNetworkPermissionIfNeeded()
        val appContainer = (application as MonevaApplication).container
        setContent {
            MONEVATheme {
                MonevaNavHost(container = appContainer)
            }
        }
    }

    private fun requestLocalNetworkPermissionIfNeeded() {
        if (BuildConfig.DEBUG && Build.VERSION.SDK_INT >= 37) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                LOCAL_NETWORK_PERMISSION
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                localNetworkPermissionLauncher.launch(LOCAL_NETWORK_PERMISSION)
            }
        }
    }

    private companion object {
        const val LOCAL_NETWORK_PERMISSION = "android.permission.ACCESS_LOCAL_NETWORK"
    }
}
