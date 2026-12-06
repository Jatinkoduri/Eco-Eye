package com.example.ecoeye.ui.screens

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.lerp
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.ecoeye.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

import com.example.ecoeye.data.model.*
import com.example.ecoeye.data.Discovery
import com.example.ecoeye.data.curatedText
import com.example.ecoeye.data.PlantInfoState
import com.example.ecoeye.data.loadPlantInfo
import com.example.ecoeye.ui.SettingsState
import com.example.ecoeye.ui.theme.*
import com.example.ecoeye.ui.components.*

// ---------- Species details ----------
@Composable
internal fun DetailsScreen(
    basePlant: Plant, photoUri: Uri?, discovery: Discovery?, isSaved: Boolean,
    settings: SettingsState, onConfigurePets: () -> Unit, onBack: () -> Unit,
    onSafety: () -> Unit, onSave: () -> Unit, onPin: () -> Unit, onUnpin: () -> Unit
) {
    val plant = basePlant.localized()
    val shown = rememberPhoto(photoUri)
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val compact = compactScreen()
    val baseUrl = LocalContext.current.getString(R.string.backend_base_url)
    var info by remember(basePlant.scientific, baseUrl) { mutableStateOf<PlantInfoState>(PlantInfoState.Unavailable) }
    LaunchedEffect(basePlant.scientific, baseUrl) {
        if (basePlant.scientific !in curatedText) {
            info = PlantInfoState.Loading
            info = loadPlantInfo(baseUrl, basePlant.scientific)
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
      val headerMaxHeight = maxHeight * if (compact) 0.10f else 0.34f
      Column(Modifier.fillMaxSize()) {
        TopBar("", onBack)
        Column(Modifier.fillMaxWidth().heightIn(max = headerMaxHeight).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (plant.isDemo) Text(stringResource(R.string.ui_demo_result), color = UiMuted, fontWeight = FontWeight.Bold)
            Text(plant.name, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = UiForest)
            if (!plant.name.equals(plant.scientific, ignoreCase = true)) Text(plant.scientific, color = UiMuted, fontStyle = FontStyle.Italic)
            Text(if (discovery == null || discovery.origin == "curated") stringResource(R.string.ui_catalog_plant_not_an_identification) else stringResource(R.string.ui_identification_is_not_verified), color = UiMuted, style = MaterialTheme.typography.bodySmall)
            discovery?.let {
                Text(stringResource(R.string.details_recorded, formatDateTime(it.identifiedAt)), color = UiMuted, style = MaterialTheme.typography.bodySmall)
                it.score?.let { score -> Text(stringResource(R.string.details_provider_estimate, formatPercent(score, 0)), color = UiMuted, style = MaterialTheme.typography.bodySmall) }
            }
            if (shown != null) {
                Text(stringResource(R.string.ui_your_submitted_photo), fontWeight = FontWeight.Bold, color = UiInk)
                Image(shown.asImageBitmap(), null, modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(18.dp)), contentScale = ContentScale.Crop)
            } else if (photoUri != null) {
                Text(stringResource(R.string.ui_submitted_photo_unavailable_or_loadi), color = UiMuted)
            } else plant.referencePhoto?.let { photo ->
                Text(stringResource(R.string.ui_reference_photo), fontWeight = FontWeight.Bold, color = UiInk)
                Text(stringResource(R.string.ui_for_comparison_only_this_does_not_co), color = UiMuted, style = MaterialTheme.typography.bodySmall)
                Image(painterResource(photo.drawableId), stringResource(R.string.reference_photo_description, isolate(plant.scientific)), modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(18.dp)), contentScale = ContentScale.Fit)
            }
            if (shown == null && photoUri == null) plant.referencePhoto?.let { photo ->
                Text(stringResource(R.string.reference_photo_credit, isolate(photo.author), isolate(photo.license)), color = UiMuted, style = MaterialTheme.typography.bodySmall)
                val uriHandler = LocalUriHandler.current
                TextButton(onClick = { uriHandler.openUri(photo.sourceUrl) }) { Text(stringResource(R.string.ui_photo_source_and_attribution)) }
                TextButton(onClick = { uriHandler.openUri(photo.licenseUrl) }) { Text(stringResource(R.string.ui_view_photo_license)) }
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Card(colors = CardDefaults.cardColors(containerColor = plant.risk.uiBg), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().clickable { scope.launch { pagerState.animateScrollToPage(1) } }) {
                Row(Modifier.padding(if (compact) 8.dp else 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(plant.risk.icon, fontSize = 22.sp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(plant.risk.localizedLabel(), fontWeight = FontWeight.Bold, color = plant.risk.uiFg)
                        Text(stringResource(R.string.ui_tap_plant_safety_for_details), color = UiInk, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            DetailsTabs(pagerState)
        }
        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
            val scroll = rememberSaveable(page, saver = ScrollState.Saver) { ScrollState(0) }
            Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
              when (page) {
                0 -> {
                    val provided = info as? PlantInfoState.Found
                    DetailRow(stringResource(R.string.ui_family), if (plant.family == stringResource(R.string.plant_family_unavailable)) provided?.family ?: plant.family else plant.family)
                    if (basePlant.scientific in curatedText) DetailRow(stringResource(R.string.ui_habitat), plant.habitat)
                    Text(if (basePlant.scientific in curatedText) plant.description else provided?.description ?: plant.description, color = UiInk)
                    if (basePlant.scientific !in curatedText) {
                        when (info) {
                            PlantInfoState.Loading -> Text(stringResource(R.string.provider_loading), color = UiMuted)
                            PlantInfoState.Quota -> Text(stringResource(R.string.provider_quota), color = UiMuted)
                            PlantInfoState.Unavailable -> Text(stringResource(R.string.provider_unavailable), color = UiMuted)
                            is PlantInfoState.Found -> {
                                Text(stringResource(R.string.provider_english), color = UiMuted, style = MaterialTheme.typography.bodySmall)
                                provided?.type?.let { DetailRow(stringResource(R.string.provider_type), it) }
                                provided?.cycle?.let { DetailRow(stringResource(R.string.provider_cycle), it) }
                                val links = LocalUriHandler.current
                                provided?.source?.let { url -> TextButton(onClick = { links.openUri(url) }) { Text(stringResource(R.string.provider_source)) } }
                            }
                        }
                    }
                    PetCautions(basePlant, settings, details = false, onConfigure = onConfigurePets)
                    plant.identifyingFeatures?.let {
                        Text(stringResource(R.string.ui_identifying_features), Modifier.semantics { heading() }, fontWeight = FontWeight.Bold, color = UiInk)
                        Text(it, color = UiInk)
                    }
                    SourceLinks(stringResource(R.string.ui_information_sources), plant.detailSources)
                }
                1 -> {
                    Text(if (plant.risk == Risk.UNKNOWN) plant.risk.localizedLabel() else plant.safety, color = UiInk)
                    if (plant.risk != Risk.UNKNOWN) {
                        Text(stringResource(R.string.ui_people), fontWeight = FontWeight.Bold, color = UiInk)
                        Text(plant.people, color = UiInk)
                        plant.otherAnimals?.let { Text(it, color = UiInk) }
                        Text(stringResource(R.string.ui_precautions), fontWeight = FontWeight.Bold, color = UiInk)
                        plant.precautions.forEach { Text(it, color = UiInk) }
                    }
                    PetCautions(basePlant, settings, details = true, onConfigure = onConfigurePets)
                    SourceLinks(stringResource(R.string.ui_safety_sources), plant.safetySources)
                    InfoCard(stringResource(R.string.ui_if_you_think_you_ve_been_exposed), stringResource(R.string.ui_contact_a_poison_control_center_doct), "i", bg = UiInfoBg, titleColor = UiInfoInk)
                    Text(stringResource(R.string.ui_this_educational_prototype_is_not_a), style = MaterialTheme.typography.bodySmall, color = UiMuted)
                }
                2 -> {
                    Text(plant.funFact, color = UiInk)
                    SourceLinks(stringResource(R.string.ui_information_sources), plant.detailSources)
                }
              }
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
            PrimaryButton(if (isSaved) stringResource(R.string.ui_saved_tap_to_remove) else stringResource(R.string.ui_save_discovery), onClick = onSave)
            if (isSaved && discovery != null) {
                if (discovery.latitude == null || discovery.longitude == null) Text("No location was saved with this photo.")
                else TextButton(onClick = if (discovery.pinned) onUnpin else onPin) { Text(if (discovery.pinned) "Unpin" else "Pin on map") }
            }
        }
      }
    }
}

@Composable
private fun DetailsTabs(pager: PagerState) {
    val labels = listOf(stringResource(R.string.details_tab_info), stringResource(R.string.details_tab_safety), stringResource(R.string.details_tab_fact))
    val scope = rememberCoroutineScope()
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = MaterialTheme.typography.labelLarge
    val widest = labels.maxOf { measurer.measure(it, style = style).size.width }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val minWidth = with(density) { widest.toDp() } + 32.dp
        val scrollable = maxOf(minWidth, 90.dp) * labels.size > maxWidth
        val tabs: @Composable () -> Unit = {
            labels.forEachIndexed { index, label ->
                Tab(selected = pager.currentPage == index, onClick = { scope.launch { pager.animateScrollToPage(index) } }, text = { Text(label, maxLines = 1, softWrap = false) })
            }
        }
        val indicator: @Composable (List<TabPosition>) -> Unit = { positions ->
            val current = pager.currentPage.coerceIn(positions.indices)
            val offset = pager.currentPageOffsetFraction
            val adjacent = (current + if (offset >= 0) 1 else -1).coerceIn(positions.indices)
            val fraction = kotlin.math.abs(offset).coerceIn(0f, 1f)
            val left = lerp(positions[current].left, positions[adjacent].left, fraction)
            val width = lerp(positions[current].width, positions[adjacent].width, fraction)
            Box(Modifier.fillMaxWidth().wrapContentSize(Alignment.BottomStart).offset(x = left).width(width).height(3.dp).background(UiForest))
        }
        if (scrollable) ScrollableTabRow(selectedTabIndex = pager.currentPage, edgePadding = 0.dp, indicator = indicator, tabs = tabs)
        else TabRow(selectedTabIndex = pager.currentPage, indicator = indicator, tabs = tabs)
    }
}

@Composable
private fun SourceLinks(title: String, sources: List<ContentSource>) {
    if (sources.isEmpty()) return
    val uriHandler = LocalUriHandler.current
    Text(title, Modifier.semantics { heading() }, fontWeight = FontWeight.Bold, color = UiInk)
    // Source titles name English-language publications; they are cited as published, not translated.
    if (currentLocale().language != "en") Text(stringResource(R.string.sources_in_english), color = UiMuted, style = MaterialTheme.typography.bodySmall)
    sources.forEach { source ->
        // Small corner radius: the default pill shape clips the first letters when a long (translated) title wraps.
        TextButton(onClick = { uriHandler.openUri(source.url) }, shape = RoundedCornerShape(4.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
            Text(stringResource(R.string.source_reviewed, isolate(source.title), formatIsoDate(source.reviewedOn)))
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    if (compactScreen()) Column(Modifier.fillMaxWidth()) {
        Text(label, color = UiMuted)
        Text(value, color = UiInk, fontWeight = FontWeight.Medium)
    } else Row(Modifier.fillMaxWidth()) {
        Text(label, color = UiMuted, modifier = Modifier.width(90.dp))
        Text(value, color = UiInk, fontWeight = FontWeight.Medium)
    }
}

// ---------- Safety ----------
@Composable
internal fun SafetyScreen(basePlant: Plant, settings: SettingsState, onConfigurePets: () -> Unit, onBack: () -> Unit, onNext: () -> Unit) {
    val plant = basePlant.localized()
    val compact = compactScreen()
    val scrollWhole = compact && !landscapeScreen()
    Column(Modifier.fillMaxSize().then(if (scrollWhole) Modifier.verticalScroll(rememberScrollState()) else Modifier)) {
        TopBar(stringResource(R.string.ui_plant_safety), onBack)
        Column(
            (if (scrollWhole) Modifier else Modifier.weight(1f).verticalScroll(rememberScrollState())).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (plant.isDemo) Text(stringResource(R.string.ui_demo_result), color = UiMuted, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.ui_identification_is_not_verified), color = UiMuted, style = MaterialTheme.typography.bodySmall)
            Card(
                colors = CardDefaults.cardColors(containerColor = plant.risk.uiBg),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(plant.risk.icon, fontSize = 36.sp)
                    Text(plant.risk.localizedLabel(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = plant.risk.uiFg)
                    Text(plant.name, fontWeight = FontWeight.SemiBold)
                    Text(if (plant.risk == Risk.UNKNOWN) plant.risk.localizedLabel() else plant.safety, color = UiInk)
                }
            }
            if (plant.risk != Risk.UNKNOWN) {
                Text(stringResource(R.string.ui_who_is_at_risk), Modifier.semantics { heading() }, fontWeight = FontWeight.Bold, color = UiInk)
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    RiskWho("🧑", stringResource(R.string.ui_people), plant.people, Modifier.fillMaxWidth())
                    plant.otherAnimals?.let { RiskWho("🐎", stringResource(R.string.ui_other_animals), it, Modifier.fillMaxWidth()) }
                }
                Text(stringResource(R.string.ui_precautions), Modifier.semantics { heading() }, fontWeight = FontWeight.Bold, color = UiInk)
                Card(
                    colors = CardDefaults.cardColors(containerColor = UiSurface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        plant.precautions.forEach {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.CheckCircle, null, tint = UiForest, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(it, color = UiInk)
                            }
                        }
                    }
                }
            }
            PetCautions(basePlant, settings, details = true, onConfigure = onConfigurePets)
            SourceLinks(stringResource(R.string.ui_safety_sources), plant.safetySources)
            if (plant.risk == Risk.UNKNOWN) {
                Text(stringResource(R.string.ui_no_curated_safety_source_or_fun_fact), color = UiMuted)
            }
            InfoCard(stringResource(R.string.ui_if_you_think_you_ve_been_exposed),
                stringResource(R.string.ui_contact_a_poison_control_center_doct),
                "ℹ️", bg = UiInfoBg, titleColor = UiInfoInk
            )
            Text(stringResource(R.string.ui_this_educational_prototype_is_not_a),
                style = MaterialTheme.typography.bodySmall, color = UiMuted
            )
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = if (compact) 8.dp else 20.dp)) {
            if (plant.risk == Risk.UNKNOWN) PrimaryButton(stringResource(R.string.ui_back_to_details), onClick = onBack)
            else PrimaryButton(stringResource(R.string.ui_continue), onClick = onNext)
        }
    }
}

@Composable
private fun RiskWho(emoji: String, who: String, text: String, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = UiSurface), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(emoji, fontSize = 22.sp)
            Text(who, fontWeight = FontWeight.Bold, color = UiForest)
            Text(text, color = UiInk, style = MaterialTheme.typography.bodySmall)
        }
    }
}

