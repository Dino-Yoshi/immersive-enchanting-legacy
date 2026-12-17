# Survival playthrough

Two parts: a runner that checks the steps a machine can check, and about five minutes of looking at what it can't.

## 1. Run the automated steps

```
scripts/playthrough.sh verify
```

It runs the unit tests, the game tests and the dedicated-server tests on a headless display (nothing opens on your screen, about 6 minutes) and prints one line per checklist step: `PASS`, `FAIL` or `MISSING`, with the scenario behind each. Run this full pass before merging into `feature/mvp` and before a release.

`scripts/playthrough.sh verify --quick` is the shorter pass, about 3 minutes. It leaves out the scenarios that buy every level of every enchantment (steps 37 to 44), and those steps show as `SKIP` instead of failing. The enchantment table check (step 36) and the other steps still run. `scripts/playthrough.sh verify --no-run` prints the table from the last run. The step-to-scenario table is `scripts/playthrough-steps.tsv`. Every step from 2 to 72 is in it except the by-hand looks below.

A step is a fail when any scenario behind it fails, so a red line names the exact scenario to look at.

`runGameTestLaunches` also includes the separate `runGameTestsInspirations`
launch with Inspirations 0.2.9 and Mantle 1.3.3.55. On 2026-12-16 it added
16.4 seconds wall time with compiled classes, including private headless
display startup and shutdown; the single scenario took about 2 seconds.
It checks the live shelf against the 14-slot fixture and tests both config
settings in one process. The playthrough runner above does not include
this separate launch.

## 2. Look at the rest by hand (5 minutes)

The runner checks counts, items, packets, sounds by name, volume and pitch, and saved state. It can't tell whether something looks or feels right. Run `scripts/playthrough.sh start`, then `scripts/playthrough.sh client`, and check these. You get the kit, 30 levels, a shelf station at `-6 4 8` and an enchanting station at `6 4 8`.

1. **Shelf (step 7), at `-6 4 8`.** Put two books in different slots. Each book should show in the slot you clicked, and the insert sound should play.
2. **Table (steps 11 and 12), at `6 4 8`.** Put a diamond sword in the middle slot. The eight branches should look right, the six locked ones should read as scrambled text, and the Sharpness I tooltip should be readable.
3. **Canvas (step 14).** Drag the canvas and scroll to zoom. It should feel smooth and stay inside its limits.
4. **Enchanting (steps 15 and 18).** Put in lapis and cactus and click Sharpness I. Listen for the table sound. Take it up to V and listen for the beacon sound on the last level.
5. **Removing (step 22).** Hold the left mouse button on the top Sharpness node. The "Removing..." text and progress should look right.
6. **Replicate and transmute (steps 26 and 28).** Use an Ancient Book. Check that the table particles and the four transmute sounds feel right. The missing glow particle burst is expected, because 1.12.2 has none.
7. **Creative Bookshelf and lists (steps 45 and 50 and 51).** Take a Creative Bookshelf from the Enchanting tab and look at its sides and top, which should match upstream's bookshelf textures. Then run `/immersiveenchanting enabledEnchantments` and `/immersiveenchanting disabledEnchantments` as op: the enabled line should be green and the disabled line red.
8. **Second player (step 33).** Run `scripts/playthrough.sh second`, then join and stand near the table. With a sword in it, the second window should see it floating above the book, and again after walking away and back.
9. **Desert pyramid chest (step 54), at `-2 4 3`.** As `Developer`, run `/setblock -2 4 3 minecraft:chest facing=south`, then `/blockdata -2 4 3 {LootTable:"minecraft:chests/desert_pyramid",LootTableSeed:5L}`. Open the chest: it should fill with the desert pyramid's usual loot, and any enchanted book in it should be an Ancient Book whose tooltip names its enchantment, never a plain enchanted book. About one chest in three also holds an Ancient Book from the injected layers, so if the first chest has none, set the same command up again with another seed (for example `LootTableSeed:6L`) before deciding the injection is missing.

