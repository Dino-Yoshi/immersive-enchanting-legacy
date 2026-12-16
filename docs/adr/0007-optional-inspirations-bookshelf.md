# Ancient Books in Inspirations shelves are an optional compat inside this mod

Upstream has no Inspirations support. In a pack that ships Inspirations, such as RLCraft Dregora, players can build libraries from its 14-slot bookshelf, but the table scans only Chiseled Bookshelves, so Ancient Books placed there unlock nothing. The port adds a compat: an Ancient Book in an Inspirations shelf inside the Bookshelf ring unlocks its enchantment, the same as in a Chiseled Bookshelf. It is active only when Inspirations is loaded, and a server config boolean, on by default, turns it off.

The compat reads books only. Inspirations' own enchanting power, its keyword and override settings, and its rendering are left alone. It targets the 1.12.2 line of Inspirations.

The shelf is read through the vanilla inventory interface. Inspirations' shelf tile extends Mantle's inventory tile, which implements it. No Inspirations or Mantle class is referenced, so nothing is compiled against or bundled, and a missing mod can never fail class loading. The shelf block is found by its registry name. If the block is absent, or its tile is not an inventory, it is skipped. The public API is unchanged, so ADR 0003 holds.

Both shelf types feed one shared function that turns a list of stacks into the enchantment ids of the Ancient Books in it. Duplicates are kept, as now.

Rejected:
- Compiling against Inspirations, as ADR 0004 does for SME. The inventory interface already gives all the access needed, so a compile dependency would add class-loading risk for no gain.
- Overriding Inspirations' enchanting power. This mod's table does not use vanilla power, and pack makers tune that in Inspirations.
- Adding our click-to-slot interaction or library generation to Inspirations shelves. That changes behaviour players already have for no part of the stated problem.
- Registering the Ancient Book with Inspirations. Its path contains "book", which the default keywords accept, so nothing is needed.

Consequences:
- A full test run without Inspirations proves nothing changes for players without it, so that run must stay green.
- A pack whose Inspirations keywords exclude the Ancient Book needs an Inspirations override to place it. The config docs say so.
- A recorded fixture holds the shelf's 14-slot layout, and one check fails if the live shelf stops matching it. If a later Inspirations release changes the block id or the tile, the compat skips the shelf rather than failing.
