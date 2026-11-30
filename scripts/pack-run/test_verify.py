import os
import unittest

from verify import (
    DUNGEON,
    FISHING,
    ZOMBIE,
    added_items_for,
    champion_problems,
    check,
    item_of,
    summary,
)

HERE = os.path.dirname(os.path.abspath(__file__))
LOST_RECORD = os.path.join(HERE, "fixtures", "lost-original.tsv")
ANCIENT = "immersiveenchanting:ancient_book"
LOOTING_BOOK = ANCIENT + ":0=minecraft:looting"
SHARPNESS_BOOK = ANCIENT + ":0=minecraft:sharpness"

# The copper item the recorded run gave out, named as a pack script would name it.
RECORDED_SCRIPT = (
    'val DungeonTable = LootTweaker.getTable("minecraft:chests/simple_dungeon");\n'
    'val DungeonCopper = DungeonTable.addPool("CopperPool", 0, 1, 0, 0);\n'
    "DungeonCopper.addItemEntry(<iceandfire:armor_copper_metal_helmet>, 25);\n"
)
COPPER_SCRIPT = """\
// DungeonCopper.addItemEntry(<madeup:commented>, 5);
val DungeonTable = LootTweaker.getTable("minecraft:chests/simple_dungeon");
val DungeonCopper = DungeonTable.addPool("CopperPool", 0, 1, 0, 0);
DungeonCopper.addItemEntry(<madeup:widget>, 75);
DungeonCopper.addItemEntry(<madeup:gadget:3>.withTag({Damage: 1}), 10);
DungeonCopper.addItemEntry(<minecraft:air>, 50);
for item in [<madeup:gear>,<madeup:cog:2>] as IItemStack[] {
  DungeonCopper.addItemEntry(item, 30, 0, [Functions.enchantWithLevels(0, 10, false)],[]);
}
PirateCopper.addItemEntry(<madeup:pirate>, 75);
"""
FMB_SCRIPT = """\
val fmbFishingTable = LootTweaker.getTable("fishingmadebetter:fishing_combined");
fmbFishingTable.clear();
val rlcraftFishing = fmbFishingTable.addPool("rlcraftfishing", 1, 1, 0, 0);
rlcraftFishing.addItemEntry(<madeup:fish>, 5, 2, [], [], "treasure_1");
rlcraftFishing.addItemEntry(<minecraft:bone>, 10, -2, [], [], "junk_1");
"""
SHIV_SCRIPT = """\
val zomboy = LootTweaker.getTable("minecraft:entities/zombie");
val lul = zomboy.addPool("lul", 0, 1, 0, 0);
lul.addItemEntry(<minecraft:skull:2>, 1);
lul.addItemEntry(<minecraft:rotten_flesh>, 24);
"""
SCRIPTS = {DUNGEON: COPPER_SCRIPT, FISHING: FMB_SCRIPT, ZOMBIE: SHIV_SCRIPT}
ALL_MODS = [
    "mod\timmersiveenchanting\t1.0.0",
    "mod\tloottweaker\t0.3.1",
    "mod\tchampions\t1.0.11.10",
]
LOG_OK = "[12:00:00] [Server thread/INFO] [immersiveenchanting]: Loaded 33 cost files"
LOG_ERROR = "[12:00:00] [Server thread/ERROR] [immersiveenchanting]: Could not read a table"
LOG_OTHER_MOD = "[12:00:00] [Server thread/WARN] [othermod]: not ours"
# The first pack run started the game in the repo folder and crashed at once (exit 255).
CRASH_REPORT = "crash-2026-11-28_18.31.12-client.txt"
COST_FILE_LINE = (
    "[18:34:41] [Server thread/ERROR] [immersiveenchanting]: "
    "enchantment_costs/charm/homing.json is missing: no cost file for charm:homing"
)
NO_COPPER = "Dregora_LootTweaker_Copper.zs adds no items to minecraft:chests/simple_dungeon"

