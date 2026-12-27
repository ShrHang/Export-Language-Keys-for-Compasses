# Development and verification

## Reusable Linux x86-64 Cloud setup

Use Bash, curl, tar, sha256sum and Python 3.11+. Allow about 16 GiB RAM and run cold
builds sequentially. The base image had a Java 21 runtime without javac. Reserve 20 GiB of free space for game and dependency caches.
From this checkout run the following in each shell. The bootstrap installs a checksum-pinned
Temurin JDK 21 on first use and passes the Cloud HTTPS proxy and system trust store to Java.

```bash
source scripts/cloud-env.sh
./gradlew clean build --no-build-cache
for version in 1.21.1 1.21.4 1.21.10 1.21.11; do
    python3 scripts/check_jar.py neoforge "$version" || exit 1
done
for version in 1.21.1 1.21.10 1.21.11; do
    python3 scripts/check_jar.py fabric "$version" || exit 1
done
```

CI also checks compatibility by building the same sources against alternate game and compass
versions. Run the following from Bash to reproduce the groups with extra comparisons.

```bash
scripts/build-target.sh neoforge 1.21.1 1.21
scripts/build-target.sh neoforge 1.21.4 1.21.3
scripts/build-target.sh neoforge 1.21.10 1.21.5 1.21.6 1.21.7 1.21.8 1.21.9
scripts/build-target.sh fabric 1.21.1 1.21 1.21.2 1.21.3 1.21.4
scripts/build-target.sh fabric 1.21.10 1.21.5 1.21.6 1.21.7 1.21.8 1.21.9
```

The first version is the primary target. Each remaining version is a verification build
selected with `-Ploader` and `-Ptarget`. The checker requires passing JUnit XML reports,
valid loader metadata and byte-for-byte equality of all mod classes with the primary JAR
(after remapping on Fabric). Only the seven primary targets appear in a default build.
Minecraft 1.21.2 renamed `registryOrThrow` to `lookupOrThrow`. Fabric remaps both to
`method_30530`, while NeoForge needs separate builds. The file click event changes in
1.21.5, and 1.21.11 changes both compass APIs.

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
  `api.modrinth.com` and `cdn.modrinth.com`. NeoForge mirrors Parchment data
  from `maven.parchmentmc.org`. The root properties pin a timestamped snapshot.
  The six NeoForge targets below override it with matching releases.
- Minecraft uses `launchermeta.mojang.com`, `piston-meta.mojang.com`,
  `piston-data.mojang.com` and `libraries.minecraft.net`. NeoForge tests and client assets need
  `resources.download.minecraft.net`.

All targets use Java 21 (class version 65), Stonecutter 0.7.11 and ModDevGradle 2.0.144
or Fabric Loom 1.14.10 with official Mojang mappings. Loom 1.10.5 rejects newer statically
remapped dependencies. Both 1.21.11 compass manifests specify Loom 1.14.10, whose Gradle
plugin requires 9.2. The wrapper pins Gradle 9.2.1 and its distribution checksum.
Each Fabric target pins Loader, Fabric API and both Modrinth versions in
`fabric/versions/<target>/gradle.properties`. Install the Fabric API for the **running**
Minecraft version. Compass JARs are compile-only for Fabric.

## Upstream release coverage

