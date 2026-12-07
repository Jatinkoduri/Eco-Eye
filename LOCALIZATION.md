# Localization data and review

Status: TASK-016 implementation is complete. Every app-owned string, including curated plant descriptions, safety and precaution text, is extracted and translated into all nine non-English languages. **No translation has been reviewed by a fluent speaker**; see [Review status](#review-status).

The source is the Census Bureau's **2025 American Community Survey 1-year estimates**, table B16001, “Language Spoken at Home by Ability to Speak English for the Population 5 Years and Over,” nationwide geography `0100000US`. The estimate is the number of people aged five and over reporting each language spoken at home; it is not a count of everyone able to speak the language. For each individual-language or named language grouping, rank the `B16001_E` category total across both English-proficiency levels. Exclude broad “other” language categories rather than treating them as one translatable language. Counts are estimates, not exact population counts.

| Rank | Census category | Estimate | Variable | App locale mapping |
| ---: | --- | ---: | --- | --- |
| 1 | Spanish | 44,921,985 | B16001_E003 | `es` |
| 2 | Chinese (incl. Mandarin, Cantonese) | 3,775,645 | B16001_E075 | `zh-Hans` (Simplified Chinese) |
| 3 | Tagalog (incl. Filipino) | 1,969,835 | B16001_E099 | `fil` (Filipino) |
| 4 | Vietnamese | 1,659,708 | B16001_E087 | `vi` |
| 5 | Arabic | 1,366,367 | B16001_E105 | `ar` |
| 6 | French (incl. Cajun) | 1,222,687 | B16001_E006 | `fr` |
| 7 | Korean | 1,173,323 | B16001_E081 | `ko` |
| 8 | Portuguese | 1,037,525 | B16001_E015 | `pt` |
| 9 | Hindi | 1,023,916 | B16001_E048 | `hi` |

English is the tenth intended language. Census Chinese is a combined spoken-language group, not a writing-system count: the `zh-Hans` mapping is an explicit product choice and does not represent all Mandarin/Cantonese speakers or Traditional Chinese readers. The Census Tagalog category includes Filipino; `fil` is an explicit locale mapping rather than a claim that the terms are interchangeable for every speaker. Census grouped French includes Cajun. These estimates do not rank writing systems or establish language preferences for every user.

Sources: [2025 ACS 1-year B16001 table data](https://www2.census.gov/programs-surveys/acs/summary_file/2025/table-based-SF/data/1YRData/acsdt1y2025-b16001.dat), [B16001 variable definitions](https://api.census.gov/data/2025/acs/acs1/groups/B16001.html), and [Census table-based summary file documentation](https://www.census.gov/programs-surveys/acs/data/summary-file.2025.html). Data retrieved 2026-12-06 from the official table download; no API key was used. Counts are from the US row, not Puerto Rico or a sum of states.

## Implementation

- **Resources.** English `values/strings.xml` is the default and fallback. Translations live in `values-es`, `values-b+zh+Hans`, `values-fil`, `values-vi`, `values-ar`, `values-fr`, `values-ko`, `values-pt` and `values-hi`. Each holds 244 translatable entries: 237 strings, 3 plurals and 4 string arrays. `Eco-Eye` and two decorative emoji are marked `translatable="false"`.
- **Language setting.** Profile > Language lists native names plus System default and calls `AppCompatDelegate.setApplicationLocales`; `autoStoreLocales` persists the choice (Android 13+ uses the platform per-app locale). Selecting a language recreates the activity; navigation, view models and saveable state (selected plant and discovery, photo-flow files, search query/filter, chosen match) survive. Changing tabs from an unconfirmed identification ends that flow, as before TASK-016, so the in-app setting is reached only from Profile; a system/per-app locale change during a flow preserves it (see verification).
- **Curated plant content.** `data/SamplePlants.kt` keeps canonical English values used for stored records and matching. `data/CuratedText.kt` maps each scientific name to resource IDs for name, habitat, description, identifying features, safety, people, pets, other animals, precautions (string array) and fun fact. `Plant.localized()` substitutes them for display only. `CuratedTextTest` fails if English resources diverge from the Kotlin source.
- **Stable values.** Scientific names, families, GBIF/provider IDs, database fields and origins (`demo`, `live`, `curated`), route names, search filter keys (`All`, `Caution`, `Hazardous`), URLs, licenses and author names are never translated. Search matches the displayed name, the English name and the scientific name, and returns canonical plants.
- **Non-curated results.** Provider common names are shown as returned (the proxy requests `lang=en`). Habitat, description, safety, people/pets and fun fact use localized "unavailable" text; missing information is never presented as safe.
- **Errors.** View models carry string resource IDs instead of English text. The proxy's English `error` messages are mapped to localized messages (`backendErrorMessage`), falling back on HTTP status, so raw English is not displayed. Internal exception messages that never reach the UI remain English.
- **Formatting.** Dates use the selected locale (`DateFormat` medium date/short time; ISO review dates via `DateTimeFormatter`), numbers and percentages use `NumberFormat`, and placeholders are positional (`%1$s`, `%2$d`). Profile statistics are announced with plurals (`one`/`other`; `one`/`many`/`other` for Spanish, French and Portuguese; all six Arabic categories; `other` only for Chinese, Korean and Vietnamese).
- **Direction.** The manifest supports RTL; directional icons are auto-mirrored. Latin-script values inserted into translated sentences (scientific names, photo author, license, source titles) are wrapped with `BidiFormatter.unicodeWrap`. The Home tagline's letter spacing is removed for Arabic and Hindi, where it breaks joined or headline-connected letters.
- **Long text.** Source links use a small corner radius so wrapped titles are not clipped. When large text makes the bottom tabs scroll (the TASK-011 behaviour), each tab widens to fit its translated label and the bar scrolls to the selected tab by measured width, so it works in both directions. Theme "System default" has its own string (`appearance_system`), separate from the language dialog's (`language_system`).

## Conventions

- Safety, precaution, people, pets and other-animal text preserves the English meaning, hedging ("may", "can") and the "information unavailable here" statements; no claims were added or strengthened.
- Common names: established names are used where they exist (for example *Hiedra venenosa*, *Muguet*, *铃兰*, *은방울꽃*, *زنبق الوادي*). Filipino keeps the English common names because no established Filipino names exist for these North American species; Hindi transliterates them. Scientific names follow every common name.
- "Pl@ntNet", "JPEG", "PNG", "Android", "Eco-Eye", "NC State Extension" and "ASPCA" are kept as proper names. Filipino keeps the service name "ASPCA Animal Poison Control" and adds a Filipino gloss.
- Source titles name English-language publications and are cited unchanged; translated screens add "Linked sources are in English."

## Automated checks

`LocalizationResourcesTest` (JVM) verifies that all nine locale directories exist; each has exactly the English translatable string, plural and array keys; placeholders match English and are positional when there are several; plural items declare each language's categories (exact-number Arabic forms may omit the numeral); arrays have the same length; and no value is blank or identical to English except reviewed cases (`discovery_origin_status` everywhere; French `ui_habitat` "Habitat"; Filipino `nav_home`, `nav_profile` and the four species names). Android lint `MissingTranslation`, `MissingQuantity` and related checks run with their default severities; none is suppressed.

## Device verification (TASK-016)

Done on the isolated `com.example.ecoeye.task016` app (separate data) on the Pixel_10a Android 17 emulator, 1080x2424. The original `com.example.ecoeye` app was neither touched nor cleared. A CC0 test photo was added to the emulator gallery for the photo flow and removed afterwards.

- **Screen tour, all nine non-English locales:** Home, Search, curated Details (three scroll positions), Safety (three), Fun Fact, save/unsave and the Saved confirmation, the Saved list, History and the Clear-history confirmation dialog, Profile (two), the Language dialog, Help (four), the photo picker prompt, photo review, the identification connection error, demo results and confirmed demo Details. English was toured the same way. Screenshots were checked by eye. An automated scan of every visible text and content description found no English resource text where a translation exists. The only flag was the Filipino ASPCA proper name above. Non-curated Details/Safety (Dog rose, a provider result from an earlier mock session) showed localized "unavailable" text in all nine locales.
- **Arabic RTL:** the layout mirrors, including back arrows, row chevrons, switches, radio buttons and tab order. Latin scientific names, photo credits and source titles sit in the right place inside Arabic sentences, and are isolated with directional marks in the text. Dates use the locale format and percentages use the locale formatter (`71%`). Plural announcements cover the zero, one, two, few, many and other forms (checked: zero and few).
- **Hindi:** Devanagari conjuncts and matras render correctly at 100% and 200%; no letter spacing on the tagline.
- **200% font size (Arabic, Hindi, Filipino, French, Vietnamese):** Home, Search, Details, Safety, Fun Fact, the Clear-history dialog, Profile, the Language dialog and Help. Text wraps without being cut off, dialogs keep their buttons on screen, and the tab bar scrolls with full labels (fixed during TASK-016). Font size was then restored to 100%.
- **Dark theme (Arabic, Hindi, Simplified Chinese):** the same screens are legible and the warning colors are kept. The system was then restored to light mode.
- **Language persistence:** choosing Arabic in Profile > Language redraws Profile in Arabic. The choice survives force-stop and relaunch, switching Arabic to Hindi persists, and System default clears the per-app setting (checked with `cmd locale get-app-locales`).
- **Active-workflow preservation:** a running app's locale was changed with `cmd locale set-app-locales`. Photo review survived English to French. Demo results with the second candidate selected survived French to Korean, and the selection held. Unsaved demo Details with the submitted photo survived Korean to Arabic. Saving afterwards worked and the entry appeared in Saved with its photo.
- **Spoken accessibility:** only text-level evidence from UI dumps: content descriptions such as Open menu and Settings, and Profile statistics announced with plural forms, are localized in all nine locales (for example "0 entrée…" in French, "7 إدخالات…" in Arabic). TalkBack was **not** run, so speech output, voice selection and pronunciation are unverified.
- **Observed, not changed:** on a cold start the emulator shows the first introduction page for about 0.5–1 s before Home. The TASK-015 build shows the same thing in English. It comes from the TASK-014 startup gate, not from localization, and is outside TASK-016.

Not covered: physical devices, TalkBack or other screen readers, a live app-to-provider identification in a non-English locale, small-screen landscape at large font in every locale, external source pages, and fluent-speaker review.

## Review status

All translations were produced with machine assistance by the developer tooling and have **not** been reviewed by fluent speakers, translators, or domain (medical/veterinary/botanical) experts. Before any real-world use, each language—especially safety, precautions, the emergency guidance and the uncertainty statements—needs review by a fluent speaker, ideally with subject knowledge. The app states this in Profile > Language. The inclusion of a locale must not be represented as professional validation.


## TASK-017 additions

Pet-selection labels, unavailable-information messages, caution and precaution text, and Help are provided in the same ten languages. These additions are machine-assisted and have not been reviewed by fluent speakers or veterinary specialists. Source publication titles remain in their original language. Automated parity and placeholder checks cover the new resources.

## TASK-018 additions

Plant Details tabs, enrichment status messages, and curated climbing-nightshade text are available in all ten locales. New translations are machine-assisted and have not been reviewed by fluent speakers or veterinary experts. Perenual data is displayed in English and labeled; scientific names remain untranslated.
