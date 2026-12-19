# Changelog

## Unreleased

- Prevent a completed legacy migration from replacing a missing player file with stale data. Check for owners of existing islands and Plots before accepting a registry or recovery file.
- Update the full server regression suite for multi-hit bosses, Contracts and the active lobby.
- Exclude the retired lobby from new builds and omit raw QA files and promotional art from review archives. Preserve existing output directories.

## 1.0.0

- Fixed large player profiles losing their contents at the NBT string limit. The new format reads existing profiles and retains the same player and island identities.
- Validate player saves before opening the world, keep a verified recovery copy, and protect an unreadable registry from being replaced by a fresh prison. Returning players get a welcome-back message.
- Enforce Rank G for planting tree saplings and both azalea variants. Player and dispenser bone meal respect the island owner's Rank when growing a moss-generated azalea.

## 0.9.2-alpha.1 — Keys, Companions & Boss Trials

- Merge separately earned keys into stacks of 64, migrate legacy receipts, and keep full-inventory delivery pending without losing keys.
- Scale crate currency/XP rewards to the highest unlocked Rank; add guaranteed 5:1 key upgrades and matching progressive key shop prices.
- Award Epic and Legendary Keys at contract milestones; unlock six equipable Traits through visible contract goals.
- Fix the unintended sword instant-kill condition and add five optional Boss Trial tiers with combat warnings, scaled currency and extra high-tier Keys.
- Replace the exact default Boss Crate ticket reward with Tokens; issue next-boss tickets once per first clear, preserve old tickets and offer optional purchase or Token exchange.
- Improve early pet bonuses and pre-Prestige slots. Diversify Boss Crate companions, convert new duplicates into Pet Shards, upgrade pet rarity while preserving XP, and confirm releases of unequipped pets.
- Apply Prestige, Rebirth, Money upgrades, Money pets and Traits to spawner Auto Sell, direct stored sales and newly withdrawn earned drops in Sell Items. Keep 0.9.1 production unchanged.
- Show actual credited Money/Tokens in crate reveals and boss reward messages. Preserve saves and back up the default crate configuration migration.
- Both Forge and NeoForge pass 130 unit tests and 26 required shared GameTests.

## 0.9.1-alpha.1 — Player Feedback Update

- Fixed picked-up spawners continuously refilling the inventory. Unclaimed drops now remain in persistent Drop Storage until manually withdrawn or sold.
- Recover existing queued mob drops into Drop Storage once, preserving quantities. Future shop purchases continue normal delivery.
- Added withdraw-up-to-64, fill-free-space and sell-stored-type controls. Full inventories, including Creative, keep all remaining stored drops.
- Added direct manual sale to placed spawners; purchased Auto Sell remains available and owned.
- Rebalanced future passive production: single-unit default payback now ranges from 2 to 6.75 hours. All enabled blocks of the same mob share diminishing returns, preventing the split-stack production exploit.
- Added optional repeatable Mining Contracts, Harvest Contracts and named Boss Hunts with Money, Tokens, Gems and a Basic Key every third completion per kind. Old statistics and purchased drops cannot complete new contracts; progress and quoted rewards persist across reload and Rebirth.
- Kept resource prices, Rank costs, owned spawners, stored drops, currencies, builds and purchased upgrades. Added editable spawner production settings with a configuration backup.

## 0.9.0-alpha.1 — SKY PRISON

- Starting Sky Prison sets the player's default respawn at the island's original bedrock arrival.
- Preserve normal bed respawn behavior: a valid bed can replace the default island spawn.
- Return directly to the island if the selected bed is missing or obstructed; preserve player builds if the island arrival is obstructed.
- Migrate initialized players without a respawn point while retaining their existing bed choices. Preload the nearby respawn chunks during the death screen.
- Respawn directly at the selected destination, avoiding the previous post-death relocation through another world or the Lobby and its additional loading screen.
- Includes the 0.8 fixes for tool Back navigation, hoe recovery after death, immature crop and sugar cane root protection, and progression-item drop protection.

## 0.8.0-alpha.1 — SKY PRISON

