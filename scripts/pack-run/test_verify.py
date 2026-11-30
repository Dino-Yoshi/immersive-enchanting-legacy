import os
import unittest

from verify import (
    DUNGEON,
    FISHING,
    ZOMBIE,
    added_items_for,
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


def champion_rows(tier, kills=2):
    rows = ["champion\t%d\t%d" % (tier, tier) for _ in range(kills)]
    rows.append("drop\t%d\t%s\t%d" % (tier, LOOTING_BOOK, kills))
    return rows


CHAMPION_ROWS = [row for tier in range(1, 6) for row in champion_rows(tier)]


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
        rows = without(good_rows(), "champion\t3\t", "drop\t3\t")
        self.assertEqual(["champion tier 3 was not killed"], problems_of(rows))

    def test_championSpawnedAtAnotherTierIsReported(self):
        rows = [row.replace("champion\t2\t2", "champion\t2\t4") for row in good_rows()]
        self.assertEqual(["champion tier 2 spawned as tier 4"],
                         problems_of(rows))

    def test_championTierWithoutAncientBookIsReported(self):
        rows = without(good_rows(), "drop\t4\t")
        self.assertEqual(["champion tier 4 dropped no Ancient Book"],
                         problems_of(rows))

    def test_tierFiveNeedsOneBookPerKillIsReported(self):
        rows = without(good_rows(), "drop\t5\t") + ["drop\t5\t%s\t1" % LOOTING_BOOK]
        self.assertEqual(
            ["champion tier 5 dropped 1 Ancient Books over 2 kills, not one per kill"],
            problems_of(rows))

    def test_tierOneOverTwoBooksPerKillIsReported(self):
        rows = without(good_rows(), "drop\t1\t") + ["drop\t1\t%s\t5" % LOOTING_BOOK]
        self.assertEqual(
            ["champion tier 1 dropped 5 Ancient Books over 2 kills, more than 2 per kill"],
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
                "champion kills by tier: 1=2, 2=2, 3=2, 4=2, 5=2",
                "mods: immersiveenchanting 1.0.0, loottweaker 0.3.1, champions 1.0.11.10",
            ],
            summary(record_of(good_rows()), SCRIPTS),
        )


if __name__ == "__main__":
    unittest.main()
