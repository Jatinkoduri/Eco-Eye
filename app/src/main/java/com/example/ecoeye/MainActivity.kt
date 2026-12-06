package com.example.ecoeye

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import com.example.ecoeye.data.Appearance
import com.example.ecoeye.ui.SettingsViewModel
import com.example.ecoeye.ui.SettingsState
import com.example.ecoeye.ui.EcoEyeApp
import com.example.ecoeye.ui.theme.EcoEyeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val settings: SettingsViewModel = viewModel()
            val state by settings.controller.state.collectAsState()
            val appearance = (state as? SettingsState.Ready)?.settings?.appearance ?: Appearance.SYSTEM
            EcoEyeTheme(appearance) { EcoEyeApp() }
        }
    }
}
