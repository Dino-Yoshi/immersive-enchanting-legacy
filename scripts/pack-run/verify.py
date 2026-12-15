"""Reads what one pack run left behind and says whether the pack kept its loot whole.

Usage: python3 verify.py <latest.log> <record.tsv> <game-exit-code> <crash-reports-dir> <pack-scripts-dir>

The run fails when the record is missing, empty, unfinished or has an error row, a mod under test
is missing from the record or did not load, the game exited nonzero, a crash report exists,
Immersive Enchanting logged a warning or error, or a table fails its own checks. A vanilla enchanted
book dropped by any table fails the run too.

Each table has its own checks. Added loot is read from the pack's script that edits that table, so
the run proves the pack's own edit reached the table. The dungeon also needs injected Ancient Books.
The fishing and zombie tables need the script's items and their original loot. Each champion tier
needs its kills to apply the requested tier and drop the books its loot source and mode give. A kill
gives the tier's enchanted books from the pack's champion table (one per tier, the script's tier 5
pool included). A config entry gives an empty enchanted book, or a plain book, which Champions
drops unchanged in every mode. REPLACE turns each enchanted book into Ancient Books, at most two per
book, which catches drops counted again from earlier kills. KEEP leaves them vanilla, and REMOVE
drops none.

The generated areas need their chunk targets all finished, and a Roguelike-looking and a
Doomlike-looking area each need a generated container with an enchanted book, vanilla or Ancient. In
REPLACE, no vanilla enchanted book may be left in a read container of those two areas. Recurrent
Complex areas are reported but not required.

The village area is the nearest village to each generated world's spawn, with its square generated.
A village without a VillageLargeLibrary is a setup failure, not a pass. REPLACE and REMOVE leave no
vanilla enchanted book in its chests, and REPLACE must keep some Ancient Books there. OFF keeps
vanilla books in its chests, so its check can fail.

Each mode also needs a real fishing catch that fired one ItemFishedEvent per catch and gave a drop
(REPLACE gives Ancient Books and no vanilla enchanted book, REMOVE neither, KEEP vanilla books and no
Ancient Book), a generated container from the pack's OTG world, and the books tables rolled.
REPLACE and REMOVE leave no vanilla enchanted book in a generated container. A stored book keeps its
NBT. A player's death drop and a mob pickup hold their enchanted book once, with its NBT, among any
other drops. The OTG world must open and scan within its cap; a timeout fails the run and reports the
measured time.

Infernal Mobs kills give books from the pack's drop lists, one per item of the tier. In the books
case REPLACE turns each into an Ancient Book, KEEP keeps it vanilla and REMOVE drops none. A list
without books gives none. The pack's own list gives no vanilla book in REPLACE or REMOVE and no
Ancient Book in KEEP or REMOVE. A carried, a dropped and a tossed book in each kill keep their NBT.
"""

import os
import re
import sys
from collections import Counter

DUNGEON = "minecraft:chests/simple_dungeon"
FISHING = "fishingmadebetter:fishing_combined"
ZOMBIE = "minecraft:entities/zombie"
SCRIPTS = {
    DUNGEON: "Dregora_LootTweaker_Copper.zs",
    FISHING: "LootTweaker_FMB.zs",
    ZOMBIE: "Shiv.zs",
}
MODS = ("immersiveenchanting", "loottweaker", "champions", "infernalmobs")
NOT_LOADED = "not loaded"
TIERS = range(1, 6)
ANCIENT = "immersiveenchanting:ancient_book"
VANILLA_BOOK = "minecraft:enchanted_book"
ORIGINAL_DUNGEON_MAIN = {"minecraft:bone", "minecraft:gunpowder", "minecraft:rotten_flesh", "minecraft:string"}
ORIGINAL_DUNGEON_EXTRA = {"minecraft:saddle", "minecraft:name_tag"}
ORIGINAL_ZOMBIE = {"minecraft:iron_ingot", "minecraft:carrot", "minecraft:potato"}
CHAMPION_MODES = ("REPLACE", "REMOVE", "KEEP")
CHAMPION_SOURCES = ("LOOT_TABLE", "CONFIG", "BOTH")
CHAMPION_CASES = (
    ("LOOT_TABLE", "table"),
    ("CONFIG", "plain"), ("CONFIG", "stored"), ("CONFIG", "empty"), ("CONFIG", "unknown"),
    ("BOTH", "plain"), ("BOTH", "stored"), ("BOTH", "empty"), ("BOTH", "unknown"),
)
ROTTEN_FLESH = "minecraft:rotten_flesh"
# The areas the run generates, by type. Only the first two must hold books.
GENERATED_AREAS = ("rogue", "doom", "rc")
REQUIRED_AREAS = ("rogue", "doom")
GENERATED_WORLDS = ("REPLACE", "REMOVE", "OFF")
VILLAGE_AREA = "village"
VILLAGE_SETUP = {
    "none": "no village near the spawn",
    "nolibrary": "the village has no VillageLargeLibrary",
}
PLAIN_BOOK = "minecraft:book"
INFERNAL_CASES = ("books", "nobooks", "pack")
INFERNAL_TIERS = (1, 2, 3)
INFERNAL_KILLS = 10
DROPPED_KINDS = ("carried", "dropped", "tossed")

