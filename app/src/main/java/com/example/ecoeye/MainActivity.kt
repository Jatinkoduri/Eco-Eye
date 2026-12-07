package com.example.ecoeye

import android.os.Bundle
import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.ecoeye.data.Appearance
import com.example.ecoeye.data.WalkService
import com.example.ecoeye.ui.SettingsViewModel
import com.example.ecoeye.ui.SettingsState
import com.example.ecoeye.ui.screens.IntroductionScreen
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.ecoeye.R
import androidx.compose.ui.res.stringResource
import com.example.ecoeye.ui.EcoEyeApp
import com.example.ecoeye.ui.theme.EcoEyeTheme

class MainActivity : AppCompatActivity() {
    private var requestedPin by mutableStateOf<String?>(null)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedPin = intent?.getStringExtra(WalkService.PIN_ID)
        setContent {
            val settings: SettingsViewModel = viewModel()
            val state by settings.controller.state.collectAsState()
            val appearance = (state as? SettingsState.Ready)?.settings?.appearance ?: Appearance.SYSTEM
            var entered by rememberSaveable { mutableStateOf(false) }
            LaunchedEffect(state) {
                if ((state as? SettingsState.Ready)?.settings?.introductionSeen == true) entered = true
            }
            EcoEyeTheme(appearance) {
                if (entered) EcoEyeApp(requestedPin) { requestedPin = null } else when (val current = state) {
                    SettingsState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    is SettingsState.Ready -> IntroductionScreen(onDone = settings.controller::completeIntroduction, busy = current.writing, error = current.error)
                    SettingsState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(R.string.ui_could_not_load_settings))
                            TextButton(onClick = settings.controller::retry) { Text(stringResource(R.string.ui_retry_settings)) }
                        }
                    }
                }
            }
        }
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requestedPin = intent.getStringExtra(WalkService.PIN_ID)
    }
}
