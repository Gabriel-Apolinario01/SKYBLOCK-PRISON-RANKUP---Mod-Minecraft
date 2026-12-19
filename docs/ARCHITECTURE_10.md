# Sky Prison architecture — 1.0.0

Sky Prison is a single Minecraft mod with shared game logic and separate Forge and NeoForge loader builds. It does not use a remote service or external database; player and generated-world progress are saved with the Minecraft world.

## Runtime layers

| Area | Responsibility |
| --- | --- |
| `PrisonRankup` and `compat` | Loader entry points, registrations, stable mod identifiers, and saved-data type compatibility |
| `core` and `data` | Player profile, rank and rebirth progression, economy rules, save schema, migration, and recovery checkpoints |
| `network` and `game` | Client requests, server-side actions and validation, menu views, purchases, mining, sales, and gameplay events |
| `world` | Lobby, island, Plot, mine and arena coordinates; schematic manifests; incremental generation; world-specific progress and respawn handling |
| `equipment` and `farm` | Pickaxe, sword, hoe, crop progression, farming upgrades, and harvest rules |
| `spawner` | Purchases, stacked bundles, placed spawner state, stored drops, production, and optional Auto Sell |
| `boss` and `collection` | Boss encounters/rewards, keys, crates, pets, Traits, and related visuals |
| `client` and UI classes | Screens, HUD, client settings, item models, and visual presentation |

## Client/server boundary

The client sends named actions and arguments through `PrisonNetwork`. The server receives those requests as a `ServerPlayer`, dispatches them through the gameplay action services, and sends the resulting menu view back to the client. Rank requirements, prices, inventory changes, rewards, world changes, and saved progression are handled by the game side; UI labels are not the source of truth for purchases.

## Save data

Player profiles are stored with the overworld's `PrisonData` SavedData under the `prisonrankup` namespace. Profiles are encoded as UTF-8 JSON bytes inside NBT. During startup, `PlayerProgressFiles` reads the primary registry and checks the recovery file when needed. The development revision checks island and Plot jobs against registered owners, including island IDs reserved before first play. Deleting a Plot keeps its owner's island ID reserved. A marked legacy import leaves recovery to the current files. Loading stops if ownership is incomplete. These checks cannot reconstruct lost progress or prove the age of a backup.

Generated-world work and world geometry are stored separately in dimension SavedData. Schematic jobs retain their cursor and completion state so large structures can be placed incrementally and resumed after a save/load. The manifest includes 22 active definitions. The current build excludes the obsolete `spawn1.schem`.

## Loader builds

The root Gradle project builds the NeoForge variant from `src/main/java` and `src/main/resources`. The Forge configuration uses shared game code plus loader-specific registrations and mixins prepared by `scripts/prepare_forge07.py`. Both variants keep the `prisonrankup` identifier and saved-data namespace for compatibility. Install matching client/server loader builds; cross-loader multiplayer compatibility is not claimed.

See [Dependencies](DEPENDENCIES.md), [Installation and migration](INSTALLATION.md), and [1.0.0 verification status](../STATUS.md) for pinned tool versions and operational details.