DUNGEON_ROWS = [
    "rolls\t%s\t200" % DUNGEON,
    "loot\t%s\tminecraft:bone:0\t31" % DUNGEON,
    "loot\t%s\tminecraft:string:0\t28" % DUNGEON,
    "loot\t%s\tminecraft:saddle:0\t2" % DUNGEON,
    "loot\t%s\tmadeup:widget:0\t4" % DUNGEON,
    "loot\t%s\t%s\t1" % (DUNGEON, LOOTING_BOOK),
]
FISHING_ROWS = [
    "rolls\t%s\t400" % FISHING,
    "loot\t%s\tmadeup:fish:0\t12" % FISHING,
    "loot\t%s\t%s\t3" % (FISHING, SHARPNESS_BOOK),
]
ZOMBIE_ROWS = [
    "rolls\t%s\t400" % ZOMBIE,
    "loot\t%s\tminecraft:iron_ingot:0\t4" % ZOMBIE,
    "loot\t%s\tminecraft:skull:2\t5" % ZOMBIE,
]


MODES = ("REPLACE", "REMOVE", "KEEP")
CASES = [
    ("LOOT_TABLE", "table"),
    ("CONFIG", "plain"), ("CONFIG", "stored"), ("CONFIG", "empty"), ("CONFIG", "unknown"),
    ("BOTH", "plain"), ("BOTH", "stored"), ("BOTH", "empty"), ("BOTH", "unknown"),
]
ENCHANTED_BOOK = "minecraft:enchanted_book:0=minecraft:sharpness"
EMPTY_BOOK = "minecraft:enchanted_book:0"
ROTTEN_FLESH = "minecraft:rotten_flesh:0"


PLAIN_BOOK = "minecraft:book:0"


def books_per_kill(source, case, tier):
    """The (enchanted, empty) books a kill gives: the table's tier books, then a stored entry."""
    table = 0 if source == "CONFIG" else tier
    return table, 1 if case == "stored" else 0


def plain_per_kill(case):
    return 1 if case == "plain" else 0


def champion_case_rows(mode, source, case):
    kills = 10 if source == "LOOT_TABLE" else 5
    label = "\t".join([mode, source, case])
    rows = []
    for tier in range(1, 6):
        rows += ["champion\t%s\t%d\t%d" % (label, tier, tier) for _ in range(kills)]
        enchanted, empty = books_per_kill(source, case, tier)
        kept = mode == "KEEP"
        counts = [
            (LOOTING_BOOK, enchanted * kills if mode == "REPLACE" else 0),
            (ENCHANTED_BOOK, enchanted * kills if kept else 0),
            (EMPTY_BOOK, empty * kills if kept else 0),
            (PLAIN_BOOK, plain_per_kill(case) * kills),
            (ROTTEN_FLESH, kills),
        ]
        rows += ["drop\t%s\t%d\t%s\t%d" % (label, tier, key, count)
                 for key, count in counts if count]
    return rows


CHAMPION_ROWS = [row for mode in MODES for source, case in CASES
                 for row in champion_case_rows(mode, source, case)]


def record_of(rows, mods=ALL_MODS, finished=True):
    lines = list(mods) + list(rows)
    if finished:
        lines.append("done")
    return "\n".join(lines) + "\n"


def good_rows():
    return DUNGEON_ROWS + FISHING_ROWS + ZOMBIE_ROWS + CHAMPION_ROWS


def without(rows, *unwanted):
    return [row for row in rows if not any(row.startswith(u) for u in unwanted)]


def problems_of(rows=None, log=(LOG_OK,), exit_code=0, crashes=(), scripts=None,
                finished=True, mods=ALL_MODS):
    record = record_of(good_rows() if rows is None else rows, mods, finished)
    log_text = None if log is None else "\n".join(log)
    return check(log_text, record, exit_code, list(crashes),
                 SCRIPTS if scripts is None else scripts)


def bound(table_var, table, pool, *lines):
    return (
        'val %s = LootTweaker.getTable("%s");\nval %s = %s.addPool("p", 0, 1, 0, 0);\n%s'
        % (table_var, table, pool, table_var, "".join(line + "\n" for line in lines))
    )


