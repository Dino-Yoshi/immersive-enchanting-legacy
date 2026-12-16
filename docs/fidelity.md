# Fidelity against 6.0.1

The same fourteen GUI states are captured from the 6.0.1 reference runner and from this port, at the same frame: 940x498 at GUI scale 2. `scripts/compare-screenshots.sh` puts each pair side by side (`build/fidelity/<name>.png`, reference left, port right) and writes a difference image (`build/fidelity/diff-<name>.png`). The per-state metric is the count of differing pixels out of 468,120 (940x498).

Every pair was read by eye. The differences found are listed per state, with what was fixed in the port and what is accepted as a 1.12.2 deviation.

## Fixed in the port

- **Tooltip shading.** The container draws its slots with item lighting left on, so the node tooltip's description box, title box and text were shaded dark (about 0.4 of their colour) while the last line stayed bright. Vanilla's tooltips switch lighting off first; the port's enchanting-table tooltip now does too (`EnchantingTableScreen.updateTooltips`).
- **Canvas tile.** The port used the alt background tile whenever the tool slot was empty. Upstream uses the normal tile for the enchantments display, and the alt tile only for the mod-filter display (Tab held), which the MVP does not have. The port now always draws the normal tile (`Canvas.render`).
- **Node brightness.** Upstream's canvas blit drops the brightness colour for node sprites, node icons and branch lines, so only the background tiles fade when a tooltip is open. The port faded them too, so nodes went dark under a tooltip. The port's canvas blit helpers now draw at full brightness; only the tiles fade (`CanvasRenderable`, `Node`, `BranchTexture`, `CentralSlot`).

## Per state

Metric: differing pixels of 468,120 (percent). Figures are from the final comparison run.

**00-scene** (10.7%). The world is vanilla 1.12.2 terrain, sky, shelves and table model; the first-person arm and skin are the 1.12.2 player model; the hotbar, hearts and XP bar are the 1.12.2 HUD. None of this is the mod's GUI. Accepted, see the list below.

**01-table-open** (1.3%). The GUI, both frames, the table, the tab button and the inventory line up. Remaining differences: the world behind the GUI, and item and font glyphs. Accepted.

**02-sword-in-table** (1.1%). Node positions, branch lines, the sword in the centre, the tool, cost and fuel slots line up. Differences are the world and item textures. Accepted.

**03-after-enchant** (1.1%). Node states and the enchanted node match. Differences are the world, the item textures and the count digits drawn with the 1.12.2 font. Accepted.

**04-book-tab** (1.3%). Layout, scrollbar, filter checkboxes, search bar and locked-name obfuscation line up. Two differences:
- The count reads "27 enchantment(s)" in the port and "40" in 6.0.1. The 1.12.2 version has 27 of upstream's enchantments; the other 13 (Breach, Density, Wind Burst, Lunge, Channeling, Impaling, Loyalty, Riptide, Multishot, Piercing, Quick Charge, Soul Speed, Swift Sneak) are out of scope for this port, so the list is shorter. Accepted.
- The search bar caret blinks on a 500 ms cycle in both; the capture landed on a different phase. Capture timing, not a deviation.

**05-node-tooltip** (0.9%). After the shading fix the tooltip matches: title, cost lines, materials and fuel icons, the mouse hint. Differences are the item icon textures and the world. Accepted.

**06-locked-tooltip** (0.9%). The obfuscated title and description and the mouse hint line up. The galactic glyphs are the 1.12.2 alternate font. Accepted.

**07-tooltip-locked-open** (0.9%). The locked tooltip matches. The fuel icon is lapis in both; the fidelity states hold the fuel carousel on its first option, since the game-test setup registers a second gemLapis item for the carousel test. Accepted: test setup, not a port difference.

**08-remove-hold** (0.9%). The hold progress bar and "Removing..." line match. Both frames are captured 500 ms after the press, so the bars read the same. The item and world differences remain. Accepted.

**09-ancient-book-nodes** (1.0%). Both side nodes, the book in the tool slot and the inventory match. Differences are the book's item texture and the world. Accepted.

**10-transmute-tooltip** (0.8%). After the shading fix, the transmute tooltip matches. Accepted for the textures and world.

**11-replicate-tooltip** (0.9%). Same as 10. Accepted.

