package com.example.composegame

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.composegame.ui.theme.ComposeGameTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        setContent {
            ComposeGameTheme(darkTheme = false, dynamicColor = false) { App() }
        }
    }
}

@Composable
fun App() {
    val context = LocalContext.current
    val saved = remember { SavedGame(context.applicationContext) }
    var inGame by rememberSaveable { mutableStateOf(saved.load() != null) }
    if (inGame) {
        GameScreen(saved, onExit = { saved.clear(); inGame = false })
    } else {
        TitleScreen(onStart = { inGame = true })
    }
}
