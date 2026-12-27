import hashlib
import pathlib
import re
import time
import zipfile

import hashlib
import json
import os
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
    print([x for x in adb("shell","dumpsys","window").splitlines() if 'mCurrentFocus' in x],flush=True)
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


apk=next(pathlib.Path("downloads").glob("*.apk"))
receiver=pathlib.Path("app/src/main/assets/airplay/AirPlay-Server.apk")
name=next(l.split(": ",1)[1] for l in (receiver.parent/"NOTICE.txt").read_text().splitlines() if l.startswith("Package: "))
original=receiver.read_bytes()
with zipfile.ZipFile(apk) as packaged:
    assert packaged.read("assets/airplay/AirPlay-Server.apk")==original

def home():
    adb('shell','am','start','-W','-n',PACKAGE+'/.MainActivity')
    time.sleep(.8)

def activate(node):
    click(node)
    if node.get("focused")!="true" and foreground("AirPlayActivity"):
        active=find(lambda n:n.get("focused")=="true" and n.get("content-desc","").startswith("AirPlay Server,"),"focused receiver")
        key("DPAD_CENTER")

def install_row():
    return app_row("AirPlay Server", "AirPlay Server")

print(adb("shell","getprop","ro.product.cpu.abilist"),flush=True)
adb("shell","wm","size","1920x1080")
adb("shell","wm","density","320")
adb("shell","settings","put","system","accelerometer_rotation","0")

assert not adb("shell","pm","path",name,check=False).startswith("package:")
adb('shell','cmd','package','set-home-activity','--user','0', PACKAGE+'/.MainActivity')
home()
gear_id=PACKAGE+":id/btnSettings"
for _ in range(3):
    p=find(lambda n:n.get("resource-id") in ("android:id/button2",gear_id),"Home without AirPlay setup")
    if p.get("resource-id")==gear_id: break
    assert p.get("text","").lower() in ("not now","не сейчас"),p.get("text")
    click(p)
assert p.get("resource-id")==gear_id
assert not adb("shell","pm","path",name,check=False).startswith("package:")
click(p)
if foreground("MainActivity"): key("DPAD_CENTER")
def settings_click(row):
    if row.get('focused')=='true':
        key("DPAD_CENTER")
    else:
        click(row)
        if foreground("AppleSettingsActivity"):key("DPAD_CENTER")
    time.sleep(.8)
settings_click(app_row("Launcher update","Обновление лаунчера"))
check=app_row("Check for updates","Проверить обновления")
assert foreground("LauncherUpdateActivity")
view=ET.fromstring(adb('exec-out','cat','/data/local/tmp/launcher-update-smoke.xml'))
labels=' '.join((n.get("text","")+" "+n.get("content-desc","")) for n in view.iter('node'))
assert "airplay" not in labels.lower() and "3.8.3" in labels and "-portable" not in labels,labels
print("PASS: no AirPlay popup at startup, launcher update shows the numeric version and only update actions",flush=True)
key("BACK")
time.sleep(.65)
def choose_airplay():
    row=app_row("AirPlay","AirPlay")
    settings_click(row)
    time.sleep(.6)
choose_airplay()
assert foreground("AirPlayActivity")
install=install_row()
assert "Install" in install.get("content-desc") or "Установить" in install.get("content-desc")
print("PASS: AirPlay setup opens only from the dedicated settings row",flush=True)
# Only the disposable emulator gets permission to show Android's native install confirmation.
adb("shell","cmd","appops","set","--user","0",PACKAGE,"REQUEST_INSTALL_PACKAGES","allow")
adb("shell","svc","wifi","disable")
adb("shell","svc","data","disable")
activate(install)
confirm=find(lambda n:"packageinstaller" in n.get("package","") and n.get("text","").lower() in ("install","установить") and n.get('clickable')=='true',"Android receiver installation confirmation")
assert not adb("shell","pm","path",name,check=False).startswith("package:")
click(confirm)
for step in range(32):
    if 'versionCode=36 ' in adb('shell','dumpsys','package',name): break
    time.sleep(.45)
else: raise AssertionError('Receiver not installed')
device_apk=adb('shell','pm','path',name).strip().split(':')[1]
assert adb('shell','sha256sum',device_apk).split()[0]==hashlib.sha256(original).hexdigest()
print("PASS: user confirmation required, offline install completed with original AirPlay Server APK",flush=True)
adb('shell','am','force-stop',PACKAGE)
home()
click(find(lambda n:n.get("resource-id")==gear_id,"settings after receiver installed"))
if foreground("MainActivity"): key("DPAD_CENTER")
choose_airplay()
# Android can present a permission prompt on top of the freshly launched
# receiver. Assert the actual resumed task and its process without granting it.
for _ in range(25):
    current=adb('shell','dumpsys','activity','activities').splitlines()
    resumed=[x for x in current if 'topResumedActivity=' in x or 'mResumedActivity:' in x]
    windows=[l for l in adb('shell','dumpsys','window').splitlines() if 'mCurrentFocus=' in l]
    process=adb('shell','pidof',name,check=False).strip()
    if any(name+'/' in r for r in resumed+windows):break
    if process and any('permissioncontroller' in r.lower() or 'GrantPermissionsActivity' in r for r in windows) and any(name+'/' in r and 'ActivityRecord' in r for r in current):break
    time.sleep(.45)
else:
    print('Resumed',resumed,windows)
    print([x for x in current if name+'/' in x][:5])
    print([x for x in adb('shell','logcat','-t','500','-d','ActivityTaskManager:I','AndroidRuntime:E','*:S').splitlines() if name in x or 'FATAL EXCEPTION' in x][-8:])
    raise AssertionError('The installed receiver did not open from the AirPlay row')
assert not foreground("LauncherUpdateActivity") and not foreground("AirPlayActivity")
print("PASS: Settings AirPlay opens the installed app on relaunch",flush=True)
