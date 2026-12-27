"""Build and verify every primary JAR before an optional manual upload."""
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


def games_for(loader, game):
    folder = Path(loader, "versions")
    props = properties(folder / game)
    if loader == "fabric":
        return json.loads(props["minecraft_versions"])

    def parts(v):
        return tuple(map(int, v.split(".")))

    low, high = props["minecraft_version_range"][1:-1].split(",")
    versions = [p.parent.name for p in folder.glob("*/gradle.properties")]
    return sorted((v for v in versions if parts(low) <= parts(v) < parts(high)), key=parts)


def make_plan():
    props = properties(ROOT)
    version = props["mod_version"]
    channel = os.getenv("RELEASE_CHANNEL", "Beta")
    notes = os.getenv("CHANGELOG", "Local verification only").strip()
    require(channel in CHANNELS and notes, "Provide a release channel and non-empty changelog")
    require(re.fullmatch(r"[0-9][A-Za-z0-9.+-]*", version), "Invalid mod_version")
    destinations = {}
    inputs = json.loads(Path("build/release-inputs.json").read_text())
    require(len(inputs) == 7, "Expected the complete seven-JAR build")
    covered = set()
    for target in sorted(inputs, key=lambda item: (item["loader"], int(item["game"].split(".")[-1]))):
        loader, game, jar = target["loader"], target["game"], Path(target["jar"])
        require(jar == Path(loader, "versions", game, "build/libs", f"elkfc-{loader}-{game}-{version}.jar"),
                f"Unexpected production file: {jar}")
        subprocess.run([sys.executable, "scripts/check_jar.py", loader, game], check=True)
        games = games_for(loader, game)
        require(game in games, f"Missing primary game {game}")
        for v in games:
            require((loader, v) not in covered, f"Overlapping targets: {loader} {v}")
            covered.add((loader, v))
        span = games[0] if len(games) == 1 else f"{games[0]}to{games[-1]}"
        number = f"{span}-{version}-{loader}"
        for platform, project in PROJECTS.items():
            key = f"{platform}-{loader}-{game}"
            title = f"{props['mod_name']} {number}"
            if platform == "modrinth" and len(title) > 64:
                # Compact only the display range, preserving the version identifier.
                title = f"{props['mod_name']} {span.replace('to', '-')}-{version}-{loader}"
                require(len(title) <= 64, f"Modrinth title exceeds 64 characters: {title}")
            destinations[key] = dict(platform=platform, project=project, loader=loader, games=games,
                                     jar=str(jar), sha256=digest(jar), number=number,
                                     title=title,
                                     optional=["natures-compass", "explorers-compass"],
                                     required=["fabric-api"] if loader == "fabric" else [])
    expected = {(loader, p.parent.name) for loader in ("fabric", "neoforge")
                for p in Path(loader, "versions").glob("*/gradle.properties")}
    require(covered == expected and len(destinations) == 14, "Incomplete game or destination coverage")
    require(len({(d["platform"], d["number"]) for d in destinations.values()}) == 14, "Duplicate version")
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
    subprocess.run(["./gradlew", "releaseInputs"], check=True)
    plan = make_plan()
    PLAN.write_text(json.dumps(plan, indent=2))
    subprocess.run(["./gradlew", "-p", "publishing", "publishMods"], check=True)
    verify(plan)
    report(f"### Verified staging · {plan['version']} · {plan['channel']} · client and server")
    for key, item in plan["destinations"].items():
        report(f"- `{key}` → {item['project']} · `{Path(item['jar']).name}` · `{item['number']}` · {', '.join(item['games'])} "
               f"· optional {', '.join(item['optional'])} · required {', '.join(item['required']) or 'none'} "
               f"· SHA-256 `{item['sha256']}`")


def confirmed_keys(plan, env):
    require(env.get("GITHUB_EVENT_NAME") == "workflow_dispatch" and env.get("GITHUB_REF") == "refs/heads/1.21.x"
            and env.get("GITHUB_RUN_ATTEMPT") == "1" and env.get("RELEASE_MODE") == "upload",
            "Only a new manual upload dispatch on 1.21.x is allowed")
    require(plan["version"] != "1.0.0" and env.get("CONFIRM_VERSION") == plan["version"]
            and env.get("CHANGELOG", "").strip() and env.get("RELEASE_CHANNEL") in CHANNELS,
            "Confirm a new version, channel and changelog")
    selection = env.get("DESTINATIONS", "").strip()
    keys = list(plan["destinations"]) if selection == "all" else selection.split()
    require(keys and len(keys) == len(set(keys)) and set(keys) <= plan["destinations"].keys(),
            "Choose all or space-separated unique destination keys from the dry run")
    return keys


def upload():
    plan = json.loads(PLAN.read_text())
    keys = confirmed_keys(plan, os.environ)
    require(make_plan() == plan, "Release inputs changed since staging")
    verify(plan)
    for key in keys:
        item = plan["destinations"][key]
        require(digest(Path(item["jar"])) == item["sha256"], f"JAR changed before upload: {key}")
        report(f"- Starting `{key}`. If interrupted, check the platform before retrying.")
        receipt = STAGE / (task(key) + ".json")
        receipt.unlink(missing_ok=True)
        try:
            subprocess.run(["./gradlew", "--no-daemon", "-p", "publishing", f"-PuploadDestination={key}",
                            task(key)], check=True)
            data = json.loads(receipt.read_text())
            ident = data.get("fileId") or data.get("id")
            if not ident or str(data.get("projectId")) != item["project"] or data["type"] != item["platform"]:
                raise ValueError("Unexpected receipt")
        except (OSError, ValueError, KeyError, subprocess.CalledProcessError):
            report(f"- Unconfirmed `{key}`. Stopped. Check this destination before starting a new dispatch.")
            raise
        report(f"- Uploaded `{key}` · ID `{ident}`")


if __name__ == "__main__":
    require(sys.argv[1:] in (["stage"], ["upload"]), "Usage: release.py stage|upload")
    stage() if sys.argv[1] == "stage" else upload()