**12-book-tab-search** (1.0%). The result list (Sharpness only), the search text and the layout match. The caret is the blink difference described under 04. Accepted.

**13-zoomed-panned** (0.9%). The zoom and the panned tree line up exactly. Accepted for the world and textures.

**14-empty-table** (0.9%). The empty table with the alt-free background matches; the canvas values were checked pixel by pixel. Differences are the item textures, the world and a one-level rounding difference in the tile texture grain. Accepted.

## Accepted 1.12.2 deviations

- **World and HUD.** The sky, terrain, shelves and table model, the first-person arm and skin, and the hotbar, hearts and XP bar are vanilla 1.12.2 presentation outside the mod's GUI.
- **Fonts.** All GUI text uses the 1.12.2 font, and the locked-name glyphs use the 1.12.2 alternate font. The glyph shapes differ from 26.1's, but the text, positions and colours match.
- **Item and enchantment textures and models.** Items (sword, lapis, cactus, Ancient Book, the tab icon) use the 1.12.2 item models and textures, as the ticket allows.
- **Enchantment set.** 27 enchantments instead of 40, see 04.
- **Capture timing.** The search caret blink phase, and the stored toast texts, which are cleared before each capture (advancement toasts are HUD, not the GUI).
- **Transmute particles.** Upstream spawns a burst of glow particles with the enchanting table particles. 1.12.2 has no glow particle, so the port spawns only the table particles. The screenshots do not cover it.

## Node sounds

- **Resource pack, not datapack.** Upstream reads the node hover sounds from a datapack that the server syncs to the client. The port reads `immersiveenchanting:node_sounds.json` through the client's resource packs instead, so a pack's file replaces the bundled one entirely and a reload (F3+T or a resource pack change) reads it again. Nothing is synced from the server.

## Loot and villager trades

These differences are checked by the server scenarios, not the screenshots. The loot rules are in `docs/adr/0001-loot-wrapper-over-entry-rewrite.md`.

- **Kept loot tables (10).** Injection targets abandoned mineshaft, desert pyramid, end city treasure, igloo chest, jungle temple, nether bridge, simple dungeon, stronghold corridor, stronghold library and woodland mansion. Stronghold crossing and village blacksmith exist in 1.12.2, and the port does not target them.
- **Dropped tables (11).** Upstream's tables with no 1.12.2 counterpart are dropped, not remapped to another table: ancient city, the three bastion tables, pillager outpost, ruined portal, trial chambers, buried treasure, shipwreck and both underwater ruins. The flat layer's village temple and cartographer entries are dropped too.
- **Dropped enchantments.** Lunge, Soul Speed, Multishot, Piercing and Quick Charge are in no themed list, because 1.12.2 has none of them. Other enchantments 1.12.2 lacks are never drawn.
- **Themed picks are filtered by Enabled.** Upstream's themed layer picks from the full list. The port picks only from the list's enchantments that are Enabled when the chest rolls, so a disabled enchantment is never drawn.
- **Replace converts disabled enchantments.** Replace turns every enchantment stored in a vanilla enchanted book into an Ancient Book and does not check Enabled, so a disabled enchantment can still come out as an Ancient Book. Upstream does the same (`RemoveEnchantedBooksModifier`). Only the flat and themed layers filter by Enabled.
- **World-folder loot tables are not wrapped (Forge 1.12.2 limit).** Forge fires `LootTableLoadEvent` only for tables built into the game or a mod. It skips tables read from a world's `data/loot_tables/` folder (`ForgeHooks.loadLootTable` fires the event only when `custom` is false), so the wrapper never sees them. An enchanted book written directly into such a table stays vanilla, and the wrapper adds no Ancient Books to that table's output. A world-folder table that points to a built-in table with a `loot_table` entry still calls the wrapped built-in table; only that nested table's output gets the wrapper behavior. The deferred first-fill path also requires the table attached to the chest to be wrapped, so a chest using a world-folder table is not intercepted for its pre-placed books. Upstream's global loot modifiers act on every table, so this is a difference only on 1.12.2.
- **Tables edited by LootTweaker keep their loot (fixed in 1.0.1).** Upstream needs no such rule, because its modifiers act on the finished loot. In 1.0.0 the wrapper held no pools of its own, and LootTweaker, which rebuilds a table from its pools at the same lowest priority, could leave an edited table with only the script's additions: no original loot, no converted books and no injected Ancient Books. The wrapper now shares the wrapped table's pool list and the mod loads after LootTweaker. The LootTweaker launch checks this on 0.3.1 and 0.5.1, including a generated stronghold's chests, and the Dregora pack run checks it for dungeon chests, fishing, zombies and champions.
- **A book with no stored enchantments is dropped.** On a wrapped table, a vanilla enchanted book with nothing stored yields no Ancient Books, so Replace removes it. In 1.12.2, `enchant_randomly` on an `enchanted_book` item writes an `ench` tag, not stored enchantments, so such a book can appear in a hand-written table. Vanilla tables enchant a plain `book` instead, which stores its enchantments.
- **Replace and inject order.** Upstream does not fix the order between injection and replace, since both global loot modifiers have priority 0. The port injects first and then replaces. The result is the same, because injected books are already Ancient Books and replace only converts vanilla enchanted books.
- **Librarian rule.** With `disableEnchantedBookTrades` on, a librarian whose roll is the enchanted book trade ends with one fewer offer. Upstream's mixin fills that slot with another trade, so each upstream librarian keeps two offers (observed on 6.0.1). Villagers who already hold an enchanted book offer keep it when the option is turned on. Level-up offers follow the option.

