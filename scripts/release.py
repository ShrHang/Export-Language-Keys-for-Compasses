"""Build and stage exact 1.20.x targets locally. No upload mode."""
import hashlib
import json
import os
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
os.chdir(ROOT)
PLAN = Path("build/release-plan.json")
STAGE = Path("publishing/build/publishMods")
PROJECTS = {"curseforge": "1675030", "modrinth": "4O56nvEP"}
CHANNELS = {"Release": "STABLE", "Beta": "BETA", "Alpha": "ALPHA"}


def require(ok, message):
    if not ok:
        raise SystemExit(message)


def properties(folder):
    return dict(line.split("=", 1) for line in (folder / "gradle.properties").read_text().splitlines()
                if "=" in line and not line.startswith("#"))


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def make_plan(targets):
    props = properties(ROOT)
    version = props["mod_version"]
    channel = os.getenv("RELEASE_CHANNEL", "Beta")
    notes = os.getenv("CHANGELOG", "Local verification only").strip()
    require(channel in CHANNELS and notes, "Provide a release channel and non-empty changelog")
    require(re.fullmatch(r"[0-9][A-Za-z0-9.+-]*", version), "Invalid mod_version")
    destinations = {}
    for loader, game in targets:
        subprocess.run(["scripts/build-target.sh", loader, game], check=True)
        jar = Path(loader, "versions", game, "build/libs", f"elkfc-{loader}-{game}-{version}.jar")
        number = f"{game}-{version}-{loader}"
        for platform, project in PROJECTS.items():
            key = f"{platform}-{loader}-{game}"
            title = f"{props['mod_name']} {number}"
            require(len(title) <= 64, f"Display name exceeds 64 characters: {title}")
            destinations[key] = dict(platform=platform, project=project, loader=loader, games=[game],
                                     jar=str(jar), sha256=digest(jar), number=number,
                                     title=title,
                                     optional=["natures-compass", "explorers-compass"],
                                     required=["fabric-api"] if loader == "fabric" else [])
    require(len(destinations) == 2 * len(targets), "Incomplete staging plan")
    return dict(version=version, channel=CHANNELS[channel], changelog=notes, destinations=destinations)


def task(key):
    return "publish" + key[0].upper() + key[1:]


def report(text):
    print(text, flush=True)
    if os.getenv("GITHUB_STEP_SUMMARY"):
        with open(os.environ["GITHUB_STEP_SUMMARY"], "a") as summary:
            print(text, file=summary)


def verify(plan):
    for key, item in plan["destinations"].items():
        folder = STAGE / task(key)
        jar = Path(item["jar"])
        require(sorted(folder.iterdir()) == sorted([folder / jar.name, folder / "metadata.json"])
                and digest(folder / jar.name) == item["sha256"], f"Staged file mismatch: {key}")
        expected = {k: item[k] for k in ("project", "number", "title", "games")}
        expected.update(loaders=[item["loader"]], channel=plan["channel"], changelog=plan["changelog"],
                        environment=[True, True] if item["platform"] == "curseforge" else "CLIENT_AND_SERVER",
                        dependencies={slug: kind.upper() for kind in ("optional", "required") for slug in item[kind]})
        require(json.loads((folder / "metadata.json").read_text()) == expected, f"Metadata mismatch: {key}")


def stage():
    targets = sorted((loader, p.parent.name) for loader in ("fabric", "forge", "neoforge")
                     for p in Path(loader, "versions").glob("*/gradle.properties"))
    if len(sys.argv) == 4:
        pair = tuple(sys.argv[2:])
        require(pair in targets, "Unknown loader or game version")
        targets = [pair]
    plan = make_plan(targets)
    PLAN.parent.mkdir(exist_ok=True)
    PLAN.write_text(json.dumps(plan, indent=2))
    subprocess.run(["./gradlew", "-p", "publishing", "publishMods"], check=True)
    verify(plan)
    report(f"### Verified staging · {plan['version']} · {plan['channel']} · client and server")
    for key, item in plan["destinations"].items():
        report(f"- `{key}` → {item['project']} · `{Path(item['jar']).name}` · `{item['number']}` · {', '.join(item['games'])} "
               f"· optional {', '.join(item['optional'])} · required {', '.join(item['required']) or 'none'} "
               f"· SHA-256 `{item['sha256']}`")


if __name__ == "__main__":
    require(len(sys.argv) in (2, 4) and sys.argv[1] == "stage", "Usage: release.py stage [LOADER GAME]")
    stage()
