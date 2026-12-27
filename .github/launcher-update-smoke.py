import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET


PACKAGE = 'com.gathin.tvhome'
def adb(*args, check=True):
    return subprocess.run(['adb', *args], check=check, capture_output=True, text=True, timeout=25).stdout


def key(name):
    adb('shell', 'input', 'keyevent', 'KEYCODE_' + name)


def find(test, description):
    name = '/data/local/tmp/launcher-update-smoke.xml'
    current = []
    for _ in range(7):
        adb('shell', 'rm', '-f', name)
        adb('shell', 'uiautomator', 'dump', name, check=False)
        xml = adb('exec-out', 'cat', name, check=False)
        if xml.startswith('<?xml'):
            current = list(ET.fromstring(xml).iter('node'))
            hit = next((node for node in current if test(node)), None)
            if hit is not None:
                return hit
        time.sleep(.4)
    print([(node.get('package'), node.get('resource-id'), node.get('text'), node.get('content-desc'))
           for node in current if node.get('text') or node.get('content-desc')], flush=True)
    raise AssertionError('Did not find ' + description)


def click(node):
    left, top, right, bottom = map(int, re.findall(r'\d+', node.get('bounds')))
    adb('shell', 'input', 'tap', str((left + right) // 2), str((top + bottom) // 2))
    time.sleep(.55)


def foreground(activity):
    return any(activity in line for line in adb('shell', 'dumpsys', 'window').splitlines()
               if 'mCurrentFocus=' in line)


def app_row(english, russian):
    prefixes = (english + ', ', russian + ', ')
    return find(lambda n: n.get('package') == PACKAGE and
                n.get('content-desc', '').startswith(prefixes), english)


def exercise():
    adb('shell', 'cmd', 'package', 'set-home-activity', '--user', '0', PACKAGE + '/.MainActivity')
    adb('shell', 'am', 'start', '-W', '-n', PACKAGE + '/.MainActivity')
    before = adb('shell', 'dumpsys', 'package', PACKAGE)
    assert 'versionCode=25 ' in before
    inode = re.search(r'User 0: .*?ceDataInode=(\d+)', before)[1]

    gear_id = PACKAGE + ':id/btnSettings'
    # The published 3.8.2 build can show two opt-in dialogs on a clean emulator.
    for _ in range(3):
        gear = find(lambda n:n.get("resource-id") in ("android:id/button2",gear_id),"3.8.2 setup or Home")
        if gear.get("resource-id")==gear_id: break
        assert gear.get("text","").casefold() in ("not now","не сейчас","позже","later"), gear.get("text")
        click(gear)
    assert gear.get("resource-id")==gear_id
    click(gear)
    if foreground('MainActivity'):
        key('DPAD_CENTER')
    row = app_row('Launcher update', 'Обновление лаунчера')
    click(row)
    if foreground('AppleSettingsActivity'):
        key('DPAD_CENTER')
    check = app_row('Check for updates', 'Проверить обновления')
    click(check)
    if app_row('Check for updates', 'Проверить обновления').get('focused') == 'true':
        # Right after a check, focus moves to Install. A still focused check
        # button can receive the real remote activation if tap only focused it.
        key('DPAD_CENTER')
    found=find(lambda n: '3.8.3' in n.get('text',''), 'published offer for code 26')
    assert all('-portable' not in found.get(f,'') for f in ('text','content-desc'))
    print('PASS: the TV presents 3.8.3 without a build suffix',flush=True)
    install = app_row('Install update', 'Установить обновление')
    assert foreground('LauncherUpdateActivity')

    # Exercise the native install confirmation on this disposable emulator.
    # The real TVs keep their existing Android permission state.
    adb('shell', 'cmd', 'appops', 'set', '--user', '0', PACKAGE, 'REQUEST_INSTALL_PACKAGES', 'allow')
    click(install)
    if foreground('LauncherUpdateActivity'):
        key('DPAD_CENTER')
    update = find(lambda n: 'packageinstaller' in n.get('package', '')
                  and n.get('text', '').casefold() in ('update', 'install', 'обновить', 'установить')
                  and n.get('clickable') == 'true', 'Android update confirmation')
    assert 'versionCode=25 ' in adb('shell', 'dumpsys', 'package', PACKAGE)
    click(update)
    for _ in range(20):
        after = adb('shell', 'dumpsys', 'package', PACKAGE)
        if 'versionCode=26 ' in after:
            break
        time.sleep(.6)
    else:
        raise AssertionError('Android did not install the verified update')
    assert re.search(r'User 0: .*?ceDataInode=(\d+)', after)[1] == inode
    assert 'versionName=3.8.3' in after
    print('PASS: offered version 26, verified the APK, opened native Android confirmation, and upgraded version 25 with the same data inode.', flush=True)


exercise()