LOG_LINE = re.compile(r"^\[[^\]]*\] \[[^\]]*/(WARN|ERROR|FATAL)\] \[immersiveenchanting\]: (.*)")
# The pack ships no cost file for these enchantments, so the mod logs each one at join. Anything
# else at ERROR or above still fails.
COST_FILE_MISSING = re.compile(
    r"enchantment_costs/([\w.-]+)/([\w.-]+)\.json is missing: no cost file for \1:\2"
)
GET_TABLE = re.compile(r'(?:val|var)\s+(\w+)\s*=\s*LootTweaker\.getTable\("([^"]+)"\)')
ADD_POOL = re.compile(r"(?:val|var)\s+(\w+)\s*=\s*(\w+)\.addPool\(")
LOOP = re.compile(r"^for (\w+) in \[(.*)\] as IItemStack\[\]")
ADD_ENTRY = re.compile(r"(\w+)\.addItemEntry\(\s*(<[^>]+>|\w+)")
BOOK_ITEM = re.compile(r'id:"([^"]+)"')
ITEM_REF = re.compile(r"<([\w.-]+:[\w./-]+)(?::[0-9*]+)?>")


def added_items_for(script_text, table):
    """Item ids (meta and tags dropped) that the script adds to pools of the table, not air."""
    tables = {}
    for line in script_text.splitlines():
        match = GET_TABLE.search(line.strip())
        if match:
            tables[match.group(1)] = match.group(2)
    pools = set()
    for line in script_text.splitlines():
        match = ADD_POOL.search(line.strip())
        if match and tables.get(match.group(2)) == table:
            pools.add(match.group(1))
    items = set()
    lists = {}
    for line in script_text.splitlines():
        code = line.strip()
        if not code or code.startswith("//"):
            continue
        loop = LOOP.match(code)
        if loop:
            lists[loop.group(1)] = ITEM_REF.findall(loop.group(2))
            continue
        entry = ADD_ENTRY.search(code)
        if not entry or entry.group(1) not in pools:
            continue
        target = entry.group(2)
        refs = ITEM_REF.findall(target) if target.startswith("<") else lists.get(target, [])
        items.update(ref for ref in refs if ref != "minecraft:air")
    return items


def log_problems(lines):
    problems = []
    for line in lines:
        match = LOG_LINE.match(line)
        if not match:
            continue
        level, message = match.group(1), match.group(2)
        if level == "ERROR" and COST_FILE_MISSING.fullmatch(message):
            continue
        problems.append("log %s: %s" % (level, message))
    return problems


def item_of(key):
    """The item id of a record key: the id without meta, and without the enchantments of a book."""
    base = key.split("=", 1)[0]
    return base.rsplit(":", 1)[0]


def loot_rows(rows, table):
    return [row for row in rows if row[0] == "loot" and row[1] == table]


def table_counts(rows, table):
    """Counts of each item id that the table gave out, over all its rolls."""
    counts = {}
    for row in loot_rows(rows, table):
        item = item_of(row[2])
        counts[item] = counts.get(item, 0) + int(row[3])
    return counts


def rolled(rows, table):
    return any(row[0] == "rolls" and row[1] == table for row in rows)


def mod_versions(rows):
    return {row[1]: row[2] for row in rows if row[0] == "mod" and len(row) > 2}


def mod_problems(versions):
    problems = []
    for mod in MODS:
        if mod not in versions:
            problems.append("mod %s is not in the record" % mod)
        elif versions[mod] == NOT_LOADED:
            problems.append("mod %s did not load" % mod)
    return problems


def record_problems(rows):
    problems = ["the check stopped: " + row[1] for row in rows if row[0] == "error"]
    if not problems and ["done"] not in rows:
        problems.append("the check did not finish")
    return problems


def vanilla_book_problems(rows):
    """A vanilla enchanted book that a table dropped is a conversion that did not happen."""
    keys = [row[2] for row in rows if row[0] == "loot"]
    books = [key for key in keys if item_of(key) == VANILLA_BOOK]
    return ["vanilla enchanted book dropped: " + key for key in books[:1]]


def dungeon_problems(rows, added):
    if not rolled(rows, DUNGEON):
        return ["the dungeon table was not rolled"]
    counts = table_counts(rows, DUNGEON)
    problems = []
    if not ORIGINAL_DUNGEON_MAIN & set(counts):
        problems.append("original loot LOST: no bone, gunpowder, rotten_flesh or string")
    if not ORIGINAL_DUNGEON_EXTRA & set(counts):
        problems.append("original loot LOST: no saddle or name tag")
    if added and not added & set(counts):
        problems.append("added loot MISSING: no item the script adds to the dungeon")
    if ANCIENT not in counts:
        problems.append("injected Ancient Books MISSING: none in the dungeon table")
    return problems


def fishing_problems(rows, added):
    if not rolled(rows, FISHING):
        return ["the fishing table was not rolled"]
    counts = table_counts(rows, FISHING)
    problems = []
    if added and not added & set(counts):
        problems.append("added loot MISSING: no item the fishing script adds")
    if ANCIENT not in counts:
        problems.append("converted Ancient Books MISSING: none in the fishing table")
    return problems


