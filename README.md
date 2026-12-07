# Eco-Eye – Android Prototype

Eco-Eye is a camera-first Android prototype for exploring local plants. It is built with Kotlin, Jetpack Compose, Material 3, and Navigation Compose.

Its launcher icon is original vector artwork. See [accessibility notes](ACCESSIBILITY.md) for measured color pairs and verification limits.

## Current prototype features

- Home screen with camera and gallery entry points
- Camera capture through the Android system camera
- Gallery image selection through the Android photo picker
- Identification-result screen
- Plant details and fun facts
- Plant safety information, including pet/child cautions
- Save plants and view the saved list
- Curated plant data for Virginia Creeper, Poison Ivy, Box Elder, Lily of the Valley, and Climbing Nightshade
- App text and curated plant content in ten languages, with a per-app language setting

## Identification and safety

Choose **Identify with Pl@ntNet** after reviewing a photo for live candidates, or **Try demo results** for deterministic examples. Demo results are labeled and never replace a failed live request. Scores are estimates, not proof of identification or safety. For species without curated information, safety information is explicitly unavailable. This educational prototype is not a substitute for professional identification or medical/veterinary advice.

The image-based identification service is based on the [Pl@ntNet recognition API](https://my.plantnet.org/). Photos are sent to Pl@ntNet; the backend does not permanently store uploads. JPEG and PNG images up to 10 MB are supported. Review [Pl@ntNet's terms](https://my.plantnet.org/terms_of_use) and your account's quota before use.

## Local discoveries

Confirmed identifications are stored on this device in a versioned Room database when History is enabled. Every confirmation has its own record, including repeated identifications of the same species. Each retained record contains the selected candidate's available provider details, score and timestamp; curated plant information and reference photographs remain separate. Submitted photos are copied to private app storage and can be reopened offline without an identification request.

Storage uses Android's [Room persistence library](https://developer.android.com/training/data-storage/room) and [app-specific internal files](https://developer.android.com/training/data-storage/app-specific).

When History is disabled, a new unsaved discovery is temporary. Saving it explicitly retains the record and its photo. Removing a saved record keeps it if that record was retained in History; otherwise its record and any unreferenced private photo are deleted. If the app cannot retain a photo or write the database it reports a failure; missing photos show an unavailable message. Data and private photos are removed from the device on uninstall or app-data deletion. Android system backup may retain and restore app data depending on device settings; the app has no separate cloud sync or photo export.

History is ordered newest first. **Clear history** asks for confirmation, removes unsaved history records and their unreferenced photos, and removes saved discoveries from History while retaining them and their photos in Saved. Switching History off affects future identifications and does not clear existing entries.

Search covers only the bundled plant catalog, by common name (displayed or English) or scientific name. Name searches and risk filters work together; Reset search clears both. Catalog browsing does not create History entries.

## Settings and Help

A three-step introduction appears until completed or skipped. Reopen it from **Help & support > View introduction**; the guide does not capture or upload a photo.

Appearance defaults to System and can be set to Light or Dark in Profile. Safety alerts, Save to history, and Show pet warnings default to on and persist locally with [Preferences DataStore](https://developer.android.com/topic/libraries/architecture/datastore). The app waits for settings before confirming a match. Safety alerts control the optional Search reminder, not safety labels or details. Save to history affects future confirmations only; explicit saves still work when it is off. Show pet warnings controls the optional pet-specific Safety section, while overall risk and general precautions remain visible. Profile counts describe the current History and Saved lists; Saved includes catalog plants. Help & support provides in-app usage and safety guidance.

## Languages

Eco-Eye is available in English (the default and fallback), Spanish, Simplified Chinese, Filipino, Vietnamese, Arabic, French, Korean, Portuguese and Hindi. **Profile > Language** lists each language by its native name plus **System default**; the choice applies immediately, persists across restarts, and uses AndroidX per-app language storage (on Android 13+ the platform per-app setting). Arabic uses a right-to-left layout with mirrored directional icons. Dates, numbers, percentages and spoken counts follow the selected language.

The translations, including curated safety and precaution text, are machine-assisted and **have not been reviewed by fluent speakers**; they are not professional or validated translations. Plant names returned by the identification service, linked source titles and source pages remain in English. See [LOCALIZATION.md](LOCALIZATION.md) for the language selection data, conventions, automated checks and review status.

Plant Map uses Google Maps for Android when `MAPS_API_KEY` is supplied in the ignored project-root `secrets.properties`, as an environment variable, or in the user-level `~/.gradle/gradle.properties`. Enable the Maps SDK for Android and restrict the key to the app's package name and signing certificate; a debug build with an isolated application ID needs its own allowed package and certificate. The project-level Gradle and local properties files are tracked: do not put a key in either file or commit it elsewhere. Without a key, Map displays a list of pins and their controls. Manually placing a pin requires a working map.

Location is optional for identification. A fresh camera location is kept temporarily and retained only with a discovery; gallery pins can be placed manually and do not trigger nearby alerts. Identification uploads are re-encoded without photo metadata. Walk mode is started by the user and runs a location foreground service with an ongoing notification. Only explicitly enabled pins with sufficiently accurate camera locations and exact-species reviewed toxicity are eligible. Distances are approximate, and no background monitoring continues after Walk mode stops. Android location services and location and notification permissions must remain enabled.

For location privacy, the discoveries database and retained photos are excluded from Android cloud backup and device transfer. Discoveries therefore do not automatically move to a replacement device. When a map is displayed, Google receives map-tile requests that can reveal the visible area and network address; discovery records and alert preferences are not uploaded by Eco-Eye.

## Local identification backend

The development proxy accepts only loopback connections and is not intended for public deployment. With Python 3.10 or later:

```powershell
cd backend
python -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -r requirements.txt
```

Copy `.env.example` to `.env` if needed and set `PLANTNET_API_KEY` for identification and `PERENUAL_API_KEY` for optional plant information, or set those environment variables in the server process. The real `.env` is ignored by Git. Never put keys in the Android app or commit them. Start the server from the backend directory:

```powershell
python -m uvicorn main:app --host 127.0.0.1 --port 8000 --no-access-log
```

For an emulator or USB-connected device, run `adb reverse tcp:8000 tcp:8000` on the development computer. The debug app connects through this tunnel to `http://127.0.0.1:8000`; debug-only network policy permits cleartext only for that loopback address. The release app has no configured backend URL and reports that the service is not configured. Do not expose this unauthenticated proxy to a network; deployment requires an authenticated HTTPS backend.

Details has Info, Safety, and Fun Fact tabs. Bundled content remains available offline. For other species the development proxy queries Perenual using an exact scientific-name match, then retrieves details only for the same verified species. A missing record, connection failure, or quota response leaves Safety and saving usable. Perenual information is labeled as English and is not used to establish safety; provider photos are not displayed. Perenual plan coverage and quotas may limit results.

Run backend tests with `python -m pytest backend -q` from the project root. These tests mock Pl@ntNet and do not consume API quota.

## Requirements

- Android Studio with Android SDK 35 installed
- JDK 17
- Internet connection for the first Gradle dependency sync

## Build and lint

Use JDK 17 for the Gradle daemon, then run these commands from the project root:

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:lintDebug
```

In Android Studio, set the Gradle JDK to JDK 17. If a local `gradle/gradle-daemon-jvm.properties` specifies another Java version, its daemon criteria take precedence over `JAVA_HOME`; update the local Gradle JDK configuration to use 17. The lint tooling in this project fails to initialize with Java 25.

## Run the app

1. Open the project root (`Eco-Eye`, containing `settings.gradle.kts`) in Android Studio.
2. Set the Gradle JDK to 17.
3. Allow Gradle to sync and install any requested Android SDK components.
4. Select an Android emulator or connected Android device.
5. Press **Run**.

## Verification and submission handoff

Run `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebugAndroidTest` for JVM tests and the instrumented test APK. The JVM tests include localization checks that every language has every key, matching placeholders, the required plural forms, and no unreviewed English fallback. The on-device test APK must target a separately identified test installation; invoke instrumentation directly with `adb shell am instrument -w <test-application-id>/androidx.test.runner.AndroidJUnitRunner`. Avoid `connectedDebugAndroidTest` on an installation whose data must be preserved: that task has removed its target during previous testing.

The [submission materials](submission-output/SUBMISSION_CHECKLIST.md) include a test report, demo script and usability-session template. The locally prepared debug APK (excluded from Git) is an isolated test variant, identified and checksummed in the report; it can coexist with the main app. Install it on a selected emulator or USB device with `adb -s <serial> install -r submission-output/<isolated-apk-name>.apk` (the current file name is given in the report); this replaces only an existing installation of that isolated package. Its local backend connection requires starting the development proxy and running `adb reverse tcp:8000 tcp:8000` for the selected emulator or USB device. Use `adb devices` to check the connection, and target a device with `adb -s <serial> reverse tcp:8000 tcp:8000` when several are attached. Remove the reverse mapping when finished with `adb -s <serial> reverse --remove tcp:8000`.

The debug APK is not a standalone production deployment: live identification requires the local proxy, a configured key and network access. Without the backend, the live request reports an error and can be retried; demo results are explicitly selected and labeled. Saved records and bundled catalog content remain available offline. See [accessibility notes](ACCESSIBILITY.md) and the test report for outstanding device and assistive-technology checks. No usability sessions or recording are claimed by these materials.

## Screen orientation

Eco-Eye requests portrait orientation for its own activity. The system camera, photo picker, and browser control their own orientations, and captured-photo orientation is handled separately through EXIF. The operating system or device manufacturer may override orientation requests, especially on tablets, foldables, and large screens. Android 16 ignores orientation restrictions on displays at least 600 dp wide for apps targeting API 36 or higher, subject to its documented temporary opt-out; Android 17 removes that opt-out for apps targeting API 37. Eco-Eye currently targets API 35 and keeps responsive, scrollable layouts. See [Android orientation guidance](https://developer.android.com/develop/adaptive-apps/guides/app-orientation-aspect-ratio-resizability) and [Android 17 behavior changes](https://developer.android.com/about/versions/17/behavior-changes-17).

## Main source file

`app/src/main/java/com/example/ecoeye/MainActivity.kt`

The prototype uses a single activity and Compose Navigation. The UI is intentionally organized into small composable screens so the team can divide follow-up work.

## Suggested team contribution split

- Member 1: Home screen, navigation, visual styling
- Member 2: Camera and gallery flow
- Member 3: Plant details and safety content
- Member 4: Saved plants, testing, README, and integration

Each team member should make their own meaningful code change and commit it under their own GitHub account. Do not create commits on behalf of teammates.

## Pet-specific cautions

Profile > My pets lets you select or clear dogs, cats and rabbits. Selections persist independently of Show pet warnings. Details summarizes available cautions and Safety shows a card and source for each selected pet; unsupported pairings remain explicitly unknown. Changing selections also updates existing discoveries without altering their records or overall risk. See [CONTENT_SOURCES.md](CONTENT_SOURCES.md) for evidence, limitations and review dates. Translations are machine-assisted and have not been reviewed by fluent speakers or veterinary experts.