- September 22 hotfix: tool Back navigation preserves the originating Enchantments/Abilities tab and returns sword/hoe submenus to their tool menu. Deferred equipment delivery waits until respawn; missing hoes recover with their saved upgrades. The harvest hoe protects immature plants, fruit stems and sugar cane roots while allowing mature produce and upper cane.
- Item protection hotfix: prevent Q/Ctrl+Q and inventory drops for the menu star and progression pickaxe, sword and hoe. Lock the menu star to hotbar slot 9, including offhand/creative moves, and use the Minecraft 26.2 inventory sync packet. Keep tool identity/progress during cursor moves, full-inventory recovery and respawn.
- Lobby-only update: embedded LobbyCerto, placed all twelve services and their separate Warp arrivals using the original signs, and set Lobby spawn/facing from its sign. Existing worlds migrate the lobby job without changing other builds or progression.
- Renamed the public mod, menus, HUD and release files to SKY PRISON; added the floating-prison Rank Up cover. Existing registration, saves and configuration names remain compatible.
- Rebalanced resource prices and A–R Rank costs; Coal Block is $300.
- Added eighteen 3D forms for all three tools, matching vanilla hand transforms, Prestige variants and legacy equipment migration.
- Added ten quest chains with 84 stages, grey incomplete rewards, claimed history and extra-quest page retention.
- Added twenty physical spawner types, bundles up to 9,999, Buy 1/Buy 64, placement/merging on Plots and Islands, timed drops, toggles, Auto Sell and safe pickup with stored drops.
- Spawner cage rotation follows ON/OFF state; updated catalogue and management icons.
- Added thirteen companion models with six rarity appearances and matching pet icons; moved followers clear of first-person view.
- Fixed NPC Back navigation and rapid-click handling; changed requested Warp icons.
- Added an on-screen crate reward reveal and a Rank-up-ready HUD objective.

## 0.7.0-alpha.1 — DEEP PRISON

- Added separate Minecraft 26.2 Forge and NeoForge builds.
- Added the supplied isolated, editable Skyblock island and first-start arrival; retained Plots and locked-mine protection.
- Implemented confirmed Rebirth with $5k/$12k/$30k opening requirements, permanent earnings bonuses and Rank/Money-only reset. Fixed its confirmation handler and Totem icon.
- Unified resource prices across mines, Shop and Sell Items; reduced inflated prices, with Coal Block at $60. Added Shop category navigation and arrows at the Archer.
- Replaced Farmer machine menus with eight rank-unlocked crops, Buy 1/Buy 64, Level 1–50 growth and actual crop growth while online elsewhere.
- Added the bound evolving hoe, permanent Auto Replant and toggleable Auto Sell, Fortune, Token Finder, Wisdom, Green Thumb and working Prestige. Fixed actual harvest quest accounting.
- Expanded the quest catalogue to 36; added Traits equipment and bonuses; removed duplicate mine Warps and obsolete main-menu buttons.
- Added exact enchantment lock reasons, grey unavailable purchases and +10% pickaxe Token Finder per level.
- Adjusted the sword in hand, then reduced its first-person size and lowered it following user feedback about blocked vision; added pickaxe level to its held name, and retained tabs on all three equipment Prestige screens.
- Added owned-Plot Warp selection and confirmed Plot deletion with resumable clearing, preserving Island identity and other builds. Mine icons now match A–R materials.


## 0.6.0-alpha.1 — DEEP PRISON

- Ported to Minecraft 26.2 / NeoForge 26.2.0.82 / Java 25. Kept the existing registry namespace.
- Embedded the supplied lobby, Plot, Boss arena and eighteen A–R mine schematics, with independent NPC and Warp sign facing.
- Added paid rank armor and bows, specialized shops, exact Sell Items escrow and independent Plot purchases.
- Removed Prestige and Enchanter NPCs and Warps. Backpack opens Sell; crop review is removed from Sell.
- Opened Plot excavation to bedrock and sealed all 648 missing bottom side-wall cells for new and existing Plots.
- Kept mine chunks loaded during refill, cached geometry, fixed ability bounds and added grouped resource-gain notices.
- Validated 82 unit tests and the complete server suite; final wall regression checks repair restart and interior preservation.

## 0.5.0-alpha.1 — DEEP PRISON

- Latest polish: removed the monument and four obsolete NPCs; opened the mines axis; closed roof gaps; rebuilt gables, trees and supported Plot battlements; removed orphan walls and old Boss pad. Fixed resumed migration ordering and old Boss loot coordinates.