## Generated books (port only)

Upstream has no KEEP mode, and its modifiers act on loot-table output, so a book a mod adds to a drop list is not converted there. KEEP, the mob-drop rule and the world-generation rule are port additions. `docs/adr/0005-generated-books-follow-the-mode.md` and `docs/adr/0006-world-generation-books.md` give the rules.

- **KEEP mode.** `enchantedBookLootMode` set to `KEEP` leaves generated vanilla enchanted books as they are, with their levels. An anvil can then apply them, which skips the table's costs.
- **Mob drops.** A book another mod adds to a mob's drops, or spawns where the mob died during its drop event, follows the mode. Player deaths are never converted.
- **Existing books.** Apart from the world-generation rule below, a book that already exists is never changed: one in an inventory, a container, an item frame or a mob's gear, a book a player throws or a broken container spills, a dead player's books, a book a mob picked up, and a chested horse's or llama's contents.
- **World-generation books (1.2.0).** With `worldGenBooksFollowMode` on, a vanilla enchanted book in a container of a freshly generated chunk follows `enchantedBookLootMode`, whichever mod placed the container. That includes a structure built while its chunk generates, before populate, and one that adds its containers after the chunk loads, while generation is still running. A chunk read from disk, or loaded again after unloading, is never treated as fresh. No Ancient Books are injected there. `REPLACE` needs a slot for every Ancient Book, or the vanilla book stays.
- **Chests with a loot table still to roll.** Only an ordinary vanilla chest is covered. Its pre-placed books are handled at its first fill (opening, hopper or breaking), after the loot, with the settings of that moment. There is one attempt.
- **Accepted limits of the world-generation rule.**
  - Containers generated before the update, or while the option is off, are never scanned.
  - Containers that do not take a loot table, such as bookshelves and many modded crates, are never read.
  - The mod remembers unopened chests only in memory. A reload forgets them, and vanilla saves only the loot table of an unrolled chest, so its pre-placed books are gone.
  - A modded container that saves its items with an unrolled table keeps them vanilla after a reload.
  - Structures placed by commands or later ticks, generators that run after the mod's, and containers added after generation has been quiet for 5 ticks are not covered.
  - A book placed by hand in a generated structure cannot be told apart from a generated one.
  - A container that already holds a vanilla book and appears in a freshly generated chunk while generation is running, until 5 ticks after the last chunk generated, is treated as generated. A container placed by hand or by a command in that time is one case. The window counts ticks, so a lagging server keeps it open for longer in real time. The change is the book setting and loses no item.
  - A generator that fails leaves its chunk fresh, so the fresh chunk rule still converts the chests in it, including ones a player places while generation runs.
  - A mod that writes a container's inventory directly, or fills it without the normal loot fill, is not supported.