10. **Ancient Libraries, at the player's spot.** The flat world has none, so place them yourself. As op, run `/immersiveenchanting place desert`, then `/immersiveenchanting list`, and walk in. Do the same with `/immersiveenchanting place jungle`, and with `/immersiveenchanting place end 90`. A library builds on its own once the chunks around it have loaded, and `list` shows it as `built` when it has. Look for a complete building, the biome's own palette (sandstone and acacia fences in the desert, mossy stone bricks and mossy cobblestone walls in the jungle, obsidian, purpur and end stone bricks with nether brick fences in the End), three spawners (husks in the desert, skeletons in the jungle, endermites in the End), books and some Ancient Books on the shelves, and no items lying around.

For the libraries, the upstream reference photos are in `../ie-reference-runner/build/reference/screenshots/library-*.png`, made by `IE_ONLY_LIBRARIES=1 ./gradlew runReference` in the reference runner. Compare the port's libraries with them by eye. The differences that are known are in `docs/fidelity.md`.

11. **Music discs (steps 63 to 65).** Get both discs from the mod's creative tab, at its end, with Arcane Memories first. The refill chest at `1 4 3` also holds both discs and a jukebox, so you can skip the search. The game test checks the tab, the names, the rarity and the tooltips (step 63), so by hand you only hear the songs and look at how the discs and the "Now playing: Alfie - …" line show. Place the jukebox, put in each disc, and do that.

Anything that looks wrong goes in an issue with its step number.

12. **Mod filters (steps 69 to 71), at `6 4 8`.** The playthrough server loads So Many Enchantments with no cost files, as a real pack would, so its enchantments show as error nodes and joining shows the missing cost files warning. Put a diamond sword in the table and hold Tab: the tree turns into Minecraft, "Rin's So Many Enchantments?" and All. Hover each and click So Many Enchantments, then let go of Tab: only its enchantments should be left. Hold Tab again and click All to bring every enchantment back. Look at how the switch, the icons, the tooltips and the clicks feel.

## Setting up the by-hand playthrough

`scripts/playthrough.sh` sets all of this up, so nothing has to be spawned or placed by hand:

1. `scripts/playthrough.sh start` builds the mod, starts a dedicated server with the mod's own defaults and leaves it running.
2. `scripts/playthrough.sh client` opens the game as `Developer` (an op) and joins it. The first join stages the world and fills your inventory: a shelf station at `-6 4 8` (one empty shelf, steps 5 to 10), an enchanting station at `6 4 8` (a table with a stocked shelf and an empty one, steps 11 onwards), and a chest at `1 4 3` with the whole kit, plus both music discs and a jukebox. Every join sets you to 30 levels. A world staged before the discs were added keeps its old chest, so `scripts/playthrough.sh reset` stages a new one.
3. The restart steps are one command each: `scripts/playthrough.sh config allowEnchantmentRemoval false` (step 24; use `obfuscateLockedEnchantments` for step 31 and `disableAncientBookRequirement` for step 32) and `scripts/playthrough.sh override on` (step 30; `off` removes it). Each restarts the server. Rejoin from the multiplayer menu: the server is already in the list.
4. `scripts/playthrough.sh second` opens a second player, for step 33. `scripts/playthrough.sh stop` stops the server, and `scripts/playthrough.sh reset` deletes the playthrough world and folders.

The server runs from the build's classpath, so the jar-in-`mods/` part of step 1 does not apply. Steps 2 to 4 are done by the script, but the checks in them still hold.

## Full checklist

The original steps, kept as the reference the runner covers. Steps marked in `scripts/playthrough-steps.tsv` are automated; the looks above are what is left for you.

### Setup

- [ ] 1. Build the mod with `./gradlew build` and put `build/libs/immersiveenchanting-<version>.jar` in the `mods/` folder of a Forge 1.12.2 dedicated server and of a client.
- [ ] 2. Start the server once, stop it, and check that `config/immersiveenchanting/server.cfg` exists with the defaults: search radius 2/3/2, `allowEnchantmentRemoval=true`, `obfuscateLockedEnchantments=true`, `disableAncientBookRequirement=false`.
- [ ] 3. Join the server in survival. You get no warning in chat. If `[ImmersiveEnchanting]` warnings appear, a cost file is missing or invalid.
- [ ] 4. Op yourself from the server console for the `/give` steps.

