"""Inspect a production build using Python 3.11+ and the standard library."""

import json
import re
import sys
import tomllib
import xml.etree.ElementTree as ET
import zipfile
from pathlib import Path

loader, mc = sys.argv[1:]
root = dict(row.split("=", 1) for row in Path("gradle.properties").read_text().splitlines() if "=" in row)
mod = root["mod_id"]
mod_version = root["mod_version"]
package = f"io/github/shrhang/{mod}/"
target = Path(loader, "versions", mc)
jar = target / "build/libs" / f"elkfc-{loader}-{mc}-{mod_version}.jar"

props = dict(row.split("=", 1) for row in (target / "gradle.properties").read_text().splitlines() if "=" in row)


modern = mc in ("1.20.5", "1.20.6")
java = 21 if modern else 17

with zipfile.ZipFile(jar) as archive:
    names = archive.namelist()
    assert len(names) == len(set(names))
    assert not any(n.startswith("com/chaosthedude/") for n in names)
    for name in names:
        if name.endswith(".class") and name.startswith(package):
            assert int.from_bytes(archive.read(name)[6:8], "big") == java + 44, name
    for entry in ["ELKFCompasses", "client/ExportFileWriter", "client/ClientExportHandler",
                  "command/ExportLanguageKeysCommand", "network/ClientsideExportPacket",
                  "compat/naturescompass/NaturesCompassAdapter", "compat/explorerscompass/ExplorersCompassAdapter",
                  "network/ExportNetwork", "collector/LanguageKeyCollector"]:
        assert package + entry + ".class" in names, entry
    for locale in ["en_us", "zh_cn"]:
        assert json.loads(archive.read(f"assets/{mod}/lang/{locale}.json"))
    neo = "META-INF/neoforge.mods.toml" if modern and loader == "neoforge" else "META-INF/mods.toml"
    fabric = "fabric.mod.json"
    if loader in ("neoforge", "forge"):
        assert fabric not in names
        metadata = tomllib.loads(archive.read(neo).decode())
        assert metadata["mods"][0]["modId"] == mod
        assert metadata["mods"][0]["version"] == mod_version
        deps = {dep["modId"]: dep for dep in metadata["dependencies"][mod]}
        assert deps["minecraft"]["versionRange"] == props["minecraft_version_range"] == f"[{mc}]"
        prefix = "neo" if loader == "neoforge" else "forge"
        assert deps[loader]["versionRange"] == props[prefix + "_version_range"]
        assert deps[loader]["versionRange"].startswith("[" + props[prefix + "_version"] + ",")
        assert metadata["loaderVersion"] == props["loader_version_range"]
        for name in [loader, "minecraft", "naturescompass", "explorerscompass"]:
            required = name in (loader, "minecraft")
            if loader == "forge" or mc == "1.20.2":
                assert deps[name]["mandatory"] is required
            else:
                assert deps[name]["type"] == ("required" if required else "optional")
        if loader == "forge" and not modern:
            assert re.search(rb"m_[0-9]+_", archive.read(package + "network/ClientsideExportPacket.class"))
    else:
        assert not {"META-INF/mods.toml", "META-INF/neoforge.mods.toml"} & set(names)
        metadata = json.loads(archive.read(fabric))
        assert (metadata["id"], metadata["version"]) == (mod, mod_version)
        versions = metadata["depends"]["minecraft"]
        assert versions == json.loads(props["minecraft_versions"])
        assert versions == [mc]
        assert metadata["depends"]["java"] == ">=" + str(java)
        assert metadata["depends"]["fabricloader"] == ">=" + props["fabric_loader"]
        assert metadata["depends"]["fabric-api"] == "*"
        assert not {"naturescompass", "explorerscompass"} & metadata["depends"].keys()
        for side in ["main", "client"]:
            assert metadata["entrypoints"][side][0].replace(".", "/") + ".class" in names
        assert b"net/minecraft/class_" in archive.read(package + "network/ClientsideExportPacket.class")
reports = target / "build/test-results/test"
suites = [ET.parse(path).getroot() for path in reports.glob("TEST-*.xml")]
for suite in suites:
    assert all(int(suite.get(key)) == 0 for key in ("errors", "failures", "skipped")), suite.get("name")
counts = {s.get("name").split(".")[-1]: int(s.get("tests")) for s in suites}
assert counts.get("ExportCommandTest", 0) >= 4, counts
assert counts.get("ClientExportTest", 0) >= 1, counts
if loader == "fabric":
    assert counts.get("NoCompassTest", 0) >= 2, counts

print(f"Verified {jar} and {sum(counts.values())} tests")