def zombie_problems(rows, added):
    if not rolled(rows, ZOMBIE):
        return ["the zombie table was not rolled"]
    counts = table_counts(rows, ZOMBIE)
    problems = []
    if not ORIGINAL_ZOMBIE & set(counts):
        problems.append("original loot LOST: no iron_ingot, carrot or potato")
    if added and not added & set(counts):
        problems.append("added loot MISSING: no item the zombie script adds")
    return problems


def champion_books(source, case, tier):
    """The (enchanted, empty) books one kill gives. The table gives the tier's enchanted books;
    a stored config entry gives an empty enchanted book. A plain config book is not enchanted."""
    table = 0 if source == "CONFIG" else tier
    return table, 1 if case == "stored" else 0


def plain_books(case):
    """Plain books one kill gives: the config's plain entry, which Champions drops unchanged."""
    return 1 if case == "plain" else 0


def counted(drops, keep):
    return sum(int(row[6]) for row in drops if keep(row[5]))


def nbt_item(nbt):
    """The item id of a stack's NBT text."""
    match = BOOK_ITEM.search(nbt)
    return match.group(1) if match else ""


def is_ancient(key):
    return item_of(key) == ANCIENT


def is_vanilla_enchanted(key):
    return item_of(key) == VANILLA_BOOK and "=" in key


def is_vanilla_empty(key):
    return item_of(key) == VANILLA_BOOK and "=" not in key


def is_plain(key):
    return item_of(key) == PLAIN_BOOK


def champion_problems(rows, tiers=TIERS):
    problems = []
    for mode in CHAMPION_MODES:
        for source, case in CHAMPION_CASES:
            problems += case_problems(rows, mode, source, case, tiers)
    return problems


def case_problems(rows, mode, source, case, tiers):
    label = " ".join((mode, source, case))
    case_rows = [row for row in rows
                 if row[0] in ("champion", "drop") and row[1:4] == [mode, source, case]]
    problems = []
    for tier in tiers:
        kills = [row for row in case_rows if row[0] == "champion" and row[4] == str(tier)]
        if not kills:
            problems.append("champion tier %d was not killed in %s" % (tier, label))
            continue
        spawned = [row[5] for row in kills if row[5] != str(tier)]
        if spawned:
            problems.append("champion tier %d in %s spawned as tier %s"
                            % (tier, label, spawned[0]))
        problems += tier_problems(case_rows, mode, source, case, tier, len(kills), label)
    rotten = counted(
        [row for row in case_rows if row[0] == "drop"], lambda key: item_of(key) == ROTTEN_FLESH)
    if not rotten:
        problems.append("champion kills in %s dropped no rotten flesh" % label)
    return problems


def tier_problems(case_rows, mode, source, case, tier, kills, label):
    enchanted, empty = champion_books(source, case, tier)
    drops = [row for row in case_rows if row[0] == "drop" and row[4] == str(tier)]
    ancient = counted(drops, is_ancient)
    expected_ancient = enchanted * kills if mode == "REPLACE" else 0
    problems = []
    if ancient < expected_ancient:
        problems.append(
            "champion tier %d in %s dropped %d Ancient Books over %d kills, expected %d"
            % (tier, label, ancient, kills, expected_ancient)
        )
    elif ancient > 2 * expected_ancient:
        problems.append(
            "champion tier %d in %s dropped %d Ancient Books over %d kills, expected at most %d"
            % (tier, label, ancient, kills, 2 * expected_ancient)
        )
    kept = mode == "KEEP"
    expected_enchanted = enchanted * kills if kept else 0
    if counted(drops, is_vanilla_enchanted) != expected_enchanted:
        problems.append(
            "champion tier %d in %s dropped %d vanilla enchanted books, expected %d"
            % (tier, label, counted(drops, is_vanilla_enchanted), expected_enchanted)
        )
    expected_empty = empty * kills if kept else 0
    if counted(drops, is_vanilla_empty) != expected_empty:
        problems.append(
            "champion tier %d in %s dropped %d empty vanilla books, expected %d"
            % (tier, label, counted(drops, is_vanilla_empty), expected_empty)
        )
    expected_plain = plain_books(case) * kills
    if counted(drops, is_plain) != expected_plain:
        problems.append(
            "champion tier %d in %s dropped %d plain books, expected %d"
            % (tier, label, counted(drops, is_plain), expected_plain)
        )
    return problems


def infernal_tier(size):
    """The tier Infernal Mobs gives a mob with this many modifiers, or 0 for none."""
    if 1 <= size <= 5:
        return 1
    if 6 <= size <= 10:
        return 2
    return 3 if size >= 11 else 0


def infernal_is_book(key):
    return item_of(key) in (VANILLA_BOOK, ANCIENT, PLAIN_BOOK)


def infernal_problems(rows):
    problems = []
    for mode in CHAMPION_MODES:
        for case in INFERNAL_CASES:
            problems += infernal_case_problems(rows, mode, case)
        problems += dropped_problems(rows, mode)
    return problems


