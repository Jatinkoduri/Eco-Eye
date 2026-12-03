# Eco-Eye – Android Prototype

Eco-Eye is a camera-first Android prototype for exploring local plants. It is built with Kotlin, Jetpack Compose, Material 3, and Navigation Compose.

## Current prototype features

- Home screen with camera and gallery entry points
- Camera capture through the Android system camera
- Gallery image selection through the Android photo picker
- Identification-result screen
- Plant details and fun facts
- Plant safety information, including pet/child cautions
- Save plants and view the saved list
- Sample plant data for Virginia Creeper, Poison Ivy, Box Elder, and Lily of the Valley

## Important implementation note

This is an interactive course prototype, not a production plant-identification system. Camera and gallery selection launch successfully, but the identification result is currently a clearly labeled sample result (Virginia Creeper). No machine-learning model, plant-identification API, GPS lookup, or verified toxicity database is connected yet. Safety text is educational placeholder content and should not be used to make real-world exposure decisions.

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

1. Download and unzip the project.
2. Open the `EcoEyeAndroid` folder in Android Studio.
3. Allow Gradle to sync and install any requested Android SDK components.
4. Select an Android emulator or connected Android device.
5. Press **Run**.

## Main source file

`app/src/main/java/com/example/ecoeye/MainActivity.kt`

The prototype uses a single activity and Compose Navigation. The UI is intentionally organized into small composable screens so the team can divide follow-up work.

## Suggested team contribution split

- Member 1: Home screen, navigation, visual styling
- Member 2: Camera and gallery flow
- Member 3: Plant details and safety content
- Member 4: Saved plants, testing, README, and integration

Each team member should make their own meaningful code change and commit it under their own GitHub account. Do not create commits on behalf of teammates.

## GitHub setup

Create an empty GitHub repository named `Eco-Eye` (or use your team's agreed name), then from this project folder run:

```bash
git init
git add .
git commit -m "Initial Eco-Eye Android prototype"
git branch -M main
git remote add origin https://github.com/YOUR-TEAM/Eco-Eye.git
git push -u origin main
```

Replace the remote URL with the actual repository URL. Add teammates as collaborators in GitHub settings.


- Test camera capture on a physical device or emulator with a camera app.
- Test gallery selection.
- Test the result, details, safety, and saved-plant navigation.
- Ask each teammate to contribute and push at least one code commit.
- Record a short touchscreen/emulator demo with task title overlays and voiceover.
