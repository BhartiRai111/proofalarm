# ProofAlarm

ProofAlarm is an offline-first Android accountability alarm. Users complete a task and submit private photo or video evidence; supported on-device checks decide whether the alarm can stop.

## Build and checks

- Android Studio, JDK 17, and Android SDK 37 are required for local builds.
- CI runs `testDebugUnitTest`, `assembleDebug`, `assembleRelease`, and Compose UI tests on an API 35 emulator.
- CI publishes a debug APK and an **unsigned, minified release APK**. The release artifact is for build review; it is not signed for installation or Play Store distribution.

## Alarm reliability

- AlarmManager schedules exact alarm-clock events. Enabling an alarm requires Android's Alarms & reminders access; notifications and full-screen display may require additional Android permissions.
- Schedules are rebuilt after boot, clock/time-zone changes, app replacement, and exact-alarm access being granted again.
- Ringing uses a foreground media-playback service and holds a partial wake lock only while the alarm audio plays. Its 30-minute safety limit is preserved when Android recreates the service. A newer simultaneous alarm marks the older session interrupted.
- Users can always emergency-dismiss. Force-stop, uninstall, disabled permissions, and manufacturer battery restrictions remain controlled by Android.
- No battery-optimization exemption is requested.

## Proof and verification

- CameraX saves silent videos and photos in app-private `files/proofs`; submissions and verification results are stored in Room.
- Squats use on-device ML Kit Pose Detection and complete down/return-to-standing cycles. The current pose API is beta.
- Water videos are checked for a bottle/cup label and a hand-to-mouth gesture. This cannot establish that the user swallowed water.
- Food, gym/workout, and study photos use the bundled on-device ML Kit image-labeling model. A gym-equipment match cannot establish physical gym attendance. Labels can be wrong; low-confidence evidence is rejected or returned for another attempt.
- Jump, sleep, and medicine are not automatically verified yet. Unsupported checks do not stop the alarm.
- Confidence thresholds are request-configurable and validated to the 0..1 range. Media is not uploaded; the app does not request Internet permission.

## Permissions and privacy

- Camera access is requested only when proof capture opens.
- Photos and videos remain in private app storage. `allowBackup` is disabled.
- Pose and image-label models are bundled in the APK and can run offline. No login, analytics, or evidence upload is implemented.
- Alarm permissions and manufacturer battery settings can affect delivery; users can inspect the current system access in Android Settings.

## Physical-device validation still required

CI verifies business logic, APK variants, and Compose UI on an emulator. Before release, follow [`docs/phase6-device-checklist.md`](docs/phase6-device-checklist.md) on real Android devices, especially Android 10 and newer devices with aggressive battery management. No physical-device run is claimed by CI.