// ---------- Fun fact ----------
@Composable
internal fun FunFactScreen(
    basePlant: Plant,
    isSaved: Boolean,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onExplore: () -> Unit
) {
    val plant = basePlant.localized()
    val compact = compactScreen()
    val landscape = landscapeScreen()
    val scrollWhole = compact && !landscape
    Column(Modifier.fillMaxSize().then(if (scrollWhole) Modifier.verticalScroll(rememberScrollState()) else Modifier)) {
        TopBar(stringResource(R.string.ui_fun_fact), onBack)
        Column(
            (if (scrollWhole) Modifier else Modifier.weight(1f).verticalScroll(rememberScrollState())).padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (plant.isDemo) Text(stringResource(R.string.ui_demo_result), color = UiMuted, fontWeight = FontWeight.Bold)
            Box(Modifier.size(72.dp).background(UiInfoBg, CircleShape), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.ui_message), fontSize = 34.sp)
            }
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.ui_did_you_know), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = UiInk)
            Spacer(Modifier.height(10.dp))
            Text(plant.funFact, color = UiInk, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        }
        if (landscape && compact) {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f)) { PrimaryButton(if (isSaved) stringResource(R.string.ui_saved_tap_to_remove) else stringResource(R.string.ui_save_discovery), onClick = onSave) }
                Box(Modifier.weight(1f)) { SecondaryButton(stringResource(R.string.ui_explore_another), onClick = onExplore) }
            }
        } else Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(if (isSaved) stringResource(R.string.ui_saved_tap_to_remove) else stringResource(R.string.ui_save_discovery), onClick = onSave)
            SecondaryButton(stringResource(R.string.ui_explore_another), onClick = onExplore)
        }
    }
}

