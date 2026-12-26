# Export Language Keys for Compasses

![Icon](.idea/large_icon.png)

A Minecraft mod for exporting biome and structure language keys for use with ***Nature's Compass*** and ***Explorer's Compass***.

So that you can easily translate the mod's language keys into your own language.

Just run the command to generate a JSON file containing the requested language keys:
```text
/elkfc export all missing
```

Then you can find the generated files in your Minecraft game directory under `export_language_keys_for_compasses/`.

See the [wiki](https://github.com/ShrHang/Export-Language-Keys-for-Compasses/wiki) for details.

## Requirements

- In multiplayer, the mod must be installed on both **the server** and **the player running the command**.
- ***Nature's Compass*** and ***Explorer's Compass*** are **OPTIONAL**. When installed, their configured blacklists are applied to the exported entries.

## Building the 1.21.x branch

Use a **JDK 21** and the checked-in Gradle wrapper (9.2.1). Run from the repository root.
Each command builds and tests a separate mod. Install the matching production JAR from
`<loader>/versions/<target>/build/libs/`, excluding sources and development JARs.

| Loader | Supported Minecraft | Build command |
| --- | --- | --- |
| NeoForge | 1.21–1.21.1 | `./gradlew -Ploader=neoforge :neoforge:1.21.1:build` |
| NeoForge | 1.21.3–1.21.4 | `./gradlew -Ploader=neoforge :neoforge:1.21.4:build` |
| NeoForge | 1.21.5–1.21.10 | `./gradlew -Ploader=neoforge :neoforge:1.21.10:build` |
| NeoForge | 1.21.11 | `./gradlew -Ploader=neoforge :neoforge:1.21.11:build` |
| Fabric + Fabric API | 1.21, 1.21.1, 1.21.3, 1.21.4 | `./gradlew -Ploader=fabric -Ptarget=1.21.1 :fabric:1.21.1:build` |
| Fabric + Fabric API | 1.21.5–1.21.8, 1.21.10 | `./gradlew -Ploader=fabric -Ptarget=1.21.10 :fabric:1.21.10:build` |
| Fabric + Fabric API | 1.21.11 | `./gradlew -Ploader=fabric -Ptarget=1.21.11 :fabric:1.21.11:build` |

Use the Fabric API for your running game version. Neither compass lists a 1.21.2 or
1.21.9 release. The NeoForge 1.21.10 JAR retains its existing 1.21.9 registry-only coverage.

Run `./gradlew build` for all seven primary JARs. Replace the last `build` in a single target command
with `runClient` or `runServer` to launch a development instance.
On Fabric, the first export without an explicit locale creates
`config/export_language_keys_for_compasses-client.properties`. Set `defaultLanguage=current`
to follow the client, or specify a locale such as `zh_cn`. NeoForge retains its client TOML.

Edit shared Java, translations and tests in `common/src` with Stonecutter active on 1.21.1.
The loader projects compile these sources together with their own entry points, network and compass adapters.
Version properties live in `<loader>/versions/`. See [Cloud setup and verification](DEVELOPMENT.md).
