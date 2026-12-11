# Remibuds 2.1 implementation and validation

Verified on 11 December 2026 against a disposable Android 15 / API 35 arm64 emulator (1080×2400, 420 dpi). Native code targets SDK 36. Builds used Gradle 8.13 and JDK 21. All device records were synthetic. No production data or release signing key was used.

## Fixes found during end-to-end verification

- **Water delivery outside its selected hours:** Android-delayed water reminders could survive into the evening or next day. Delivery now checks the current day, hours, goal and freshness. Old backlog expires, and water notifications have a timeout bounded by the end hour. A regression test failed before this fix and passes afterward.
- **Silent fallback when Android rejects the ring service:** the fallback previously used the silent alarm channel. Service rejection now produces an ordinary notification on the normal reminder channel, retains usable native actions, and records a diagnostic. Tested by injecting a service-start SecurityException while using the real Android notification manager.
- **Manual snooze retry allowance:** in-app snooze now resets automatic retry counts, matching the native action. A shared alarm timeout also leaves an individually snoozed member's later time intact. Added model and native regression tests.
- **Alarm surface:** filled the entire viewport with the alarm background and corrected status/navigation icon contrast after inspecting emulator screenshots.

## Behavior preserved

`app.dailycare`, existing storage keys and history remain intact. Source version is 2.1.0 (18). The public website, published 2.0.4 download and release signing configuration remain unchanged.

Alarms ring for 60 seconds and automatically snooze for the selected duration at most three times. The fourth unattended ringing period stops without recording completion. Native Record, Snooze and Dismiss actions do not open the main app. Simultaneous alarms queue, and shared medicine alarms require an explicit action for each member. Ring notifications use a silent channel so they do not chime over the alarm tone.

The water tracker has a configurable personal goal, glass size, hours and interval. Water reminders are opt-in and require phone-reminder and notification access. They pause at the daily goal. The buddy garden's daily sunshine interaction never records water or medicine actions.

Earlier fixes remain covered: rearming after reboot, equal-time early-alert batching, legacy history backup migration, preserving an empty nudge-text list and preventing stale WebView saves from overwriting native actions.

## Verification results

| Layer | Result |
| --- | --- |
| Web/model tests | 100 passed |
| Android JVM tests | 87 passed |
| Native compilation, release vital lint, unsigned release assembly | Passed |
| Source and Android-packaged web assets | Byte-for-byte match |
| Installed-app water/garden UI | Real injected touch events, durable log/undo, sunshine and reload passed |
| Scheduled notification | AlarmManager → receiver → Record action → persisted record and removed notification; main app stayed closed |
| Simultaneous and shared alarms | Queue advancement, Snooze, individual shared-member recording passed |
| Screen-off alarm | Native full-screen surface appeared; Dismiss stopped sound without recording |
| Unattended retry limit | Four real ~60-second ringing periods; three five-minute snoozes saved, then no fourth retry or completion record |
| Water delivery | Quiet scheduled notification, direct drink recording and daily-goal pause passed |
| Background data conflict | Stale native revision rejected; background medicine record survived |
| Permissions/service rejection | Notification denial and injected service rejection handled without a fabricated completion |
| Actual reboot | Early OS alarm rearmed and its notification delivered after reboot without reopening the app |
| Normal background execution | With no target-app instrumentation running: normal launch → Home → screen off → alarm → native Record tap → persisted record and closed alarm passed |
| In-place upgrade | Test-signed 2.0.4 → 2.1.0 retained all six synthetic routines and four history records and loaded the new UI |

The retry test waited the full 60 seconds for every ringing period. It asserted each saved five-minute snooze, then shortened only the *test's wait between rings* to two seconds. It did not wait 15 real minutes between all retries. Sound playback was checked through Android MediaPlayer state and the running foreground service; the headless emulator's host audio output was muted.

Browser QA additionally reviewed the water card and dialogs at 390px width and bounds at 320px. Installed Android screenshots were inspected for the garden and native alarm surface.

Starting or finishing target-app instrumentation force-stops its process and can cancel its alarms. Reboot and normal-background acceptance therefore use external shell observation and actual input, outside the target instrumentation process.

## Repeat the checks

Build and install the app and its separate test APK on a **disposable emulator**. These scenarios replace its app records. The scripts reject physical devices.

```sh
cd source
node --test tests/*.test.js
cd android
gradle :app:testDebugUnitTest
gradle -PremibudsTestBuildType=debug :app:assembleDebug :app:assembleDebugAndroidTest
adb -s emulator-5580 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5580 install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5580 shell pm grant app.dailycare android.permission.POST_NOTIFICATIONS
adb -s emulator-5580 shell appops set app.dailycare SCHEDULE_EXACT_ALARM allow
adb -s emulator-5580 shell appops set app.dailycare USE_FULL_SCREEN_INTENT allow
python3 run-device-checks.py --serial emulator-5580 --reboot
python3 run-background-alarm-check.py --serial emulator-5580
```

`ANDROID_HOME` or `ANDROID_SDK_ROOT` must identify the SDK if `adb` is not on PATH. Results and logs go into `device-qa-results`. The upgrade check used the repository's original 2.0.4 source and current source, signed with the same disposable test key; it was not an upgrade of a production-signed installation.

## Remaining physical-device acceptance

These results establish the tested Android 15 emulator flows, not every Android/OEM combination. Still check on the user's Samsung phone: audible loudness, vibration, Do Not Disturb settings, OEM battery restrictions/deep sleep, a PIN/biometric lock screen, and an in-place update signed with the existing production key. A release-key-signed APK has not been published. Do not uninstall the existing app or install a differently signed build to bypass an update mismatch: records are local.
