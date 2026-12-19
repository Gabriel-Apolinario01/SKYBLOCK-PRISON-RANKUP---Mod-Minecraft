# Economy adjustment — 0.9.1

These are baseline calculations, not measured player completion times. Mining assumes one natural block per second, the configured weighted mine value, no enchants/pets/Rebirth, and successful sales. Real rates depend on tool speed, storage, abilities and time spent travelling. Contracts add rewards only for completed active work.

Owned spawners, purchased Auto Sell, banked drops, balances and progression are retained. New production uses a single diminishing-return pool for **all enabled blocks of the same mob owned by one player**, even across Plots and the Island. Splitting a stack cannot increase production. The default exponent is 0.65; all production settings are in `serverconfig/prisonrankup-balance.json`. Existing custom rank/mine prices are retained and the configuration is backed up before adding these settings.

For one unit the target payback is 2 hours plus 15 minutes per catalogue step (up to 6 hours 45 minutes). Integer milli-drop accounting adds a small rounding difference. The 64-unit column is a total for a purchased pack, before any downtime from full stock. Auto Sell automates collection; it does not multiply prices or production. A deliberately large endgame investment can still earn significant passive income.

| Spawner | Rank | Unit cost | Old payback (min) | New payback (min) | New $/min, 1 unit | New $/min, 64 units | Base mining $/min |
|---|---|---:|---:|---:|---:|---:|---:|
| Cow | A | 10,000 | 45.1 | 120.4 | 83.0 | 1,239.4 | 1,200 |
| Pig | B | 25,000 | 50.0 | 135.3 | 184.8 | 2,758.2 | 3,900 |
| Chicken | C | 60,000 | 55.0 | 150.1 | 399.8 | 5,968.8 | 7,500 |
| Sheep | D | 125,000 | 60.0 | 165.0 | 757.4 | 11,306.9 | 14,760 |
| Rabbit | E | 250,000 | 65.0 | 180.0 | 1,388.9 | 20,733.8 | 25,620 |
| Zombie | F | 500,000 | 70.0 | 195.0 | 2,564.1 | 38,278.1 | 41,160 |
| Skeleton | G | 1,000,000 | 75.0 | 210.0 | 4,761.9 | 71,088.0 | 81,600 |
| Spider | H | 2,000,000 | 80.0 | 225.0 | 8,888.9 | 132,697.7 | 171,000 |
| Creeper | I | 4,000,000 | 85.0 | 240.0 | 16,666.6 | 248,807.2 | 264,300 |
| Slime | J | 7,000,000 | 90.0 | 255.0 | 27,450.0 | 409,788.0 | 316,500 |
| Husk | K | 12,000,000 | 95.0 | 270.0 | 44,443.8 | 663,480.0 | 368,100 |
| Stray | L | 18,000,000 | 100.0 | 285.0 | 63,157.9 | 942,853.9 | 540,000 |
| Drowned | M | 25,000,000 | 105.0 | 300.2 | 83,280.0 | 1,243,200.0 | 739,500 |
| Magma Cube | N | 35,000,000 | 110.0 | 315.0 | 111,111.0 | 1,658,722.8 | 816,000 |
| Witch | O | 50,000,000 | 115.0 | 330.0 | 151,513.2 | 2,261,868.3 | 1,007,580 |
| Blaze | P | 70,000,000 | 120.0 | 345.0 | 202,897.5 | 3,028,960.5 | 1,293,000 |
| Enderman | Q | 100,000,000 | 125.0 | 360.0 | 277,776.0 | 4,146,784.8 | 1,704,000 |
| Piglin | Q | 140,000,000 | 130.0 | 375.0 | 373,332.6 | 5,573,305.8 | 1,704,000 |
| Iron Golem | R | 200,000,000 | 135.0 | 390.0 | 512,816.4 | 7,655,590.8 | 2,178,000 |
| Wither Skeleton | R | 280,000,000 | 140.0 | 405.0 | 691,356.6 | 10,320,936.1 | 2,178,000 |

Resource prices and rank costs are unchanged. Coal Block remains $300. Manual collection, a manual stored-drop sale, and Auto Sell use the same unit price.

## Active contracts

- Mining: 250–1,100 new natural blocks from the selected current-rank mine. Completing and claiming adds 50% of that mine's configured base value per required block, plus Tokens and Gems. Old/lower-rank mining does not complete it.
- Harvest: 32–92 mature plants of the requested crop. Reward per required plant is the greater of twice the crop's sale price and the configured base value of its unlock-rank mine. Eligible contracts alternate between the two highest unlocked age-based crops: Wheat, Potato, Beetroot, Carrot and Nether Wart. Mature plants give one progress each, regardless of Fortune. Purchased produce, immature plants, spawner stock and placed fruit/cane cannot complete them.
- Boss Hunt: one named eligible boss; offers alternate between the two highest currently accessible catalogue encounters. Reward is three times its base money reward plus 50 times its unlock-rank mine value, plus Tokens and Gems. Ordinary mobs and other bosses do not count.
- Every third completed contract of a kind grants one Basic Key. At most one accepted contract of each kind is active. Progress and quoted rewards persist across reload and Rebirth; accepting after Rebirth uses the new current rank. Abandoning yields nothing. Old lifetime statistics cannot instantly complete a new contract.

For perspective, a Rank A mining contract pays an extra $2,500 after 250 blocks. A Wheat contract pays $640 after 32 mature plants, in addition to their produce and tool rewards. At one block per second, mining with repeat claims averages $30/s before upgrades. A continuously replanted 64-plant Wheat field growing in exactly 60 seconds would yield about $25.60/s including repeat contract claims and the base produce, before replant costs, travel, vanilla growth variance or upgrades. These assumptions illustrate the intended early-game alternatives, not guaranteed rates.