### Getting books and filling shelves

- [ ] 5. Craft a chiseled bookshelf: planks on the top and bottom rows, wooden slabs in the middle row.
- [ ] 6. Get Ancient Books:
  - `/give @p immersiveenchanting:ancient_book 1 0 {StoredEnchantments:[{id:16s,lvl:1s}]}` (Sharpness)
  - `/give @p immersiveenchanting:ancient_book 1 0 {StoredEnchantments:[{id:34s,lvl:1s}]}` (Unbreaking)
  - `/give @p immersiveenchanting:ancient_book 1 0 {StoredEnchantments:[{id:32s,lvl:1s}]}` (Efficiency)

  Each book's tooltip names its enchantment.
- [ ] 7. Place an enchanting table, and a chiseled bookshelf two blocks from it. Right-click the shelf's slots to insert the Sharpness and Unbreaking books. Each book shows in the slot you clicked, with the insert sound.
- [ ] 8. Right-click a filled slot with an empty hand: the book comes back to your inventory. Put it back.
- [ ] 9. Break a shelf with books: the shelf and every book drop. Rebuild it with the books in it.
- [ ] 10. Place a second, empty chiseled bookshelf near the table. It unlocks nothing.

### Enchanting

- [ ] 11. Open the table and put a diamond sword in the centre slot. Eight branches appear. Sharpness and Unbreaking show their icons and names. The other six are locked, with obfuscated names.
- [ ] 12. Hover the Sharpness I node. The tooltip lists 1 Cactus as the material and 1 Lapis Lazuli as the fuel.
- [ ] 13. Right-click the node: the tooltip locks open, with a click. Right-click again to release it.
- [ ] 14. Drag the canvas and scroll to zoom. The view moves and zooms within limits.
- [ ] 15. Put 10 lapis in the fuel slot and a cactus in the material slot, then click Sharpness I. The sword gets Sharpness I, the lapis and cactus each drop by one, and the table plays its sound. The Sharpness II node appears.
- [ ] 16. Click a locked node: nothing happens.
- [ ] 17. With an empty material slot, click the next node: nothing is used up.
- [ ] 18. Take Sharpness to its top level (V). The last level plays the beacon sound.
- [ ] 19. Put a plain book in the centre slot and click Sharpness I: it becomes an enchanted book storing Sharpness I. Put that enchanted book back and add Unbreaking I: both are stored.
- [ ] 20. Open the book tab with the tab button. Sharpness and Unbreaking are listed as unlocked and the others as locked; the total matches. Type `sharp` in the search bar: only Sharpness stays, and typing `e` doesn't close the screen. Untick the locked filter: only unlocked entries stay.

### Removing

- [ ] 21. On the sword, hover the top Sharpness node: the tooltip shows "Equipped." and "Hold to remove".
- [ ] 22. Hold the left mouse button on it: "Removing..." and a progress display show, with rising ticks. After one second, one level goes, for free.
- [ ] 23. Remove the last enchantment from an enchanted book: it turns back into a plain book.
- [ ] 24. Stop the server, set `allowEnchantmentRemoval=false`, start it and rejoin. "Hold to remove" no longer shows and holding does nothing. Set it back to true.

### Replicating and transmuting

