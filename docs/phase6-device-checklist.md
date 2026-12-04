# Phase 6 device validation checklist

Run these checks on physical Android devices before release. Record the device model, Android version, battery mode, and result for each run.

## Alarm and recovery

- Deny Alarms & reminders access, try to enable an alarm, and confirm the app explains why it cannot be enabled.
- Grant exact-alarm access, schedule an alarm one or two minutes ahead, lock the device, and confirm sound, notification, and lock-screen behavior.
- Repeat with the app in the background and after a normal process recreation. Android force-stop is system-controlled and is not bypassed.
- Reboot with an alarm scheduled and confirm it is restored.
- Change the system clock and time zone and confirm upcoming alarms are recalculated.
- Revoke and then regrant exact-alarm access; confirm enabled schedules recover after the grant event.
- Schedule two alarms close together and confirm there is one active sound and no permanently active old session.
- Verify, emergency-dismiss, and allow a ring to reach its timeout; confirm each path stops audio and updates the matching session.
- Test sound and voice announcement with the device locked, silent mode, and media volume changes.
- Repeat on a device with aggressive battery management. Document any manufacturer-specific setting the user must enable.

## Permissions, AI, and privacy

- Deny camera permission, confirm capture gives a clear explanation, then grant it and retry.
- With Wi-Fi and mobile data disabled, run a squat video, water video, and food/gym/study photo check after installation.
- Try poor lighting, partial-body framing, a photo without food, and a water video without a visible container; confirm uncertain or rejected results do not stop the alarm.
- Confirm retry removes the prior local proof and captures a new one.
- Confirm proof files remain under app-private storage, alarm deletion removes their files, and no network upload occurs.
- Confirm the emergency stop is available and the safety timeout works without AI completion.

## Release artifact

- The CI release APK is unsigned and minified. Sign a production build with the owner's release key only after the device checks pass; keep that key outside the repository and CI logs.
- Verify the signed APK installs and upgrades on supported Android versions before distribution.

