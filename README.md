# Sky Prison

A Minecraft Java progression mod that combines skyblock building with rank-gated prison mining. Build on a personal island, work through 18 mines from Rank A to R, and develop your tools, farms, pets, and spawners.

**Published version** 1.0.0 · **Minecraft** Java 26.2 · **Loaders** NeoForge and Forge

[GitHub project](https://github.com/Gabriel-Apolinario01/SKYBLOCK-PRISON-RANKUP---Mod-Minecraft) · [CurseForge downloads](https://www.curseforge.com/minecraft/mc-mods/skyprison-rankup) · [Installation](docs/INSTALLATION.md) · [Changelog](CHANGELOG.md) · [Credits](CREDITS.md)

See the [gameplay gallery](https://www.curseforge.com/minecraft/mc-mods/skyprison-rankup/gallery) for screenshots. Juice_Studios also maintains the separate [Skyblock Prison Rankup modpack](https://www.curseforge.com/minecraft/modpacks/sky-prison) for NeoForge.

> **Source code snapshot.** This is the original development tree, including fixes made after the 1.0.0 release. The island and plot are included. The 18 mines, lobby and arena belong to their respective builders and are omitted. See [map sources and local setup](docs/ASSET_ORIGINS.md) before running the game from source.

## Features

- **Skyblock and prison progression** — Begin on your personal sky island, unlock 18 mines, and advance through ranks A–R.
- **Evolving equipment** — Upgrade a pickaxe, sword, and hoe with levels, enchantments, and prestige. The sword is the only tool that damages bosses.
- **Farming** — Unlock eight crops through rank progression, buy seeds in batches, and improve growth speed. Crops continue growing while their owner is online elsewhere.
- **Spawner economy** — Buy and combine 20 mob types, collect stored drops, and unlock optional Auto Sell. Spawners can be managed on the island or in a Plot.
- **Quests, bosses, and rewards** — Complete progressive objectives, open crates, earn keys, and challenge bosses.
- **Pets, Traits, and Rebirth** — Collect and upgrade companions, equip bonuses, and reset Rank and Money progression for permanent earning bonuses.
- **Custom worlds and interface** — Explore the lobby, NPC services, mines, boss arenas, Plots, and your island. WorldEdit is not required.

## Requirements

- Minecraft Java 26.2
- Java 25
- One matching loader: NeoForge 26.2.0.82 **or** Forge 65.1.0

Use the same loader and mod version on the client and server. The Forge and NeoForge builds are separate; do not install both in one profile. Cross-loader multiplayer compatibility is not claimed.

## Install

1. Install Minecraft Java 26.2 and either NeoForge 26.2.0.82 or Forge 65.1.0.
2. Download the matching Sky Prison file from [CurseForge](https://www.curseforge.com/minecraft/mc-mods/skyprison-rankup).
3. Close Minecraft and put the downloaded JAR in that profile's `mods` folder.
4. Back up existing worlds before updating. Open a new world, select hotbar slot 9, right-click the Sky Prison menu star, and choose **Start Sky Prison**.

See [Installation and save migration](docs/INSTALLATION.md) before updating an existing world. Do not downgrade a world after the mod has migrated its save data.

## Build from source

For a fully playable build, first follow the [map setup guide](docs/ASSET_ORIGINS.md). The runtime checks the SHA-256 of each required map. Compiling the code alone does not supply those files. Install JDK 25. For Forge and packaging, use Python 3.10 or later. The first Gradle build needs network access to resolve the pinned plugins and dependencies.

### NeoForge

Run these commands from the repository root in PowerShell.

```powershell
$env:JAVA_HOME = 'C:\path\to\jdk-25'
.\gradlew.bat test build
.\gradlew.bat runGameTestServer
```

### Forge

Run the preparation script after changing shared sources. It regenerates Forge settings, loader resources and Java adapters. Save any edits to those files first. Run any Forge `clean` task **before** preparation because it clears generated sources. Install JDK 8 alongside JDK 25 for the ForgeGradle bootstrap.

```powershell
python scripts/prepare_forge07.py
$env:JAVA_HOME = 'C:\path\to\jdk-25'
.\forge\gradlew.bat -p forge test build runGameTestServer '-Porg.gradle.java.installations.paths=C:/path/to/jdk8'
```

The full GameTest suites and local packaging require the complete map set. Keep any private builds and source archives containing third-party maps out of public repositories and releases.

Build and verification details are in [Dependencies](docs/DEPENDENCIES.md), [Architecture](docs/ARCHITECTURE_10.md), and [Status and test evidence](STATUS.md). The status file separates the published release checks from the newer working tree results.

## Project structure

| Path | Purpose |
| --- | --- |
| `src/main/java` | Shared game systems and loader-independent logic |
| `src/main/resources` | Mod metadata, interface and item models, textures, schematic resources, and data files |
| `src/test/java` | JUnit unit tests |
| `test-packs` | GameTest data packs |
| `forge` | Forge build configuration and loader-specific resources |
| `scripts` | Build, asset-generation, Forge preparation, and release packaging tools |
| `docs` | Installation, architecture, balance, migration, and release notes |
| `config-examples` | Example economy and crate configuration files |

## Credits and licenses

[Gabriel da Silva Apolinário](https://github.com/Gabriel-Apolinario01) develops Sky Prison as Juice_Studios. The original game code is available under the [MIT license](LICENSE). The maintainer's original artwork, island and plot are available under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).

The original game uses mines by [pakalewffi](https://www.planetminecraft.com/member/pakalewffi/), a lobby by [BAC BUILDS](https://www.planetminecraft.com/project/free-lobby-spawn-medieval-theme/) and an arena by [chumakmak](https://www.planetminecraft.com/project/void-runic-arena/). See [credits](CREDITS.md) and [third-party notices](THIRD_PARTY_NOTICES.md) for attribution and licensing boundaries.

Sky Prison is an unofficial Minecraft project. It is not approved by or associated with Mojang or Microsoft.