- [ ] 25. Put the Sharpness Ancient Book in the centre slot. A transmute node and a replicate node show.
- [ ] 26. Replicate: with 10 levels, a book and quill in the material slot and a lapis, click the replicate node. The original and a replicated copy drop at the table, and the table closes. The copy's tooltip says it is replicated.
- [ ] 27. Put the replicated copy in the centre slot: the transmute node warns that replicated books can't be transmuted, and clicking it does nothing.
- [ ] 28. Transmute: put the original Sharpness book in the centre slot with 10 levels and a lapis, and click the transmute node. One book drops, storing a different enchantment that isn't on the shelves. The action bar names it, the table closes, and you hear the transmute sounds.
- [ ] 29. Put an Ancient Book whose enchantment isn't on the shelves (Efficiency) in the centre slot: the transmute node is locked.
- [ ] 29a. Hover the original Sharpness book: it says "Hold Shift for uses". Hold Shift: "Use in Chiseled Bookshelf" and "Transmutable in Table". On the replicated copy, Shift shows "Use in Chiseled Bookshelf" and "Cannot be Transmuted". Checked by the game tests.

### Server settings and multiplayer

- [ ] 30. Stop the server and add an override at `config/immersiveenchanting/enchantment_costs/minecraft/sharpness.json` with level 1 costing 2 flint. Rejoin with a client that has no such file. The Sharpness I tooltip shows 2 Flint, and enchanting takes 2 flint.
- [ ] 31. Set `obfuscateLockedEnchantments=false` on the server and rejoin: locked names are readable, though the client's own config is unchanged. Set it back.
- [ ] 32. Set `disableAncientBookRequirement=true` on the server and rejoin: every enabled enchantment is unlocked without books. Set it back.
- [ ] 33. With a second player nearby, put a sword in the table: the other player sees it floating above the book. They also see it after walking away and coming back.
- [ ] 34. Restart the server: the table still holds its items and the shelves still hold their books.

### Every enchantment

- [ ] 35. Every enabled enchantment has a cost file, a node sound and a tool that takes it. `docs/enchantment-matrix.md` lists them.
- [ ] 36. Each tool shows exactly the enchantments that apply to it.
- [ ] 37. to 42. Sword, bow, pickaxe, fishing rod, helmet and boots: every level of every enchantment can be bought, the item gets the level, the costs are taken, and the table and beacon sounds play.

