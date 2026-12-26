"""Check every merged manifest of a build for one permission.

    python3 .github/check_permission.py <folder> <permission> absent|present

Fails when the folder holds no manifest: a check that looked at nothing proves nothing.
"""
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

NAME = "{http://schemas.android.com/apk/res/android}name"


def permissions(manifest):
    return {e.get(NAME) for e in ET.parse(manifest).iter() if e.tag.startswith("uses-permission")}


def main(folder, permission, expected):
    if expected not in ("absent", "present"):
        sys.exit(f"Say absent or present, not {expected}")
    manifests = sorted(Path(folder).rglob("AndroidManifest.xml"))
    if not manifests:
        sys.exit(f"::error::No merged manifest under {folder}")
    wrong = [m for m in manifests if (permission in permissions(m)) != (expected == "present")]
    for m in wrong:
        print(f"::error::{permission} is not {expected} in {m}")
    if wrong:
        sys.exit(1)
    print(f"OK: {permission} is {expected} in {len(manifests)} merged manifest(s).")


if __name__ == "__main__":
    main(*sys.argv[1:])