def infernal_case_problems(rows, mode, case):
    problems = []
    for tier in INFERNAL_TIERS:
        label = "infernal %s %s tier %d: " % (mode, case, tier)
        kills = [row for row in rows
                 if row[0] == "infernal" and row[1:4] == [mode, case, str(tier)]]
        if len(kills) != INFERNAL_KILLS:
            problems.append(label + "%d kills, expected %d" % (len(kills), INFERNAL_KILLS))
            continue
        wrong = [int(row[4]) for row in kills if infernal_tier(int(row[4])) != tier]
        if wrong:
            problems.append(label + "applied %d modifiers, which is tier %d, not %d"
                            % (wrong[0], infernal_tier(wrong[0]), tier))
            continue
        champions = sum(1 for row in kills if int(row[5]))
        if champions:
            problems.append(label + "%d of the mobs were champions, expected none" % champions)
            continue
        drops = [row for row in rows
                 if row[0] == "infernaldrop" and row[1:4] == [mode, case, str(tier)]]
        if case == "books":
            problems += infernal_books_problems(drops, mode, label, tier * INFERNAL_KILLS)
        elif case == "nobooks":
            problems += infernal_nobooks_problems(drops, label)
        else:
            problems += infernal_pack_problems(drops, mode, label)
    return problems


def infernal_count(drops, keep):
    return sum(int(row[5]) for row in drops if keep(row[4]))


def infernal_books_problems(drops, mode, label, spawned):
    """Every book a kill spawns is an enchanted book, one per tier's item: REPLACE turns each into
    an Ancient Book, KEEP keeps it vanilla, REMOVE gives none."""
    ancient = infernal_count(drops, is_ancient)
    vanilla = infernal_count(drops, is_vanilla_enchanted)
    problems = []
    if mode == "REPLACE" and ancient != spawned:
        problems.append(label + "%d Ancient Books, expected %d" % (ancient, spawned))
    if mode in ("REPLACE", "REMOVE") and vanilla:
        problems.append(label + "%d vanilla enchanted books, expected none" % vanilla)
    if mode == "REMOVE" and ancient:
        problems.append(label + "%d Ancient Books, expected none" % ancient)
    if mode == "KEEP" and vanilla != spawned:
        problems.append(label + "%d vanilla enchanted books, expected %d" % (vanilla, spawned))
    if mode == "KEEP" and ancient:
        problems.append(label + "%d Ancient Books, expected none" % ancient)
    return problems


def infernal_nobooks_problems(drops, label):
    if not sum(int(row[5]) for row in drops):
        return [label + "dropped nothing"]
    books = sorted({row[4] for row in drops if infernal_is_book(row[4])})
    return [label + "dropped a book (%s)" % books[0]] if books else []


def infernal_pack_problems(drops, mode, label):
    """The pack's own list: no vanilla book in REPLACE or REMOVE, no Ancient Book in KEEP or REMOVE."""
    problems = []
    vanilla = infernal_count(drops, is_vanilla_enchanted)
    ancient = infernal_count(drops, is_ancient)
    if mode in ("REPLACE", "REMOVE") and vanilla:
        problems.append(label + "%d vanilla enchanted books, expected none" % vanilla)
    if mode in ("KEEP", "REMOVE") and ancient:
        problems.append(label + "%d Ancient Books, expected none" % ancient)
    return problems


def dropped_problems(rows, mode):
    """The carried, dropped and tossed books of a kill keep their NBT."""
    problems = []
    for kind in DROPPED_KINDS:
        found = [row for row in rows if row[0] == kind and row[1] == mode]
        if not found:
            problems.append("%s book row missing in %s" % (kind, mode))
        for row in found:
            before, after = row[3], row[4]
            if not before or before != after:
                problems.append("%s book changed in %s: %s became %s"
                                % (kind, mode, before or "nothing", after or "nothing"))
    return problems


def infernal_summary(rows):
    lines = []
    for case in INFERNAL_CASES:
        for mode in CHAMPION_MODES:
            kills = sum(1 for row in rows
                        if row[0] == "infernal" and row[1:3] == [mode, case])
            drops = [row for row in rows
                     if row[0] == "infernaldrop" and row[1:3] == [mode, case]]
            lines.append(
                "infernal %s %s: %d kills, %d Ancient Books, %d vanilla books"
                % (case, mode, kills, infernal_count(drops, is_ancient),
                   infernal_count(drops, is_vanilla_enchanted))
            )
    return lines


def champion_summary(rows):
    lines = []
    for source in CHAMPION_SOURCES:
        for mode in CHAMPION_MODES:
            kills = sum(1 for row in rows
                        if row[0] == "champion" and row[1:3] == [mode, source])
            drops = [row for row in rows
                     if row[0] == "drop" and row[1:3] == [mode, source]]
            lines.append(
                "champions %s %s: %d kills, %d Ancient Books, %d vanilla books"
                % (source, mode, kills, counted(drops, is_ancient),
                   counted(drops, is_vanilla_enchanted) + counted(drops, is_vanilla_empty))
            )
    return lines


def mode_rows(rows, kind, mode):
    return [row for row in rows if row[0] == kind and row[1] == mode]


