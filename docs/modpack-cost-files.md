# Cost files for other mods' enchantments

Every enchantment on the table needs a cost file that says what each level
costs. The mod ships cost files for the vanilla enchantments only. If your
pack adds enchantments from another mod, such as So Many Enchantments, you
write their cost files yourself. This page shows how.

## How you can tell files are missing

A mod with no cost files still loads, and the table still opens. Its
enchantments show as red error nodes, and each tooltip names the missing
file, for example:

```
enchantment_costs/somanyenchantments/advancedsharpness.json is missing or invalid!
```

When a player joins, chat also shows "There are invalid or missing
enchantment cost files", and the log lists every affected enchantment.

## 1. Generate empty files

Run this as an operator with permission level 4, in game or from the
server console:

```
/immersiveenchanting generateEmptyDatapack
```

Chat prints the path of the folder it wrote:
`<world>/generated/immersiveenchanting_GENERATED_DATAPACK/`. The folder
holds one file for every enchantment in the game, with one entry for each
of its levels:

```
immersiveenchanting_GENERATED_DATAPACK/
├── immersiveenchanting/   enchanting_fuels.json  replicate.json  transmute.json
├── minecraft/             sharpness.json  fortune.json  ...
└── somanyenchantments/    advancedsharpness.json  supremesharpness.json  ...
```

Every level in these files is free, because it costs one air and no
experience:

```json
{
  "enabled": true,
  "levels": {
    "1": [{ "item_cost": { "item": "minecraft:air", "count": 1 }, "xp_levels": 0 }],
    "2": [{ "item_cost": { "item": "minecraft:air", "count": 1 }, "xp_levels": 0 }]
  }
}
```

The mod never reads this folder. Running the command again deletes it and
writes it fresh, so don't edit the files there.

## 2. Copy the mod's folder into the config

Copy the folder named after the mod, and only that folder, to:

```
config/immersiveenchanting/enchantment_costs/
```

For So Many Enchantments that gives
`config/immersiveenchanting/enchantment_costs/somanyenchantments/`.

> **Don't copy the `minecraft` or `immersiveenchanting` folders.** A file in
> the config folder replaces the built-in file at the same path. Copying
> those empty files would make every vanilla enchantment free.

## 3. Set the costs

Edit each file. Here is an example for Advanced Sharpness
(`somanyenchantments/advancedsharpness.json`):

```json
{
  "enabled": true,
  "levels": {
    "1": [{ "item_cost": { "item": "minecraft:quartz", "count": 2 }, "xp_levels": 5 }],
    "2": [{ "item_cost": { "tag": "gemDiamond", "count": 1 }, "xp_levels": 10 }],
    "3": [
      { "item_cost": { "items": ["minecraft:emerald", "minecraft:diamond"], "count": 2 } },
      { "item_cost": { "item": "minecraft:dye:4", "count": 16 } }
    ]
  }
}
```

- `levels` maps each level number, from 1, to a list of options.
- When a level has more than one option, the table takes the first one the
  player can pay. Level 3 above costs either 2 emeralds or diamonds, or 16
  lapis.
- Each option has an `item_cost` with exactly one of these:
  - `item`: one item id. Add `:meta` for a variant: `minecraft:dye:4` is
    lapis lazuli.
  - `items`: a list of item ids. Any of them pays.
  - `tag`: an ore dictionary name, such as `gemDiamond` or `ingotIron`.
- `count` is how many items it costs. It defaults to 1.
- `xp_levels` is how many experience levels it costs. It defaults to 0.
- `"enabled": false` takes the enchantment off the table. It defaults to
  `true`.

Items from other mods work too, as long as that mod is installed. A file
that names an item the game doesn't have, or an ore dictionary name that isn't
in the ore dictionary, is invalid as a whole, and its enchantment shows as an error node.
The log names the file and the problem.

