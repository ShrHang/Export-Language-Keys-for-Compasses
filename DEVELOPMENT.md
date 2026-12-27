# 1.20.x development

Each cell lists independent build targets. No JAR claims a neighbouring Minecraft version.

| Loader | Java 17 | Java 21 |
| --- | --- | --- |
| Fabric + Fabric API | 1.20, 1.20.1, 1.20.2, 1.20.3, 1.20.4 | 1.20.5, 1.20.6 |
| Forge | 1.20, 1.20.1, 1.20.2, 1.20.3, 1.20.4 | 1.20.6 |
| NeoForge | 1.20.2, 1.20.4 | 1.20.5, 1.20.6 |

Derived from the [Nature's Compass](https://api.modrinth.com/v2/project/fPetb5Kh/version)
and [Explorer's Compass](https://api.modrinth.com/v2/project/RV1qfVQ8/version) file lists.
Both list each pair above except 1.20, where only Explorer's Compass lists both loaders on
Modrinth. [Nature's Compass for Forge 1.20](https://www.curseforge.com/minecraft/mc-mods/natures-compass/files/4591757)
also exists on CurseForge. For 1.20 only, compile the Nature adapter against the adjacent 1.20.1 API.
Do not install that compile-only file on 1.20. The two compasses remain optional.

Use Bash, Python 3.11+, JDK 21 and a JDK 17 toolchain. Cloud setup installs checksum-pinned Temurin 21 and 17 under
`/workspace/elkfc-tools`. To reuse a different JDK 17, export `JDK17` pointing at its root. From the checkout run

```bash
source scripts/cloud-env.sh
scripts/build-target.sh fabric 1.20.1
scripts/build-target.sh forge 1.20.4
scripts/build-target.sh neoforge 1.20.6
```

The script selects the loader and Stonecutter version, runs build including JUnit, then
checks production classes, metadata and XML reports. ForgeGradle 6 uses the separate Gradle
8.14.5 wrapper and needs maven.minecraftforge.net. Loom and ModDev use Gradle 9.2.1.
Keep the JDKs and Gradle caches under /workspace/elkfc-tools, allow 16 GiB RAM and 20 GiB
free disk and run cold builds sequentially.

Edit shared command, collectors, wire format and tests in common/src. FML adapters live in
common/src/fml. The loader-specific transports handle channel negotiation and client dispatch.
The command tests mock the mods and transport. For gameplay verification install the same
JAR on both ends, try a client without ELKFC, and test both, either and neither compass
with /elkfc export all missing. Check client JSON, configured filters and language selection.

NeoForge 20.2 and 20.5 lack ModDev's published bundle variant and use NeoGradle userdev.
To preview a single pair, run `python3 scripts/release.py stage fabric 1.20.1`.
Omitting the pair builds the full matrix sequentially. The publishing subproject only
stages local files and metadata. No account credentials are required.