def catch_problems(rows):
    problems = []
    for mode in CHAMPION_MODES:
        catches = mode_rows(rows, "catch", mode)
        if not catches:
            problems.append("fishing catch missing in %s" % mode)
            continue
        count, events = int(catches[0][2]), int(catches[0][3])
        if count < 1:
            problems.append("no real fishing catch in %s" % mode)
        elif events == 0:
            problems.append("FMB posted no ItemFishedEvent in %s" % mode)
        elif events != count:
            problems.append(
                "fishing catch in %s fired %d ItemFishedEvent for %d catches, expected one each"
                % (mode, events, count))
        drops = mode_rows(rows, "catchdrop", mode)
        if not any(int(row[3]) for row in drops):
            problems.append("fishing catch in %s gave no drop" % mode)
        else:
            problems += catch_book_problems(drops, mode)
    return problems


def catch_book_problems(drops, mode):
    """The books that the mode's catches gave: REPLACE turns them into Ancient Books, KEEP keeps
    vanilla ones, REMOVE gives none."""
    ancient = sum(int(row[3]) for row in drops if is_ancient(row[2]))
    vanilla = sum(int(row[3]) for row in drops if is_vanilla_enchanted(row[2]))
    if mode == "REPLACE" and (ancient < 1 or vanilla):
        expected = "Ancient Books only"
    elif mode == "REMOVE" and (ancient or vanilla):
        expected = "none"
    elif mode == "KEEP" and (vanilla < 1 or ancient):
        expected = "vanilla books only"
    else:
        return []
    return ["fishing catch in %s gave %d Ancient Books and %d vanilla enchanted books, "
            "expected %s" % (mode, ancient, vanilla, expected)]


def container_problems(rows):
    problems = []
    for mode in CHAMPION_MODES:
        opened = mode_rows(rows, "containers", mode)
        if not opened or int(opened[0][2]) < 1:
            problems.append("no generated container opened in %s" % mode)
        if mode == "KEEP":
            continue
        for row in mode_rows(rows, "container", mode):
            if is_vanilla_enchanted(row[3]):
                problems.append("vanilla enchanted book in a generated container in %s: %s"
                                % (mode, row[3]))
    return problems


def table_book_problems(rows):
    """Enchanted books that the books tables roll under each mode. Injected Ancient Books come in
    every mode, and the rolls repeat their seeds, so REMOVE and KEEP give the same number of them
    and REPLACE adds the converted books."""
    problems = []
    for mode in CHAMPION_MODES:
        if not mode_rows(rows, "tablerolls", mode):
            problems.append("no books table rolled in %s" % mode)
            continue
        vanilla = sum(int(row[4]) for row in mode_rows(rows, "tableloot", mode)
                      if item_of(row[3]) == VANILLA_BOOK)
        if mode == "KEEP" and vanilla < 1:
            problems.append("books tables in KEEP gave no vanilla books")
        if mode != "KEEP" and vanilla:
            problems.append("books tables in %s gave %d vanilla books, expected none"
                            % (mode, vanilla))
    removed = ancient_by_table(rows, "REMOVE")
    kept = ancient_by_table(rows, "KEEP")
    for table in sorted(set(removed) | set(kept)):
        if removed[table] != kept[table]:
            problems.append("books table %s gave %d Ancient Books in REMOVE and %d in KEEP, "
                            "expected the same" % (table, removed[table], kept[table]))
    replaced = sum(ancient_by_table(rows, "REPLACE").values())
    if replaced <= sum(removed.values()):
        problems.append("books tables in REPLACE gave %d Ancient Books, expected more than the "
                        "%d in REMOVE" % (replaced, sum(removed.values())))
    return problems


def ancient_by_table(rows, mode):
    counts = Counter()
    for row in mode_rows(rows, "tableloot", mode):
        if is_ancient(row[3]):
            counts[row[2]] += int(row[4])
    return counts


def drop_book_problems(label, mode, before, drops):
    """A death or a pickup keeps its book: its drops hold exactly one enchanted book, with the NBT
    the book had. Other drops are not checked."""
    books = [drop for drop in drops.split("+") if drop and nbt_item(drop) == VANILLA_BOOK]
    if len(books) != 1:
        return ["%s gave %d enchanted books in %s, expected one" % (label, len(books), mode)]
    if books[0] != before:
        return ["%s changed in %s: %s became %s" % (label, mode, before, books[0])]
    return []


def unchanged_problems(rows):
    """A book in a container, a player's death drop and a mob pickup keep their NBT."""
    problems = []
    for mode in CHAMPION_MODES:
        found = mode_rows(rows, "stored", mode)
        if not found:
            problems.append("stored book in a container row missing in %s" % mode)
            continue
        before, after = found[0][2], found[0][3]
        if not before or before != after:
            problems.append("stored book in a container changed in %s: %s became %s"
                            % (mode, before or "nothing", after or "nothing"))
    for kind, label in (("death", "player death drop"), ("pickup", "mob pickup")):
        for mode in CHAMPION_MODES:
            found = mode_rows(rows, kind, mode)
            if not found:
                problems.append("%s row missing in %s" % (label, mode))
                continue
            drops = found[0][3] if len(found[0]) > 3 else ""
            problems += drop_book_problems(label, mode, found[0][2], drops)
    return problems


