package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.*
import com.example.ui.ChatScreen
import com.example.ui.ChatViewModel
import com.example.ui.SplashScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private val chatViewModel: ChatViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                var splashFinished by remember { mutableStateOf(false) }

                if (!splashFinished) {
                    SplashScreen(onTimeout = { splashFinished = true })
                } else {
                    ChatScreen(viewModel = chatViewModel)
                }
            }
        }
    }
}
