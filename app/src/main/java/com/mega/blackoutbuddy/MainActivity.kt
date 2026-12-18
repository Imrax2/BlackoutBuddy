package com.mega.blackoutbuddy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.mega.blackoutbuddy.ui.BlackoutBuddyApp
import com.mega.blackoutbuddy.ui.theme.BlackoutTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BlackoutTheme { BlackoutBuddyApp() }
        }
    }
}
