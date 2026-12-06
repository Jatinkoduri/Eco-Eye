# Follow-up verification — TASK-016 localization

Date: 2026-12-06. Scope: localization into ten languages (English default plus Spanish, Simplified Chinese, Filipino, Vietnamese, Arabic, French, Korean, Portuguese, Hindi) and the per-app language setting. Details are in [LOCALIZATION.md](../LOCALIZATION.md).

The isolated APK is built from the commit that contains this section and is excluded from Git. Its file name, source commit and SHA-256 are added to this report locally after that commit.

Environment and commands: Zulu JDK 17.0.16. A temporary init script set the application ID to `com.example.ecoeye.task016` and moved the build directory outside OneDrive; the local Java 25 daemon-criteria file was moved aside and restored. Command: `:app:assembleDebug :app:lintDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest`, plus a forced `lintAnalyzeDebug` rerun on the final source. Instrumentation used `adb shell am instrument -w com.example.ecoeye.task016.test/androidx.test.runner.AndroidJUnitRunner`; `connectedDebugAndroidTest` was not used. The original `com.example.ecoeye` installation was not modified, cleared or uninstalled.

## Automated results

- Debug build and lint **passed**: 0 errors and 13 warnings (11 dependency-update notices, `LockedOrientationActivity`, `DiscouragedApi`). None concerns translations, and no lint check is suppressed.
- 23 JVM tests **passed**: 0 failures. They include six localization resource checks (locales present; exact key parity; placeholders; per-language plural categories; array sizes; no blank or unreviewed English values), English curated-text parity with the Kotlin catalog, mapping proxy errors to localized messages, and search by localized name.
- Six isolated instrumented tests **passed** on the Pixel_10a Android 17 emulator.

## Device review (isolated app, Pixel_10a Android 17 emulator)

- **Visual:** a screen tour in all nine non-English locales, plus English: Home, Search, curated Details, Safety and Fun Fact, Saved confirmation and list, History and the Clear-history dialog, Profile, the Language dialog, Help, photo review, the connection error, demo results and demo Details. Non-curated Details and Safety were also checked in all nine locales. Arabic RTL and Hindi rendering were inspected closely. At 200% font: Arabic, Hindi, Filipino, French and Vietnamese. In dark theme: Arabic, Hindi and Simplified Chinese.
- **Automated text scan:** across all visited screens, no English resource text appeared where a translation exists. The single flag was a deliberate Filipino proper name ("ASPCA Animal Poison Control").
- **State:** language choice persisted across force-stop and relaunch, and System default cleared it. A locale change while the app was running preserved photo review, results with the chosen candidate, and unsaved Details with the submitted photo. Saving afterwards worked.
- **Spoken accessibility:** text-level only. Content descriptions and plural Profile statistics in the UI dumps are localized. TalkBack was **not** run.
- **Fluent review:** none. All translations are machine-assisted and unreviewed.

Fixed during verification: long source titles that wrapped were clipped by the link's pill shape; the Hindi theme option reused the language dialog's "system default language" text; and at 200% font, translated bottom-tab labels were cut off.

Observed and not changed: on cold start the first introduction page appears for about 0.5–1 s before Home. The pre-localization TASK-015 build behaves the same way; it comes from the TASK-014 startup gate.

Not verified: physical devices; TalkBack or other screen readers; live app-to-provider identification in a non-English locale; external source pages; and fluent-speaker or domain-expert review.

# Final test report — TASK-012

Date: 2026-12-05. Implementation source: commit `dc625d3605341d9d9b8178df2f9a7afaa697a0e2`. TASK-012 adds documentation and the local handoff artifact; the later documentation commit is reported separately in Git. No application source fix was made in TASK-012.

## Deliverable APK

- File: `Eco-Eye-1.0-task012-isolated-debug.apk` (in this directory; generated locally and excluded from the source commit).
- SHA-256: `9ADE6DFCF816E87E2BB568A3DF72710DC840C9738A256368FE5D2070E278F30C`.
- Manifest: `com.example.ecoeye.task012`, version name `1.0`, version code `1`, min SDK 26, target SDK 35; debuggable; Internet permission; app backup enabled; debug network security configuration present.
- This is the **isolated test variant**, not the main `com.example.ecoeye` app. It was installed and exercised on the emulator and can coexist with the main app, with separate data. It is debug-signed and intended for evaluation, not production distribution. Live identification requires the local development backend and a device tunnel.
- Inspected with SDK build-tools 36 `aapt dump badging` and `aapt dump xmltree ... AndroidManifest.xml`; checksum with `Get-FileHash -Algorithm SHA256`. The copied APK checksum matches the installed build artifact.

