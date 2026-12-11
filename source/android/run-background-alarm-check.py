#!/usr/bin/env python3
"""Verify real background delivery without target-app instrumentation running."""
import argparse, json, os, pathlib, shutil, subprocess, time
import xml.etree.ElementTree as ET
p = argparse.ArgumentParser(description=__doc__)
p.add_argument('--serial', required=True)
p.add_argument('--output', default='device-qa-results/background')
a = p.parse_args()
sdk = os.environ.get('ANDROID_HOME') or os.environ.get('ANDROID_SDK_ROOT', '')
adb = shutil.which('adb') or str(pathlib.Path(sdk) / 'platform-tools/adb')
cmd = [adb, '-s', a.serial]
def run(*args):
    return subprocess.check_output(cmd + list(args), text=True, stderr=subprocess.STDOUT, timeout=90)
assert run('shell', 'getprop', 'ro.kernel.qemu').strip() == '1', 'Disposable emulator required.'
out = pathlib.Path(a.output); out.mkdir(parents=True, exist_ok=True)
seed = run('shell', 'am', 'instrument', '-w', '-e', 'scenario', 'e2e-external-seed',
           'app.dailycare.test/app.dailycare.ReminderInstrumentation')
(out / 'seed.log').write_text(seed)
assert 'outcome=passed' in seed, seed
# Finishing instrumentation cancels target alarms; a normal launch rearms them.
run('shell', 'input', 'keyevent', 'KEYCODE_WAKEUP')
run('shell', 'wm', 'dismiss-keyguard')
run('shell', 'am', 'start', '-W', '-n', 'app.dailycare/.MainActivity')
run('shell', 'input', 'keyevent', 'KEYCODE_HOME')
run('shell', 'input', 'keyevent', 'KEYCODE_SLEEP')
deadline = time.monotonic() + 45
while time.monotonic() < deadline:
    notifications = run('shell', 'cmd', 'notification', 'list')
    if '|app.dailycare|1001|' in notifications:
        break
    time.sleep(1)
else:
    raise AssertionError('No foreground alarm notification after normal background scheduling.')
services = run('shell', 'dumpsys', 'activity', 'services', 'app.dailycare')
(out / 'services.txt').write_text(services)
assert 'RingService' in services and 'isForeground=true' in services, 'Ring service did not run in foreground.'
(out / 'audio.txt').write_text(run('shell', 'dumpsys', 'audio'))
subprocess.run(cmd + ['exec-out', 'screencap', '-p'], stdout=(out / 'alarm.png').open('wb'), check=True)
run('shell', 'uiautomator', 'dump', '/sdcard/remibuds-qa-window.xml')
xml = run('shell', 'cat', '/sdcard/remibuds-qa-window.xml')
(out / 'alarm-ui.xml').write_text(xml)
root = ET.fromstring(xml)
button = next(n for n in root.iter('node') if n.attrib.get('text', '').lower() == 'mark taken')
import re
left, top, right, bottom = map(int, re.findall(r'\d+', button.attrib['bounds']))
run('shell', 'input', 'tap', str((left + right) // 2), str((top + bottom) // 2))
time.sleep(1)
state_xml = run('exec-out', 'run-as', 'app.dailycare', 'cat', 'shared_prefs/reminders.xml')
state = json.loads(ET.fromstring(state_xml).find("string[@name='state']").text)
assert len(state['logs']) == 1 and state['logs'][0]['routineId'] == 'external', 'Record did not persist.'
notifications = run('shell', 'cmd', 'notification', 'list')
assert '|app.dailycare|1001|' not in notifications, 'Resolved alarm notification remained.'
activities = run('shell', 'dumpsys', 'activity', 'activities')
resumed = [line for line in activities.splitlines() if 'topResumedActivity=' in line]
assert all('app.dailycare' not in line for line in resumed), 'Finishing alarm exposed main app.'
summary = {'passed': True, 'checks': ['Normal app launch → Home → screen off → exact OS alarm → foreground ringing service → native Record tap → saved record and closed alarm, without target instrumentation running']}
(out / 'summary.json').write_text(json.dumps(summary, indent=2))
print('PASS background alarm without target instrumentation')
