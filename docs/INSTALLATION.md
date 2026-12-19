# Install SKY PRISON 1.0.0

Use Minecraft Java 26.2 and Java 25, with either NeoForge 26.2.0.82 or Forge 65.1.0. Close Minecraft. Place the matching `sky-prison` loader JAR in that profile's `mods` folder, replacing the previous Deep Prison or Sky Prison JAR. Do not install both loader variants together. WorldEdit is not required.

Back up your world, then open it normally. Default economy settings migrate with a configuration backup; existing equipment, pets, plots and islands are preserved. Custom economy tables are retained. Keep client and server on the same loader and release. Do not downgrade an updated save.

Version 1.0 reads existing player profiles from the same world and account. The main file is `dimensions/minecraft/overworld/data/prisonrankup/prisonrankup_players.dat` inside the world folder. A verified `.dat.backup` beside it can restore player progress after a failed read. A displaced unreadable file is retained with a `.damaged-…` suffix. If you already restarted your prison in an older version and the previous progress was overwritten, restore a copy of the entire world from before the reset.

For a new world, right-click the menu star in slot 9 and choose Start Sky Prison. Your first destination is your Skyblock island. Mines A–R are listed in Mines; service destinations and owned builds are listed in Warps.

Starting Sky Prison also sets your personal respawn at the island's original bedrock arrival. You return there after death unless you have selected a valid bed. Use a bed to choose another respawn point; a missing or obstructed bed falls back to your island. Respawning no longer forces an additional teleport to the Lobby.

The current development revision also stops if saved islands or Plots have no matching owner in the selected player data. Keep the entire world intact. Restore a consistent full-world backup to a separate folder before trying again. This protection was added after 1.0.0.

The 0.9.2 update preserves existing companions, tickets, spawners and stock. Older keys merge when they return to the owner's inventory. Default Boss Crate tickets migrate to Tokens with a `deep-prison-crates.before-092.json` backup; custom rewards are kept. Newly withdrawn spawner drops can receive Money bonuses through Sell Items; pre-update plain inventory drops retain their base sale value. See [0.9.2 details](BALANCE_092.md).

Updating from 0.9 or earlier preserves your existing spawners and purchased Auto Sell. Any pending mob-drop delivery queues move into **Sell → Drop Storage** on load. Those old queues did not record their source, so pending shop/loot deliveries matching a spawner drop also remain available there for manual withdrawal; no items are deleted. Subsequent shop deliveries work normally. Existing currency, items and banked drops are retained; the production rebalance applies to future drops. The old balance configuration is backed up as `prisonrankup-balance.before-091.json`; custom Rank and mine prices are preserved.
