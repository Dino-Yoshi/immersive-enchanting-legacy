import os
import unittest

from verify import added_items, check, summary

HERE = os.path.dirname(os.path.abspath(__file__))
LOST_RECORD = os.path.join(HERE, "fixtures", "lost-original.tsv")
# The copper item the recorded run gave out, named as a pack script would name it.
RECORDED_SCRIPT = "DungeonCopper.addItemEntry(<iceandfire:armor_copper_metal_helmet>, 25);\n"
LOST_MESSAGE = "original loot LOST: no bone, gunpowder, rotten_flesh or string; no saddle or name tag"
# The first pack run started the game in the repo folder and crashed at once (exit 255).
CRASH_REPORT = "crash-2026-11-28_18.31.12-client.txt"
COST_FILE_LINE = (
    "[18:34:41] [Server thread/ERROR] [immersiveenchanting]: "
    "enchantment_costs/charm/homing.json is missing: no cost file for charm:homing"
)
DUNGEON = "minecraft:chests/simple_dungeon"
LOG_OK = "[12:00:00] [Server thread/INFO] [immersiveenchanting]: Loaded 33 cost files"
LOG_ERROR = "[12:00:00] [Server thread/ERROR] [immersiveenchanting]: Could not read a table"
LOG_OTHER_MOD = "[12:00:00] [Server thread/WARN] [othermod]: not ours"
ALL_MODS = [
    "mod\timmersiveenchanting\t1.0.0",
    "mod\tloottweaker\t0.3.1",
    "mod\tchampions\t1.0.11.10",
]
SCRIPT = """\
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
ADDED = {"madeup:widget", "madeup:gadget", "madeup:gear", "madeup:cog"}
NO_ADDED = "Dregora_LootTweaker_Copper.zs adds no DungeonCopper items"


def loot(item, count):
    return "loot\t%s\t%s\t%d" % (DUNGEON, item, count)


def record_of(*rows, mods=ALL_MODS):
    head = ["rolls\t%s\t200" % DUNGEON] + list(mods)
    return "\n".join(head + list(rows) + ["done"]) + "\n"


def full_record():
    return record_of(
        loot("minecraft:bone:0", 31),
        loot("minecraft:string:0", 28),
        loot("minecraft:saddle:0", 2),
        loot("madeup:widget:0", 4),
    )


def problems_of(record=None, log=(LOG_OK,), exit_code=0, crashes=(), with_record=True,
                script=SCRIPT):
    text = full_record() if record is None else record
    log_text = None if log is None else "\n".join(log)
    return check(log_text, text if with_record else None, exit_code, list(crashes), script)


class CheckTest(unittest.TestCase):
    def test_goodRunHasNoProblems(self):
        self.assertEqual([], problems_of())

    def test_lostOriginalLootIsReported(self):
        record = record_of(loot("minecraft:saddle:0", 2), loot("madeup:widget:0", 4))
        self.assertIn(
            "original loot LOST: no bone, gunpowder, rotten_flesh or string",
            problems_of(record),
        )

    def test_missingSaddleAndNameTagIsOriginalLootLost(self):
        record = record_of(loot("minecraft:bone:0", 31), loot("madeup:widget:0", 4))
        self.assertIn("original loot LOST: no saddle or name tag", problems_of(record))

    def test_nameTagCountsAsOriginalLoot(self):
        record = record_of(
            loot("minecraft:gunpowder:0", 9),
            loot("minecraft:name_tag:0", 1),
            loot("madeup:widget:0", 4),
        )
        self.assertEqual([], problems_of(record))

    def test_missingAddedLootIsReported(self):
        record = record_of(loot("minecraft:bone:0", 31), loot("minecraft:saddle:0", 2))
        self.assertEqual(
            ["added loot MISSING: no item the script adds to the dungeon"],
            problems_of(record),
        )

    def test_scriptWithoutEntriesIsReported(self):
        self.assertEqual([NO_ADDED], problems_of(script="val x = 1;\n"))

    def test_scriptWithOnlyAirIsReported(self):
        script = "DungeonCopper.addItemEntry(<minecraft:air>, 50);\n"
        self.assertEqual([NO_ADDED], problems_of(script=script))

    def test_missingScriptIsReported(self):
        self.assertEqual(
            ["no Dregora_LootTweaker_Copper.zs in the pack's scripts folder"],
            problems_of(script=None),
        )

    def test_crashReportIsReported(self):
        self.assertEqual(
            ["crash report: crash-2026-11-28_18.00.00-server.txt"],
            problems_of(crashes=["crash-2026-11-28_18.00.00-server.txt"]),
        )

    def test_unfinishedRecordIsReported(self):
        record = full_record().replace("done\n", "")
        self.assertEqual(["the check did not finish"], problems_of(record))

    def test_errorRowIsReported(self):
        record = full_record().replace("done\n", "error\tjava.lang.NullPointerException\n")
        self.assertIn("the check stopped: java.lang.NullPointerException", problems_of(record))

    def test_missingRecordIsReported(self):
        self.assertEqual(
            ["no record: the game did not reach the test world; see run/pack/game.log"],
            problems_of(with_record=False),
        )

    def test_emptyRecordIsReportedAsUnfinished(self):
        self.assertIn("the check did not finish", problems_of(""))

    def test_nonzeroExitIsReported(self):
        self.assertEqual(["the game exited with 1"], problems_of(exit_code=1))

    def test_timeoutExitIsReported(self):
        self.assertEqual(["the game exited with 124"], problems_of(exit_code=124))

    def test_immersiveEnchantingErrorIsReported(self):
        self.assertEqual(
            ["log ERROR: Could not read a table"],
            problems_of(log=(LOG_OK, LOG_ERROR)),
        )

    def test_otherModsWarningsAreIgnored(self):
        self.assertEqual([], problems_of(log=(LOG_OK, LOG_OTHER_MOD)))

    def test_missingLogIsReported(self):
        self.assertEqual(["no log: the game wrote no latest.log"], problems_of(log=None))

    def test_modMissingFromRecordIsReported(self):
        record = record_of(
            loot("minecraft:bone:0", 31),
            loot("minecraft:saddle:0", 2),
            loot("madeup:widget:0", 4),
            mods=ALL_MODS[:2],
        )
        self.assertEqual(["mod champions is not in the record"], problems_of(record))

    def test_modThatDidNotLoadIsReported(self):
        mods = [ALL_MODS[0], "mod\tloottweaker\tnot loaded", ALL_MODS[2]]
        record = record_of(
            loot("minecraft:bone:0", 31),
            loot("minecraft:saddle:0", 2),
            loot("madeup:widget:0", 4),
            mods=mods,
        )
        self.assertEqual(["mod loottweaker did not load"], problems_of(record))


def lost_record():
    with open(LOST_RECORD, encoding="utf-8") as f:
        return f.read()


class RecordedRunTest(unittest.TestCase):
    def test_lostOriginalRunFailsOnlyForOriginalLoot(self):
        self.assertEqual(
            [LOST_MESSAGE],
            check(LOG_OK, lost_record(), 0, [], RECORDED_SCRIPT),
        )

    def test_truncatedRecordIsAlsoUnfinished(self):
        record = lost_record().replace("done\n", "")
        problems = check(LOG_OK, record, 0, [], RECORDED_SCRIPT)
        self.assertEqual(["the check did not finish", LOST_MESSAGE], problems)

    def test_recordedRunSummaryNamesTheAddedItem(self):
        summary_lines = summary(lost_record(), {"iceandfire:armor_copper_metal_helmet"})
        self.assertEqual(
            ["original loot: LOST", "added loot: iceandfire:armor_copper_metal_helmet",
             "mods: immersiveenchanting 1.0.0, loottweaker 0.3.1, champions 1.12.2-1.0.11.10"],
            summary_lines,
        )


class CrashedStartTest(unittest.TestCase):
    def test_crashedStartHasNoLogNoRecordAndACrashReport(self):
        self.assertEqual(
            [
                "no log: the game wrote no latest.log",
                "no record: the game did not reach the test world; see run/pack/game.log",
                "the game exited with 255",
                "crash report: " + CRASH_REPORT,
            ],
            check(None, None, 255, [CRASH_REPORT], RECORDED_SCRIPT),
        )


class CostFileLogTest(unittest.TestCase):
    def test_missingCostFileLineIsExpected(self):
        self.assertEqual([], problems_of(log=(LOG_OK, COST_FILE_LINE)))

    def test_costFileLineWithAnotherIdFails(self):
        line = COST_FILE_LINE.replace("for charm:homing", "for charm:magnetic")
        self.assertEqual(
            ["log ERROR: enchantment_costs/charm/homing.json is missing: "
             "no cost file for charm:magnetic"],
            problems_of(log=(LOG_OK, line)),
        )

    def test_costFileLineAtAnotherLevelFails(self):
        line = COST_FILE_LINE.replace("/ERROR]", "/WARN]")
        self.assertEqual(
            ["log WARN: enchantment_costs/charm/homing.json is missing: "
             "no cost file for charm:homing"],
            problems_of(log=(LOG_OK, line)),
        )

    def test_costFileLineWithExtraTextFails(self):
        line = COST_FILE_LINE + " (retrying)"
        self.assertEqual(
            ["log ERROR: enchantment_costs/charm/homing.json is missing: "
             "no cost file for charm:homing (retrying)"],
            problems_of(log=(LOG_OK, line)),
        )


class AddedItemsTest(unittest.TestCase):
    def test_entriesAreReadFromTheScript(self):
        self.assertEqual(ADDED, added_items(SCRIPT))

    def test_commentedEntriesAreIgnored(self):
        self.assertEqual(set(), added_items("// DungeonCopper.addItemEntry(<madeup:x>, 1);\n"))

    def test_vanillaAirDoesNotCount(self):
        self.assertEqual(set(), added_items("DungeonCopper.addItemEntry(<minecraft:air>, 1);\n"))

    def test_otherPoolsAreIgnored(self):
        self.assertEqual(set(), added_items("PirateCopper.addItemEntry(<madeup:pirate>, 75);\n"))

    def test_metaAndTagAreDropped(self):
        script = "DungeonCopper.addItemEntry(<madeup:gadget:3>.withTag({a: 1}), 10);\n"
        self.assertEqual({"madeup:gadget"}, added_items(script))


class SummaryTest(unittest.TestCase):
    def test_summaryNamesAddedItemsAndModVersions(self):
        self.assertEqual(
            [
                "original loot: present",
                "added loot: madeup:widget",
                "mods: immersiveenchanting 1.0.0, loottweaker 0.3.1, champions 1.0.11.10",
            ],
            summary(full_record(), ADDED),
        )

    def test_missingModIsShownAsMissing(self):
        record = record_of(loot("minecraft:bone:0", 1), mods=ALL_MODS[:2])
        self.assertEqual(
            "mods: immersiveenchanting 1.0.0, loottweaker 0.3.1, champions missing",
            summary(record, ADDED)[-1],
        )


if __name__ == "__main__":
    unittest.main()
