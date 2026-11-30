"""Reads what one pack run left behind and says whether the pack kept its loot whole.

Usage: python3 verify.py <latest.log> <record.tsv> <game-exit-code> <crash-reports-dir> <pack-scripts-dir>

The run fails when the record is missing, empty, unfinished or has an error row, a mod under test
is missing from the record or did not load, the game exited nonzero, a crash report exists,
Immersive Enchanting logged a warning or error, or a table fails its own checks. A vanilla enchanted
book dropped by any table fails the run too.

Each table has its own checks. Added loot is read from the pack's script that edits that table, so
the run proves the pack's own edit reached the table. The dungeon also needs injected Ancient Books.
The fishing and zombie tables need the script's items and their original loot. Each champion tier
needs its kills to apply the requested tier and drop an Ancient Book. Tier 1 may drop at most two
Ancient Books per kill, which catches drops counted again from earlier kills; tier 5 also drops the
script's extra book on every kill.
"""

import os
import re
import sys

DUNGEON = "minecraft:chests/simple_dungeon"
FISHING = "fishingmadebetter:fishing_combined"
ZOMBIE = "minecraft:entities/zombie"
SCRIPTS = {
    DUNGEON: "Dregora_LootTweaker_Copper.zs",
    FISHING: "LootTweaker_FMB.zs",
    ZOMBIE: "Shiv.zs",
}
MODS = ("immersiveenchanting", "loottweaker", "champions")
NOT_LOADED = "not loaded"
TIERS = range(1, 6)
ANCIENT = "immersiveenchanting:ancient_book"
VANILLA_BOOK = "minecraft:enchanted_book"
ORIGINAL_DUNGEON_MAIN = {"minecraft:bone", "minecraft:gunpowder", "minecraft:rotten_flesh", "minecraft:string"}
ORIGINAL_DUNGEON_EXTRA = {"minecraft:saddle", "minecraft:name_tag"}
ORIGINAL_ZOMBIE = {"minecraft:iron_ingot", "minecraft:carrot", "minecraft:potato"}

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


def drop_counts(rows, tier):
    """Counts of each item id that the champion kills of one tier dropped."""
    counts = {}
    for row in rows:
        if row[0] == "drop" and row[1] == str(tier):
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
    """A vanilla enchanted book that any table or kill dropped is a conversion that did not happen."""
    keys = [row[2] for row in rows if row[0] in ("loot", "drop")]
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


def champion_problems(rows):
    problems = []
    for tier in TIERS:
        kills = [row for row in rows if row[0] == "champion" and row[1] == str(tier)]
        if not kills:
            problems.append("champion tier %d was not killed" % tier)
            continue
        for row in kills:
            if row[2] != str(tier):
                problems.append("champion tier %d spawned as tier %s" % (tier, row[2]))
                break
        drops = drop_counts(rows, tier)
        if ANCIENT not in drops:
            problems.append("champion tier %d dropped no Ancient Book" % tier)
        if tier == 1 and drops.get(ANCIENT, 0) > 2 * len(kills):
            problems.append(
                "champion tier 1 dropped %d Ancient Books over %d kills, more than 2 per kill"
                % (drops.get(ANCIENT, 0), len(kills))
            )
        if tier == 5 and drops.get(ANCIENT, 0) < len(kills):
            problems.append(
                "champion tier 5 dropped %d Ancient Books over %d kills, not one per kill"
                % (drops.get(ANCIENT, 0), len(kills))
            )
    return problems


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
    kills = {tier: sum(1 for row in rows if row[0] == "champion" and row[1] == str(tier))
             for tier in TIERS}
    lines.append("champion kills by tier: " + ", ".join("%d=%d" % (t, kills[t]) for t in TIERS))
    lines.append(
        "mods: " + ", ".join("%s %s" % (mod, versions.get(mod, "missing")) for mod in MODS)
    )
    return lines


def read(path):
    if not os.path.exists(path):
        return None
    with open(path, encoding="utf-8", errors="replace") as f:
        return f.read()


def main(argv):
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
