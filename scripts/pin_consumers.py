"""Record the approved, clean local Kit commit in the two consumer pin files."""
from pathlib import Path
import argparse
import re
import subprocess
import tomllib

kit = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--write", action="store_true", help="Update the two reviewed pin files")
args = parser.parse_args()


def git(*args):
    return subprocess.check_output(["git", "-C", str(kit), *args], text=True).strip()


if git("status", "--porcelain"):
    raise SystemExit("Finish reviewing and committing the Kit before pinning the consumers")
revision = git("rev-parse", "HEAD")
version = re.search(r'^val kitVersion = "(.+?)"$', (kit / "build.gradle.kts").read_text(), re.M)[1]
targets = []
for app in ("Nesland", "TaskerIslandIntegration"):
    root = kit.parent / app
    target = root / "config/island-kit.toml"
    if tomllib.loads(target.read_text())["repository"] != "Nes0x/nesland-island-kit":
        raise SystemExit(f"Unexpected repository in {target}")
    versions = re.findall(r'pl\.nes0x\.islandkit:[^:"]+:([^"]+)', (root / "app/build.gradle.kts").read_text())
    if set(versions) != {version}:
        raise SystemExit(f"Review the Kit dependencies in {app} first")
    targets.append(target)

for target in targets:
    print(target, revision)
    if args.write:
        target.write_text(f'repository = "Nes0x/nesland-island-kit"\nrevision = "{revision}"\n', encoding="utf-8")
