# Backport notes: Chalk 2.0.4 (1.21.1 NeoForge/Fabric) -> 1.20.1 Forge

Local-use backport, so the addon **Chalk: Chars** (requires Chalk 2.0+) works in the Ultimate Project pack.
Upstream: mortuusars/Chalk, branch `1.21.1-multiplatform` (MIT). Built against Forge 47.4.0, Java 17, official mappings.

Build: `.\gradlew build` -> `build/libs/chalk-1.20.1-2.0.4-backport.jar`.
Replaces Chalk 1.6.7 in the pack. Chalk: Chars is repacked separately (resource/data-only jar, `lowcodefml`).

## What changed (1.21 -> 1.20.1)
- Single loader project (Forge only); Mortaar library not needed (the few used helpers were inlined).
- Mark symbols: same data-driven registry (`data/<ns>/chalk/mark_symbol/*.json`), registered with
  `DataPackRegistryEvent.NewRegistry` (synced to clients).
- Data components -> NBT:
  - Chalk color: `display.color` (like leather armor).
  - Chalk box: `ChalkBoxContents` compound. Chalk 1.x boxes (`Items` + `GlowUses`) are read and rewritten on the fly.
  - Marks in the block entity: same NBT layout as 2.0; resolved from the symbol registry when the block entity gets its level.
- Packets: `CustomPacketPayload` -> `SimpleChannel`. Symbols travel as ids.
- Advancement triggers: codecs -> 1.20.1 JSON parsing. `mark_drawn` got a `structure_tag` field (1.20.1 location
  predicates can't check a structure tag). Trial chambers criterion removed (structure doesn't exist in 1.20.1).
- Dyeing: own recipe `chalk:chalk_dyeing` (same color math, uses the config colors) instead of the vanilla armor dye
  recipe + mixin.
- Mixins replaced by Forge events (no mixins in this jar):
  - advancement award / stop sleeping -> `AdvancementEarnEvent` / `PlayerWakeUpEvent`
  - creative mark breaking -> `PlayerInteractEvent.LeftClickBlock` (client + server)
  - keep sneaking in the symbol screen -> `MovementInputUpdateEvent`
  - single mark outline -> `RenderHighlightEvent.Block`
  - chalk box tooltip -> `RegisterClientTooltipComponentFactoriesEvent`
  - pick block -> `IForgeBlock#getCloneItemStack`
- GUI sprites (1.20.2+ sprite atlas) -> plain textures blitted directly (`client/gui/Sprites`).
- Data JSON converted with `tools/convert_resources.py` (plural folders, `forge:` tags/conditions, set_nbt...).

## Left out
- Supporter-exclusive symbols (cat, dog, dino, crown, coin, gem, cake, lambda, flame, smirk): upstream unlocks them through
  an online supporter list; this backport never shows them.
- Tinted particles when eating chalk (cosmetic mixin).
- Tooltip shown while carrying an item over the chalk box (cosmetic, Mortaar feature).
- DyeDepot extra colors in the default config (mod doesn't exist on 1.20.1).

## Chalk 1.x (1.6.7) leftovers
Old per-color chalks (`chalk:<color>_chalk`) and mark blocks (`chalk:<color>_chalk_mark`) stay registered, exactly like
upstream 2.0: old chalks convert on right click, old marks convert when ticked/updated. Old chalks are hidden in JEI.

## Test checklist (in-game)
See the list sent in chat; results go back as log excerpts / screenshots.