- Kept registry/save IDs while rebranding the visible mod and translating interface text to English.
- Bound menu star in hotbar slot 9, full-NBT pending delivery, server container-click protection and duplicate reconciliation.
- Four-button pagination, distinct Warp icons, general-only main menu and separate equipment screens.
- Four crate tables with rare 0.10% rewards, physical receipt-bound Keys, pre-animation reward persistence and one-Key consumption.
- Consolidated legacy sword progress into a persistent main weapon; retained bound evolving pickaxe. Removed weapon purchases from Merchant.
- Specialized Merchant categories with additional building materials, Farmer crop ownership and revised Pet Tamer prices/exclusive companions.
- New original citadel generator, sector labels, directed lighting, safe mine perimeters, castle Plot walls and separate BOSS arena.
- Complete save backup before map revision 9, journaled conflict-preserving updates and legacy active encounter compatibility.
- Initial spawner renamed Zombie while retaining internal IDs and Rotten Flesh production.
- Validation and unresolved acceptance criteria are recorded in STATUS; compilation alone does not establish visual acceptance.

## 0.4.0-alpha.2 — 09/09/2026

- HUD compacta com escala independente, preferência persistente e XP contextual da espada.
- Espada no mesmo padrão RPG da picareta: quatro abas, previews, custos, XP separada e encantamentos Afiação/Sabedoria/Guarda aplicados ao combate. Prestige preserva esses upgrades.
- Componentes pixel art próprios, 40 variantes de equipamentos, crates com cards/revelação e menus de pets com especialidades/preços distintos.
- XP inicial segmentada (−20%/−10%/incrementos tardios mantidos), Sabedoria/Estudo dos Veios e frações persistentes; Fortuna real e ajustes graduais de Tokens/Efficiency/área.
- Bancas de NPCs, arcos/caminhos, acabamento das minas e correção do acesso às Espadas. Geração A–Z verificada em Level.
- Cana/cacau e carregamento de módulos corrigidos; sincronização da vida real do Boss na HUD.
- 66 JUnit e 9 GameTests aprovados; inspeção real de HUD/picareta/espada no cliente. Aceite completo do mapa e gameplay permanece pendente.

## 0.3.0-alpha.1 — 09/09/2026

- Hub remodelado e 15 NPCs de serviço protegidos, comidentidades estáveis e menus reais.
- Plot aberto sem casa; migração preserva containers/progresso e materiais alterados; removido subsolo sem função do hub.
- MinaA madeira,B pedra,26 letras gigantes emsea lantern,regen segura depaletas antigas.
- Deztiers de picareta eespada,XP próprio,Prestige confirmado,40 sprites/modelos; desgaste/Unbreaking/AutoRepair retirados comreembolso.
-21 enchants,LayerBreaker e efeitos de área; compra noArcano. Objetivos de RankUp após C exigem outrasatividades.
- Shop de blocos/alimentos/sementes,venda deprodutos e drops,11 módulos defarm e BossCrate/Key.
- Quatrospawners emstack até 100,produção limitada,menu e upgrade; obtenção por Boss.
-11 encontros comtickets,skins,barra de vida,ataque avisado,números de dano,derrota em30ticks,loot epróximo ticket persistentes.
-50 JUnit e 5 GameTests aprovados; sexto teste A–Z preparado novamente, repetição bloqueada pela ferramenta. Cliente verificou lobby/menu da Wooden; restante do aceite visual pendente.
- Documentação atualizada,matriz de24 requisitos e 40 casos manuais,simulação de produção/progressão e pacote0.3.


## 0.2.0-alpha.1 — 08/09/2026

- Integração de seis crates, Keys virtuais, chances configuráveis, entrega pendente, pets/Fusion/companheiros visuais e auras equipáveis.
- Plot níveis 1–6 com expansão física incremental, oito módulos de produção, quatro máquinas, custos em Tokens e limites por nível.
- Auto Sell, Smelt, RankUp, Mine e Repair; desgaste e Unbreaking com efeito real.
- Conquistas de pets, farms, picareta e exploração; menus paginados e informações roláveis.
- Correções de portões, passarelas, escada do subsolo, placas nos dois lados, posição da HUD, overflow e proteção de infraestrutura.
- 38 testes unitários e GameTests ampliados para ciclo econômico/boss e módulos do Plot.
- Documentação, matriz de cobertura e empacotamento de JAR/fontes. Escopo final de bosses/endgame continua pendente.

## 0.1.0-alpha.1 — base de desenvolvimento

- Base Forge 1.20.1/47.4.10, dimensão própria, geração por cursor, minas A–Z, spawn e Plot.
- Economia/Backpack/RankUp/Prestige/picareta/enchants, HUD, menus e comandos sem cheats.
- Goblin King, ticket/Slayer iniciais e loot persistente único.
- Primeiras capturas reais de spawn e Mina A e testes de geração/regeneração.
