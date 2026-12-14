# Remibuds 2.3 — Android upgrade

Remibuds is a private, offline Android app for prescribed care, daily routines and one-time to-dos. Version **2.3.0 (20)** preserves the `app.dailycare` package, Remibuds app label, existing `daily-care-personal-v1` storage and native reminder records. No account, analytics, advertising, server, paid dependency or Internet permission is added.

## What the app does

- Medicine/care types, activities and to-dos retain their names, notes, amounts, illustrations, multiple times, days, start dates, due dates and before/repeat options.
- Today supports Record, Snooze, Skip, earlier reports and Undo. Shared reminders keep explicit member selection and separate reports. History supports routine filtering, time correction and Undo. Medicine schedule changes after a report take effect tomorrow.
- Alarms use the selected system/custom ringtone. A native screen handles Record, Snooze and Dismiss without opening the main app. Each unattended ring stops after 60 seconds and uses the selected snooze duration, for at most three automatic snoozes. A fourth ring stops without another retry. Ringing uses a silent companion notification to avoid a second notification sound. OS service rejection falls back to a normal actionable notification.
- Personal water tracking defaults to a 2-litre goal and configurable glass size, interval and hours. Quiet reminders pause at the goal. The buddy garden grows from actual logged water; collecting its three suns never fabricates water or routine records.
- System / Day / Night appearance applies to all web screens, forms and the native alarm. The ocean-blue theme uses local OFL Nunito and consistent rounded SVG icons. Routines include an on-device search field.
- Streaks, editable rotating nudge texts, nudge hours, quiet early alerts, 12/24-hour time and snooze choices remain available.
- Manual JSON backup/restore, history CSV export, donation links, diagnostics and local-data deletion remain available. Automatic cloud backup and device transfer are excluded; records reflect the user's reports, not proof of taking a medicine.

## Building a compatible upgrade

The published APK in the repository is still **2.0.4**. Its signing key is **not in GitHub**. A private key cannot be recovered from an APK's public certificate. Do not create a replacement key, change the package, or uninstall the existing app to bypass a signature mismatch.

Use `android/build-upgrade.py --keystore /private/path/to/original.keystore --alias ORIGINAL_ALIAS --gradle /path/to/gradle` with `CARE_STORE_PASSWORD`, `CARE_KEY_PASSWORD`, `JAVA_HOME` (JDK 21) and `ANDROID_HOME` supplied securely. Gradle 8.13 and Android SDK 36 are used. Passwords are never printed or saved by this script.

The script compares the keystore certificate with `../remibuds-2.0.4.apk` before assembly and verifies the resulting APK certificate and package again afterwards. A missing or mismatching key fails without generating a new one. `CARE_KEYSTORE` and `CARE_KEY_ALIAS` can also configure the existing Gradle signing block. Source and packaged web assets must remain byte-identical.

## Verification

Run `npm test` here for the JavaScript models. Run Android `testDebugUnitTest` (or release equivalent) and `lintRelease` with the SDK/JDK configured. `android/run-device-checks.py` and `android/run-background-alarm-check.py` run destructive synthetic-data acceptance tests on an explicitly named disposable emulator; never run them against a user's installation.

Current results, signing status and device limits are in [2.3 validation](../docs/remibuds-2.3-validation.md). Earlier alarm/reboot evidence is retained in the 2.1 validation report. A test-key build proves emulator behavior, not an in-place update of the production-signed phone app. Physical Samsung audio, DND and battery restrictions still require device acceptance.
