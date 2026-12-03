package com.example.ecoeye

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.ecoeye.ui.EcoEyeApp
import com.example.ecoeye.ui.theme.EcoEyeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { EcoEyeTheme { EcoEyeApp() } }
    }
}
