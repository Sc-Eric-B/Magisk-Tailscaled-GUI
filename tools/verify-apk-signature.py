"""Reject APKs signed with anything other than the pinned long-lived key."""
import os
from pathlib import Path
import re
import subprocess

root = Path(__file__).resolve().parents[1]
expected = (root / "signing-certificate.sha256").read_text().strip().lower()
if not re.fullmatch(r"[0-9a-f]{64}", expected):
    raise SystemExit("Invalid pinned signing certificate")
sdk = Path(os.environ.get("ANDROID_HOME") or os.environ["ANDROID_SDK_ROOT"])
verifier = sdk / "build-tools/36.0.0/apksigner"
apks = sorted((root / "app/build/outputs/apk/optimized").glob("*.apk"))
if not apks:
    raise SystemExit("No APK to verify")
for apk in apks:
    result = subprocess.run([str(verifier), "verify", "--print-certs", str(apk)], capture_output=True, text=True, check=True)
    fingerprints = re.findall(r"Signer #\d+ certificate SHA-256 digest: ([0-9a-fA-F]+)", result.stdout)
    if len(fingerprints) != 1 or fingerprints[0].lower() != expected:
        raise SystemExit("Signing certificate mismatch: " + apk.name)
    print("Verified fixed signing certificate:", apk.name, expected)