def otg_problems(rows):
    timeouts = [row for row in rows if row[0] == "otgtimeout"]
    if timeouts:
        return ["OTG world took %s s, over its %s s cap: its structures were not checked"
                % (timeouts[0][1], timeouts[0][2])]
    if not any(row[0] == "otgsecs" for row in rows):
        return ["the OTG world was not opened and scanned"]
    return []


def world_summary(rows):
    lines = []
    for mode in CHAMPION_MODES:
        catches = mode_rows(rows, "catch", mode)
        if catches:
            lines.append("fishing catch %s: %s catches, %s ItemFishedEvent"
                         % (mode, catches[0][2], catches[0][3]))
    for mode in CHAMPION_MODES:
        opened = mode_rows(rows, "containers", mode)
        if opened:
            lines.append("containers %s: %s opened" % (mode, opened[0][2]))
    for row in rows:
        if row[0] == "otgsecs":
            lines.append("OTG world opened and scanned in %s s" % row[1])
    return lines


def generated_problems(rows):
    problems = []
    worlds = ("REPLACE", "REMOVE", "OFF")
    for world in sorted(worlds):
        scan = [row for row in rows if row[0] == "generated" and row[1] == world]
        if not scan:
            problems.append("generated area rows missing for %s world" % world)
            continue
        chunk_rows = [row for row in rows if row[0] == "areachunks" and row[1] == world]
        if not chunk_rows:
            problems.append("generated chunk row missing for %s world" % world)
        elif chunk_rows[0][2] != chunk_rows[0][3]:
            problems.append("%s of %s chunk targets finished in %s world, expected all"
                            % (chunk_rows[0][2], chunk_rows[0][3], world))
        time_rows = [row for row in rows if row[0] == "areasecs" and row[1] == world]
        if not time_rows:
            problems.append("generated area time row missing for %s world" % world)
        elif int(time_rows[0][2]) > int(time_rows[0][3]):
            problems.append("generated %s world took %s s, over its %s s cap"
                            % (world, time_rows[0][2], time_rows[0][3]))
        for area in REQUIRED_AREAS:
            area_rows = [row for row in scan if row[2] == area]
            readable = [row for row in area_rows if row[4] == "filled"]
            if not readable:
                problems.append("no readable generated container rows in %s areas of %s world"
                                % (area, world))
            vanilla = sum(int(row[5]) for row in readable)
            books = vanilla + sum(int(row[6]) for row in readable)
            if world == "OFF":
                if vanilla < 1:
                    problems.append("no vanilla enchanted book witness in %s areas of OFF world"
                                    % area)
            elif vanilla:
                problems.append("%d vanilla enchanted books left in %s areas of %s world"
                                % (vanilla, area, world))
            if world == "REPLACE" and books == 0:
                problems.append("no generated container holds an enchanted book in the %s areas"
                                % area)
        unrolled = [row for row in scan if row[4] == "unrolled"]
        if not unrolled:
            problems.append("no unrolled generated table chest in %s world" % world)
        if world == "OFF":
            witness = [row for row in unrolled if row[2] in REQUIRED_AREAS
                       and row[5] != "-" and int(row[5]) > 0]
            if not witness:
                problems.append("no pre-placed-book unrolled chest witness in OFF world")
            if any(row[0] == "opened" and row[1] == "OFF" for row in rows):
                problems.append("an unrolled table chest was opened in OFF world")
        else:
            for row in unrolled:
                if row[5] != "-" and int(row[5]) > 0:
                    opened = [entry for entry in rows if entry[0] == "opened"
                              and entry[1] == world and entry[2] == row[11]]
                    if not opened:
                        problems.append("pre-placed-book table chest was not opened in %s world"
                                        % world)
        if world in ("REPLACE", "REMOVE"):
            for row in unrolled:
                if row[5] != "-" and int(row[5]) > 0:
                    opened = [entry for entry in rows if entry[0] == "opened"
                              and entry[1] == world and entry[2] == row[11]]
                    if opened:
                        post_vanilla = int(opened[0][3])
                        # A chest left full may not have had room to convert a book.
                        if post_vanilla and (world == "REMOVE" or post_vanilla > 1
                                             or opened[0][6] != "true"):
                            problems.append("%d vanilla books remain after opening a table chest "
                                            "in %s world (full=%s)"
                                            % (post_vanilla, world, opened[0][6]))
    return problems


def generated_summary(rows):
    lines = []
    for row in rows:
        if row[0] == "areachunks":
            lines.append("generated %s chunk targets finished: %s of %s"
                         % (row[1], row[2], row[3]))
    for area in GENERATED_AREAS:
        for mode in ("REPLACE", "REMOVE", "OFF"):
            containers = [row for row in rows if row[0] == "generated"
                          and row[1] == mode and row[2] == area]
            read = [row for row in containers if row[4] == "filled"]
            lines.append("generated %s %s areas: %d containers, %d read, %d vanilla "
                         "enchanted books, %d Ancient Books"
                         % (mode.lower(), area, len(containers), len(read),
                            sum(int(row[5]) for row in read),
                            sum(int(row[6]) for row in read)))
    unreadable = {row[1] for row in rows if row[0] == "noitems" and len(row) > 1}
    unreadable.update(
        row[3] for row in rows
        if row[0] == "generated"
        and (row[4] == "unchecked" or (row[4] == "unrolled" and row[5] == "-")))
    if unreadable:
        lines.append("unreadable container classes: " + ", ".join(sorted(unreadable)))
    return lines


