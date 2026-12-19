# 0.9.2 content and rewards

This release builds on the 0.9.1 spawner rebalance. It does not change the production curve, per-mob ownership pooling, drop prices, spawner purchase prices, resource prices or Rank requirements. The intent is to add useful active-play rewards and correct missing bonuses, rather than take away owned spawners or stock. These are formula and automated-test results, not measured multi-hour progression times.

## Keys and active goals

- Money crate rewards have a floor based on the player's highest unlocked mine: 25 average blocks for Basic, 150 for Epic, 600 for Legendary and 250 for custom Boss money rewards. A larger configured base reward is retained. Token rewards multiply by `1 + highestRankIndex`; Pickaxe XP rewards multiply by `1 + floor(highestRankIndex / 3)`. Rank indices run from 0 (A) to 17 (R). Rebirth does not lower the highest-rank reward floor.
- The existing common $500 reward stays $500 at A; its Token reward grows from 80 at A to 1,440 at R before applicable Token bonuses. Pickaxe XP grows from 60 to 360. Physical-item rewards are unchanged.
- Key shop prices scale with the same highest-rank mine and applicable Money bonuses, avoiding a cheap-key/scaled-cash purchase loop. Minimum mine-value multipliers are 50 for Basic, 600 for Epic and 2,400 for Legendary, retaining a higher configured base price.
- Exchange exactly 5 Basic Keys for 1 Epic, or 5 Epic for 1 Legendary. Boss Keys are earned through combat and existing drop sources rather than key purchases or exchanges.
- Each contract kind keeps its own completion counter: every third completion gives Basic, every fifth gives Epic, and every tenth gives Legendary. The higher tier takes priority where milestones overlap. Previously accepted contracts keep their quoted rewards. Over ten new completions of one kind, the key milestones give three Basic, one Epic and one Legendary.
- Six claimable Traits unlock at 3, 9, 18, 30, 50 and 75 total completed contracts. Equip one to receive 2/4/6/8/10/12% Money and Tokens and 1/2/3/4/5/6% XP. Crates retain their rare cosmetic rewards; repeat cosmetic rewards convert to 100 Pet Shards.

## Boss encounters

Normal catalogue health and damage remain unchanged. The former automatic lethal hit when a sword met its recommended tier and level was removed. A strong sword may still legitimately defeat a weaker normal boss in one hit.

Optional Trials unlock after three boss kills. Unlockable tier is `min(5, 1 + Prestige + min(4, floor(kills / 10)))`. Trial health is fixed at summon time to the greater of `normalHealth * (1 + tier * 0.5)` or `startingSwordDamage * (20 + tier * 8)`. This gives 28–60 hits at the sword's starting damage, before changes to equipment during the fight. Trial damage is normal damage plus 15% per tier. Warnings alternate between leaving the inner circle and staying close to the boss.

Trial currency loot is multiplied by `tier + 1`, then applicable earnings bonuses are applied once. Trials 1–3 grant an additional Epic Key; Trials 4–5 grant a Legendary Key. Normal Demon King and later encounters also grant an Epic Key. Existing Boss Keys, essence and spawner rewards remain.

The default Boss Crate's 44% ticket entry becomes a Token reward with the same weight. Each next-boss ticket is awarded only on that boss's first claimed victory; the final boss does not issue another ticket for itself. Existing tickets remain. Buying a ticket costs the greater of five times normal boss Money loot or twenty average blocks of its rank. Exchanging spare tickets gives `25 + rankIndex * 25` base Tokens each, in batches up to 64. These purchases let the player choose when to repeat an encounter.

## Companion progression

Common pets now start at 8–25% according to their specialty, instead of requiring Prestige to become useful. For example, Money starts at 18%, Tokens at 15%, XP at 15% and Battle Raven at 25%. Existing rarity multipliers and the aggregate bonus cap still apply. Slots unlock at A (one), highest Rank D (two), and highest Rank M or Prestige 1 (three).

Boss pet rewards prefer a missing eligible species at Rare rarity; otherwise duplicates become shards. A duplicate of an owned equal-or-higher rarity gives `25 * (rarityIndex + 1)` Pet Shards. A full collection also receives shards rather than blocking a crate. Existing pets are not automatically removed.

Rarity upgrades cost `80 * 2^rarityIndex` shards, up to Divine, and retain identity, XP and equipped status. Releasing an unequipped pet requires confirmation and returns `15 * (rarityIndex + 1) + floor(level / 10)` shards. Existing sets of three matching unequipped pets can still be fused for Tokens. The selected pet is included in that fusion.

## Spawner earnings

Sale bonuses add Prestige Money, Rebirth Money, permanent Money upgrades, equipped Money pets and the active Trait. Tool-only Money Finder and pickaxe Prestige do not apply to passive production. The same helper is used for placed-spawner manual sales and Auto Sell, saved Drop Storage sales, and marked drops sold in Sell Items; the bonus is applied once.

Example: 100 Cow drops at $8 have a base value of $800. Prestige 2 (+20%), three Rebirths (+21%), two Money upgrades (+10%), a common Money pet (+18%) and the first Trait (+2%) give +71%, for **$1,368**. Removing the pet or changing the Trait changes future sales, not already credited currency.

Newly withdrawn drops carry their earned origin so shop purchases cannot acquire a resale bonus. Plain drops already sitting in inventories or chests before this version cannot reliably be distinguished from purchased items; they retain the normal base sale price. Stock still held by placed spawners or Drop Storage receives the bonuses normally. Crafted or otherwise transformed drops may lose the original earned marker.

## Existing saves

Keys from older receipts migrate when they reach the owner's inventory, including later withdrawals from chests or pending delivery. Same-type keys merge into stacks of up to 64 while saved receipt balances remain enforced. Full inventories retain undelivered keys. All existing companions, ticket items, placed spawners, upgrades and stock are kept. The first-clear tracker starts empty for existing players because old saves did not record first clears by boss.

Only the exact old default Boss Ticket reward is replaced in existing crate configuration. Customized entries remain under the server owner's control. The old file is backed up as `deep-prison-crates.before-092.json`; deleting or overriding custom settings is not part of this migration.
