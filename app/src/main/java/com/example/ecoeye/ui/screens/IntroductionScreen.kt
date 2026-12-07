package com.example.ecoeye.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.ecoeye.R
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ecoeye.ui.theme.*

@Composable
internal fun IntroductionScreen(onDone: () -> Unit, busy: Boolean = false, @StringRes error: Int? = null) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(enabled = !busy) { if (step > 0) step-- else onDone() }
    val titles = listOf(stringResource(R.string.intro_photo_title), stringResource(R.string.intro_safety_title), stringResource(R.string.intro_save_title))
    val descriptions = listOf(
        stringResource(R.string.intro_photo_body),
        stringResource(R.string.intro_safety_body),
        stringResource(R.string.intro_save_body)
    )
    val icons = listOf(Icons.Outlined.CameraAlt, Icons.Outlined.Info, Icons.Outlined.BookmarkBorder)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(stringResource(R.string.intro_progress, step + 1, titles.size), color = UiMuted, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(24.dp))
        Icon(icons[step], null, tint = UiForest, modifier = Modifier.size(72.dp))
        Spacer(Modifier.height(24.dp))
        Text(titles[step], Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = UiInk, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Text(descriptions[step], color = UiInk, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(28.dp))
        if (error != null) Text(stringResource(error), color = MaterialTheme.colorScheme.error)
        Button(onClick = { if (step < 2) step++ else onDone() }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(if (step < 2) R.string.next else R.string.get_started))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            if (step > 0) TextButton(onClick = { step-- }, enabled = !busy) { Text(stringResource(R.string.back)) } else Spacer(Modifier.width(1.dp))
            TextButton(onClick = onDone, enabled = !busy) { Text(stringResource(R.string.skip)) }
        }
    }
}
