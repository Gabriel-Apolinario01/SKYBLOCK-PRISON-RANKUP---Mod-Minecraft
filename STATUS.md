# Sky Prison 1.0.0 — development notes

These historical results used the complete local map set. They do not describe a test of this partial public checkout.

Version 1.0 fixes returning players being offered a new prison after a save read error, supports large player profiles, and applies the Rank G tree requirement to both azalea variants. See the [1.0 update notes](docs/CURSEFORGE-UPDATE-1.0.0.md).

The 0.9.2 content-feedback update adds stackable keys, scalable crate rewards, deterministic higher-tier key and Trait milestones, stronger early companions with shard upgrades and confirmed release, and optional Boss Trials. It removes the automatic lethal-sword condition and the default recurring boss-ticket loop. Global Money bonuses now apply consistently to spawner sales. Production rates and the ownership pooling introduced in 0.9.1 are unchanged. Existing progression, stock, builds and companions are retained. See [public update notes](docs/CURSEFORGE-UPDATE-0.9.2.md) and [formulas/migration details](docs/BALANCE_092.md).

Minecraft 26.2 / Java 25. Separate binaries are built against NeoForge 26.2.0.82 and Forge 65.1.0. Forge has its own loader adapters, registration, network and block-entity persistence support. Both preserve the prisonrankup registration/save namespace. The lobby now uses the exact LobbyCerto.schem supplied on September 13; the other 21 active schematic definitions and bytes are unchanged.

The lobby-only update places all 12 existing NPCs and 12 service arrivals at their separate signs, preserving every sign's angle, including diagonals. Lobby arrival is the marked point at (0.5, 80, -12287.5), facing south. The 25 placement signs are omitted; decorative signs remain. A separate reserved area allows existing worlds to prepare the new lobby without overwriting the old build. The previous lobby job is archived in saved data, its NPCs are retired, and players remaining there move to the new marked arrival once ready. Mines, Plots, Islands, Boss arenas and player progression are retained.

## Development verification on December 18, 2026

This review used isolated work directories, synthetic worlds and the complete active map set. No game client or personal world was used in these checks.

| Loader | JUnit passed | Required GameTests passed | Build |
| --- | --- | --- | --- |
| NeoForge | 131 of 131 | 50 of 50 | Passed |
| Forge | 131 of 131 | 28 of 28 | Passed |

The original full NeoForge run exposed three historical tests that expected the old menu or instant boss kills. The updated tests cover Contracts, repeated hits, cooldowns, death and reward collection. Two new regression scenarios failed before the recovery fixes. They cover an obsolete import taking precedence over a checkpoint and a checkpoint missing an existing island owner. The final server test checks island and Plot ownership as well as successful recovery.

This working tree still carries the 1.0.0 version string. These results describe local changes made after the published files. Test logs and screenshots remain local. See [asset origins](docs/ASSET_ORIGINS.md) for the maps omitted from this source snapshot.