[Modrinth Nature's Compass](https://modrinth.com/mod/natures-compass/versions) and
[Explorer's Compass](https://modrinth.com/mod/explorers-compass/versions) were checked
against the [Nature's Compass](https://www.curseforge.com/minecraft/mc-mods/natures-compass/files/all)
and [Explorer's Compass](https://www.curseforge.com/minecraft/mc-mods/explorers-compass/files/all)
CurseForge file lists. Both projects list the same ten game versions for NeoForge and Fabric.
The table gives the selected Nature's / Explorer's releases, with Modrinth IDs in parentheses.
The compasses are optional at runtime, independently of each other.

| Minecraft | NeoForge | Fabric |
| --- | --- | --- |
| 1.21 | 3.0.3 (B8cOeTJ3) / 3.0.2 (sMc2HTnr) | 2.2.6 (tBmAcdOX) / 2.2.5 (4mslBAc1) |
| 1.21.1 | 3.4.0 (nFniEtJV) / 3.4.0 (hIJ2Ev1Q) | 2.6.0 (dtrDpgsF) / 2.6.0 (qSRKiE4D) |
| 1.21.2 | — / — | — / — |
| 1.21.3 | 3.0.4 (oJbgGdZe) / 3.0.4 (5ael0GbX) | 2.2.8 (K3BhUrB4) / 2.2.6 (bvMkjyGm) |
| 1.21.4 | 3.0.4 (J03HgGZ8) / 3.0.4 (mCiyA8P2) | 2.2.8 (fF380mCq) / 2.2.6 (QddHC5Vo) |
| 1.21.5 | 3.0.4 (GdntNEt3) / 3.0.4 (N0uTy9y1) | 2.2.8 (FtXoG4cB) / 2.2.6 (UOwcEqa6) |
| 1.21.6 | 3.0.5 (hNggNVxA) / 3.0.5 (NxUBCYuz) | 2.2.9 (gd78727T) / 2.2.7 (4Lzd9qB4) |
| 1.21.7 | 3.0.5 (vq4qXHML) / 3.0.5 (RRe1EBo0) | 2.2.9 (ZiFxUhCU) / 2.2.7 (cf7ZZifa) |
| 1.21.8 | 3.0.5 (H6rdfYL3) / 3.0.5 (aH10R40c) | 2.2.9 (8YXpOUsV) / 2.2.7 (kLvOTDtT) |
| 1.21.9 | — / — | — / — |
| 1.21.10 | 3.0.5 (bvGXT2Ns) / 3.0.5 (DhByTJLD) | 2.2.9 (xGCEylgP) / 2.2.7 (t2uRnTCD) |
| 1.21.11 | 3.3.0 (IXnn4ORf) / 3.3.0 (6AAoGNs7) | 2.5.0 (7w8oJxSS) / 2.5.1 (aS4au8gn) |

Neither site listed a 1.21.2 or 1.21.9 release for either compass. The original NeoForge
21.5–21.10 interval still admits 1.21.9 for registry-only export. Fabric supports registry-only
export on both versions. Both compasses also have Forge releases for
1.21, 1.21.1, 1.21.3, 1.21.4 and 1.21.5. Forge needs its own loader entry points,
network and dependency checks. Neither JAR here targets Forge.

For the audit, fetch the two project version lists from
`https://api.modrinth.com/v2/project/{id}/version` (project IDs `fPetb5Kh` and `RV1qfVQ8`).
Select by exact game version and loader. Verify each file against its SHA-512, then inspect
the helper descriptors with `javap -s -classpath <jar> <class>`. All 40 selected files
were checked. Up to 1.21.10, Fabric uses `utils.BiomeUtils.getAllowedBiomeIDs`,
`util.StructureUtils.getAllowedStructureIDs` and `getStructureIDsToGroupIDs`.
In 1.21.11 the corresponding names are `util.BiomeUtils.getAllowedBiomes`,
`util.StructureUtils.getAllowedStructureIds` and `structureIdsToGroupIds`.
NeoForge's 1.21.11 biome method is `getAllowedBiomeIds`. These checks cover the
listed releases. Older compass releases on the same game version may have different APIs.

## Fabric verification without compasses

| Running game | Primary JAR target | Loader | Fabric API |
| --- | --- | --- | --- |
| 1.21.2 | 1.21.1 | 0.16.14 | 0.106.1+1.21.2 |
| 1.21.9 | 1.21.10 | 0.18.4 | 0.134.1+1.21.9 |

Run `scripts/build-target.sh fabric 1.21.1 1.21.2` and
`scripts/build-target.sh fabric 1.21.10 1.21.9` for just these pairs.
Each verification target uses its primary's compass helpers only to compile the adapters.
Both runs produced 17 byte-identical classes per pair, including client and network code.
A separate static audit resolved all distinct Minecraft and Fabric field and method references
from `javap -v -p` against the game's intermediary classes, Loader and Fabric API (including
inherited members). This covered 63 references on 1.21.2 and 62 on 1.21.9, including
`canSend`, `send` and `registerGlobalReceiver`.

`NoCompassTest` checks that the helpers are absent at runtime, exercises the loader
checks and registry fallback, and invokes the Fabric command callback with a real
Brigadier dispatcher to check the executable `elkfc export all missing` node.
It also calls both initializers and checks that the client receiver is registered with
Fabric API. This runs in JUnit without starting a graphical client or connecting to a server.

For a separate startup check, use Fabric Installer 1.0.3 (also allow `meta.fabricmc.net`)
in a fresh directory per row. Place the matching Mojang server bundle at `server.jar`,
run `java -jar fabric-installer-1.0.3.jar server -mcversion <game> -loader <loader> -dir .`
and put only the indicated Fabric API and the **primary** production JAR in `mods/`.
Run `java -Xlog:class+load=info:file=classes.log -jar fabric-server-launch.jar nogui`.
In both cases the server loaded ELKFCompasses, ExportNetwork, ClientsideExportPacket
and the command callback before stopping at the EULA prompt. Neither compass adapter
was loaded. This checks initialization only. No world or player session was started.

## NeoForge compatibility checks

| Primary JAR | Verification game | NeoForge | Parchment for that game |
| --- | --- | --- | --- |
| 1.21.4 | 1.21.3 | 21.3.100 | 2024.12.07 |
| 1.21.10 | 1.21.5 | 21.5.101 | 2025.06.15 |
| 1.21.10 | 1.21.6 | 21.6.20-beta | 2025.06.29 |
| 1.21.10 | 1.21.7 | 21.7.25-beta | 2025.07.18 |
| 1.21.10 | 1.21.8 | 21.8.57 | 2025.09.14 |
| 1.21.10 | 1.21.9 | 21.9.16-beta | 2025.10.05 |

The existing 1.21 check uses the 1.21.1 primary. NeoForge 1.21.2 remains outside the
declared ranges. Each verification build uses its own `neoforge/versions/<game>/gradle.properties`.
For one pair run e.g. `scripts/build-target.sh neoforge 1.21.10 1.21.9`. The checker
verifies that both JARs admit the test game and NeoForge versions and compares every
class byte for byte. Only the primary JAR is intended for distribution.

ModDevGradle launches JUnit with NeoForge. `NeoForgeRuntimeTest` checks the actual
Minecraft and NeoForge versions, ELKFC and both optional mods via the loader.
For 1.21.9, `compass_runtime=false` keeps both 1.21.10 helper JARs on the compile
classpath only. The test requires both mods and helper classes to be absent and
checks all three registry fallbacks. Other NeoForge tests use the two pinned mods
for that game. Cold builds cache game assets and mapped artifacts per version.

For the six rows above, all 18 classes matched their respective primary JARs.
A separate static check resolved the primary JAR's Minecraft and NeoForge field and
method references (71 on 1.21.3 and 70 on each later row). To inspect the same APIs,
use `javap -v -p` on the primary classes and check the descriptors against the target's
`build/moddev/artifacts/*-merged.jar`, FML loader and event bus, including inherited
members such as `hasChannel`. CI repeats the compilation, byte comparison, metadata
and JUnit checks. A matching build alone cannot confirm in-game behavior.

## Test scope

Fabric tests use the mapped Minecraft classpath with the optional compass mods absent.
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

## Manual publishing from 1.21.x

Use JDK 21 and Python 3.11+. To rehearse locally without credentials, run:

```bash
RELEASE_CHANNEL=Beta CHANGELOG='Staging test only' python3 scripts/release.py stage
```

This runs `./gradlew releaseInputs` on the unfiltered Stonecutter tree. It builds and
tests the seven primaries, checks each production JAR and passes only Fabric
`remapJar` and NeoForge `jar` outputs to the isolated `publishing/` build.
Fabric lists come from `minecraft_versions`. NeoForge ranges select the matching
game directories in `neoforge/versions`. Comparison builds stay in the build CI.
[Mod Publish Plugin 2.2.1](https://modmuss50.github.io/mod-publish-plugin/) runs
with `dryRun = true`. The release plan is in `build/release-plan.json`. Each
`publishing/build/publishMods/publish*/` holds a JAR and resolved `metadata.json`.
The plugin's simulated receipt IDs have no online meaning. Staging checks all 14
copies and their SHA-256 hashes, versions, dependencies, environments and notes.

1. For a new release, commit an unused `mod_version` in root `gradle.properties`
   on `1.21.x` and wait for build CI. Uploads of the existing `1.0.0` are blocked.
2. In Actions → **Publish ELKFC 1.21.x** → **Run workflow**, select `1.21.x`,
   leave `dry-run` selected, choose Release, Beta or Alpha and supply Markdown
   release notes. Review the summary. No staging artifacts are uploaded.
3. Check both platforms for existing files. On the same commit, start a fresh
   dispatch with `upload`, the same channel and notes, the exact new version as
   confirmation and `all` as destinations. Staging repeats before the upload step,
   which alone receives `CURSEFORGE_TOKEN` and `MODRINTH_TOKEN`. This targets
   CurseForge `1675030` and Modrinth `4O56nvEP` without creating tags or GitHub releases.
4. Uploads run sequentially. The summary records destination keys and returned IDs.
   On error or interruption check both sites, including pending moderation, before
   retrying. A new dispatch does not know what prior runs uploaded. Supply only
   verified missing keys separated by spaces, for example `modrinth-fabric-1.21.1`.
   Never reuse `all` after partial success. Upload reruns are blocked.

Both platforms declare client and server support. Multiplayer export requires the
server and the invoking player to have ELKFC. Both compasses are optional and
Fabric builds require Fabric API for the running game without a fixed API version.
