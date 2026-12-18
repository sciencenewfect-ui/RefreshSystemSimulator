package com.refreshsystem.simulator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme=darkColorScheme(
                background=Color(0xFF091321),surface=Color(0xFF142338),
                primary=Color(0xFF55E6D0),secondary=Color(0xFFFFC66D),
                onBackground=Color.White,onSurface=Color.White
            )) {
                Surface(Modifier.fillMaxSize(),color=Color(0xFF091321)) { NaturalOpenSystemLabScreen() }
            }
        }
    }
}