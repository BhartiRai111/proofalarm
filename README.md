# ProofAlarm

ProofAlarm is an offline-first Android accountability alarm app. This repository is being built in small phases. Phase 1 establishes the native Compose app, architecture foundations, persistence, theme settings, navigation, and a dashboard. Alarm scheduling, evidence capture, and verification arrive in later phases.

## Build

Open the repository in Android Studio with JDK 17 and Android SDK 36 installed. Or use the included GitHub Actions workflow to build and test on pushes and pull requests.

## Phase 1 scope

- Kotlin + Jetpack Compose, Navigation Compose, Material 3
- Hilt, Room, and Preferences DataStore wiring
- Dark and light themes with a persistent theme setting
- Home dashboard, alarm list, and settings destinations
- Empty state until alarm CRUD is implemented

The dashboard does not claim activity completion or verify evidence. The current phase contains no alarm scheduler, camera, or AI model.