- **Accepted limits of the mob-drop rule.**
  - A book spawned away from the mob's exact spot is left.
  - A book whose content equals one the mob carried is left.
  - After another death during the event, spawned books are left. Added drops still follow the mode.
  - A mod that posts `LivingDropsEvent` itself, without `ForgeHooks`, gets its spawned books left.
  - A mod that adds drops at the first or last event priority, outside the snapshot, is not covered: its drops are either already in the snapshot and left, or added after the conversion and not converted.
  - A mod that adds a carried inventory to the drops during the event has its books converted.
  - Mobs that hardcode books outside their loot table are not converted.
  - Other mods' own book items are never converted.
  - Tables read from a world folder, or loaded from files by the Server Resource Loader mod, are not wrapped, because Forge fires no event for them.
  - Champions' CONFIG loot: an entry for a plain book with enchanting turned on drops a plain book, because Champions ignores the enchantment it applies. The plain book is left alone.

### RLCraft Dregora beta 3.1

- Fresh-world scans covered 288 chunks each with `REPLACE`, `REMOVE` and the option off. In Roguelike and Doomlike dungeon areas, `REPLACE` scans found Ancient Books and no vanilla enchanted books; `REMOVE` found neither; with the option off vanilla books were present.
- One pre-placed-book chest with an unrolled table was opened in each of `REPLACE` and `REMOVE`; neither held a vanilla book afterwards.
- Recurrent Complex areas held no books in any mode, so this run shows nothing about those areas.
- The pack run cannot distinguish a converted book from one produced by loot or injection.
- One 288-chunk run measured 0.18% added generation time.

### Stand-in coverage

Exact slot placement, full-chest behavior, safety cases, hopper access, breaking and reload behavior were covered only by stand-in generators on a test server, not by the pack run.

## Ancient Libraries

The three libraries come from upstream's 1.21 templates. `scripts/convert-library-templates.py` converts them to 1.12.2 templates, committed under `src/main/resources/assets/immersiveenchanting/structures/`. Each biome has its own palette. A block 1.12.2 lacks gets a swap from the table below, and the script stops on any block it has no swap for. The shipped templates hold no signs.

Every template keeps upstream's size (19 x 26 x 21), its 85 chiseled bookshelves (this mod's block, facing kept, all slots empty) and its 3 spawners.

**All three**

- Stripped oak, birch and dark oak wood become planks of the same wood. 1.12.2 has no stripped logs.
- Hanging lanterns become glowstone (Overworld) or an end rod facing up (End). 1.12.2 has no lantern.
- Candles, cave vines and sculk veins become air. 1.12.2 has no counterpart.
- Azalea leaves become jungle leaves that do not decay. 1.12.2 has no azalea leaves.
- Oxidized copper becomes prismarine, except in the desert. 1.12.2 has no copper.
- Pearlescent froglight becomes sea lantern. 1.12.2 has no froglight.
- Decorated pots and potted azalea become empty flower pots. 1.12.2 has no decorated pot.
- Potted cactus stays a cactus pot.
- Terracotta becomes hardened clay, and blue terracotta becomes blue stained hardened clay. The names differ in 1.12.2.
- Smooth sandstone becomes sandstone; its stairs become sandstone stairs and its slab becomes a sandstone slab. 1.12.2 has no smooth stairs.
- Lightning rods and chains become iron bars (chains in the End are end rods, see below). 1.12.2 has no rod or chain.
- Wooden trapdoors become oak trapdoors, and the waxed copper trapdoor becomes an iron trapdoor. 1.12.2 has only oak wood trapdoors.
- Fence gates keep their wood where 1.12.2 has it. The oak gate is the 1.12.2 fence gate.
- Cobblestone and mossy cobblestone slabs become cobblestone slabs, and an end stone brick slab becomes a sandstone slab. 1.12.2 has no mossy slab or end stone brick slab.
- 1.12.2 flower pots need a solid top under them, or they pop off. A flower pot on a bottom slab takes the slab's top half, so the surface under the pot is half a block higher than upstream's and does not look the same. Where a pot stands on another pot, the lower one is upstream's decorated pot, which becomes hardened clay (decorated pots are terracotta). The converter fails on any other block under a pot that lacks a solid top.
- End stone bricks become end bricks, and cobweb becomes web. The other blocks in upstream's libraries that share a 1.12.2 name keep it (bookshelf, sand, gravel, lapis block, cobblestone, end stone, vines, chorus plant, ladders, end rods, birch stairs, purpur blocks, stained glass and panes).

**Desert**

