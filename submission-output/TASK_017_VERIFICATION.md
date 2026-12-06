# TASK-017 verification

Verified 2026-12-06 with JDK 17, using application ID `com.example.ecoeye.task017` and a separate temporary source/build directory. No original app installation, removal, or data clearing occurred.

- `assembleDebug`, `lintDebug`, `testDebugUnitTest`, and `assembleDebugAndroidTest` passed. Lint reported 0 errors and 13 warnings, matching TASK-016. The JVM suite ran 27 tests with no failures.
- The isolated test APK was installed and invoked directly with `am instrument`: six instrumented tests passed, including preferences reopening, selection and clearing, and existing discovery repository tests. Assembly alone is not counted as a test run.
- Emulator (portrait): dog-only, cat-only, rabbit-only, dog plus rabbit and no pets; separate unknown and toxic results; warning toggle off/on with selection retained; configuration link and Back updating the currently open discovery; a saved catalog discovery reflecting changed settings after force-stop/restart; Safety source and precaution for a dog. No live identification was used.
- Visually inspected Arabic RTL Profile and saved Details in dark theme at 200% font; checked ordinary English in light theme. Restored emulator font scale and night mode afterwards. Localization parity and placeholder tests cover all ten resource sets.
- Not individually exercised: all 12 pairings in the UI, unknown live-species UI, every language visually, Safety at 200% Arabic, TalkBack, physical devices, and all device sizes. Unknown non-curated species and every curated pairing are covered by JVM evidence tests. Machine-assisted translations and the pet content have not had fluent-speaker or veterinary expert review.
