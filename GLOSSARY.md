# Immersive Enchanting Legacy

A 1.12.2 port of Immersive Enchanting: a custom enchanting table where enchantments are unlocked by books in nearby shelves and bought with materials, fuel and experience.

## Language

**Enchanting table**:
The table block and its GUI, a tree of enchantment nodes around the tool slot.
_Avoid_: altar

**Tool slot**:
The enchanting table's centre slot, which holds the item being enchanted, an Ancient Book, or a Creative Bookshelf (browse only). The table's other two slots hold the material and the fuel.
_Avoid_: input slot, item slot

**Chiseled Bookshelf**:
The six-slot shelf block whose books a table scans.
_Avoid_: bookcase

**Inspirations shelf**:
Inspirations' 14-slot bookshelf (`inspirations:bookshelf`). Ancient Books
in it unlock enchantments inside the Bookshelf ring while
`bookshelves.enableInspirationsBookshelves` is on.

**Ancient Book**:
A book holding one enchantment, which unlocks it for tables whose Bookshelf ring contains it.
_Avoid_: enchanted book, lore book

**Bookshelf ring**:
The area around a table, set by the search radius, where shelves count; the 3 by 3 column next to the table is excluded.
_Avoid_: range, radius area

**Creative Bookshelf**:
A debug block that, inside the Bookshelf ring, unlocks every Enabled enchantment. In the tool slot it shows them all in the tree, browse only. It has no recipe.
_Avoid_: cheat shelf

**Unlocked enchantment**:
An enchantment a table currently offers, because a book or Creative Bookshelf in its ring unlocks it, or because the Ancient Book requirement is off.

**Cost file**:
A JSON file in the config folder that sets one enchantment's enabled flag and its costs per level.
_Avoid_: datapack, recipe

**Enabled enchantment**:
An enchantment with a cost file that is turned on.

**Disabled enchantment**:
A registered enchantment that is switched off in its cost file, or that has no cost file.

**Tier upgrade**:
With So Many Enchantments 1.0.8 or newer, the move from an enchantment at its max level to the next SME tier, which replaces it.
_Avoid_: level upgrade, tier skip

**Upgrade node**:
The node a tier upgrade adds to its source enchantment's branch. It is drawn and priced as the resulting tier at the resulting level.

**Clash**:
Two enchantments that may not share an item, as `isCompatibleWith` says (So Many Enchantments' incompatible groups among them). The table never creates one: a clashing branch or upgrade node is hidden, and the server refuses a clashing purchase.
_Avoid_: conflict, incompatibility

**Upgrade-only tier**:
A tier that an SME upgrade leads into. The table sells it only as an upgrade node, or on its own branch once the item already has it. Vanilla enchantments are never upgrade-only.

**Upgrade list**:
SME's live upgrade recipes as the server reads them, sent to each player at login. The table decides upgrades from this list, never from SME's config text.

**Stub**:
A placeholder cost file written by the generate command: every level costs 1 air and 0 XP (free), to be copied out and edited.

**Vanilla enchanted book**:
The vanilla `enchanted_book` item. Under replace and remove, loot stops producing it; under keep, loot still does. Villager trades stop offering it while `disableEnchantedBookTrades` is on. A table never reads it.
_Avoid_: Ancient Book

**Generated book**:
A vanilla enchanted book created by loot or a mob death, or placed in an eligible container of a fresh chunk, whichever mod placed it. World-generation books follow `enchantedBookLootMode` when `worldGenBooksFollowMode` is enabled.
_Avoid_: new book, loot book

**Never changed**:
A book outside the defined generated-book paths keeps its item and enchantments, including books in player storage, item frames, mob gear and dropped items.
_Avoid_: converted, protected

**Mob drop**:
A drop from a mob's death: from its loot table, added by another mod, or spawned at its spot while its drop event runs. A player's death drops are not mob drops.

**Generation scope**:
The period when a chunk is populated, from its first populate event to the last world generator. Eligible containers found during it can be considered for the world-generation book rule. Structures built before populate are covered by the fresh chunk's load instead.

**Fresh chunk**:
A chunk that loads without having been read from disk since its last load, so it was generated. Its eligible containers are also considered when it loads, and during the generation window.
_Avoid_: new chunk

**Generation window**:
The 5 ticks after the latest fresh chunk load or populate event, restarted by each one. While it is open, the mod converts the eligible containers that any fresh chunk gains. Containers a fresh chunk held before a burst began are shielded from this sweep.

**Deferred eligibility**:
An in-memory record for an eligible generated chest with an unrolled loot table. It lasts only until its first fill or a reload.

**Loot wrapper**:
A loot table that stands in for a loaded vanilla one and post-filters its generated stacks, injecting Ancient Books and applying the loot mode to generated vanilla enchanted books. It covers chests, fishing and mob loot tables, and provides the first-fill path for eligible pre-placed books in supported containers.
_Avoid_: loot modifier, loot hook

**Loot injection**:
Adding Ancient Books to a chest's loot. Two independent layers can fire on one chest: the flat layer (any Enabled enchantment) and the themed layer (the structure's own list).
_Avoid_: book spawning

