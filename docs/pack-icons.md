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

## The keys and forms this version reads

A rule file may use only these keys. Each example is one line in the file.

| Key | Accepted form | Example |
| --- | --- | --- |
| `type` | optional, `item` | `type=item` |
| `items` | a space-separated list that includes the book | `items=enchanted_book` or `items=minecraft:enchanted_book` |
| `enchantments` | space-separated ids: full, short, or legacy numeric | `enchantments=minecraft:sharpness smite 16` |
| `enchantmentIDs` | the legacy name of `enchantments`; both may be used together | `enchantmentIDs=minecraft:sharpness` |
| `enchantmentLevels` | optional; space-separated levels, ranges `a-b` or open ranges `a-` | `enchantmentLevels=1 3-4 6-` |
| `weight` | optional integer, may be negative; default 0 | `weight=2` |
| `texture` | optional; see the forms below | `texture=textures/enchbooks/minecraft/sharpness3` |

An enchantment id is written in one of three ways:

- a full id, such as `minecraft:sharpness`;
- a short name, such as `sharpness`, which means `minecraft:sharpness`;
- a legacy numeric id, such as `16`, which is matched against the id the
  enchantment has in the running world.

A rule with several enchantments applies to each of them.

Without `enchantmentLevels`, the rule is for every level.

The `texture` value takes one of these forms. `.png` is added when it is
missing.

| Form | Meaning | Example |
| --- | --- | --- |
| `ns:path` | that namespace and path, as they are | `texture=mymod:icons/book` |
| `./path` | relative to the rule file's folder | `texture=./art/sharpness` |
| `~/path` | relative to the `optifine/` or `mcpatcher/` folder the file is under | `texture=~/art/sharpness` |
| a path with a slash | relative to `assets/minecraft/`, the RLEnchantedBooks form | `texture=textures/enchbooks/minecraft/sharpness` |
| a plain name | a file in the rule file's own folder | `texture=sharpness` |
| missing | the rule file's own name | a file `sharpness3.properties` uses `sharpness3.png` |

## What is rejected

A rule file is skipped when it has:

- a key other than the ones above, such as `nbt.*`, `damage`,
  `damageMask`, `stackSize`, `hand` or `matchItems`;
- a `type` other than `item`;
- an `items` list without the enchanted book;
- no enchantment, or an empty enchantment list;
- a level that is not a positive whole number, a range that starts after
  it ends, or an empty level list;
- a `weight` that is not a whole number;
- a file that cannot be read or parsed.

Commented lines, starting with `#`, are ignored. So the `nbt` lines that
RLEnchantedBooks writes as comments do no harm.

The reload log has one line with the count of rule files read and the
count skipped. It points to this page.

## Which picture a node shows

For an enchantment and level, the rules that name the enchantment and
match the level compete. The rules are ordered by three things, in turn:

1. the pack, the highest in the pack list first;
2. the `weight`, the highest first;
3. the rule file's path, in alphabetical order.

The first rule in that order wins.

When no rule matches the level, the nearest lower level that has a rule
is used. When no level is lower, the lowest level that has a rule is
used. A level above the pack's art therefore shows the top picture.

If the chosen picture is missing from the pack, the node keeps the mod's
own icon, and then the Ancient Book.

## Where the pictures show

Each level node shows the picture for its own level. An upgrade node shows
the picture of the enchantment it upgrades to, at the level it gives. The
book tab shows each unlocked enchantment's picture at its highest level.

A picture taller than it is wide, such as an animated texture, is drawn as
its top square, which is its first frame. Animation is not played.

## Not followed

Where OptiFine's documentation does not describe a behaviour, the mod does
not follow it. A pack that depends on such a behaviour may show a
different picture here than in OptiFine. The worst case is a different
icon.
