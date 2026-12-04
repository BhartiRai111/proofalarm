# ProofAlarm

ProofAlarm is an offline-first Android accountability alarm app. Phase 1 establishes a native Compose app, architecture foundations, persistence, theme settings, navigation, and a dashboard. Alarm scheduling, evidence capture, and verification are planned for later phases.

## Build

Open this repository in Android Studio with JDK 17 and Android SDK 36 installed. GitHub Actions runs unit tests, Compose UI tests, and a debug APK build on pushes and pull requests to `main`.

## Phase 1 scope

- Kotlin + Jetpack Compose, Navigation Compose, Material 3
- Hilt, Room, and Preferences DataStore wiring
- Dark and light themes with a persistent theme setting
- Home dashboard, alarm list, and settings destinations
- An honest empty state until alarm CRUD is implemented

No alarm scheduler, camera, or AI model is part of Phase 1. The app has no account requirement and makes no network requests.