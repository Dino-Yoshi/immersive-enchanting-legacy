# Immersive Enchanting Legacy

Immersive Enchanting Legacy brings Alfie's Immersive Enchanting to
Minecraft 1.12.2 on Forge. The enchanting table opens a new screen where
enchantments unlocked by Ancient Books on nearby chiseled bookshelves are
bought one level at a time with experience, lapis and materials.

It is a port of Immersive Enchanting 6.0.1 and follows its behaviour and
look as closely as 1.12.2 allows. Alfie, the original author, gave
permission for the port and for its two songs, "Arcane Memories" and
"Biblioclasm", which play from the music discs.

## Features

Ancient Books unlock enchantments on the table, and they also turn up in
loot. Two layers add them to chests in ten structure tables, such as the
desert pyramid, the simple dungeon and the woodland mansion. The flat
layer can add any enabled enchantment, and the themed layer draws from a
list that suits each structure.

The server option `enchantedBookLootMode` decides what happens to
vanilla enchanted books produced by loot tables or mob deaths. It
defaults to `REPLACE`: each stored enchantment becomes an Ancient Book,
with its level dropped. `REMOVE` deletes the book. `KEEP` leaves it
vanilla with its level. An anvil can apply a kept book without the
table's costs, so `KEEP` may suit a pack that turns off the Ancient Book
requirement. The mode also covers vanilla books that another mod adds to
a mob's drops or spawns at the mob's death location, subject to the
limits in `docs/fidelity.md`.

`worldGenBooksFollowMode` is on by default. It applies
`enchantedBookLootMode` to vanilla enchanted books placed in eligible
containers during chunk generation, including books placed by structure
generators. It applies only to newly populated chunks; old containers
are not scanned. The setting does not control ordinary loot or add
Ancient Book loot.

Containers that can be safely read are handled during generation. For an
ordinary Minecraft chest with an unrolled loot table, handling waits
until its first normal fill. Loot fills first, then unchanged pre-placed
books follow the current settings. Opening, hopper access or breaking
the unopened chest can trigger that fill. The mod remembers these chests
only in memory, so a reload forgets them. See `docs/fidelity.md` for
supported paths and limits.

Books in player storage, item frames, mob gear or dropped into the world
are not retrospectively converted. Librarians stop selling enchanted
books while `disableEnchantedBookTrades` is on, and it is on by default.

Ancient Libraries are generated buildings full of chiseled bookshelves,
holding books and some Ancient Books. Each of the three kinds has its own
look: a desert library in the desert biomes, a jungle library in the jungle
biomes, and an End library on the End stone of the outer islands, more than
1024 blocks from the world origin. A library is built once the chunks around
it have generated, so it appears when a player reaches that area.

An operator can place a library by hand with
`/immersiveenchanting place <desert|jungle|end> [0|90|180|270]`, which puts
it where the operator stands. `/immersiveenchanting list` shows the libraries
recorded in the current dimension, built or still waiting for their chunks.

## Controls

The "?" in the top-right corner of the enchanting table's tree lists the
table's controls when the mouse is over it:

- Drag: move the view
- Scroll: zoom
- Hold Tab: filter by mod
- Click a node: enchant item

## Resource packs

A node can show the picture an enabled resource pack gives that
enchantment's book, when the pack follows OptiFine's documented CIT format
for enchanted books. RLEnchantedBooks is the example the mod is tested
with. Packs written in another form are not supported.
`docs/pack-icons.md` lists what a pack must contain. Without such a pack
enabled, nodes keep their default icons.

## Modpacks

Enchantments from other mods need cost files before they can be bought.
`docs/modpack-cost-files.md` shows a pack maker how to write them.

With So Many Enchantments 1.0.8 or newer, the table continues an
enchantment's branch into SME's next tier with upgrade nodes. Without SME,
or with an older version, there are no upgrade nodes and the table is
unchanged. The cost file guide covers them under "Tier upgrades with So
Many Enchantments".

## Building

Run `./gradlew build`. The jar is written to `build/libs/`.

## License

Immersive Enchanting Legacy is licensed under the Creative Commons
Attribution-NonCommercial 4.0 International license, the same license as
the original. See `LICENSE`. Immersive Enchanting is the work of Alfie.
