package com.example.ecoeye.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Minimal reader for the app's string resource files, used by localization tests. */
internal class StringResources(
    val strings: Map<String, String>,
    val arrays: Map<String, List<String>>,
    val plurals: Map<String, Map<String, String>>,
    val untranslatable: Set<String>
) {
    companion object {
        private val resDir = listOf(File("src/main/res"), File("app/src/main/res")).first { it.isDirectory }

        fun localeDirs(): List<String> = resDir.listFiles()!!
            .filter { it.name.startsWith("values-") && File(it, "strings.xml").isFile }
            .map { it.name }.sorted()

        fun load(dir: String): StringResources {
            val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(resDir, "$dir/strings.xml"))
            val strings = linkedMapOf<String, String>()
            val arrays = linkedMapOf<String, List<String>>()
            val plurals = linkedMapOf<String, Map<String, String>>()
            val untranslatable = mutableSetOf<String>()
            val children = doc.documentElement.childNodes
            for (i in 0 until children.length) {
                val node = children.item(i) as? Element ?: continue
                val name = node.getAttribute("name")
                if (node.getAttribute("translatable") == "false") untranslatable += name
                when (node.tagName) {
                    "string" -> strings[name] = unescape(node.textContent)
                    "string-array" -> arrays[name] = node.items().map { unescape(it.textContent) }
                    "plurals" -> plurals[name] = node.items().associate { it.getAttribute("quantity") to unescape(it.textContent) }
                }
            }
            return StringResources(strings, arrays, plurals, untranslatable)
        }

        private fun Element.items(): List<Element> {
            val list = getElementsByTagName("item")
            return (0 until list.length).map { list.item(it) as Element }
        }

        private fun unescape(raw: String): String = buildString {
            var i = 0
            while (i < raw.length) {
                val c = raw[i]
                if (c == '\\' && i + 1 < raw.length) {
                    append(when (val next = raw[i + 1]) { 'n' -> '\n'; 't' -> '\t'; else -> next })
                    i += 2
                } else { append(c); i++ }
            }
        }
    }
}

class LocalizationResourcesTest {
    private val english = StringResources.load("values")
    private val locales = StringResources.localeDirs()

    // The ten intended languages (English is the default `values` set).
    private val expectedLocales = listOf("values-ar", "values-b+zh+Hans", "values-es", "values-fil", "values-fr",
        "values-hi", "values-ko", "values-pt", "values-vi")

    // CLDR cardinal plural categories used by Android for each language.
    private val pluralCategories = mapOf(
        "ar" to setOf("zero", "one", "two", "few", "many", "other"),
        "es" to setOf("one", "many", "other"), "fr" to setOf("one", "many", "other"), "pt" to setOf("one", "many", "other"),
        "fil" to setOf("one", "other"), "hi" to setOf("one", "other"),
        "ko" to setOf("other"), "vi" to setOf("other"), "zh" to setOf("other")
    )

    // Values that may legitimately be identical to English: symbol-only templates in every locale, plus
    // individually reviewed words that are the normal term in that language. Anything else is a missed translation.
    private val sameAsEnglishEverywhere = setOf("discovery_origin_status")
    private val sameAsEnglishReviewed = mapOf(
        "values-fr" to setOf("ui_habitat"),
        // Filipino UI commonly uses these English loanwords; the four North American species have no established
        // Filipino common names, so their English common names are kept rather than invented (see LOCALIZATION.md).
        "values-fil" to setOf("nav_home", "nav_profile", "plant_virginia_creeper_name", "plant_poison_ivy_name",
            "plant_box_elder_name", "plant_lily_of_the_valley_name")
    )
    private fun sameAsEnglishAllowed(dir: String, key: String) =
        key in sameAsEnglishEverywhere || key in sameAsEnglishReviewed[dir].orEmpty()

    private val placeholder = Regex("%(\\d+\\$)?[-#+ 0,(]*\\d*(\\.\\d+)?[a-zA-Z%]")
    private fun placeholders(text: String) = placeholder.findAll(text).map { it.value }.filter { it != "%%" }.sorted().toList()

    private fun language(dir: String) = dir.removePrefix("values-").removePrefix("b+").substringBefore('+').substringBefore('-')

    private val translatable get() = english.strings.keys - english.untranslatable

    @Test fun allIntendedLocalesExist() {
        assertEquals(expectedLocales, locales)
    }

    @Test fun everyLocaleHasExactlyTheTranslatableKeys() {
        locales.forEach { dir ->
            val res = StringResources.load(dir)
            assertEquals("$dir string keys", translatable.sorted(), res.strings.keys.sorted())
            assertEquals("$dir array keys", english.arrays.keys.sorted(), res.arrays.keys.sorted())
            assertEquals("$dir plural keys", english.plurals.keys.sorted(), res.plurals.keys.sorted())
        }
    }

    @Test fun placeholdersMatchEnglishAndArePositionalWhenMultiple() {
        val all = listOf("values") + locales
        all.forEach { dir ->
            val res = StringResources.load(dir)
            res.strings.forEach { (key, value) ->
                val expected = placeholders(english.strings.getValue(key))
                assertEquals("$dir/$key placeholders", expected, placeholders(value))
                if (expected.size > 1) assertTrue("$dir/$key must use positional placeholders", expected.all { '$' in it })
            }
            res.plurals.forEach { (key, items) ->
                val expected = placeholders(english.plurals.getValue(key).getValue("other"))
                items.forEach { (quantity, value) ->
                    // "other" must carry every argument; exact-number forms (e.g. Arabic zero/one/two) may spell the count out.
                    if (quantity == "other") assertEquals("$dir/$key[$quantity] placeholders", expected, placeholders(value))
                    else assertTrue("$dir/$key[$quantity] has unexpected placeholders", expected.containsAll(placeholders(value)))
                }
            }
        }
    }

    @Test fun pluralsDeclareEachLanguagesCategories() {
        english.plurals.forEach { (key, items) -> assertEquals("values/$key", setOf("one", "other"), items.keys) }
        locales.forEach { dir ->
            val categories = pluralCategories.getValue(language(dir))
            StringResources.load(dir).plurals.forEach { (key, items) -> assertEquals("$dir/$key quantities", categories, items.keys) }
        }
    }

    @Test fun arraysHaveTheSameItemCountAndNoBlankEntries() {
        locales.forEach { dir ->
            StringResources.load(dir).arrays.forEach { (key, items) ->
                assertEquals("$dir/$key size", english.arrays.getValue(key).size, items.size)
                assertTrue("$dir/$key blank item", items.none { it.isBlank() })
            }
        }
    }

    @Test fun noUntranslatedEnglishFallbackOrBlankValues() {
        locales.forEach { dir ->
            val res = StringResources.load(dir)
            res.strings.forEach { (key, value) ->
                assertTrue("$dir/$key is blank", value.isNotBlank())
                if (!sameAsEnglishAllowed(dir, key)) assertTrue("$dir/$key is identical to English", value != english.strings[key])
            }
            res.arrays.forEach { (key, items) ->
                items.zip(english.arrays.getValue(key)).forEach { (value, en) -> assertTrue("$dir/$key item is English", value != en) }
            }
        }
    }
}
