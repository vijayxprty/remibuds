# Remibuds 2.1 implementation and validation

The app remains `app.dailycare`; existing routines and history retain their storage keys. The website and its published 2.0.4 download are unchanged. The source version is 2.1.0 (18).

## Behavior implemented

- The native alarm service owns sound, its notification and a queue of simultaneous reminders. Ring notifications use a separate silent channel, so a notification chime does not play over the alarm tone.
- Each alarm rings for 60 seconds. Unattended alarms snooze for the existing 5/10/15/30/60-minute preference, at most three times. After the fourth ringing period, the alarm silences without claiming completion. Manual snooze resets this unattended counter.
- Notification buttons perform durable native actions without launching MainActivity. The native alarm screen has its own task so completing it does not reveal the main app underneath. Record, Snooze and Dismiss remove the resolved alarm surface. Shared alarms require explicit member selection before recording a medicine.
- Native state revisions prevent an open WebView from overwriting actions performed in the background. A conflict refreshes records and asks the user to repeat their interrupted change.
- The water tracker starts with a personal 2,000 ml goal and 250 ml glass. It supports logging, undo, configurable goal/glass/hours and 30–180-minute reminder intervals. Water reminders are opt-in, require phone reminders/notification access, use notifications rather than loud ringing, and pause for the day once the goal is reached.
- The little garden grows from recorded drinks. A once-daily three-cloud sunshine interaction is separate from intake and medicine records. It uses bundled art and device emoji; no network or paid service is required.
- Early alerts are rearmed even when saved metadata matches, including after reboot. Equal-time early alerts are delivered as a batch instead of dropping all but one.
- Legacy history backups without name/type snapshots migrate before use. Explicitly deleting all custom nudge texts no longer restores the defaults on restart. The formerly machine-specific test fixture is now synthetic and checked in.

## Checks

- Web/model: `cd source && node --test tests/*.test.js` — 99 passed.
- Android JVM: `cd source/android && gradle :app:testDebugUnitTest` — 83 passed.
- Native Java compilation and unsigned release assembly using Gradle 8.13, JDK 21 and Android SDK 36. The normal release build retains its original offline signing configuration. Unsigned verification uses an external Gradle init script to clear release signing; no signing key is included or changed.
- Source web files and packaged Android web assets match byte for byte.
- Browser QA with separate example records: log/undo water; edit/save reminders; collect three suns; reopen garden and reload to verify persistence. Reviewed the card and dialogs at 390px width and checked water-card bounds at 320px. Fixed the button-label overflow found during this pass.

## Required device acceptance before release

No phone/emulator was connected, so unit/build/browser results do not establish Samsung lock-screen behavior. Keep the PR draft until these checks pass with an APK signed by the existing release key:

1. Ringing with the screen locked and another app open: one alarm surface, no extra notification chime, Done/Snooze returns to the previous screen.
2. Leave an alarm unattended: sound stops at 60 seconds, repeats after the selected snooze interval three times, then stays silent without a recorded log.
3. Schedule two separate reminders at the same time and a shared medicine group. Both separate alerts remain available; group records are explicit and duplicate taps do not create extra entries.
4. Perform notification actions while Remibuds is backgrounded and reopen it. Confirm records persist, and a stale open editor cannot overwrite them.
5. Reboot before an early alert and schedule equal-time early alerts. Confirm they still arrive. Test precise timing with battery optimization on/off and denied full-screen/exact-alarm permissions.
6. Turn water reminders on; verify the chosen hours/cadence, direct record/snooze actions, goal pause, undo and next-day reset. Test timezone/day rollover.

Do not uninstall the existing app to install a differently signed APK: records are local. Sign the update with the existing key and test an in-place upgrade, including backup/restore.