**Flat layer**:
The loot injection layer with a chance (0.1, or 0.5 for end city and stronghold library) to add 1 to 2 Ancient Books of any Enabled enchantment.

**Themed layer**:
The loot injection layer with a chance (0.25) to add Ancient Books from one structure's curated list. End city and stronghold library draw from any Enabled enchantment instead.

**Replace mode**:
The default `enchantedBookLootMode`. Each generated book becomes one Ancient Book per enchantment, dropping the level.

**Remove mode**:
The `enchantedBookLootMode` that deletes each generated book.

**Keep mode**:
The `enchantedBookLootMode` that leaves each generated book vanilla, with its levels. An anvil can then apply it, which skips the table's costs.

**Ancient Library**:
A generated building in the desert, the jungle or the End, packed with Chiseled Bookshelves that hold books and Ancient Books. Each variant is 19 by 26 by 21 blocks, rotates at random and has three spawners.
_Avoid_: structure (too general), temple

**Template**:
The converted block layout of one Ancient Library variant, in vanilla 1.12.2 template format. Converted once from upstream's file and committed.
_Avoid_: schematic, blueprint

**Theme palette**:
The blocks a library variant uses in place of upstream's blocks that 1.12.2 lacks, chosen to suit the biome (for example obsidian for sculk in the End), not the nearest look-alike.
_Avoid_: texture pack, skin

**Grid cell**:
One square of a library type's placement grid (50 chunks wide). A cell yields at most one library.
_Avoid_: region, sector

**Candidate**:
One of the up to 8 seeded spots tried in a grid cell, in a fixed order. The first valid one becomes the library's site.
_Avoid_: attempt, roll

**Library site**:
The chosen candidate of a library: a chunk position and a rotation, from which its centre is worked out. Valid means the centre biome is one the library's type allows, the surface at the centre is not water or lava, and no vanilla structure overlaps the footprint. An End site also needs end stone under the centre and to lie more than 1024 blocks from the origin.
_Avoid_: spawn point

**Footprint**:
The area a library covers on the ground, rotated with it.

**Library record**:
The saved entry for one library in a dimension: type, position, rotation and state. Each dimension keeps its own records, and one type has at most one record at each x and z. It is what makes a library stay where it was first chosen.
_Avoid_: structure data, map data

**Pending / Built**:
The two states of a library record. Pending means the site is chosen but the chunks under the footprint and the ring of chunks around it are not all loaded and terrain-populated yet. Built means the library has been pasted.

**Beard**:
The terrain filled under and around a library so it blends in: ground under the footprint (at most 16 deep) and a 4-block tapered skirt. An approximation of upstream's `beard_thin`.
_Avoid_: foundation, skirt (for the whole thing)

**Shelf fill**:
The roll that stocks every Chiseled Bookshelf in a library when it is built. Each slot picks one of four entries evenly, then rolls that entry's chance, giving 1% Ancient Book and 10% book per slot. The last two entries give Arcane Memories and Biblioclasm, each in 1 in 4,000 slots.

**Music disc**:
One of the mod's two jukebox discs, Arcane Memories and Biblioclasm, both by Alfie. A player finds one only in a library's shelf fill or the creative tab.

**Mod filter**:
The view the enchanting tab shows while Tab is held on a tool: one node per mod that has an enchantment the tool can take, then an elite All node. Each is a filter, and the one chosen is the active filter, which All clears.
_Avoid_: mod tab, category

**Mod icon**:
The item drawn on a mod filter node, read from the mod icon file, which maps a mod id to an item id. A mod with no entry shows the Ancient Book.

**CIT rule**:
One rule file in a resource pack's `cit` folder, telling OptiFine which picture an item gets. The mod reads the ones for enchanted books.

**Pack icon**:
A node icon taken from a CIT rule for enchanted books in an enabled resource pack. Without a matching rule the node shows its own icon, then the Ancient Book.
_Avoid_: RLEB icon, texture mapping

**Description extension**:
An addon's hook that adds lines to a node's tooltip each time it is drawn. Addons register one through the tooltip registration event, and it runs after the built-in lines.
_Avoid_: tooltip plugin, layout hook

**Node payload**:
The typed value a node carries. Its type tells the description extensions which nodes are theirs; what a click does is the node data's click handler.
_Avoid_: node data (for the value alone), node value
