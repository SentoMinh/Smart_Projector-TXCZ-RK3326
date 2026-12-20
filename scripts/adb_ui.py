"""Small ADB UI helper for the Smart_Projector (TXCZ RK3326).

Setup:
    adb connect <projector-ip>:5555
    set ADB_DEVICE=<projector-ip>:5555        (required; e.g. 192.168.1.50:5555)
    set ADB_PATH=adb                           (optional; path to adb.exe)

Usage:
    python adb_ui.py dump                 list texts/buttons on screen (uiautomator)
    python adb_ui.py tap <x> <y>          send a touch
    python adb_ui.py key <KEYCODE|name>   send a key event (e.g. 3=HOME, 23=DPAD_CENTER)
    python adb_ui.py start <pkg/activity> start an activity
    python adb_ui.py text <words>         type text
    python adb_ui.py focus                print the currently focused window
    python adb_ui.py sh "<cmd>"           run a shell command

Note: `uiautomator dump` can hang while a GPU/streaming surface or a system dialog is
in front (observed with Moonlight's AppView / pairing dialog). Use the other commands
then. `screencap` returns empty files on this firmware.
"""
import os
import subprocess
import sys
import xml.etree.ElementTree as ET

ADB = os.environ.get("ADB_PATH", "adb")
DEV = os.environ.get("ADB_DEVICE", "")
if not DEV:
    print("Set ADB_DEVICE=<projector-ip>:5555 first (e.g. set ADB_DEVICE=192.168.1.50:5555)")
    sys.exit(1)


def adb(args, check=True):
    p = subprocess.run([ADB, "-s", DEV] + args, capture_output=True, text=True,
                       encoding="utf-8", errors="replace")
    if check and p.returncode != 0:
        print("ERR", p.stderr.strip())
    return p.stdout


def ensure():
    out = subprocess.run([ADB, "devices"], capture_output=True, text=True).stdout
    if DEV not in out or "\tdevice" not in out:
        subprocess.run([ADB, "connect", DEV], capture_output=True, text=True)


def dump():
    adb(["shell", "uiautomator dump /data/local/tmp/ui.xml >/dev/null 2>&1"])
    xml = adb(["exec-out", "cat", "/data/local/tmp/ui.xml"])
    try:
        root = ET.fromstring(xml)
    except Exception as e:
        print("parse error:", e, xml[:200])
        return
    for node in root.iter():
        a = node.attrib
        text = a.get("text", "") or a.get("content-desc", "")
        if not text:
            continue
        rid = a.get("resource-id", "").split("/")[-1]
        flags = []
        if a.get("focused") == "true":
            flags.append("FOCUSED")
        if a.get("clickable") == "true":
            flags.append("click")
        if a.get("scrollable") == "true":
            flags.append("scroll")
        print(f"[{rid}] {a.get('class','').split('.')[-1]} '{text[:160]}' {a.get('bounds','')} {' '.join(flags)}")


def main():
    ensure()
    if len(sys.argv) < 2:
        print(__doc__)
        return
    cmd = sys.argv[1]
    if cmd == "dump":
        dump()
    elif cmd == "tap":
        adb(["shell", f"input tap {sys.argv[2]} {sys.argv[3]}"]); print("tapped", sys.argv[2], sys.argv[3])
    elif cmd == "key":
        adb(["shell", f"input keyevent {sys.argv[2]}"]); print("key", sys.argv[2])
    elif cmd == "start":
        print(adb(["shell", f"am start -n {sys.argv[2]}"]).strip())
    elif cmd == "text":
        adb(["shell", "input text " + sys.argv[2].replace(" ", "%s")]); print("typed", sys.argv[2])
    elif cmd == "focus":
        print(adb(["shell", "dumpsys window windows | grep mCurrentFocus | head -1"]).strip())
    elif cmd == "sh":
        print(adb(["shell", " ".join(sys.argv[2:])]))
    else:
        print(__doc__)


if __name__ == "__main__":
    main()
