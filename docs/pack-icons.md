# Pack icons on the enchanting table

An enchantment's node on the table can show a picture from a resource
pack. The mod reads the pack's CIT rules for enchanted books, the same
rules OptiFine reads, so the pack needs no change for this mod. Without
OptiFine installed the pack's pictures still show on the nodes, while the
books in the game keep their vanilla look.

## What a pack must follow

Only packs that follow OptiFine's documented CIT format for enchanted
books are supported. RLEnchantedBooks is the example the mod is tested
with. A pack in any other form shows nothing here, and the log says how
many of its rule files were skipped.

## Where the rules are read

Rule files are the `.properties` files under `assets/minecraft/mcpatcher/cit/`
or `assets/minecraft/optifine/cit/`, at any depth. Other files are ignored.
The mod reads them from zip and folder packs on every resource reload, so
enabling a pack, disabling it or pressing F3 and T updates the nodes.

## The keys this version reads

A rule file must have exactly these keys, and no others:

| Key | Form |
| --- | --- |
| `type` | `item` |
| `items` | `enchanted_book` |
| `enchantmentIDs` | one full id, such as `minecraft:sharpness` |
| `enchantmentLevels` | optional, one positive whole number; without it the rule is for every level |
| `texture` | a path with a slash, relative to `assets/minecraft`; `.png` is added when missing |

Lines starting with `#` are comments, so RLEnchantedBooks' commented
`nbt` lines are fine. An uncommented `nbt` key, any other key, any other
value, or a second enchantment id makes the file skipped.

## Which picture a node shows

For an enchantment and level, the rules that name the enchantment and
match the level compete. The pack higher in the pack list wins. Inside one
pack, the rule file whose path comes first alphabetically wins.

When no rule matches the level, the nearest lower level with a rule is
used. When no level is lower, the lowest level with a rule is used. A
level above the pack's art therefore shows the top picture.

If the chosen picture is missing from the pack, the node keeps the mod's
own icon, and then the Ancient Book.