- Walls (brick, granite, mud brick, red sandstone) become acacia fences. 1.12.2 walls are stone walls only, so the desert uses its own wood.
- Mud brick slab becomes red sandstone slab. The desert's own slab.
- Potted flowering azalea becomes a dead bush pot, the desert's plant.
- Oxidized copper becomes cyan terracotta, the desert's copper colour.

**Jungle**

- Crimson planks and stripped hyphae become jungle planks. 1.12.2 has no crimson wood.
- Crimson slabs become jungle slabs, and crimson stairs become jungle stairs. Same reason.
- Polished blackstone bricks become mossy stone bricks. 1.12.2 has no blackstone.
- Every wall (mud brick, stone brick, mossy stone brick, tuff brick) becomes a mossy cobblestone wall, the closest 1.12.2 wall to the jungle's stone.

**End**

- Sculk becomes obsidian. 1.12.2 has no sculk.
- Tinted glass becomes purple stained glass.
- Amethyst block becomes purpur block.
- Deepslate bricks become end stone bricks, and the deepslate brick slab becomes a purpur slab.
- The End's walls and fence gates become nether brick fences, as approved in game.
- Chains and soul lanterns become end rods facing up.
- Crimson stairs become purpur stairs.
- Six wall posts next to a fence gate are dropped, at template positions (6, 6, 8), (6, 6, 10), (8, 6, 6), (10, 6, 6), (12, 6, 8) and (12, 6, 10). They were dropped in the End palette approved in game.
- The middle post at (9, 6, 8) is dropped, as approved in game.

**Spawners**

- Desert keeps the husk and the End keeps the endermite.
- Jungle's bogged becomes a skeleton. 1.12.2 has no bogged, and the skeleton is the closest 1.12.2 mob.

**Contents**

- Music discs are in the bookshelf fill. Upstream's two disc entries (0.001 each) give Arcane Memories and Biblioclasm. Each entry is picked a quarter of the time, so each disc lands in 1 in 4,000 slots (0.25 x 0.001). The Ancient Book stays at 1% and the book at 10% of slots.
- Rolls are seeded from the world seed and the shelf's position, so a rebuild gives the same books. Upstream rolls from the level's random source.

**Placement and terrain**

- **Positions.** For the same seed, libraries are not at upstream's places. 1.12.2 terrain differs, and the port picks sites with its own grid: each cell tries up to 8 seeded candidates in a fixed order and keeps the first that passes the site rules. The spacing (50 chunks), separation (20) and salts are upstream's, and the first candidate is the vanilla random_spread pick.
- **Beard.** The terrain beard is an approximation of upstream's `beard_thin`, which is noise-based and not reproduced. The ground under the footprint is filled down to solid ground, at most 16 blocks deep, and a 4-block skirt around it tapers out. The filler is sandstone in the desert, dirt in the jungle and end stone in the End.
- **Choosing a site.** A cell's candidates are judged one by one as the chunk holding each candidate's centre generates, and the first valid one becomes the library. A candidate whose chunk generated before the mod was added is never judged, so its cell stays empty and old terrain is never changed. Upstream picks one spot per cell and checks its biome only.
- **Vanilla structures.** A footprint overlaps a structure when any point of a 4-block grid over it, from y 40 to 160, is inside a village, temple, mansion, ocean monument or stronghold (an End city in the End). Mineshafts are underground and ignored. Upstream has no such check (its structure set has no exclusion zone); the port adds it so a library never cuts into a vanilla structure.
- **Paste.** A library is pasted whole, in one go, once every chunk under its footprint and a one-chunk ring around it is loaded and terrain-populated. It is never built in slices. Its height is taken once, from the ground at the footprint's centre, and existing chiseled bookshelves are left alone.

## Music discs

The two discs are one class, `MusicDisc`, a subclass of vanilla's `ItemRecord` that takes the song's name and sound. Vanilla fixes the description key of a record, so the tooltip and the "Now playing" line read `item.record.<name>.desc` (`arcane_memories` and `biblioclasm`), not upstream's per-item keys. Both items are named "Music Disc", as upstream. Their textures and songs are upstream's files, unchanged.

1.12.2 has no song length, so each disc plays its stream to the end. Upstream's songs run 156 and 127 seconds, and nothing in the port stops them early.

