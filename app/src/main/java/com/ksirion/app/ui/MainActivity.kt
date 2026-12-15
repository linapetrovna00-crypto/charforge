package com.ksirion.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.ksirion.app.KsirionApplication

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as KsirionApplication
        setContent {
            MaterialTheme {
                Surface {
                    KsirionApp(app)
                }
            }
        }
    }
}
