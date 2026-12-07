package com.example.ecoeye.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.core.text.BidiFormatter
import com.example.ecoeye.R
import com.example.ecoeye.data.FAMILY_UNAVAILABLE
import com.example.ecoeye.data.curatedText
import com.example.ecoeye.data.model.Plant
import com.example.ecoeye.data.model.Risk
import java.text.DateFormat
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Date
import java.util.Locale

/** The locale of the current (per-app) resource configuration, not necessarily the JVM default. */
@Composable
internal fun currentLocale(): Locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()

/**
 * Returns a copy of [this] with display text in the current language. Curated plants use translated
 * resources; other plants keep provider names and use localized "unavailable" text. Stable values
 * (scientific name, family, provider ID, risk) are unchanged, so the result is for display only and
 * must not be stored.
 */
@Composable
internal fun Plant.localized(): Plant {
    val text = curatedText[scientific]
    if (text != null) {
        val precautions = stringArrayResource(text.precautions).toList()
        val other = text.otherAnimals?.let { stringResource(it) }
        return copy(
            name = stringResource(text.name),
            habitat = stringResource(text.habitat),
            description = stringResource(text.description),
            identifyingFeatures = if (identifyingFeatures != null) stringResource(text.features) else null,
            safety = stringResource(text.safety),
            pets = stringResource(text.pets),
            people = stringResource(text.people),
            otherAnimals = if (otherAnimals != null) other else null,
            precautions = precautions,
            funFact = stringResource(text.funFact)
        )
    }
    if (risk != Risk.UNKNOWN) return this
    val unavailable = stringResource(R.string.plant_information_unavailable)
    return copy(
        family = if (family == FAMILY_UNAVAILABLE) stringResource(R.string.plant_family_unavailable) else family,
        habitat = stringResource(R.string.plant_habitat_unavailable),
        description = stringResource(R.string.plant_description_unavailable),
        safety = stringResource(R.string.risk_unknown),
        pets = unavailable,
        people = unavailable,
        funFact = stringResource(R.string.plant_fun_fact_unavailable)
    )
}

/** Localized curated common name for a canonical scientific name, or null if the species is not curated. */
@Composable
internal fun curatedName(scientific: String): String? = curatedText[scientific]?.let { stringResource(it.name) }

/** Wraps text whose direction may differ from the surrounding sentence (e.g. Latin names inside Arabic). */
@Composable
internal fun isolate(text: String): String {
    val locale = currentLocale()
    return remember(text, locale) { BidiFormatter.getInstance(locale).unicodeWrap(text) }
}

@Composable
internal fun formatDateTime(millis: Long): String {
    val locale = currentLocale()
    return remember(millis, locale) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale).format(Date(millis))
    }
}

/** Formats an ISO-8601 date (yyyy-MM-dd); returns the input unchanged if it cannot be parsed. */
@Composable
internal fun formatIsoDate(iso: String): String {
    val locale = currentLocale()
    return remember(iso, locale) {
        try {
            LocalDate.parse(iso).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
        } catch (_: Exception) { iso }
    }
}

@Composable
internal fun formatPercent(fraction: Double, fractionDigits: Int): String {
    val locale = currentLocale()
    return remember(fraction, fractionDigits, locale) {
        NumberFormat.getPercentInstance(locale).apply {
            minimumFractionDigits = fractionDigits
            maximumFractionDigits = fractionDigits
        }.format(fraction)
    }
}

@Composable
internal fun formatCount(value: Int): String {
    val locale = currentLocale()
    return remember(value, locale) { NumberFormat.getIntegerInstance(locale).format(value) }
}

/** Scripts whose letters join or share a headline; extra letter spacing breaks their rendering. */
@Composable
internal fun allowsLetterSpacing(): Boolean = currentLocale().language !in setOf("ar", "hi")
