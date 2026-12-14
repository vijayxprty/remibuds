# Remibuds 2.3.0 — validation and signing status

Verified on 14 December 2026 on an isolated Android 15 / API 35 arm64 emulator (1080×2400, 420 dpi), using synthetic records only. Version 2.3.0 (20), package `app.dailycare`, label `Remibuds`. Android 8/API 26 minimum; target/compile SDK 36. Gradle 8.13, JDK 21. No new paid or network dependency.

## Implemented

Ocean-blue day palette and navy night palette; saved System/Day/Night appearance for all screens and the native alarm; consistent rounded SVG icons, corrected walking and medicine icons; searchable routine list; compact illustrated empty states; aligned history metadata and card actions; corrected dropdown decoration; modern Android Back handling; themed launcher monochrome assets; explicit automatic-backup exclusions and system restore-action validation.

All existing routine types, schedules, shared groups, ringtone/custom audio choices, record/snooze/skip/undo/earlier actions, history correction, nudge texts/hours, early alerts, personal water settings, buddy garden, JSON/CSV export, restore, diagnostics and donation controls remain reachable.

## Checks

- 102 JavaScript tests passed, including backup migration and appearance persistence without losing ringtone choices.
- 90 JVM tests passed, including native appearance policy and supported restore events.
- Release assembly and `lintRelease` passed: 0 errors, 12 warnings. Remaining warnings concern compatible newer-API manifest attributes, intentional local JavaScript, obsolete minimum-SDK guards and static launcher-image shape guidance; they are not suppressed as a group.
- Final installed build: 13 acceptance scenarios passed — modern Back, appearance/search, system tones, web water/garden, notification action, simultaneous alarms, water reminder, native revision conflict, early rearm, screen-off alarm, shared members, service rejection fallback and permission denial.
- Four actual one-minute alarm cycles passed. Each of the first three saved the chosen five-minute snooze (only the waiting interval between tests was accelerated). The fourth stopped with no fourth retry and no false medicine record.
- Actual emulator reboot delivered the armed early alert. The final system-action guard was also checked with early rearm and actual reboot.
- A normal, non-instrumented app launch followed by Home/screen-off delivered a foreground ringing alarm; tapping native Record saved the report, removed the notification and did not expose the main app.
- Same-test-key 2.0.4 → 2.3.0 in-place update kept six routines, four history records, notes and the existing ringtone URI. This is a synthetic emulator upgrade, not a production-key phone update.
- Default system ringtone played (`Ringtone.isPlaying()`), tapping its preview stopped it, the full tone list expanded, a selected tone persisted and navigation stopped playback. Physical loudness and Samsung-specific tone availability are not established by the emulator.
- Native appearance switches survived storage/reload without changing records. All four screens had no horizontal overflow or broken images. Browser checks included 320px layouts, night forms, search and corrected dropdowns. Representative foreground/background and native alarm screenshots are in the delivery folder.
- Primary text/button contrast pairs measured at least 4.75:1 for the checked day and night combinations. Source, packaged assets and assembled APK web contents are byte-identical.

The initial transition test assumed Today despite saved navigation from a previous scenario. Test fixtures now explicitly reset only their disposable saved page, and the complete sequence passed. No production navigation state was removed.

## Signing — not yet distributable as an upgrade

The published `remibuds-2.0.4.apk` certificate SHA-256 is:

`00052101e1443f9b2f926cc8f86e2e79474b90050d88888946ad33f987609231`

The original usable signing key/credentials are not available in this checkout/session. Accessible local test keys do not match that certificate. No replacement production key, preview package, renamed preview app or production signed APK is issued. Emulator tests use an external test-only signing configuration that is not part of the release.

The release artifact is explicitly **unsigned** and cannot be installed as an update as delivered. `source/android/build-upgrade.py` refuses a missing or mismatching key and verifies the output package and certificate. Its rejection of the available mismatching test key was exercised. The original key's signer (for example the existing build environment) must sign the unchanged-package release before phone installation. Never uninstall the installed app to bypass the mismatch; preserve its local records.

Physical Samsung behavior, DND and battery/deep-sleep restrictions, audible loudness, Android 8/16 runtime coverage, custom external-provider audio picker flows and a production-key in-place update remain unverified. No claim is made that every Android/OEM condition is tested or that crashes are impossible.
