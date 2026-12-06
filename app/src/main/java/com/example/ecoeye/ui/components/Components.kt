package com.example.ecoeye.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.ecoeye.R
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalConfiguration

import com.example.ecoeye.data.model.*
import com.example.ecoeye.ui.theme.*
import com.example.ecoeye.ui.components.*

// ---------- Shared pieces ----------
@Composable
internal fun compactScreen(): Boolean {
    val configuration = LocalConfiguration.current
    return configuration.screenHeightDp < 500 || configuration.fontScale >= 1.5f
}

@Composable
internal fun landscapeScreen(): Boolean {
    val configuration = LocalConfiguration.current
    return configuration.screenWidthDp > configuration.screenHeightDp
}

@Composable
internal fun Risk.localizedLabel(): String = stringResource(when (this) {
    Risk.UNKNOWN -> R.string.risk_unknown
    Risk.CAUTION -> R.string.risk_caution
    Risk.HAZARDOUS -> R.string.risk_hazardous
    Risk.TOXIC -> R.string.risk_toxic
})

@Composable
internal fun RiskBadge(risk: Risk) {
    Surface(color = risk.uiBg, shape = RoundedCornerShape(50)) {
        Text(
            risk.localizedLabel(),
            color = risk.uiFg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
internal fun TopBar(title: String, onBack: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = UiInk) }
        } else Spacer(Modifier.width(12.dp))
        if (title.isNotEmpty()) Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = UiInk)
    }
}

@Composable
internal fun PrimaryButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(26.dp)
    ) { Text(text, fontWeight = FontWeight.SemiBold) }
}

@Composable
internal fun SecondaryButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.5.dp, UiForest)
    ) { Text(text, color = if (enabled) UiForest else UiMuted, fontWeight = FontWeight.SemiBold) }
}

@Composable
internal fun PlantRow(plant: Plant, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = UiSurface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).background(UiPale, CircleShape), contentAlignment = Alignment.Center) {
                Text(plant.emoji, fontSize = 26.sp)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(curatedName(plant.scientific) ?: plant.name, fontWeight = FontWeight.Bold, color = UiInk)
                Text(plant.scientific, color = UiMuted, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(4.dp))
                RiskBadge(plant.risk)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, stringResource(R.string.ui_view_plant), tint = UiMuted)
        }
    }
}

@Composable
internal fun InfoCard(title: String, body: String, emoji: String, bg: Color = UiSurface, titleColor: Color = UiForest) {
    Card(colors = CardDefaults.cardColors(containerColor = bg), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.Top) {
            Text(emoji, fontSize = 22.sp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, fontWeight = FontWeight.Bold, color = titleColor)
                Spacer(Modifier.height(4.dp))
                Text(body, color = UiInk, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