def village_status(rows, world):
    found = [row[2] for row in rows if row[0] == "village" and row[1] == world]
    return found[0] if found else None


def village_chests(rows, world):
    return [row for row in rows
            if row[0] == "generated" and row[1] == world and row[2] == VILLAGE_AREA]


def village_problems(rows):
    """The village area of each world. Its nearest village must hold a VillageLargeLibrary, or the
    setup failed. REPLACE and REMOVE leave no vanilla enchanted book in its chests, and REPLACE
    keeps Ancient Books there. OFF keeps vanilla books, so its check can fail."""
    problems = []
    for world in GENERATED_WORLDS:
        status = village_status(rows, world)
        if status is None:
            problems.append("village row missing for %s world" % world)
            continue
        if status != "library":
            problems.append("setup failure in %s world: %s"
                            % (world, VILLAGE_SETUP.get(status, "unknown village status")))
            continue
        if not any(row[0] == "villagesecs" and row[1] == world for row in rows):
            problems.append("village time row missing for %s world" % world)
        chests = village_chests(rows, world)
        if not chests:
            problems.append("no generated chest in the village in %s world" % world)
            continue
        if world == "OFF":
            if sum(int(row[5]) for row in chests if row[5] != "-") < 1:
                problems.append("no vanilla enchanted book in the village chests of OFF world")
            continue
        filled = [row for row in chests if row[4] == "filled"]
        vanilla = sum(int(row[5]) for row in filled)
        if vanilla:
            problems.append("%d vanilla enchanted books left in village chests of %s world"
                            % (vanilla, world))
        if world == "REPLACE" and sum(int(row[6]) for row in filled) < 1:
            problems.append("no Ancient Book in the village chests of REPLACE world")
    return problems


def village_summary(rows):
    lines = []
    for world in GENERATED_WORLDS:
        chests = village_chests(rows, world)
        read = [row for row in chests if row[5] != "-"]
        seconds = [row[2] for row in rows if row[0] == "villagesecs" and row[1] == world]
        lines.append("village %s: %s, %d chests, %d vanilla enchanted books, %d Ancient Books, %s s"
                     % (world.lower(), village_status(rows, world) or "missing", len(chests),
                        sum(int(row[5]) for row in read), sum(int(row[6]) for row in read),
                        seconds[0] if seconds else "missing"))
    return lines


def record_checks(rows, scripts):
    added = {table: added_items_for(scripts[table], table) if scripts.get(table) else set()
             for table in (DUNGEON, FISHING, ZOMBIE)}
    return (
        record_problems(rows)
        + mod_problems(mod_versions(rows))
        + dungeon_problems(rows, added[DUNGEON])
        + fishing_problems(rows, added[FISHING])
        + zombie_problems(rows, added[ZOMBIE])
        + champion_problems(rows)
        + infernal_problems(rows)
        + catch_problems(rows)
        + container_problems(rows)
        + table_book_problems(rows)
        + unchanged_problems(rows)
        + otg_problems(rows)
        + generated_problems(rows)
        + village_problems(rows)
        + vanilla_book_problems(rows)
    )


def script_problems(scripts):
    problems = []
    for table, name in SCRIPTS.items():
        if scripts.get(table) is None:
            problems.append("no %s in the pack's scripts folder" % name)
        elif not added_items_for(scripts[table], table):
            problems.append("%s adds no items to %s" % (name, table))
    return problems


def check(log_text, record_text, game_exit, crash_names, scripts):
    """Every reason the run failed; an empty list means it passed."""
    problems = []
    if log_text is None:
        problems.append("no log: the game wrote no latest.log")
    else:
        problems += log_problems(log_text.splitlines())
    problems += script_problems(scripts)
    if record_text is None:
        problems.append("no record: the game did not reach the test world; see run/pack/game.log")
    else:
        rows = [line.split("\t") for line in record_text.splitlines() if line]
        problems += record_checks(rows, scripts)
    if game_exit != 0:
        problems.append("the game exited with %d" % game_exit)
    for name in crash_names:
        problems.append("crash report: " + name)
    return problems


def summary(record_text, scripts):
    rows = [line.split("\t") for line in record_text.splitlines() if line]
    versions = mod_versions(rows)
    lines = []
    for table, label in ((DUNGEON, "dungeon"), (FISHING, "fishing"), (ZOMBIE, "zombie")):
        counts = table_counts(rows, table)
        added = added_items_for(scripts[table], table) if scripts.get(table) else set()
        found = sorted(added & set(counts))
        lines.append("%s added loot: %s" % (label, ", ".join(found) if found else "MISSING"))
    lines += champion_summary(rows)
    lines += infernal_summary(rows)
    lines += world_summary(rows)
    lines += generated_summary(rows)
    lines += village_summary(rows)
    lines.append(
        "mods: " + ", ".join("%s %s" % (mod, versions.get(mod, "missing")) for mod in MODS)
    )
    return lines


