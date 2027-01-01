#!/usr/bin/env python3
"""Tworzy plik źródła SideStore/AltStore dla jednego wydania."""
import argparse
import json
import os
from datetime import datetime, timezone

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--repo", required=True, help="właściciel/nazwa")
parser.add_argument("--tag", required=True, help="np. v0.1.0")
parser.add_argument("--build", required=True)
parser.add_argument("--ipa", required=True)
parser.add_argument("--output", required=True)
args = parser.parse_args()

icon = (
    f"https://raw.githubusercontent.com/{args.repo}/{args.tag}"
    "/iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/icon.png"
)
source = {
    "name": "Tankowania",
    "iconURL": icon,
    "website": f"https://github.com/{args.repo}",
    "apps": [
        {
            "name": "Tankowania",
            "bundleIdentifier": "io.github.radoslawbiesek.tankowania",
            "developerName": args.repo.split("/")[0],
            "localizedDescription": "Prosty dziennik tankowań zapisywany w pliku CSV.",
            "iconURL": icon,
            "category": "utilities",
            "versions": [
                {
                    "version": args.tag.removeprefix("v"),
                    "buildVersion": args.build,
                    "date": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
                    "downloadURL": (
                        f"https://github.com/{args.repo}/releases/download/"
                        f"{args.tag}/{os.path.basename(args.ipa)}"
                    ),
                    "size": os.path.getsize(args.ipa),
                    "minOSVersion": "16.0",
                }
            ],
            "appPermissions": {"entitlements": [], "privacy": {}},
        }
    ],
}
with open(args.output, "w", encoding="utf-8") as file:
    json.dump(source, file, ensure_ascii=False, indent=2)
