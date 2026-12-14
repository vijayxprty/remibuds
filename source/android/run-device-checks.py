#!/usr/bin/env python3
"""Destructive acceptance tests for a disposable emulator, never a user's app data."""
import argparse
import json
import os
import pathlib
import shutil
import subprocess
import sys
import time

SCENARIOS = ['back', 'appearance', 'tones', 'web', 'notification', 'alarm', 'water', 'conflict', 'early', 'lock',
             'group', 'fallback', 'permission', 'auto-limit']
p = argparse.ArgumentParser(description=__doc__)
p.add_argument('--serial', required=True)
p.add_argument('--scenario', action='append', choices=SCENARIOS + ['upgrade', 'reboot-seed'])
p.add_argument('--reboot', action='store_true', help='Also reboot and wait for a previously scheduled early alert.')
p.add_argument('--output', default='device-qa-results')
a = p.parse_args()
adb = shutil.which('adb')
if not adb:
    sdk = os.environ.get('ANDROID_HOME') or os.environ.get('ANDROID_SDK_ROOT')
    if sdk:
        adb = str(pathlib.Path(sdk) / 'platform-tools/adb')
if not adb:
    p.error('Set ANDROID_HOME or put adb on PATH.')
cmd = [adb, '-s', a.serial]
qemu = subprocess.check_output(cmd + ['shell', 'getprop', 'ro.kernel.qemu'], text=True).strip()
if qemu != '1':
    p.error('These tests clear app records. Only a disposable Android emulator is allowed.')
out = pathlib.Path(a.output)
out.mkdir(parents=True, exist_ok=True)
results = []


def run_case(scenario):
    print('Running', scenario, flush=True)
    permission = ['shell', 'pm', 'revoke', 'app.dailycare', 'android.permission.POST_NOTIFICATIONS']
    if scenario == 'permission':
        subprocess.run(cmd + permission, check=True)
    try:
        result = subprocess.run(cmd + ['shell', 'am', 'instrument', '-w', '-e', 'scenario',
                                      'e2e-' + scenario, 'app.dailycare.test/app.dailycare.ReminderInstrumentation'],
                                text=True, capture_output=True, timeout=360)
    finally:
        if scenario == 'permission':
            permission[2] = 'grant'
            subprocess.run(cmd + permission, check=True)
    log = result.stdout + result.stderr
    (out / (scenario + '.log')).write_text(log)
    passed = result.returncode == 0 and 'INSTRUMENTATION_RESULT: outcome=passed' in log
    checks = [line.split('check=', 1)[1] for line in log.splitlines()
              if line.startswith('INSTRUMENTATION_STATUS: check=')]
    results.append({'scenario': scenario, 'passed': passed, 'checks': checks})
    for check in checks:
        print(' ', check, flush=True)
    print('PASS' if passed else 'FAIL', scenario, flush=True)
    (out / 'summary.json').write_text(json.dumps(results, indent=2))
    if not passed:
        print('\n'.join(line for line in log.splitlines() if 'reason=' in line), file=sys.stderr)
        sys.exit(1)


for scenario in a.scenario or SCENARIOS:
    run_case(scenario)
if a.reboot:
    run_case('reboot-seed')
    subprocess.run(cmd + ['reboot'], check=True)
    subprocess.run(cmd + ['wait-for-device'], check=True, timeout=120)
    for _ in range(90):
        ready = subprocess.run(cmd + ['shell', 'getprop', 'sys.boot_completed'], text=True, capture_output=True)
        if ready.stdout.strip() == '1':
            break
        time.sleep(1)
    else:
        raise SystemExit('Emulator did not finish booting.')
    # Starting app instrumentation force-stops the target and cancels its alarms.
    # Observe reboot delivery from the shell instead, without opening the app.
    def poll(command, match, seconds):
        deadline = time.monotonic() + seconds
        while time.monotonic() < deadline:
            probe = subprocess.run(cmd + command, text=True, capture_output=True)
            if match in probe.stdout:
                return probe.stdout
            time.sleep(1)
        raise SystemExit('Reboot check timed out: ' + match)
    armed = poll(['shell', 'dumpsys', 'alarm'], 'app.dailycare.EARLY', 20)
    (out / 'reboot-armed.txt').write_text(armed)
    delivered = poll(['shell', 'cmd', 'notification', 'list'], 'early|reboot', 180)
    (out / 'reboot-notifications.txt').write_text(delivered)
    services = subprocess.check_output(cmd + ['shell', 'dumpsys', 'activity', 'services', 'app.dailycare'], text=True)
    if 'ServiceRecord' in services and 'RingService' in services:
        raise SystemExit('Early reboot alert unexpectedly started the ring service.')
    results.append({'scenario': 'actual-reboot-delivery', 'passed': True,
                    'checks': ['Rearmed actual OS alarm after reboot and delivered early notification without opening the app or starting alarm audio']})
    (out / 'summary.json').write_text(json.dumps(results, indent=2))
    print('PASS actual-reboot-delivery', flush=True)