class CheckTest(unittest.TestCase):
    def test_goodRunHasNoProblems(self):
        self.assertEqual([], problems_of())

    def test_lostDungeonOriginalIsReported(self):
        rows = without(good_rows(), "loot\t%s\tminecraft:bone" % DUNGEON,
                       "loot\t%s\tminecraft:string" % DUNGEON)
        self.assertIn("original loot LOST: no bone, gunpowder, rotten_flesh or string",
                      problems_of(rows))

    def test_missingSaddleAndNameTagIsReported(self):
        rows = without(good_rows(), "loot\t%s\tminecraft:saddle" % DUNGEON)
        self.assertIn("original loot LOST: no saddle or name tag",
                      problems_of(rows))

    def test_nameTagCountsAsOriginalLoot(self):
        rows = without(good_rows(), "loot\t%s\tminecraft:saddle" % DUNGEON) + [
            "loot\t%s\tminecraft:name_tag:0\t1" % DUNGEON]
        self.assertEqual([], problems_of(rows))

    def test_missingAddedDungeonLootIsReported(self):
        rows = without(good_rows(), "loot\t%s\tmadeup:widget" % DUNGEON)
        self.assertEqual(["added loot MISSING: no item the script adds to the dungeon"],
                         problems_of(rows))

    def test_missingInjectedAncientBooksIsReported(self):
        rows = without(good_rows(), "loot\t%s\t%s" % (DUNGEON, ANCIENT))
        self.assertEqual(["injected Ancient Books MISSING: none in the dungeon table"],
                         problems_of(rows))

    def test_scriptWithoutEntriesIsReported(self):
        self.assertIn(NO_COPPER, problems_of(scripts={**SCRIPTS, DUNGEON: "val x = 1;\n"}))

    def test_missingScriptIsReported(self):
        self.assertIn("no Dregora_LootTweaker_Copper.zs in the pack's scripts folder",
                      problems_of(scripts={**SCRIPTS, DUNGEON: None}))

    def test_missingFishingItemIsReported(self):
        rows = without(good_rows(), "loot\t%s\tmadeup:fish" % FISHING)
        self.assertEqual(["added loot MISSING: no item the fishing script adds"],
                         problems_of(rows))

    def test_fishingWithoutAncientBooksIsReported(self):
        rows = without(good_rows(), "loot\t%s\t%s" % (FISHING, ANCIENT))
        self.assertEqual(["converted Ancient Books MISSING: none in the fishing table"],
                         problems_of(rows))

    def test_lostZombieOriginalLootIsReported(self):
        rows = without(good_rows(), "loot\t%s\tminecraft:iron" % ZOMBIE)
        self.assertEqual(["original loot LOST: no iron_ingot, carrot or potato"],
                         problems_of(rows))

    def test_missingZombieScriptLootIsReported(self):
        rows = without(good_rows(), "loot\t%s\tminecraft:skull" % ZOMBIE)
        self.assertEqual(["added loot MISSING: no item the zombie script adds"],
                         problems_of(rows))

    def test_missingChampionTierIsReported(self):
        rows = without(good_rows(), "champion\tREPLACE\tCONFIG\tplain\t3\t")
        self.assertEqual(["champion tier 3 was not killed in REPLACE CONFIG plain"],
                         problems_of(rows))

    def test_championSpawnedAtAnotherTierIsReported(self):
        rows = [row.replace("champion\tKEEP\tBOTH\tplain\t2\t2",
                            "champion\tKEEP\tBOTH\tplain\t2\t4") for row in good_rows()]
        self.assertEqual(["champion tier 2 in KEEP BOTH plain spawned as tier 4"],
                         problems_of(rows))

    def test_replaceWithTooFewAncientBooksIsReported(self):
        rows = without(good_rows(), "drop\tREPLACE\tLOOT_TABLE\ttable\t2\t" + ANCIENT)
        self.assertEqual(
            ["champion tier 2 in REPLACE LOOT_TABLE table dropped 0 Ancient Books over 10 kills, "
             "expected 20"],
            problems_of(rows))

    def test_bothSourceNeedsTableBooksIsReported(self):
        rows = without(good_rows(), "drop\tREPLACE\tBOTH\tplain\t2\t" + ANCIENT)
        self.assertEqual(
            ["champion tier 2 in REPLACE BOTH plain dropped 0 Ancient Books over 5 kills, "
             "expected 10"],
            problems_of(rows))

    def test_plainBookLeftOutIsReported(self):
        rows = without(good_rows(), "drop\tKEEP\tCONFIG\tplain\t3\t" + PLAIN_BOOK)
        self.assertEqual(
            ["champion tier 3 in KEEP CONFIG plain dropped 0 plain books, expected 5"],
            problems_of(rows))

    def test_plainBookConvertedOrExtraIsReported(self):
        rows = good_rows() + ["drop\tREPLACE\tCONFIG\tplain\t1\t%s\t1" % PLAIN_BOOK]
        self.assertEqual(
            ["champion tier 1 in REPLACE CONFIG plain dropped 6 plain books, expected 5"],
            problems_of(rows))

    def test_plainConfigBookIsNotEnchantedInKeep(self):
        rows = good_rows() + ["drop\tKEEP\tCONFIG\tplain\t2\t%s\t1" % ENCHANTED_BOOK]
        self.assertEqual(
            ["champion tier 2 in KEEP CONFIG plain dropped 1 vanilla enchanted books, "
             "expected 0"],
            problems_of(rows))

    def test_replaceWithMoreThanTwoAncientBooksPerBookIsReported(self):
        rows = good_rows() + ["drop\tREPLACE\tLOOT_TABLE\ttable\t1\t%s\t11" % LOOTING_BOOK]
        self.assertEqual(
            ["champion tier 1 in REPLACE LOOT_TABLE table dropped 21 Ancient Books over 10 kills, "
             "expected at most 20"],
            problems_of(rows))

    def test_removeWithAncientBooksIsReported(self):
        rows = good_rows() + ["drop\tREMOVE\tBOTH\tempty\t3\t%s\t1" % LOOTING_BOOK]
        self.assertEqual(
            ["champion tier 3 in REMOVE BOTH empty dropped 1 Ancient Books over 5 kills, "
             "expected at most 0"],
            problems_of(rows))

    def test_configEmptyListDroppingABookIsReported(self):
        rows = good_rows() + ["drop\tREPLACE\tCONFIG\tempty\t1\t%s\t1" % LOOTING_BOOK]
        self.assertEqual(
            ["champion tier 1 in REPLACE CONFIG empty dropped 1 Ancient Books over 5 kills, "
             "expected at most 0"],
            problems_of(rows))

    def test_replaceWithVanillaEnchantedBookIsReported(self):
        rows = good_rows() + ["drop\tREPLACE\tLOOT_TABLE\ttable\t1\t%s\t1" % ENCHANTED_BOOK]
        self.assertEqual(
            ["champion tier 1 in REPLACE LOOT_TABLE table dropped 1 vanilla enchanted books, "
             "expected 0"],
            problems_of(rows))

    def test_replaceWithEmptyVanillaBookIsReported(self):
        rows = good_rows() + ["drop\tREPLACE\tCONFIG\tstored\t2\t%s\t1" % EMPTY_BOOK]
        self.assertEqual(
            ["champion tier 2 in REPLACE CONFIG stored dropped 1 empty vanilla books, "
             "expected 0"],
            problems_of(rows))

    def test_keepWithoutVanillaBookIsReported(self):
        rows = without(good_rows(), "drop\tKEEP\tCONFIG\tstored\t4\t" + EMPTY_BOOK)
        self.assertEqual(
            ["champion tier 4 in KEEP CONFIG stored dropped 0 empty vanilla books, expected 5"],
            problems_of(rows))

    def test_keepWithAncientBooksIsReported(self):
        rows = good_rows() + ["drop\tKEEP\tLOOT_TABLE\ttable\t5\t%s\t1" % LOOTING_BOOK]
        self.assertEqual(
            ["champion tier 5 in KEEP LOOT_TABLE table dropped 1 Ancient Books over 10 kills, "
             "expected at most 0"],
            problems_of(rows))

    def test_championKillsWithoutRottenFleshAreReported(self):
        rows = [row for row in good_rows()
                if not (row.startswith("drop\tREPLACE\tCONFIG\tunknown\t")
                        and "rotten" in row)]
        self.assertEqual(["champion kills in REPLACE CONFIG unknown dropped no rotten flesh"],
                         problems_of(rows))

    def test_vanillaEnchantedBookAnywhereIsReported(self):
        rows = good_rows() + [
            "loot\t%s\tminecraft:enchanted_book:0=minecraft:sharpness\t1" % DUNGEON]
        self.assertEqual(
            ["vanilla enchanted book dropped: minecraft:enchanted_book:0=minecraft:sharpness"],
            problems_of(rows))

    def test_unfinishedRecordIsReported(self):
        self.assertEqual(["the check did not finish"], problems_of(finished=False))

    def test_errorRowIsReported(self):
        rows = good_rows() + ["error\tjava.lang.NullPointerException"]
        self.assertIn("the check stopped: java.lang.NullPointerException",
                      problems_of(rows, finished=False))

    def test_missingRecordIsReported(self):
        self.assertEqual(
            ["no record: the game did not reach the test world; see run/pack/game.log"],
            check(LOG_OK, None, 0, [], SCRIPTS))

    def test_emptyRecordIsReportedAsUnfinished(self):
        self.assertIn("the check did not finish", check(LOG_OK, "", 0, [], SCRIPTS))

    def test_nonzeroExitIsReported(self):
        self.assertEqual(["the game exited with 1"], problems_of(exit_code=1))

    def test_timeoutExitIsReported(self):
        self.assertEqual(["the game exited with 124"], problems_of(exit_code=124))

    def test_immersiveEnchantingErrorIsReported(self):
        self.assertEqual(["log ERROR: Could not read a table"],
                         problems_of(log=(LOG_OK, LOG_ERROR)))

    def test_otherModsWarningsAreIgnored(self):
        self.assertEqual([], problems_of(log=(LOG_OK, LOG_OTHER_MOD)))

    def test_missingLogIsReported(self):
        self.assertEqual(["no log: the game wrote no latest.log"], problems_of(log=None))

    def test_crashReportIsReported(self):
        self.assertEqual(["crash report: crash-2026-11-28_18.00.00-server.txt"],
                         problems_of(crashes=["crash-2026-11-28_18.00.00-server.txt"]))

    def test_modMissingFromRecordIsReported(self):
        self.assertEqual(["mod champions is not in the record"],
                         problems_of(mods=ALL_MODS[:2]))

    def test_modThatDidNotLoadIsReported(self):
        mods = [ALL_MODS[0], "mod\tloottweaker\tnot loaded", ALL_MODS[2]]
        self.assertEqual(["mod loottweaker did not load"], problems_of(mods=mods))


