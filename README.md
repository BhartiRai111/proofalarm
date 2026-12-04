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

The dashboard does not claim activity completion or verify evidence. Alarm CRUD, repeat scheduling, ringing, and the active alarm interface are implemented in Phase 2. Camera capture and AI verification are not included yet.

## Phase 2 alarm behavior

- Create, edit, enable, disable, and delete alarms with one-time, daily, weekly, or custom weekday repeats.
- Save activity-specific proof requirements, system alarm sound selection, and voice announcements locally.
- Exact alarms use Android's Alarms & reminders special access. Notifications and full-screen alarm display may also require user permission.
- Alarms recover after reboot, device time/time-zone changes, app replacement, and exact-alarm access being granted again.
- Active alarms ring for at most 30 minutes and always offer emergency dismissal.

Phase 2 stores proof requirements and displays them at alarm time; it does not capture media, verify activity completion, or record task sessions. Food photos and workout-ready photos are prompts, not proof that eating or gym attendance occurred. Physical-device alarm reliability still needs validation across Android vendors and battery settings.

## Phase 3 proof capture

- CameraX 1.7 captures task-specific photos or silent videos in app-private `files/proofs` storage.
- Captures can be previewed, retaken, submitted to the local Room database, and deleted before returning to the ringing alarm.
- A proof submission is marked `PENDING`; submitting it does not stop the alarm or claim that the activity was verified.
- Camera permission is requested only when a user opens capture. Media is not uploaded to a server, and video microphone audio is disabled.
- Deleting an alarm also removes its saved proof records and local files.

Camera and video behavior still needs physical-device testing. On-device AI verification is Phase 4.