// ---------- Saved confirmation ----------
@Composable
internal fun SavedConfirmScreen(basePlant: Plant, isCatalog: Boolean, discovery: Discovery?, onPin: () -> Unit, onViewSaved: () -> Unit, onKeepExploring: () -> Unit) {
    val plant = basePlant.localized()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Filled.CheckCircle, null, tint = UiForest, modifier = Modifier.size(64.dp))
        Spacer(Modifier.height(12.dp))
        Text(if (isCatalog) stringResource(R.string.ui_catalog_plant_saved) else stringResource(R.string.ui_discovery_saved), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = UiInk)
        Spacer(Modifier.height(20.dp))
        Card(colors = CardDefaults.cardColors(containerColor = UiSurface), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(plant.emoji, fontSize = 64.sp)
                Text(plant.name, fontWeight = FontWeight.Bold, color = UiForest, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                RiskBadge(plant.risk)
            }
        }
        Spacer(Modifier.height(28.dp))
        if (discovery?.latitude != null && discovery.longitude != null) {
            TextButton(enabled = !discovery.pinned, onClick = onPin) { Text(if (discovery.pinned) "Pinned on map" else "Pin on map") }
        } else Text("No location was saved with this photo.")
        PrimaryButton(stringResource(R.string.ui_view_saved), onClick = onViewSaved)
        Spacer(Modifier.height(10.dp))
        SecondaryButton(stringResource(R.string.ui_keep_exploring), onClick = onKeepExploring)
    }
}