**Accepted deviation: comparator in subtract mode.** A jukebox gives a comparator the disc's item id minus disc 13's id. For a mod item that is in the thousands, so the world caps it at 15, and a comparator reading a jukebox that plays either disc gives 15, as upstream's output of 15 does. Upstream's comparator in subtract mode with a side signal gives 15 minus that side signal; the port still gives 15. An exact match would mean replacing vanilla's jukebox block in the registry or patching it. The gap is not worth either, so the port keeps vanilla's behaviour.

## API

The `api` package is public, as upstream's is, and everything in it except the `internal` subpackages is part of the API. The decision and its 1.12.2 differences are in ADR 0003. The table lists each of upstream's API types and the port's counterpart, under the port's root package `com.dinoyoshi.immersiveenchanting`. The notes give the differences. The port adds one internal type that upstream does not have, `api.description.internal.lines.ItemIconDraw`, which draws a cost's icon.

| Upstream type | Port counterpart | Notes |
| --- | --- | --- |
| `api.ApiPostEvents` | `api.ApiPostEvents` | Posts on Forge's bus at post-init, not NeoForge's load-complete. |
| `api.description.DescriptionHelper` | `api.description.DescriptionHelper` | Same. |
| `api.description.DescriptionLayout` | `api.description.DescriptionLayout` | Same. |
| `api.description.DescriptionLayoutExtension` | `api.description.DescriptionLayoutExtension` | Same. |
| `api.description.DescriptionLine` | `api.description.DescriptionLine` | Same. |
| `api.description.RegisterDescriptionLayoutEvent` | `api.description.RegisterDescriptionLayoutEvent` | Forge bus, client only; a plain `Event`. |
| `api.description.TooltipDescriptionExtensions` | `api.description.TooltipDescriptionExtensions` | Same. |
| `api.description.internal.EnchantLayoutExtension` | `api.description.internal.EnchantLayoutExtension` | Internal. |
| `api.description.internal.ModFilterLayoutExtension` | `api.description.internal.ModFilterLayoutExtension` | Internal. |
| `api.description.internal.ReplicateLayoutExtension` | `api.description.internal.ReplicateLayoutExtension` | Internal. |
| `api.description.internal.TransmuteLayoutExtension` | `api.description.internal.TransmuteLayoutExtension` | Internal. |
| `api.description.internal.lines.EquippedLine` | `api.description.internal.lines.EquippedLine` | Internal. |
| `api.description.internal.lines.FuelsLine` | `api.description.internal.lines.FuelsLine` | Internal. |
| `api.description.internal.lines.LevelsLine` | `api.description.internal.lines.LevelsLine` | Internal. |
| `api.description.internal.lines.MaterialsLine` | `api.description.internal.lines.MaterialsLine` | Internal. |
| `api.description.internal.lines.ModFilterLine` | `api.description.internal.lines.ModFilterLine` | Internal. Holds one wrapped row of text, not the tooltip. |
| `api.description.internal.lines.RemoveHintLine` | `api.description.internal.lines.RemoveHintLine` | Internal. |
| `api.description.internal.lines.RemoveProgressLine` | `api.description.internal.lines.RemoveProgressLine` | Internal. |
| `api.description.internal.lines.RemovingLine` | `api.description.internal.lines.RemovingLine` | Internal. |
| `api.description.internal.lines.UnavailableEnchantmentLine` | `api.description.internal.lines.UnavailableEnchantmentLine` | Internal. |
| `api.node.BranchBuilder` | `api.node.BranchBuilder` | Same. Takes the port's `Canvas`. |
| `api.node.BuildBranchesEvent` | `api.node.BuildBranchesEvent` | Forge bus, not NeoForge's. Its constructor takes the available enchantment ids, which upstream's does not. |
| `api.node.ItemIcon` | `api.node.ItemIcon` | Same. |
| `api.node.NodeClickContext` | `api.node.NodeClickContext` | A final class, not a record. |
| `api.node.NodeData` | `api.node.NodeData` | Constructor is `(value, handler)`. Upstream's takes an unused id first. |
| `api.node.NodeIcon` | `api.node.NodeIcon` | Same. |
| `api.node.NodePayload` | `api.node.NodePayload` | Uses `ResourceLocation`, not `ResourceId`. |
| `api.node.NodeTemplate` | `api.node.NodeTemplate` | A final class, not a record. The title is a `String`, not a `Component`. |
| `api.node.SpriteIcon` | `api.node.SpriteIcon` | Uses `ResourceLocation`, not `ResourceId`. A texture taller than wide draws only its top square. |
| `api.node.internal.EnchantmentNodeData` | `api.node.internal.EnchantmentNodeData` | Internal. |
| `api.node.internal.ModFilterNodeData` | `api.node.internal.ModFilterNodeData` | Internal. |
| `api.node.internal.ReplicateNodeData` | `api.node.internal.ReplicateNodeData` | Internal. |
| `api.node.internal.TransmuteNodeData` | `api.node.internal.TransmuteNodeData` | Internal. |

