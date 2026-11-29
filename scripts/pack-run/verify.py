"""Reads what one pack run left behind and says whether the pack kept its dungeon loot whole.

Usage: python3 verify.py <latest.log> <record.tsv> <game-exit-code> <crash-reports-dir> <pack-scripts-dir>

The run fails when the record is missing, empty, unfinished or has an error row, a mod under test
is missing from the record or did not load, the game exited nonzero, a crash report exists,
Immersive Enchanting logged a warning or error, the dungeon chest lost its original loot, or the
pack's copper script adds no item to the dungeon that the record shows. Original loot is at least
one of bone, gunpowder, rotten flesh and string, plus a saddle or name tag, over the rolls. Added
loot is at least one item that Dregora_LootTweaker_Copper.zs adds to the DungeonCopper pool; those
items are read from the script, so the run proves the pack's own edit reached the table.
"""

import os
import re
import sys

DUNGEON = "minecraft:chests/simple_dungeon"
SCRIPT = "Dregora_LootTweaker_Copper.zs"
MODS = ("immersiveenchanting", "loottweaker", "champions")
NOT_LOADED = "not loaded"
ORIGINAL_MAIN = {"minecraft:bone", "minecraft:gunpowder", "minecraft:rotten_flesh", "minecraft:string"}
ORIGINAL_EXTRA = {"minecraft:saddle", "minecraft:name_tag"}

LOG_LINE = re.compile(r"^\[[^\]]*\] \[[^\]]*/(WARN|ERROR|FATAL)\] \[immersiveenchanting\]: (.*)")
# The pack ships no cost file for these enchantments, so the mod logs each one at join. Anything
# else at ERROR or above still fails.
COST_FILE_MISSING = re.compile(
    r"enchantment_costs/([\w.-]+)/([\w.-]+)\.json is missing: no cost file for \1:\2"
)
LOOP = re.compile(r"^for (\w+) in \[(.*)\] as IItemStack\[\]")
ADDED_ENTRY = re.compile(r"DungeonCopper\.addItemEntry\(\s*(<[^>]+>|\w+)")
ITEM_REF = re.compile(r"<([\w.-]+:[\w./-]+)(?::[0-9*]+)?>")


def added_items(script_text):
    """Item ids (meta and tags dropped) that the script adds to the DungeonCopper pool, not air."""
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
        entry = ADDED_ENTRY.search(code)
        if entry:
            target = entry.group(1)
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


def dungeon_counts(rows):
    """Counts of each item id (without its meta) that the dungeon table gave out."""
    counts = {}
    for row in rows:
        if row[0] == "loot" and row[1] == DUNGEON:
            item = row[2].rsplit(":", 1)[0]
            counts[item] = counts.get(item, 0) + int(row[3])
    return counts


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


def original_reasons(counts):
    reasons = []
    if not ORIGINAL_MAIN & set(counts):
        reasons.append("no bone, gunpowder, rotten_flesh or string")
    if not ORIGINAL_EXTRA & set(counts):
        reasons.append("no saddle or name tag")
    return reasons


def original_problems(counts):
    reasons = original_reasons(counts)
    return ["original loot LOST: " + "; ".join(reasons)] if reasons else []


def added_problems(counts, added):
    if added & set(counts):
        return []
    return ["added loot MISSING: no item the script adds to the dungeon"]


def record_problems(rows):
    problems = ["the check stopped: " + row[1] for row in rows if row[0] == "error"]
    if not problems and ["done"] not in rows:
        problems.append("the check did not finish")
    return problems


def check(log_text, record_text, game_exit, crash_names, script_text):
    """Every reason the run failed; an empty list means it passed."""
    problems = []
    if log_text is None:
        problems.append("no log: the game wrote no latest.log")
    else:
        problems += log_problems(log_text.splitlines())
    added = set()
    if script_text is None:
        problems.append("no %s in the pack's scripts folder" % SCRIPT)
    else:
        added = added_items(script_text)
        if not added:
            problems.append("%s adds no DungeonCopper items" % SCRIPT)
    if record_text is None:
        problems.append("no record: the game did not reach the test world; see run/pack/game.log")
    else:
        rows = [line.split("\t") for line in record_text.splitlines() if line]
        problems += record_problems(rows)
        problems += mod_problems(mod_versions(rows))
        counts = dungeon_counts(rows)
        problems += original_problems(counts)
        if added:
            problems += added_problems(counts, added)
    if game_exit != 0:
        problems.append("the game exited with %d" % game_exit)
    for name in crash_names:
        problems.append("crash report: " + name)
    return problems


def summary(record_text, added):
    rows = [line.split("\t") for line in record_text.splitlines() if line]
    counts = dungeon_counts(rows)
    versions = mod_versions(rows)
    found = sorted(added & set(counts))
    return [
        "original loot: %s" % ("LOST" if original_reasons(counts) else "present"),
        "added loot: %s" % (", ".join(found) if found else "MISSING"),
        "mods: " + ", ".join("%s %s" % (mod, versions.get(mod, "missing")) for mod in MODS),
    ]


def read(path):
    if not os.path.exists(path):
        return None
    with open(path, encoding="utf-8", errors="replace") as f:
        return f.read()


def main(argv):
    log_path, record_path, game_exit, crash_dir, scripts_dir = argv[1:6]
    record_text = read(record_path)
    script_text = read(os.path.join(scripts_dir, SCRIPT))
    problems = check(
        read(log_path),
        record_text,
        int(game_exit),
        sorted(os.listdir(crash_dir)) if os.path.isdir(crash_dir) else [],
        script_text,
    )
    if record_text is not None:
        added = added_items(script_text) if script_text is not None else set()
        print("\n".join(summary(record_text, added)))
    for problem in problems:
        print(problem)
    print("PASS" if not problems else "FAIL: %d problems" % len(problems))
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