- [ ] 43. Every other tool (axe, shovel, hoe, shears, shield, elytra, flint and steel, chestplate, leggings, and the rest of each tool's list) can buy level I of each enchantment it takes. Afterwards the table drops the enchantments that clash with it, such as Smite after Sharpness.
- [ ] 44. A plain book takes any enchantment at its top level, becomes an enchanted book, and can take a second enchantment.

The buy-every-level scenarios use the costs shipped in the jar, not the game test's Knockback override.

### Dev tools

- [ ] 45. The Creative Bookshelf is in the Enchanting tab, and breaks with a pickaxe into one Creative Bookshelf.
- [ ] 46. With Ancient Books required and none on the shelves, a Creative Bookshelf in the table's Bookshelf ring unlocks every enabled enchantment. One just outside the ring unlocks none.
- [ ] 47. With a Creative Bookshelf or a plain book in the tool slot, the tree shows one node for every enabled enchantment.
- [ ] 48. With a Creative Bookshelf in the tool slot, clicking Sharpness I is refused: the shelf is not enchanted, and the lapis, cactus and experience are unchanged.
- [ ] 49. Shift-clicking a Creative Bookshelf from the inventory puts it in the tool slot.
- [ ] 50. `/immersiveenchanting enabledEnchantments` lists the enabled enchantments. A non-op gets no list.
- [ ] 51. `/immersiveenchanting disabledEnchantments` lists the switched-off enchantments and those with no cost file. A non-op gets no list.
- [ ] 52. `/immersiveenchanting giveRandomAncientBook <players>` gives each target one Ancient Book of an enabled enchantment. A non-op is refused, and a command with no target fails with a message.
- [ ] 53. `/immersiveenchanting generateEmptyDatapack` writes a stub for every registered enchantment, plus `transmute`, `replicate` and `enchanting_fuels`, into a generated folder it names in chat. It replaces the folder on every run. A level-2 op is refused.

### Loot

- [ ] 54. A desert pyramid chest opened on the server fills with the table's own loot, the same stacks as a roll of that table with the same seed, and holds no vanilla enchanted book. The runner checks the first seed in a fixed search whose roll gives an Ancient Book, so injection is part of the check. By hand, see item 9 above.

### Ancient Libraries

These are checked by the dedicated-server scenarios. Natural generation is covered by the worldgen phase, not by a step here.

- [ ] 55. `/immersiveenchanting place` builds a desert, jungle or End library whole at the player's spot, at every rotation, and it stays pending until the chunks around it load.
- [ ] 56. A pending library is pasted in one go once its footprint and the ring of chunks around it are loaded, and the build generates no chunks.
- [ ] 57. The ground under and around a built library is filled as a beard.
- [ ] 58. A build leaves an existing chiseled bookshelf, and its books, alone.
- [ ] 59. Library shelves hold books and Ancient Books at the rolled rates, only Enabled enchantments, and the same seed gives the same contents.
- [ ] 60. `/immersiveenchanting list` shows each recorded library once and is op only, and `place` refuses a second library on the same spot.
- [ ] 61. Library records survive a server restart, pending and built.
- [ ] 62. Libraries generate on their own in new chunks of a real seeded world: in desert and jungle cells, never in plains or the Nether, End libraries only beyond 1024 blocks over end stone, and never over a village or other vanilla structure. The server tests check this in a third phase on its own world.

### Music discs

The game tests check the tab, the names, the tooltips, the sounds, the comparator and the shelf. Hearing the songs and how the discs look are by hand, see item 11 above.

- [ ] 63. Both discs are in the mod's creative tab, at its end, Arcane Memories first. Each is a "Music Disc" in aqua, and its tooltip reads "Alfie - Arcane Memories" or "Alfie - Biblioclasm". The game test checks the tab order, the name, the rarity, the tooltip, and that vanilla's Misc tab does not list them. By hand, only how they look is left, see item 11 above.
- [ ] 64. A disc in a jukebox starts its song. The game test checks the sound starts for each disc. By hand, hear each song and see the "Now playing: Alfie - …" line.
- [ ] 65. A comparator behind a jukebox playing either disc reads 15. Checked by the game test.
- [ ] 66. A disc stocked on a library shelf shows its slot as full, and a click on that slot takes it out into the hand. Checked by the game test.
- [ ] 67. A disc can't be put into a shelf: a click on an empty slot leaves the disc in the hand. Breaking a shelf that holds a disc drops it. Checked by the game test.

### Mod filters

The test runs load So Many Enchantments 1.0.9 as a second enchantment mod. The game tests drive Tab through the screen's Tab reader, since a test cannot press a real key. How the view looks and feels is by hand, see item 12 above.

- [ ] 68. So Many Enchantments loads beside the mod on the client and the dedicated server. Checked by the game and server tests; the playthrough server's start also stops if it does not load.
- [ ] 69. Holding Tab with a sword in the table shows the filter nodes: Minecraft and "Rin's So Many Enchantments?" as basic nodes, then All as an elite node with the Creative Bookshelf icon. Minecraft shows the grass block and So Many Enchantments the Ancient Book. A dispenser click plays low on the way in and high on the way out, and letting go brings the tree back. A book lists every mod. Ancient Books, an empty slot and the book tab ignore Tab. Checked by the game tests.
- [ ] 70. Clicking a mod's filter marks it obtained and narrows the tree to that mod's enchantments once Tab is let go, with disabled ones still hidden. All brings every enchantment back. The filter stays through a tool swap and is gone after closing the table. Checked by the game tests.
- [ ] 71. A filter's tooltip reads "Click to show <mod> enchantments", or "Showing <mod> enchantments" in light purple for the active one. It cannot be locked, and hovering a filter plays a dispenser click at a random pitch. Checked by the game tests.
- [ ] 72. A `mod_icons.json` in the config folder replaces the bundled icons, deleting it brings them back, and a dedicated server's file decides what joining players see. Checked by the game and server tests.

By hand, only the feel is left: do the hover sounds suit their enchantments, are the costs sensible to gather, do the disc songs and the "Now playing" line feel right, and does the Tab view feel right.
