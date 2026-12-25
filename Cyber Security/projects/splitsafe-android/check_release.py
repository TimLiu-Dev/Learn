"""Builds the release, and looks at the finished APK like a stranger would.

python3 check_release.py            your app        python3 check_release.py solution
"""
import os
import re
import subprocess
import sys
import zipfile
import xml.etree.ElementTree as ET
from pathlib import Path

here = Path(__file__).parent
name = sys.argv[1] if len(sys.argv) > 1 else "starter"
sdk = Path(os.environ.get("ANDROID_HOME") or Path.home() / "Library/Android/sdk")
analyzer = next((p for p in [sdk / "cmdline-tools/latest/bin/apkanalyzer", *sdk.glob("cmdline-tools/*/bin/apkanalyzer"), *sdk.glob("tools/bin/apkanalyzer")] if p.exists()), None)
if not analyzer:
    sys.exit("apkanalyzer was not found. Install \"Android SDK Command-line Tools\" in the SDK Manager of Android Studio, or set ANDROID_HOME.")
build = subprocess.run(["./gradlew", "--console=plain", "-q", f":{name}:assembleRelease"], cwd=here, capture_output=True, text=True)
if build.returncode:
    sys.exit("The release does not build:\n" + build.stderr[-2000:])
apk = next((here / name / "build/outputs/apk/release").glob("*.apk"))


def ask(*args):
    return subprocess.run([str(analyzer), *args], capture_output=True, text=True, check=True).stdout


A = "{http://schemas.android.com/apk/res/android}"
app = ET.fromstring(ask("manifest", "print", str(apk))).find("application")
dex = b"".join(zipfile.ZipFile(apk).read(n) for n in zipfile.ZipFile(apk).namelist() if n.endswith(".dex"))
source = here / name / "src/main"


def xml_of(attribute):
    """The XML file that the manifest names, from your source code"""
    text = (source / "AndroidManifest.xml").read_text()
    found = re.search(attribute + r'="@xml/(\w+)"', text)
    return ET.parse(source / f"res/xml/{found[1]}.xml").getroot() if found else None


bad = 0


def check(number, title, ok, why):
    global bad
    bad += not ok
    print("PASS" if ok else "FAIL", f"{number} {title}" + ("" if ok else f"\n     {why}"))


network, rules = xml_of("android:networkSecurityConfig"), xml_of("android:dataExtractionRules")
certificates = [] if network is None else [c.get("src") for c in network.iter("certificates") if c.get("src") == "user"]
debug_only = [] if network is None else [c for d in network.iter("debug-overrides") for c in d.iter("certificates")]
clear = app.get(A + "usesCleartextTraffic") == "true" or (network is not None and any(e.get("cleartextTrafficPermitted") == "true" for e in network.iter()))
filters = [f for f in app.iter("intent-filter") if any(d.get(A + "scheme") == "https" for d in f.iter("data"))]
both = rules is not None and all(rules.find(part) is not None and rules.find(part).find("exclude") is not None for part in ("cloud-backup", "device-transfer"))

check("0063", "release is not debuggable", app.get(A + "debuggable") != "true", "With run-as, everybody with a cable reads all files.")
check("0026", "no traffic without encryption", not clear, "usesCleartextTraffic and cleartextTrafficPermitted must not be true.")
check("0027", "no certificates of the user", len(certificates) == len([c for c in debug_only if c.get("src") == "user"]), "Trust them only inside debug-overrides, for your own proxy.")
check("0006", "the session is not in any backup", app.get(A + "allowBackup") == "false" and both, "allowBackup false is not enough on newer devices. Add dataExtractionRules with exclude, for cloud-backup and device-transfer.")
check("0029", "links are verified", bool(filters) and all(f.get(A + "autoVerify") == "true" for f in filters), "Without autoVerify, another app can offer itself for our links.")
check("0004", "no payment key in the app", b"demo_live_" not in dex, "The key is in the APK for everyone. Such requests belong to our own server. (And the old key must be replaced.)")
check("0059", "R8 made the app small", b"Lcom/splitsafe/app/Session;" not in dex, "Switch on isMinifyEnabled. This is no protection for secrets, but it removes unused code and names.")
print("\nThe release looks good." if not bad else f"\n{bad} to go.")
sys.exit(1 if bad else 0)
