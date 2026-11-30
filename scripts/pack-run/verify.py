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
CHAMPION_MODES = ("REPLACE", "REMOVE", "KEEP")
CHAMPION_SOURCES = ("LOOT_TABLE", "CONFIG", "BOTH")
CHAMPION_CASES = (
    ("LOOT_TABLE", "table"),
    ("CONFIG", "plain"), ("CONFIG", "stored"), ("CONFIG", "empty"), ("CONFIG", "unknown"),
    ("BOTH", "plain"), ("BOTH", "stored"), ("BOTH", "empty"), ("BOTH", "unknown"),
)
ROTTEN_FLESH = "minecraft:rotten_flesh"
PLAIN_BOOK = "minecraft:book"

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
    lines += champion_summary(rows)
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
