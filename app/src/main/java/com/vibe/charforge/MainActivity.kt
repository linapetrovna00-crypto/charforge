package com.vibe.charforge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.vibe.charforge.data.Repository
import com.vibe.charforge.ui.AppNav
import com.vibe.charforge.ui.theme.CharForgeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Repository.init(this)
        enableEdgeToEdge()
        setContent {
            CharForgeTheme {
                AppNav()
            }
        }
    }
}
