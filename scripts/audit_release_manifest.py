from pathlib import Path
import xml.etree.ElementTree as ET

ns = "{http://schemas.android.com/apk/res/android}"
root = Path("app/build/intermediates")
paths = [p for p in root.rglob("AndroidManifest.xml") if "merged_manifest" in str(p) and "release" in str(p).lower() and "unit_test" not in str(p).lower()]
assert paths, "Release manifest not found"
for p in paths:
    doc = ET.parse(p).getroot()
    permissions = {e.get(ns+"name") for e in doc if e.tag.startswith("uses-permission")}
    forbidden = {"android.permission.INTERNET", "com.google.android.gms.permission.AD_ID", "com.android.vending.BILLING", "android.permission.READ_SMS", "android.permission.RECEIVE_SMS", "android.permission.MANAGE_EXTERNAL_STORAGE", "android.permission.READ_CONTACTS", "android.permission.SYSTEM_ALERT_WINDOW"}
    assert not permissions & forbidden, f"Forbidden permissions: {permissions & forbidden}"
    app = doc.find("application")
    assert app is not None and app.get(ns+"allowBackup") == "false"
    assert any(s.get(ns+"name","").endswith(".CaptureService") and s.get(ns+"permission")=="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE" for s in app.findall("service")), "Listener protection missing"
    print("PASS",p,sorted(permissions))
