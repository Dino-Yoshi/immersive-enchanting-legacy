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

**Stub**:
A placeholder cost file written by the generate command: every level costs 1 air and 0 XP (free), to be copied out and edited.
