# Development and verification

## Reusable Linux x86-64 Cloud setup

Use Bash, curl, tar, sha256sum and Python 3.11+. Allow about 16 GiB RAM and run cold
builds sequentially. The default image used here had a Java 21 runtime without javac.
From this checkout run the following in each shell. The bootstrap installs a checksum-pinned
Temurin JDK 21 on first use and passes the Cloud HTTPS proxy and system trust store to Java.

```bash
source scripts/cloud-env.sh
for version in 1.21.1 1.21.4 1.21.10 1.21.11; do
    ./gradlew -Ploader=neoforge ":neoforge:$version:build" || exit 1
    python3 scripts/check_jar.py neoforge "$version" || exit 1
done
./gradlew -Ploader=fabric :fabric:1.21.1:build && python3 scripts/check_jar.py fabric 1.21.1
```

Preserve `/workspace/elkfc-tools` (override with `ELKFC_HOME`) across runs. This includes the
JDK and default `GRADLE_USER_HOME`. If overriding the latter, cache its `wrapper/dists`,
`caches/modules-2`, `caches/neoformruntime`, `caches/fabric-loom` and Gradle build cache.
A cold build downloads game JARs and mappings and runs NeoForm or Loom. Keep generated
project caches and game files out of Git.

For a restricted network, allow HTTPS to the following dependency hosts as needed.

- JDK and wrapper downloads use `github.com`, `release-assets.githubusercontent.com`
  and `services.gradle.org`.
- Plugin and dependency resolution uses `plugins.gradle.org`, `plugins-artifacts.gradle.org`,
  `repo.maven.apache.org`, `maven.kikugie.dev`, `maven.neoforged.net`, `maven.fabricmc.net`,
  `api.modrinth.com` and `cdn.modrinth.com`. NeoForge mirrors the Parchment snapshot
  from `maven.parchmentmc.org`. The version in gradle.properties pins the resolved timestamp.
- Minecraft uses `launchermeta.mojang.com`, `piston-meta.mojang.com`,
  `piston-data.mojang.com` and `libraries.minecraft.net`. NeoForge tests and client assets need
  `resources.download.minecraft.net`.

All targets compile to Java 21 (class version 65). Minecraft 1.21.11 declares Java 21 in its
version manifest. Both NeoForge 3.3.0 compass helpers also use class version 65.
Fabric uses official Mojang mappings. Its 2.6.0 adapters match Modrinth versions
[dtrDpgsF](https://modrinth.com/mod/natures-compass/version/dtrDpgsF) and
[qSRKiE4D](https://modrinth.com/mod/explorers-compass/version/qSRKiE4D).
See [BiomeUtils](https://github.com/MattCzyr/NaturesCompass/blob/fabric-1.21.1/src/main/java/com/chaosthedude/naturescompass/utils/BiomeUtils.java)
and [StructureUtils](https://github.com/MattCzyr/ExplorersCompass/blob/fabric-1.21.1/src/main/java/com/chaosthedude/explorerscompass/util/StructureUtils.java).

## Coverage

NeoForge tests launch through ModDevGradle unit test mode with both pinned compass JARs.
The first run downloads game assets into the NeoForm cache. Fabric tests use the mapped
Minecraft classpath with the optional compass mods absent at runtime.

The Gradle tests execute the Brigadier command with mocked player, level, registries,
loader presence, compass adapter results and transport. They verify filtering in all four
presence combinations, an unsupported client, group keys and packet codec round-trip.
Client tests load language JSON from in-memory resources and check fallback, deduplication,
sorting and UTF-8 output in a temporary game directory. JUnit XML is under
`<loader>/versions/<target>/build/test-results/test/`.

To verify in-game, install matching builds on a dedicated server and one client.
Connect a second client without ELKFC and check that running the command there fails
without a file. On the first client run `/elkfc export all missing` and
`/elkfc export all all zh_cn`. Check the clickable output path on the executing client,
including with an overriding language pack. Repeat with neither compass, each separately,
then both. Blacklist a known biome and structure in the corresponding compass configs
and check only the installed compass filters its keys. Repeat on range endpoints before release.