def lost_record():
    with open(LOST_RECORD, encoding="utf-8") as f:
        return f.read()


CHAMPIONS_FIXTURE = os.path.join(HERE, "fixtures", "champions-tier1.tsv")


def champions_fixture():
    with open(CHAMPIONS_FIXTURE, encoding="utf-8") as f:
        return [line.split("\t") for line in f.read().splitlines() if line]


class ChampionRecordTest(unittest.TestCase):
    """Tier 1 of a real pack run, every mode and loot case. Fails when the live output changes."""

    def test_recordedChampionRowsPassEveryCase(self):
        self.assertEqual([], champion_problems(champions_fixture(), tiers=(1,)))

    def test_recordedRunWithoutItsPlainBooksFails(self):
        rows = [row for row in champions_fixture()
                if not (row[0] == "drop" and row[1:4] == ["KEEP", "CONFIG", "plain"]
                        and row[5] == "minecraft:book:0")]
        self.assertEqual(
            ["champion tier 1 in KEEP CONFIG plain dropped 0 plain books, expected 5"],
            champion_problems(rows, tiers=(1,)))


class RecordedRunTest(unittest.TestCase):
    def test_lostOriginalRunReportsTheLostLoot(self):
        problems = check(LOG_OK, lost_record(), 0, [], {**SCRIPTS, DUNGEON: RECORDED_SCRIPT})
        self.assertIn("original loot LOST: no bone, gunpowder, rotten_flesh or string", problems)

    def test_truncatedRecordIsAlsoUnfinished(self):
        record = lost_record().replace("done\n", "")
        problems = check(LOG_OK, record, 0, [], {**SCRIPTS, DUNGEON: RECORDED_SCRIPT})
        self.assertIn("the check did not finish", problems)

    def test_recordedRunSummaryNamesTheAddedItem(self):
        summary_lines = summary(lost_record(), {**SCRIPTS, DUNGEON: RECORDED_SCRIPT})
        self.assertEqual(
            "dungeon added loot: iceandfire:armor_copper_metal_helmet", summary_lines[0])