## Ancient Book uses

This is a port-only addition with no upstream counterpart. Upstream 6.0.1 has no Shift lines. The Ancient Book tooltip says "Hold Shift for uses", and holding Shift shows "Use in Chiseled Bookshelf" and "Transmutable in Table" or, on a replicated copy, "Cannot be Transmuted". Each line follows the server's synced settings: the bookshelf line needs the Ancient Book requirement, and the transmute line needs the transmute node.

## Controls hint

This is a port-only addition with no upstream counterpart. Upstream 6.0.1 has no hint, so the "?" in the tree's top-right corner lists drag, scroll, hold Tab and click a node. It shows on the enchanting tab only.

## Mod filter

Holding Tab on a tool shows the mod filters, as upstream does. 1.12.2 has no key-release event, so the enchanting screen reads whether Tab is held once per screen tick and switches when that changes. A switch therefore lands within a tick of the key moving.

The bundled mod icon file gives Minecraft the grass block as `minecraft:grass`, which is 1.12.2's item id for it. Mods with no entry show the Ancient Book, and an entry that names a missing item shows no icon.
The icon file follows the cost files: a `mod_icons.json` in the config folder replaces the bundled map, is read at server start, and is sent to each client at login, so a dedicated server's file decides what players see.

Against upstream's reference shots 19a to 19e (scenario `19-mod-filters`):

- The port's test runs load So Many Enchantments, so the filter view has an extra "Rin's So Many Enchantments?" node with the Ancient Book icon. Upstream's reference is vanilla only and has no such node. The extra node changes the branch angles and positions in 19b to 19d.
- The 19a and 19e frames differ in about 0.9% of their pixels: the sky, the hotbar and the inventory edges. The world and HUD differences are the ones the section below excludes. The enchantment tree itself matches.

## So Many Enchantments tier upgrades

This is a port-only addition with no upstream counterpart. With So Many Enchantments 1.0.8 or newer, the table continues an enchantment's branch into SME's next tier. Without SME, or with an older SME, the addition is inert and the table is unchanged. The decision is in ADR 0004, and the pack maker's guide is in `docs/modpack-cost-files.md` under "Tier upgrades with So Many Enchantments".

## Inspirations shelves

This is a port-only addition with no upstream counterpart. It targets
Inspirations for Minecraft 1.12.2 and reads Ancient Books only from
`inspirations:bookshelf` inside the Bookshelf ring. Other Inspirations
blocks and other bookshelf mods are not supported. If the shelf block
is absent or its tile has no inventory, it is skipped.

Inspirations' enchanting power, keywords, overrides and book rendering
are unchanged. The addition does not extend this mod's shelf interaction
or library generation to Inspirations shelves. Packs whose Inspirations
keywords exclude the Ancient Book need an Inspirations override to place
it; see `docs/modpack-cost-files.md` under "Inspirations shelves".

## Pack icons

This is a port-only addition with no upstream counterpart. When an enabled resource pack has OptiFine-style CIT rules for enchanted books, such as RLEnchantedBooks, the level nodes, the upgrade node and the book tab show that pack's picture for the enchantment and level. The mod reads the rules itself on every resource reload, so it works without OptiFine. Without such a pack the table is unchanged. A picture taller than wide, such as an animated texture, draws as its first frame. The pack author's page is `docs/pack-icons.md`.

## Config screen

The four server config categories have a hover tooltip saying what each group holds. This is a port-only addition with no upstream counterpart.

## Not in the comparison

The scenarios use the same frame, but the captured frames vary only in the world and the HUD, which the list above covers.

## Running the captures

`scripts/run-headless.sh runGameTests` runs the game on a private headless sway instead of the desktop, so the window keeps the 940x498 frame, is always displayed, and never takes focus, input or a workspace. It still renders on the GPU. It needs `sway` and Xwayland, and also takes `runServerTests`.
