"""Inspect a production build using Python 3.11+ and the standard library."""

import json
import sys
import tomllib
import xml.etree.ElementTree as ET
import zipfile
from pathlib import Path

loader, mc, *compare = sys.argv[1:]
if len(compare) > 1:
    sys.exit("Usage: check_jar.py LOADER VERSION [PRIMARY_VERSION]")
root = dict(row.split("=", 1) for row in Path("gradle.properties").read_text().splitlines() if "=" in row)
mod = root["mod_id"]
mod_version = root["mod_version"]
package = f"io/github/shrhang/{mod}/"
target = Path(loader, "versions", mc)
jar = target / "build/libs" / f"elkfc-{loader}-{mc}-{mod_version}.jar"

props = dict(row.split("=", 1) for row in (target / "gradle.properties").read_text().splitlines() if "=" in row)


def check_neo_ranges(deps):
    # This branch uses numeric [lower,upper) bounds. Beta builds have a patch
    # number inside the declared NeoForge minor series (e.g. 21.9.16-beta).
    def numbers(version):
        return tuple(map(int, version.split(".")))

    for name, version in (("minecraft", mc), ("neoforge", props["neo_version"].removesuffix("-beta"))):
        assert deps[name]["type"] == "required"
        bounds = deps[name]["versionRange"]
        assert bounds.startswith("[") and bounds.endswith(")")
        lower, upper = bounds[1:-1].split(",")
        assert numbers(lower) <= numbers(version) < numbers(upper), (name, version, bounds)


with zipfile.ZipFile(jar) as archive:
    names = archive.namelist()
    assert len(names) == len(set(names))
    assert not any(n.startswith("com/chaosthedude/") for n in names)
    for name in names:
        if name.endswith(".class") and name.startswith(package):
            assert int.from_bytes(archive.read(name)[6:8], "big") == 65, name
    for entry in ["ELKFCompasses", "client/ELKFCompassesClient", "client/ExportFileWriter",
                  "network/ExportNetwork", "collector/LanguageKeyCollector"]:
        assert package + entry + ".class" in names, entry
    for locale in ["en_us", "zh_cn"]:
        assert json.loads(archive.read(f"assets/{mod}/lang/{locale}.json"))
    neo = "META-INF/neoforge.mods.toml"
    fabric = "fabric.mod.json"
    if loader == "neoforge":
        assert fabric not in names
        metadata = tomllib.loads(archive.read(neo).decode())
        assert metadata["mods"][0]["modId"] == mod
        assert metadata["mods"][0]["version"] == mod_version
        deps = {dep["modId"]: dep for dep in metadata["dependencies"][mod]}
        check_neo_ranges(deps)
        assert deps["minecraft"]["versionRange"] == props["minecraft_version_range"]
        assert deps["neoforge"]["versionRange"] == props["neo_version_range"]
        for compass in ["naturescompass", "explorerscompass"]:
            assert deps[compass]["type"] == "optional"
    else:
        assert neo not in names
        metadata = json.loads(archive.read(fabric))
        assert (metadata["id"], metadata["version"]) == (mod, mod_version)
        versions = metadata["depends"]["minecraft"]
        assert versions == json.loads(props["minecraft_versions"])
        assert mc in versions
        assert metadata["depends"]["fabricloader"] == ">=" + props["fabric_loader"]
        assert metadata["depends"]["fabric-api"] == "*"
        assert not {"naturescompass", "explorerscompass"} & metadata["depends"].keys()
        for side in ["main", "client"]:
            assert metadata["entrypoints"][side][0].replace(".", "/") + ".class" in names
        assert b"net/minecraft/class_" in archive.read(package + "network/ClientsideExportPacket.class")
if compare:
    # Compare compiled code, excluding the per-target loader metadata and JAR timestamps.
    def classes(version):
        path = Path(loader, "versions", version, "build/libs", f"elkfc-{loader}-{version}-{mod_version}.jar")
        with zipfile.ZipFile(path) as archive:
            if version != mc and loader == "fabric":
                assert mc in json.loads(archive.read(fabric))["depends"]["minecraft"]
            if version != mc and loader == "neoforge":
                primary = tomllib.loads(archive.read(neo).decode())
                check_neo_ranges({dep["modId"]: dep for dep in primary["dependencies"][mod]})
            return {n: archive.read(n) for n in archive.namelist() if n.endswith(".class")}

    actual = classes(mc)
    reference = classes(compare[0])
    changed = sorted(n for n in actual.keys() | reference.keys() if actual.get(n) != reference.get(n))
    assert not changed, f"Class differences from {compare[0]}: {changed}"
    print(f"{len(actual)} identical classes for {loader} {mc} and {compare[0]}")

reports = target / "build/test-results/test"
suites = [ET.parse(path).getroot() for path in reports.glob("TEST-*.xml")]
for suite in suites:
    assert all(int(suite.get(key)) == 0 for key in ("errors", "failures", "skipped")), suite.get("name")
counts = {s.get("name").split(".")[-1]: int(s.get("tests")) for s in suites}
assert counts.get("ExportCommandTest", 0) >= 4, counts
assert counts.get("ClientExportTest", 0) >= 1, counts
if loader == "fabric":
    assert counts.get("NoCompassTest", 0) >= 2, counts
else:
    assert counts.get("NeoForgeRuntimeTest", 0) >= 1, counts
print(f"Verified {jar} and {sum(counts.values())} tests")