class CrashedStartTest(unittest.TestCase):
    def test_crashedStartHasNoLogNoRecordAndACrashReport(self):
        self.assertEqual(
            [
                "no log: the game wrote no latest.log",
                "no record: the game did not reach the test world; see run/pack/game.log",
                "the game exited with 255",
                "crash report: " + CRASH_REPORT,
            ],
            check(None, None, 255, [CRASH_REPORT], SCRIPTS),
        )


class CostFileLogTest(unittest.TestCase):
    def test_missingCostFileLineIsExpected(self):
        self.assertEqual([], problems_of(log=(LOG_OK, COST_FILE_LINE)))

    def test_costFileLineWithAnotherIdFails(self):
        line = COST_FILE_LINE.replace("for charm:homing", "for charm:magnetic")
        self.assertEqual(
            ["log ERROR: enchantment_costs/charm/homing.json is missing: "
             "no cost file for charm:magnetic"],
            problems_of(log=(LOG_OK, line)))

    def test_costFileLineAtAnotherLevelFails(self):
        line = COST_FILE_LINE.replace("/ERROR]", "/WARN]")
        self.assertEqual(
            ["log WARN: enchantment_costs/charm/homing.json is missing: "
             "no cost file for charm:homing"],
            problems_of(log=(LOG_OK, line)))

    def test_costFileLineWithExtraTextFails(self):
        line = COST_FILE_LINE + " (retrying)"
        self.assertEqual(
            ["log ERROR: enchantment_costs/charm/homing.json is missing: "
             "no cost file for charm:homing (retrying)"],
            problems_of(log=(LOG_OK, line)))


