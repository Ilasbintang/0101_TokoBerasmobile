package com.example.tokoberas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.tokoberas.ui.theme.TokoBerasTheme
import com.example.tokoberas.uicontroller.TokoBerasApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TokoBerasTheme {
                Surface(modifier = Modifier.fillMaxSize()) { TokoBerasApp() }
            }
        }
    }
}