## Environment and commands

Windows; Android SDK 35 compile target; Zulu JDK 17.0.16. Android emulator: Pixel_10a AVD, `emulator-5554`, Android 17, 1080x2424 at 420 dpi. A separate `com.example.ecoeye.task012.test` instrumentation package was used. No original app installation, data clear or uninstall was performed.

Commands from the project root (a temporary Gradle init script redirected the app build directory outside OneDrive; the machine's local Java 25 daemon criteria file was temporarily moved aside and restored):

```powershell
.\gradlew.bat -I <temporary-main-build-init.gradle> :app:assembleDebug :app:lintDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest
python -m pytest backend -q
.\gradlew.bat -I <temporary-isolated-id-and-build-init.gradle> :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r <isolated-app.apk>
adb install -r <isolated-test.apk>
adb shell am instrument -w com.example.ecoeye.task012.test/androidx.test.runner.AndroidJUnitRunner
```

For reproduction, save this as a temporary init script (adapt the build-directory name as needed):

```groovy
gradle.beforeProject { project ->
    if (project.name == 'app') {
        project.layout.buildDirectory.set(new File(System.getProperty('java.io.tmpdir'), 'ecoeye-task012-isolated/app-build'))
        project.afterEvaluate { project.android.defaultConfig.applicationId = 'com.example.ecoeye.task012' }
    }
}
```

The main-build init script used the same build-directory setting with a different temporary folder and omitted the `afterEvaluate` line. APK metadata was checked before installation. The inspected instrumented tests use in-memory or uniquely named databases and test-owned files. `connectedDebugAndroidTest` was not run because a prior task documented that it removed its target installation.

Results: debug build and lint **passed**; lint 0 errors and 10 available-dependency-version warnings, matching TASK-011. Ten JVM tests, 11 mocked backend tests and six isolated instrumented tests passed. Existing Gradle and deprecated icon API notices remain. No dependencies were upgraded.

## Runtime results

- **Passed, isolated app:** camera shutter and system photo review -> explicit demo matches -> candidate confirmation -> Details with submitted-photo label; separate gallery picker -> review -> demo -> Details -> Safety -> Fun Fact -> Back -> save -> Saved -> reopen.
- **Passed:** two separate same-species demo discoveries appeared in Saved after force-stop/relaunch; reopening an entry showed the submitted-photo label; image pixels were not independently compared. History-clear cancellation left entries intact; confirmation cleared History while retaining both saved entries and the submitted-photo label on reopening.
- **Passed:** backend-unavailable error, Retry returning to the error, then Retry against a local mock returning a non-curated Dog rose candidate; Details and Safety showed `Safety information unavailable.`, and Back returned to Details. The mock process and temporary reverse mapping were stopped/removed.
- **Passed:** catalog name search for `acer`, Hazardous filter producing no matches, reset restoring the catalog, and Box Elder Details/Back; Profile/Help navigation. Save to history was switched off, persisted after force-stop, and a new explicit demo save remained in Saved after another restart without appearing in History.
- **Live service, separate from app UI:** one request through a temporarily started loopback backend using the bundled CC0 Box Elder reference photo returned HTTP 200 and three candidates. The server was stopped. This consumes live quota and is not a test of real-world identification accuracy or the full app-to-live-provider journey. Backend test suite uses mocked upstream responses.
- At simulated 360x640 dp and 200% text, Home showed both photo actions in portrait; in landscape both became visible after scrolling. Display settings were restored. This was a limited Home check. Prior TASK-011 records describe broader large-text checks and TalkBack touch activation; those are historical results, not a complete TASK-012 re-test. Prior TASK-004 recorded camera rotation/process recreation, but it was not independently reverified here.

## Remaining verification and limitations

The following were not fully verified in TASK-012: all curated plants; source and attribution links reaching their external webpages; physical-device and display-cutout behavior; systematic small-screen/200% checks beyond Home; comparing reopened photo pixels with the source; complete TalkBack spoken announcements, focus order, states and dialogs; rapid repeated taps, cancellation during identification, rotation and process recreation in the current flow; and live end-to-end app-to-provider identification. System picker was checked at default size, not the earlier problematic 200% landscape configuration. No accessibility or WCAG compliance is asserted.

Human usability sessions and video recording have not occurred. The available earlier project-pitch brief is not a verified final rubric. Production backend deployment, authentication, and physical-device testing are outside the evidence gathered. The APK is not standalone for live identification; demo mode and already-saved content are available without the service. User/device photos and app data were not included in the handoff.