class ScriptItemsTest(unittest.TestCase):
    def test_copperEntriesAreReadFromTheScript(self):
        self.assertEqual({"madeup:widget", "madeup:gadget", "madeup:gear", "madeup:cog"},
                         added_items_for(COPPER_SCRIPT, DUNGEON))

    def test_commentedEntriesAreIgnored(self):
        script = bound("T", DUNGEON, "P", "// P.addItemEntry(<madeup:x>, 1);")
        self.assertEqual(set(), added_items_for(script, DUNGEON))

    def test_vanillaAirDoesNotCount(self):
        script = bound("T", DUNGEON, "P", "P.addItemEntry(<minecraft:air>, 1);")
        self.assertEqual(set(), added_items_for(script, DUNGEON))

    def test_poolsOfOtherTablesAreIgnored(self):
        script = bound("T", DUNGEON, "P", "Q.addItemEntry(<madeup:pirate>, 75);")
        self.assertEqual(set(), added_items_for(script, DUNGEON))

    def test_metaAndTagAreDropped(self):
        script = bound("T", DUNGEON, "P", "P.addItemEntry(<madeup:gadget:3>.withTag({a: 1}), 10);")
        self.assertEqual({"madeup:gadget"}, added_items_for(script, DUNGEON))

    def test_fishingScriptItemsAreReadForTheFishingTable(self):
        self.assertEqual({"madeup:fish", "minecraft:bone"},
                         added_items_for(FMB_SCRIPT, FISHING))

    def test_zombieScriptItemsAreReadForTheZombieTable(self):
        self.assertEqual({"minecraft:skull", "minecraft:rotten_flesh"},
                         added_items_for(SHIV_SCRIPT, ZOMBIE))

    def test_scriptItemsAreNotReadForAnotherTable(self):
        self.assertEqual(set(), added_items_for(SHIV_SCRIPT, DUNGEON))

    def test_itemOfDropsMetaAndBookEnchantments(self):
        self.assertEqual(ANCIENT, item_of(LOOTING_BOOK))
        self.assertEqual("minecraft:bone", item_of("minecraft:bone:0"))


class SummaryTest(unittest.TestCase):
    def test_summaryNamesAddedItemsKillsAndModVersions(self):
        self.assertEqual(
            [
                "dungeon added loot: madeup:widget",
                "fishing added loot: madeup:fish",
                "zombie added loot: minecraft:skull",
                "champions LOOT_TABLE REPLACE: 50 kills, 150 Ancient Books, 0 vanilla books",
                "champions LOOT_TABLE REMOVE: 50 kills, 0 Ancient Books, 0 vanilla books",
                "champions LOOT_TABLE KEEP: 50 kills, 0 Ancient Books, 150 vanilla books",
                "champions CONFIG REPLACE: 100 kills, 0 Ancient Books, 0 vanilla books",
                "champions CONFIG REMOVE: 100 kills, 0 Ancient Books, 0 vanilla books",
                "champions CONFIG KEEP: 100 kills, 0 Ancient Books, 25 vanilla books",
                "champions BOTH REPLACE: 100 kills, 300 Ancient Books, 0 vanilla books",
                "champions BOTH REMOVE: 100 kills, 0 Ancient Books, 0 vanilla books",
                "champions BOTH KEEP: 100 kills, 0 Ancient Books, 325 vanilla books",
                "mods: immersiveenchanting 1.0.0, loottweaker 0.3.1, champions 1.0.11.10",
            ],
            summary(record_of(good_rows()), SCRIPTS),
        )


if __name__ == "__main__":
    unittest.main()