The built-in vanilla files in the mod jar, under
`assets/immersiveenchanting/enchantment_costs/minecraft/`, are useful
examples to copy from.

## 4. Restart

The game reads the cost files when it starts, so restart the game or the
server after you edit them. On a dedicated server, only the server's
config folder counts: the server sends its costs to each player when they
join, so players don't need copies.

## Check

Open the table with a tool the mod's enchantments apply to. The red nodes
should be gone, and the warning should no longer appear when you join.
`/immersiveenchanting disabledEnchantments` lists every enchantment that
is still turned off or has no cost file.

## Changing a vanilla cost

The same folder works for vanilla enchantments. Put a file at
`config/immersiveenchanting/enchantment_costs/minecraft/sharpness.json`
and it replaces the built-in Sharpness costs completely. Delete the file
and restart to go back to the default.

## Inspirations shelves

The server boolean `bookshelves.enableInspirationsBookshelves` in
`config/immersiveenchanting/server.cfg` defaults to `true`. Ancient Books
in an Inspirations shelf (`inspirations:bookshelf`) inside the Bookshelf
ring unlock their enchantments, just as in a Chiseled Bookshelf. Set it
to `false` to stop reading Inspirations shelves.

Inspirations' default keywords accept the Ancient Book. If your pack's
Inspirations keywords exclude `ancient_book`, add an Inspirations
override for `immersiveenchanting:ancient_book` so it can be placed in
the shelf.

## Tier upgrades with So Many Enchantments

With So Many Enchantments (SME) 1.0.8 or newer, an enchantment at its max
level continues into SME's next tier. Sharpness V is followed by Advanced
Sharpness I on the same branch. Buying that node replaces the old
enchantment with the new one, so Sharpness V is gone afterwards. The
node's tooltip names the enchantment it replaces.

The upgrade is priced by the resulting tier's own cost file, at the
resulting level. For Advanced Sharpness I, that is
`somanyenchantments/advancedsharpness.json`, level 1. You set up nothing
else, and no extra file is needed.

The resulting tier's Ancient Book must be in the Bookshelf ring, the same
as for any enchantment.

Some tiers are upgrade-only. A tier that SME upgrades into is not sold
directly. It is offered only as the upgrade node, or as its own branch once
the item already has it. Vanilla enchantments are always sold directly.
Lesser tiers stay ordinary enchantments, and nothing leads from them into
vanilla.

Removing the last level of an upgraded tier leaves the previous tier at its
max level, unless the previous tier would clash with an enchantment left on
the item; then nothing comes back. The hold-to-remove tooltip says which
happens. Removing Advanced Sharpness I leaves Sharpness V.

An upgrade node is hidden while its resulting tier would clash with
another enchantment on the item, apart from the one it replaces. Clashes
follow SME's "Incompatible Enchantment Groups". If a pack's groups put
Advanced Smite and Advanced Sharpness together, a sword with Smite V and
Advanced Sharpness V offers no Advanced Smite I. The node comes back once
the clashing enchantment is removed.

SME's live upgrade list decides which upgrades exist, not the config text.
If a pack's tier order lists Fire Aspect, then Advanced Fire Aspect, then
Supreme Fire Aspect, and the pack disables Advanced Fire Aspect, the table
offers Fire Aspect II, then Supreme Fire Aspect I. SME's tier order,
enabled enchantments and Tier Upgrade Mode carry straight into the table.
Upgrading is off when either "Enable Upgrading Mechanic" or "Allow
Enchantment Tier Upgrades" is false.

Some of SME's upgrading settings do not apply at this table. These are its
upgrade tokens, its XP formula, its bookshelf requirement, its fail and
curse chance, its anvil repair cost, and its "only allow on books" rule.
Price and unlock come from this folder alone.

If the resulting tier has no cost file, its upgrade node shows the usual
"no cost data" error and can't be bought. If its cost file disables it, the
node is hidden.

On a server, the server's SME setup decides what every player sees.