def read(path):
    if not os.path.exists(path):
        return None
    with open(path, encoding="utf-8", errors="replace") as f:
        return f.read()


SPEED_TARGETS = 288
SPEED_OVERHEAD_LIMIT = 0.10
SPEED_OFF_LOAD_LIMIT = 0.01
SPEED_MODES = ("REPLACE", "OFF")
SPEED_NUMBERS = ("total_ns", "scope_ns", "load_ns", "populate_calls", "disk_calls",
                 "closer_calls", "load_calls", "tick_calls", "targets_done")
SPEED_CALLS = (("populate_calls", "populate"), ("closer_calls", "closer"),
               ("load_calls", "load"))


def speed_rows(record_text):
    return [line.split("\t", 1) if "\t" in line else [line, ""]
            for line in record_text.splitlines() if line]


def speed_record_problems(record_text, game_exit, targets_expected=SPEED_TARGETS):
    if game_exit != 0:
        return ["game exited with %d" % game_exit]
    if record_text is None:
        return ["speed record is missing"]
    rows = speed_rows(record_text)
    values = {row[0]: row[1] for row in rows}
    problems = ["the speed run did not finish"] if not any(row[0] == "done" for row in rows) else []
    problems.extend("the speed run stopped: " + row[1] for row in rows if row[0] == "error")
    missing = [key for key in SPEED_NUMBERS + ("mode",) if key not in values]
    if missing:
        return problems + ["missing " + key for key in missing]
    if values["mode"] not in SPEED_MODES:
        problems.append("speed run mode was not REPLACE or OFF")
    try:
        numbers = {key: int(values[key]) for key in SPEED_NUMBERS}
    except ValueError:
        return problems + ["timing values must be integers"]
    total = numbers["total_ns"]
    scope = numbers["scope_ns"]
    load = numbers["load_ns"]
    ours = scope + load
    if total <= 0 or min(scope, load) < 0 or ours >= total:
        problems.append("invalid total or measured nanoseconds")
    for key, name in SPEED_CALLS:
        if numbers[key] == 0:
            problems.append("%s wrapper had zero calls" % name)
    if numbers["targets_done"] != targets_expected:
        problems.append("completed %d of %d targets" % (numbers["targets_done"], targets_expected))
    if total > ours >= 0:
        generation = total - ours
        if values["mode"] == "OFF":
            if load > SPEED_OFF_LOAD_LIMIT * generation:
                problems.append("load step took %.2f%% with the option off, limit %d%%"
                                % (100 * load / generation, 100 * SPEED_OFF_LOAD_LIMIT))
        elif ours > SPEED_OVERHEAD_LIMIT * generation:
            problems.append("overhead %.2f%% exceeds %d%%"
                            % (100 * ours / generation, 100 * SPEED_OVERHEAD_LIMIT))
    return problems


def speed_summary(record_text):
    if record_text is None:
        return []
    values = {row[0]: row[1] for row in speed_rows(record_text)}
    if not all(values.get(key, "").isdigit() for key in SPEED_NUMBERS):
        return []
    numbers = {key: int(values[key]) for key in SPEED_NUMBERS}
    total = numbers["total_ns"]
    scope = numbers["scope_ns"]
    load = numbers["load_ns"]
    lines = [
        "mode: " + values.get("mode", "missing"),
        "total generation (wall, with our work): %.1f ms" % (total / 1e6),
        "scope work: %.1f ms" % (scope / 1e6),
        "load work: %.1f ms" % (load / 1e6),
        "targets generated: %d of %d" % (numbers["targets_done"], SPEED_TARGETS),
    ]
    if total > scope + load:
        generation = total - scope - load
        lines.append("overhead (scope plus load over generation without them): %.2f%%, limit %d%%"
                     % (100 * (scope + load) / generation, 100 * SPEED_OVERHEAD_LIMIT))
        share = "load share of that generation: %.3f%%" % (100 * load / generation)
        if values["mode"] == "OFF":
            share += ", limit %d%%" % (100 * SPEED_OFF_LOAD_LIMIT)
        lines.append(share)
    return lines


def speed_main(argv):
    text = read(argv[2])
    issues = speed_record_problems(text, int(argv[3]))
    for line in speed_summary(text):
        print(line)
    for issue in issues:
        print(issue)
    print("PASS" if not issues else "FAIL: %d problems" % len(issues))
    return 1 if issues else 0


def main(argv):
    if len(argv) >= 2 and argv[1] == "--speed":
        return speed_main(argv)
    log_path, record_path, game_exit, crash_dir, scripts_dir = argv[1:6]
    record_text = read(record_path)
    scripts = {table: read(os.path.join(scripts_dir, name)) for table, name in SCRIPTS.items()}
    problems = check(
        read(log_path),
        record_text,
        int(game_exit),
        sorted(os.listdir(crash_dir)) if os.path.isdir(crash_dir) else [],
        scripts,
    )
    if record_text is not None:
        print("\n".join(summary(record_text, scripts)))
    for problem in problems:
        print(problem)
    print("PASS" if not problems else "FAIL: %d problems" % len(problems))
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
