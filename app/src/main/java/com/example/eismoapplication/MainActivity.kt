package com.example.eismoapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.eismoapplication.ui.navigation.EismoNavHost
import com.example.eismoapplication.ui.theme.EismoApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as EismoApplication).appContainer
        setContent {
            EismoApplicationTheme {
                EismoNavHost(appContainer = appContainer)
            }
        }
    }
}