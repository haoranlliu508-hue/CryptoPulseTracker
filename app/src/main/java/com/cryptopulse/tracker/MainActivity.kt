package com.cryptopulse.tracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cryptopulse.tracker.ui.screens.DashboardScreen
import com.cryptopulse.tracker.ui.theme.CryptoPulseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CryptoPulseTheme {
                DashboardScreen()
            }
        }
    }
}
