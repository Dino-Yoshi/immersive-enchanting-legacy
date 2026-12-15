import os
import unittest

from verify import (
    DUNGEON,
    FISHING,
    ZOMBIE,
    added_items_for,
    champion_problems,
    check,
    generated_problems,
    generated_summary,
    infernal_case_problems,
    item_of,
    summary,
    speed_record_problems,
    speed_summary,
    table_book_problems,
    village_problems,
    village_summary,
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
    "mod\tinfernalmobs\t1.0",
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

INFERNAL_KILLS = 10
INFERNAL_CASES = ("books", "nobooks", "pack")
INFERNAL_SIZES = {1: 3, 2: 6, 3: 11}
IRON = "minecraft:iron_ingot:0"
DROPPED_NBT = '{id:"minecraft:enchanted_book",Count:1b,Damage:0s}'


def infernal_drop_counts(mode, case, tier):
    books = tier * INFERNAL_KILLS
    if case == "books":
        return {"REPLACE": [(SHARPNESS_BOOK, books)], "REMOVE": [],
                "KEEP": [(ENCHANTED_BOOK, books)]}[mode]
    if case == "nobooks":
        return [(IRON, INFERNAL_KILLS)]
    extra = {"REPLACE": [(SHARPNESS_BOOK, INFERNAL_KILLS)], "REMOVE": [],
             "KEEP": [(ENCHANTED_BOOK, INFERNAL_KILLS)]}[mode]
    return [(IRON, INFERNAL_KILLS)] + extra


def infernal_case_rows(mode, case):
    rows = []
    for tier in (1, 2, 3):
        label = "%s\t%s\t%d" % (mode, case, tier)
        rows += ["infernal\t%s\t%d\t0" % (label, INFERNAL_SIZES[tier])
                 for _ in range(INFERNAL_KILLS)]
        rows += ["infernaldrop\t%s\t%s" % (label, "\t".join((key, str(count))))
                 for key, count in infernal_drop_counts(mode, case, tier) if count]
    return rows


def dropped_rows(mode):
    return ["%s\t%s\t1\t%s\t%s" % (kind, mode, DROPPED_NBT, DROPPED_NBT)
            for kind in ("carried", "dropped", "tossed")]


INFERNAL_ROWS = [row for mode in MODES for case in INFERNAL_CASES
                 for row in infernal_case_rows(mode, case) + dropped_rows(mode)]


BOOK_NBT = '{id:"minecraft:enchanted_book",Count:1b,Damage:0s,tag:{StoredEnchantments:[{id:16s,lvl:1s}]}}'
ROTTEN_FLESH_NBT = '{id:"minecraft:rotten_flesh",Count:2b,Damage:0s}'
CONTAINER = "minecraft:chests/village_blacksmith"
BOOKS_TABLE = "minecraft:chests/stronghold_library"
ANCIENT_KEY = ANCIENT + ":0"


def world_case_rows(mode):
    """Rows of a run that passes every world check in one mode."""
    rows = [
        "catch\t%s\t2\t2" % mode,
        "catchdrop\t%s\tmadeup:fish:0\t2" % mode,
        "containers\t%s\t20" % mode,
        "container\t%s\t%s\tminecraft:bone:0\t3" % (mode, CONTAINER),
        "tablerolls\t%s\t%s\t400" % (mode, BOOKS_TABLE),
        "tableloot\t%s\t%s\t%s\t3" % (mode, BOOKS_TABLE, ANCIENT_KEY),
        "stored\t%s\t%s\t%s" % ((mode,) + (ENCHANTED_BOOK,) * 2),
        "death\t%s\t%s\t%s" % ((mode, BOOK_NBT, BOOK_NBT)),
        "pickup\t%s\t%s\t%s" % ((mode, BOOK_NBT, BOOK_NBT)),
    ]
    if mode == "REPLACE":
        rows.append("catchdrop\tREPLACE\t%s\t1" % ANCIENT_KEY)
        rows.append("tableloot\tREPLACE\t%s\t%s\t5" % (BOOKS_TABLE, ANCIENT_KEY))
    if mode == "KEEP":
        rows.append("catchdrop\tKEEP\t%s\t1" % ENCHANTED_BOOK)
        rows.append("tableloot\tKEEP\t%s\t%s\t5" % (BOOKS_TABLE, ENCHANTED_BOOK))
    return rows


WORLD_ROWS = ["otgsecs\t120"] + [row for mode in MODES for row in world_case_rows(mode)]


def good_rows():
    generated = ["\t".join(row) for row in fixture(GENERATED_FIXTURE)]
    villages = ["\t".join(row) for row in fixture(VILLAGE_FIXTURE)]
    return (DUNGEON_ROWS + FISHING_ROWS + ZOMBIE_ROWS + CHAMPION_ROWS + WORLD_ROWS
            + INFERNAL_ROWS + generated + villages)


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
                         problems_of(mods=ALL_MODS[:2] + ALL_MODS[3:]))

    def test_modThatDidNotLoadIsReported(self):
        mods = [ALL_MODS[0], "mod\tloottweaker\tnot loaded", ALL_MODS[2], ALL_MODS[3]]
        self.assertEqual(["mod loottweaker did not load"], problems_of(mods=mods))


GENERATED_FIXTURE = "generated-chests.tsv"
VILLAGE_FIXTURE = "village-areas.tsv"


def with_books(rows, area, vanilla, ancient):
    """Sets the REPLACE witness counts for one area in a copy of the recorded rows."""
    changed = []
    for source in rows:
        row = list(source)
        if (row[0] == "generated" and row[1] == "REPLACE" and row[2] == area
                and row[4] == "filled"):
            row[5] = str(vanilla)
            row[6] = str(ancient)
        changed.append(row)
    return changed


def lost_record():
    with open(LOST_RECORD, encoding="utf-8") as f:
        return f.read()


def fixture(name):
    with open(os.path.join(HERE, "fixtures", name), encoding="utf-8") as f:
        return [line.split("\t") for line in f.read().splitlines() if line]


class GeneratedChestsTest(unittest.TestCase):
    """The generated-area checks use representative rows from the passing real pack run."""

    def test_recordedRealWorldRowsPass(self):
        self.assertEqual([], generated_problems(fixture(GENERATED_FIXTURE)))

    def testEnabledWorldWithVanillaBookIsReported(self):
        rows = fixture(GENERATED_FIXTURE)
        next(row for row in rows if row[0] == "generated" and row[1] == "REPLACE"
             and row[2] == "rogue" and row[4] == "filled")[5] = "1"
        self.assertIn("1 vanilla enchanted books left in rogue areas of REPLACE world",
                      generated_problems(rows))

    def test_roguePassWithoutAnyBookIsReported(self):
        rows = with_books(fixture(GENERATED_FIXTURE), "rogue", 0, 0)
        self.assertEqual(["no generated container holds an enchanted book in the rogue areas"],
                         generated_problems(rows))

    def test_unfinishedChunkTargetsAreReported(self):
        rows = fixture(GENERATED_FIXTURE)
        next(row for row in rows if row[0] == "areachunks" and row[1] == "REPLACE")[2] = "287"
        self.assertIn("287 of 288 chunk targets finished in REPLACE world, expected all",
                      generated_problems(rows))

    def test_recordWithoutChunkRowIsReported(self):
        rows = [row for row in fixture(GENERATED_FIXTURE)
                if not (row[0] == "areachunks" and row[1] == "REPLACE")]
        self.assertIn("generated chunk row missing for REPLACE world", generated_problems(rows))

    def test_recurrentComplexVanillaBookIsNotRequired(self):
        rows = fixture(GENERATED_FIXTURE) + [
            ["generated", "OFF", "rc", "net.minecraft.tileentity.TileEntityChest", "filled",
             "2", "0", "0", "-", "27", "2", "9000"]]
        self.assertEqual([], generated_problems(rows))


class RealWorldGeneratedTest(unittest.TestCase):
    def good_rows(self):
        return fixture(GENERATED_FIXTURE)

    def test_threeWorldChecksPassWithWitnessesAndDeferredConversion(self):
        self.assertEqual([], generated_problems(self.good_rows()))

    def test_missingOffWorldBookWitnessFails(self):
        rows = self.good_rows()
        rows = [row[:5] + ["0"] + row[6:] for row in rows
                if not (row[0] == "generated" and row[1] == "OFF" and row[2] == "doom")]
        rows += [["generated", "OFF", "doom", "TileEntityChest", "filled",
                  "0", "0", "0", "-", "27", "4", "OFF-doom-filled"]]
        self.assertIn("no vanilla enchanted book witness in doom areas of OFF world",
                      generated_problems(rows))

    def testMissingOffWorldPrePlacedBookWitnessFails(self):
        rows = self.good_rows()
        for row in rows:
            if row[0] == "generated" and row[1] == "OFF" and row[4] == "unrolled":
                row[5] = "0"
        self.assertIn("no pre-placed-book unrolled chest witness in OFF world",
                      generated_problems(rows))

    def testOnWorldVanillaBookFails(self):
        rows = self.good_rows()
        next(row for row in rows if row[0] == "generated" and row[1] == "REPLACE"
             and row[2] == "rogue" and row[4] == "filled")[5] = "1"
        self.assertIn("1 vanilla enchanted books left in rogue areas of REPLACE world",
                      generated_problems(rows))

    def testPrePlacedTableChestMustBeOpened(self):
        rows = [row for row in self.good_rows()
                if not (row[0] == "opened" and row[1] == "REMOVE")]
        self.assertIn("pre-placed-book table chest was not opened in REMOVE world",
                      generated_problems(rows))

    def testFullChestMayRetainVanillaAndIsRecordedAsFull(self):
        rows = self.good_rows()
        next(row for row in rows if row[0] == "generated" and row[1] == "REPLACE"
             and row[4] == "unrolled" and int(row[5]) > 0)[10] = "27"
        opened = next(row for row in rows if row[0] == "opened" and row[1] == "REPLACE")
        opened[3] = "1"
        opened[6] = "true"
        self.assertEqual([], generated_problems(rows))

    def testOffWorldMustLeaveTableChestUnopened(self):
        rows = self.good_rows() + [["opened", "OFF", "227", "0", "0", "0", "false"]]
        self.assertIn("an unrolled table chest was opened in OFF world",
                      generated_problems(rows))

    def testVanillaBookCannotRemainInNonFullOpenedChest(self):
        rows = self.good_rows()
        for row in rows:
            if row[0] == "opened" and row[1] == "REPLACE":
                row[3] = "1"
        self.assertIn("1 vanilla books remain after opening a table chest in REPLACE world "
                      "(full=false)", generated_problems(rows))

    def testFullChestCannotRetainMoreThanOneVanillaBook(self):
        rows = self.good_rows()
        next(row for row in rows if row[0] == "generated" and row[1] == "REPLACE"
             and row[4] == "unrolled" and int(row[5]) > 0)[10] = "27"
        opened = next(row for row in rows if row[0] == "opened" and row[1] == "REPLACE")
        opened[3] = "2"
        opened[6] = "true"
        self.assertIn("2 vanilla books remain after opening a table chest in REPLACE world "
                      "(full=true)",
                      generated_problems(rows))

    def testMissingWorldRowsFail(self):
        rows = [row for row in self.good_rows() if row[1] != "REMOVE"]
        self.assertIn("generated area rows missing for REMOVE world", generated_problems(rows))

    def testMissingRequiredAreaRowsFail(self):
        rows = [row for row in self.good_rows()
                if not (row[0] == "generated" and row[1] == "REPLACE" and row[2] == "doom")]
        self.assertIn("no readable generated container rows in doom areas of REPLACE world",
                      generated_problems(rows))

    def testNoReadableContainerRowsFail(self):
        rows = [row for row in self.good_rows()
                if not (row[0] == "generated" and row[1] == "REMOVE" and row[2] == "rogue"
                        and row[4] == "filled")]
        self.assertIn("no readable generated container rows in rogue areas of REMOVE world",
                      generated_problems(rows))

    def testIncompleteWorldChunksFail(self):
        rows = self.good_rows()
        next(row for row in rows if row[0] == "areachunks" and row[1] == "OFF")[2] = "287"
        self.assertIn("287 of 288 chunk targets finished in OFF world, expected all",
                      generated_problems(rows))

    def testMissingUnrolledTableRowFails(self):
        rows = [row for row in self.good_rows()
                if not (row[0] == "generated" and row[1] == "REMOVE" and row[4] == "unrolled")]
        self.assertIn("no unrolled generated table chest in REMOVE world",
                      generated_problems(rows))

    def testMissingAreaTimeFails(self):
        rows = [row for row in self.good_rows()
                if not (row[0] == "areasecs" and row[1] == "OFF")]
        self.assertIn("generated area time row missing for OFF world", generated_problems(rows))

    def testAreaTimeoutFails(self):
        rows = self.good_rows()
        next(row for row in rows if row[0] == "areasecs" and row[1] == "REMOVE")[2] = "481"
        self.assertIn("generated REMOVE world took 481 s, over its 480 s cap",
                      generated_problems(rows))

    def testUnreadableContainerClassesAreListed(self):
        rows = self.good_rows() + [
            ["generated", "OFF", "rogue", "mod.Crate", "unchecked", "-", "-", "-", "-",
             "27", "3", "OFF-rogue-unreadable"],
            ["noitems", "mod.LootChest"],
        ]
        summary_line = next(line for line in generated_summary(rows)
                            if line.startswith("unreadable container classes: "))
        self.assertIn("mod.Crate", summary_line)
        self.assertIn("mod.LootChest", summary_line)


class VillageAreaTest(unittest.TestCase):
    """The village checks use recorded rows of a library village in each generated world."""

    def test_recordedVillagePasses(self):
        self.assertEqual([], village_problems(fixture(VILLAGE_FIXTURE)))

    def test_vanillaBookInReplaceVillageIsReported(self):
        rows = fixture(VILLAGE_FIXTURE)
        next(row for row in rows if row[0] == "generated" and row[1] == "REPLACE"
             and row[2] == "village" and row[4] == "filled")[5] = "1"
        self.assertEqual(["1 vanilla enchanted books left in village chests of REPLACE world"],
                         village_problems(rows))

    def test_vanillaBookInRemoveVillageIsReported(self):
        rows = fixture(VILLAGE_FIXTURE)
        next(row for row in rows if row[0] == "generated" and row[1] == "REMOVE"
             and row[2] == "village" and row[4] == "filled")[5] = "2"
        self.assertEqual(["2 vanilla enchanted books left in village chests of REMOVE world"],
                         village_problems(rows))

    def test_replaceVillageWithoutAncientBookIsReported(self):
        rows = fixture(VILLAGE_FIXTURE)
        for row in rows:
            if row[0] == "generated" and row[1] == "REPLACE" and row[2] == "village":
                row[6] = "0"
        self.assertEqual(["no Ancient Book in the village chests of REPLACE world"],
                         village_problems(rows))

    def test_offVillageWithoutVanillaBookIsReported(self):
        rows = fixture(VILLAGE_FIXTURE)
        for row in rows:
            if row[0] == "generated" and row[1] == "OFF" and row[2] == "village":
                row[5] = "0"
        self.assertEqual(["no vanilla enchanted book in the village chests of OFF world"],
                         village_problems(rows))

    def test_villageWithoutLibraryIsASetupFailure(self):
        rows = fixture(VILLAGE_FIXTURE)
        next(row for row in rows if row[0] == "village" and row[1] == "REMOVE")[2] = "nolibrary"
        self.assertEqual(
            ["setup failure in REMOVE world: the village has no VillageLargeLibrary"],
            village_problems(rows))

    def test_worldWithoutANearbyVillageIsASetupFailure(self):
        rows = fixture(VILLAGE_FIXTURE)
        next(row for row in rows if row[0] == "village" and row[1] == "OFF")[2] = "none"
        self.assertEqual(["setup failure in OFF world: no village near the spawn"],
                         village_problems(rows))

    def test_missingVillageRowIsReported(self):
        rows = [row for row in fixture(VILLAGE_FIXTURE)
                if not (row[0] == "village" and row[1] == "OFF")]
        self.assertEqual(["village row missing for OFF world"], village_problems(rows))

    def test_villageWithoutChestsIsReported(self):
        rows = [row for row in fixture(VILLAGE_FIXTURE)
                if not (row[0] == "generated" and row[1] == "REMOVE" and row[2] == "village")]
        self.assertEqual(["no generated chest in the village in REMOVE world"],
                         village_problems(rows))

    def test_missingVillageTimeIsReported(self):
        rows = [row for row in fixture(VILLAGE_FIXTURE)
                if not (row[0] == "villagesecs" and row[1] == "OFF")]
        self.assertEqual(["village time row missing for OFF world"], village_problems(rows))

    def test_villageRowsAreRequiredInTheWholeRun(self):
        self.assertIn("village row missing for OFF world",
                      problems_of(without(good_rows(), "village\tOFF")))

    def test_summaryNamesChestsBooksAndTimeOfEachWorld(self):
        self.assertEqual(
            ["village replace: library, 3 chests, 0 vanilla enchanted books, 3 Ancient Books, "
             "41 s",
             "village remove: library, 2 chests, 0 vanilla enchanted books, 0 Ancient Books, "
             "39 s",
             "village off: library, 2 chests, 3 vanilla enchanted books, 0 Ancient Books, 40 s"],
            village_summary(fixture(VILLAGE_FIXTURE)))


class BooksTableRecordTest(unittest.TestCase):
    """The book rolls of one table in a real pack run, in every mode."""

    def test_recordedBooksTablePasses(self):
        self.assertEqual([], table_book_problems(fixture("books-table.tsv")))

    def test_recordedRemoveRollsWithoutInjectedBooksFail(self):
        rows = [row for row in fixture("books-table.tsv")
                if row[:2] != ["tableloot", "REMOVE"]]
        self.assertEqual(
            ["books table minecraft:chests/stronghold_corridor gave 0 Ancient Books in REMOVE "
             "and 335 in KEEP, expected the same"],
            table_book_problems(rows))


class InfernalRecordTest(unittest.TestCase):
    """The kills of a real pack run whose drop list held one enchanted book."""

    def test_recordedInfernalKillsPassInEveryMode(self):
        rows = fixture("infernal-books.tsv")
        for mode in MODES:
            self.assertEqual([], infernal_case_problems(rows, mode, "books"))

    def test_recordedKeepKillsWithoutTheirBooksFail(self):
        rows = [row for row in fixture("infernal-books.tsv")
                if not (row[0] == "infernaldrop" and row[4].startswith("minecraft:enchanted_book"))]
        self.assertEqual(
            ["infernal KEEP books tier %d: 0 vanilla enchanted books, expected %d" % (tier, tier * 10)
             for tier in (1, 2, 3)],
            infernal_case_problems(rows, "KEEP", "books"))


class ChampionRecordTest(unittest.TestCase):
    """Tier 1 of a real pack run, every mode and loot case. Fails when the live output changes."""

    def test_recordedChampionRowsPassEveryCase(self):
        self.assertEqual([], champion_problems(fixture("champions-tier1.tsv"), tiers=(1,)))

    def test_recordedRunWithoutItsPlainBooksFails(self):
        rows = [row for row in fixture("champions-tier1.tsv")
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
                "infernal books REPLACE: 30 kills, 60 Ancient Books, 0 vanilla books",
                "infernal books REMOVE: 30 kills, 0 Ancient Books, 0 vanilla books",
                "infernal books KEEP: 30 kills, 0 Ancient Books, 60 vanilla books",
                "infernal nobooks REPLACE: 30 kills, 0 Ancient Books, 0 vanilla books",
                "infernal nobooks REMOVE: 30 kills, 0 Ancient Books, 0 vanilla books",
                "infernal nobooks KEEP: 30 kills, 0 Ancient Books, 0 vanilla books",
                "infernal pack REPLACE: 30 kills, 30 Ancient Books, 0 vanilla books",
                "infernal pack REMOVE: 30 kills, 0 Ancient Books, 0 vanilla books",
                "infernal pack KEEP: 30 kills, 0 Ancient Books, 30 vanilla books",
                "fishing catch REPLACE: 2 catches, 2 ItemFishedEvent",
                "fishing catch REMOVE: 2 catches, 2 ItemFishedEvent",
                "fishing catch KEEP: 2 catches, 2 ItemFishedEvent",
                "containers REPLACE: 20 opened",
                "containers REMOVE: 20 opened",
                "containers KEEP: 20 opened",
                "OTG world opened and scanned in 120 s",
                "generated REPLACE chunk targets finished: 288 of 288",
                "generated REMOVE chunk targets finished: 288 of 288",
                "generated OFF chunk targets finished: 288 of 288",
                "generated replace rogue areas: 3 containers, 1 read, 0 vanilla enchanted books, "
                "1 Ancient Books",
                "generated remove rogue areas: 2 containers, 1 read, 0 vanilla enchanted books, "
                "0 Ancient Books",
                "generated off rogue areas: 2 containers, 1 read, 1 vanilla enchanted books, "
                "0 Ancient Books",
                "generated replace doom areas: 2 containers, 1 read, 0 vanilla enchanted books, "
                "2 Ancient Books",
                "generated remove doom areas: 2 containers, 1 read, 0 vanilla enchanted books, "
                "0 Ancient Books",
                "generated off doom areas: 2 containers, 1 read, 1 vanilla enchanted books, "
                "0 Ancient Books",
                "generated replace rc areas: 0 containers, 0 read, 0 vanilla enchanted books, "
                "0 Ancient Books",
                "generated remove rc areas: 0 containers, 0 read, 0 vanilla enchanted books, "
                "0 Ancient Books",
                "generated off rc areas: 0 containers, 0 read, 0 vanilla enchanted books, "
                "0 Ancient Books",
                "unreadable container classes: net.minecraft.tileentity.TileEntityFurnace, "
                "rustic.common.tileentity.TileEntityBarrel, "
                "rustic.common.tileentity.TileEntityCabinet, "
                "rustic.common.tileentity.TileEntityVase",
                "village replace: library, 3 chests, 0 vanilla enchanted books, 3 Ancient Books, "
                "41 s",
                "village remove: library, 2 chests, 0 vanilla enchanted books, 0 Ancient Books, "
                "39 s",
                "village off: library, 2 chests, 3 vanilla enchanted books, 0 Ancient Books, "
                "40 s",
                "mods: immersiveenchanting 1.0.0, loottweaker 0.3.1, champions 1.0.11.10, "
                "infernalmobs 1.0",
            ],
            summary(record_of(good_rows()), SCRIPTS),
        )


class WorldRowsTest(unittest.TestCase):
    def test_passingWorldRowsHaveNoProblems(self):
        self.assertEqual([], problems_of())

    def test_missingFishingCatchIsReported(self):
        rows = without(good_rows(), "catch\tKEEP", "catchdrop\tKEEP")
        self.assertIn("fishing catch missing in KEEP", problems_of(rows))

    def test_fishingCatchWithoutRealCatchIsReported(self):
        rows = without(good_rows(), "catch\tREMOVE", "catchdrop\tREMOVE") + [
            "catch\tREMOVE\t0\t0"]
        problems = problems_of(rows)
        self.assertIn("no real fishing catch in REMOVE", problems)
        self.assertIn("fishing catch in REMOVE gave no drop", problems)

    def test_fishingCatchWithoutItemFishedEventIsReported(self):
        rows = without(good_rows(), "catch\tREPLACE") + ["catch\tREPLACE\t2\t0"]
        self.assertEqual(["FMB posted no ItemFishedEvent in REPLACE"], problems_of(rows))

    def test_fishingCatchWithSomeItemFishedEventsIsReported(self):
        rows = without(good_rows(), "catch\tREPLACE") + ["catch\tREPLACE\t2\t1"]
        self.assertEqual(
            ["fishing catch in REPLACE fired 1 ItemFishedEvent for 2 catches, expected one each"],
            problems_of(rows))

    def test_fishingCatchWithoutDropIsReported(self):
        rows = without(good_rows(), "catchdrop\tKEEP")
        self.assertEqual(["fishing catch in KEEP gave no drop"], problems_of(rows))

    def test_fishingCatchWithoutAncientBookInReplaceIsReported(self):
        rows = without(good_rows(), "catchdrop\tREPLACE\t%s" % ANCIENT_KEY)
        self.assertEqual(
            ["fishing catch in REPLACE gave 0 Ancient Books and 0 vanilla enchanted books, "
             "expected Ancient Books only"],
            problems_of(rows))

    def test_fishingCatchWithVanillaBookInReplaceIsReported(self):
        rows = good_rows() + ["catchdrop\tREPLACE\t%s\t1" % ENCHANTED_BOOK]
        self.assertEqual(
            ["fishing catch in REPLACE gave 1 Ancient Books and 1 vanilla enchanted books, "
             "expected Ancient Books only"],
            problems_of(rows))

    def test_fishingCatchWithAncientBookInRemoveIsReported(self):
        rows = good_rows() + ["catchdrop\tREMOVE\t%s\t1" % ANCIENT_KEY]
        self.assertEqual(
            ["fishing catch in REMOVE gave 1 Ancient Books and 0 vanilla enchanted books, "
             "expected none"],
            problems_of(rows))

    def test_fishingCatchWithoutVanillaBookInKeepIsReported(self):
        rows = without(good_rows(), "catchdrop\tKEEP\t%s" % ENCHANTED_BOOK)
        self.assertEqual(
            ["fishing catch in KEEP gave 0 Ancient Books and 0 vanilla enchanted books, "
             "expected vanilla books only"],
            problems_of(rows))

    def test_fishingCatchWithAncientBookInKeepIsReported(self):
        rows = good_rows() + ["catchdrop\tKEEP\t%s\t1" % ANCIENT_KEY]
        self.assertEqual(
            ["fishing catch in KEEP gave 1 Ancient Books and 1 vanilla enchanted books, "
             "expected vanilla books only"],
            problems_of(rows))

    def test_noContainerOpenedIsReported(self):
        rows = without(good_rows(), "containers\tREPLACE") + ["containers\tREPLACE\t0"]
        self.assertEqual(["no generated container opened in REPLACE"], problems_of(rows))

    def test_vanillaBookInGeneratedContainerInReplaceIsReported(self):
        rows = good_rows() + ["container\tREPLACE\t%s\t%s\t1" % (CONTAINER, ENCHANTED_BOOK)]
        self.assertEqual(
            ["vanilla enchanted book in a generated container in REPLACE: %s" % ENCHANTED_BOOK],
            problems_of(rows))

    def test_vanillaBookInGeneratedContainerInKeepIsAllowed(self):
        rows = good_rows() + ["container\tKEEP\t%s\t%s\t1" % (CONTAINER, ENCHANTED_BOOK)]
        self.assertEqual([], problems_of(rows))

    def test_booksTableWithoutConvertedBooksInReplaceIsReported(self):
        rows = without(good_rows(), "tableloot\tREPLACE") + [
            "tableloot\tREPLACE\t%s\t%s\t3" % (BOOKS_TABLE, ANCIENT_KEY)]
        self.assertEqual(
            ["books tables in REPLACE gave 3 Ancient Books, expected more than the 3 in REMOVE"],
            problems_of(rows))

    def test_booksTableWithVanillaBookInReplaceOrRemoveIsReported(self):
        for mode in ("REPLACE", "REMOVE"):
            rows = good_rows() + ["tableloot\t%s\t%s\t%s\t1"
                                  % (mode, BOOKS_TABLE, ENCHANTED_BOOK)]
            self.assertEqual(
                ["books tables in %s gave 1 vanilla books, expected none" % mode],
                problems_of(rows))

    def test_booksTableWithOtherAncientBooksInKeepIsReported(self):
        rows = good_rows() + ["tableloot\tKEEP\t%s\t%s\t1" % (BOOKS_TABLE, ANCIENT_KEY)]
        self.assertEqual(
            ["books table %s gave 3 Ancient Books in REMOVE and 4 in KEEP, expected the same"
             % BOOKS_TABLE],
            problems_of(rows))

    def test_booksTableWithoutVanillaBookInKeepIsReported(self):
        rows = [row for row in good_rows()
                if not (row.startswith("tableloot\tKEEP") and ENCHANTED_BOOK in row)]
        self.assertEqual(["books tables in KEEP gave no vanilla books"], problems_of(rows))

    def test_booksTableNotRolledIsReported(self):
        rows = without(good_rows(), "tablerolls\tREMOVE")
        self.assertEqual(["no books table rolled in REMOVE"], problems_of(rows))

    def test_storedBookChangedIsReported(self):
        rows = without(good_rows(), "stored\tKEEP") + [
            "stored\tKEEP\t%s\t%s" % (ENCHANTED_BOOK, EMPTY_BOOK)]
        self.assertEqual(
            ["stored book in a container changed in KEEP: %s became %s"
             % (ENCHANTED_BOOK, EMPTY_BOOK)],
            problems_of(rows))

    def test_deathDropChangedIsReported(self):
        changed = BOOK_NBT.replace("lvl:1s", "lvl:2s")
        rows = without(good_rows(), "death\tREMOVE") + ["death\tREMOVE\t%s\t%s" % (BOOK_NBT, changed)]
        self.assertEqual(
            ["player death drop changed in REMOVE: %s became %s" % (BOOK_NBT, changed)],
            problems_of(rows))

    def test_deathDropWithOtherItemsKeepsTheBookIsAccepted(self):
        rows = without(good_rows(), "death\tREMOVE") + [
            "death\tREMOVE\t%s\t%s+%s" % (BOOK_NBT, ROTTEN_FLESH_NBT, BOOK_NBT)]
        self.assertEqual([], problems_of(rows))

    def test_deathDropWithoutBookIsReported(self):
        rows = without(good_rows(), "death\tREMOVE") + [
            "death\tREMOVE\t%s\t%s" % (BOOK_NBT, ROTTEN_FLESH_NBT)]
        self.assertEqual(
            ["player death drop gave 0 enchanted books in REMOVE, expected one"],
            problems_of(rows))

    def test_pickupWithTwoBooksIsReported(self):
        rows = without(good_rows(), "pickup\tKEEP") + [
            "pickup\tKEEP\t%s\t%s+%s" % (BOOK_NBT, BOOK_NBT, BOOK_NBT)]
        self.assertEqual(
            ["mob pickup gave 2 enchanted books in KEEP, expected one"],
            problems_of(rows))

    def test_pickupWithNoDropIsReported(self):
        rows = without(good_rows(), "pickup\tREPLACE") + ["pickup\tREPLACE\t%s\t" % BOOK_NBT]
        self.assertEqual(
            ["mob pickup gave 0 enchanted books in REPLACE, expected one"],
            problems_of(rows))

    def test_missingPickupIsReported(self):
        rows = without(good_rows(), "pickup\tREPLACE")
        self.assertEqual(["mob pickup row missing in REPLACE"], problems_of(rows))

    def test_otgTimeoutIsReportedWithItsMeasuredTime(self):
        rows = without(good_rows(), "otgsecs") + ["otgtimeout\t612\t480"]
        self.assertEqual(
            ["OTG world took 612 s, over its 480 s cap: its structures were not checked"],
            problems_of(rows))

    def test_otgWorldNotOpenedIsReported(self):
        rows = without(good_rows(), "otgsecs")
        self.assertEqual(["the OTG world was not opened and scanned"], problems_of(rows))

    def test_worldSummaryNamesCatchesContainersAndTime(self):
        lines = summary(record_of(good_rows()), SCRIPTS)
        self.assertIn("fishing catch KEEP: 2 catches, 2 ItemFishedEvent", lines)
        self.assertIn("containers REPLACE: 20 opened", lines)
        self.assertIn("OTG world opened and scanned in 120 s", lines)


class InfernalRowsTest(unittest.TestCase):
    def test_passingInfernalRowsHaveNoProblems(self):
        self.assertEqual([], problems_of())

    def test_summaryCountsInfernalKillsAndBooks(self):
        lines = summary(record_of(good_rows()), SCRIPTS)
        self.assertIn("infernal books REPLACE: 30 kills, 60 Ancient Books, 0 vanilla books",
                      lines)
        self.assertIn("infernal books KEEP: 30 kills, 0 Ancient Books, 60 vanilla books",
                      lines)

    def test_infernalTierWithTooFewKillsIsReported(self):
        rows = without(good_rows(), "infernal\tREPLACE\tbooks\t1\t")
        rows += ["infernal\tREPLACE\tbooks\t1\t3\t0"] * (INFERNAL_KILLS - 1)
        self.assertEqual(
            ["infernal REPLACE books tier 1: 9 kills, expected 10"], problems_of(rows))

    def test_infernalTierAppliedToWrongCountIsReported(self):
        rows = without(good_rows(), "infernal\tREMOVE\tpack\t2\t") + [
            "infernal\tREMOVE\tpack\t2\t3\t0"] * INFERNAL_KILLS
        self.assertEqual(
            ["infernal REMOVE pack tier 2: applied 3 modifiers, which is tier 1, not 2"],
            problems_of(rows))


    def test_replaceWithTooFewAncientBooksIsReported(self):
        rows = without(good_rows(), "infernaldrop\tREPLACE\tbooks\t3\t") + [
            "infernaldrop\tREPLACE\tbooks\t3\t%s\t29" % SHARPNESS_BOOK]
        self.assertEqual(
            ["infernal REPLACE books tier 3: 29 Ancient Books, expected 30"],
            problems_of(rows))

    def test_replaceWithVanillaBookIsReported(self):
        rows = good_rows() + ["infernaldrop\tREPLACE\tbooks\t1\t%s\t1" % ENCHANTED_BOOK]
        self.assertEqual(
            ["infernal REPLACE books tier 1: 1 vanilla enchanted books, expected none"],
            problems_of(rows))

    def test_removeWithAncientBookIsReported(self):
        rows = good_rows() + ["infernaldrop\tREMOVE\tbooks\t2\t%s\t1" % SHARPNESS_BOOK]
        self.assertEqual(
            ["infernal REMOVE books tier 2: 1 Ancient Books, expected none"], problems_of(rows))

    def test_infernalMobThatIsAChampionIsReported(self):
        rows = without(good_rows(), "infernal\tKEEP\tnobooks\t2\t")
        rows += ["infernal\tKEEP\tnobooks\t2\t6\t0"] * (INFERNAL_KILLS - 1)
        rows.append("infernal\tKEEP\tnobooks\t2\t6\t2")
        self.assertEqual(
            ["infernal KEEP nobooks tier 2: 1 of the mobs were champions, expected none"],
            problems_of(rows))

    def test_replaceWithTooManyAncientBooksIsReported(self):
        rows = good_rows() + ["infernaldrop\tREPLACE\tbooks\t2\t%s\t3" % SHARPNESS_BOOK]
        self.assertEqual(
            ["infernal REPLACE books tier 2: 23 Ancient Books, expected 20"], problems_of(rows))

    def test_keepWithWrongVanillaCountIsReported(self):
        rows = without(good_rows(), "infernaldrop\tKEEP\tbooks\t1\t") + [
            "infernaldrop\tKEEP\tbooks\t1\t%s\t9" % ENCHANTED_BOOK]
        self.assertEqual(
            ["infernal KEEP books tier 1: 9 vanilla enchanted books, expected 10"],
            problems_of(rows))

    def test_keepWithAncientBookIsReported(self):
        rows = good_rows() + ["infernaldrop\tKEEP\tbooks\t3\t%s\t1" % SHARPNESS_BOOK]
        self.assertEqual(
            ["infernal KEEP books tier 3: 1 Ancient Books, expected none"], problems_of(rows))

    def test_nobooksWithoutDropsIsReported(self):
        rows = without(good_rows(), "infernaldrop\tREPLACE\tnobooks\t2\t")
        self.assertEqual(
            ["infernal REPLACE nobooks tier 2: dropped nothing"], problems_of(rows))

    def test_nobooksWithBookIsReported(self):
        rows = good_rows() + ["infernaldrop\tKEEP\tnobooks\t1\t%s\t1" % ENCHANTED_BOOK]
        self.assertEqual(
            ["infernal KEEP nobooks tier 1: dropped a book (%s)" % ENCHANTED_BOOK],
            problems_of(rows))

    def test_packWithVanillaBookInRemoveIsReported(self):
        rows = good_rows() + ["infernaldrop\tREMOVE\tpack\t3\t%s\t1" % ENCHANTED_BOOK]
        self.assertEqual(
            ["infernal REMOVE pack tier 3: 1 vanilla enchanted books, expected none"],
            problems_of(rows))

    def test_packWithAncientBookInKeepIsReported(self):
        rows = good_rows() + ["infernaldrop\tKEEP\tpack\t1\t%s\t1" % SHARPNESS_BOOK]
        self.assertEqual(
            ["infernal KEEP pack tier 1: 1 Ancient Books, expected none"], problems_of(rows))

    def test_missingInfernalCaseIsReported(self):
        rows = without(good_rows(), "infernal\tKEEP\tnobooks")
        self.assertEqual(
            ["infernal KEEP nobooks tier 1: 0 kills, expected 10",
             "infernal KEEP nobooks tier 2: 0 kills, expected 10",
             "infernal KEEP nobooks tier 3: 0 kills, expected 10"],
            problems_of(rows))

    def test_carriedBookChangedIsReported(self):
        rows = without(good_rows(), "carried\tREPLACE") + [
            "carried\tREPLACE\t1\t%s\t%s" % (DROPPED_NBT, SHARPNESS_BOOK)]
        self.assertEqual(
            ["carried book changed in REPLACE: %s became %s"
             % (DROPPED_NBT, SHARPNESS_BOOK)],
            problems_of(rows))

    def test_droppedBookMissingIsReported(self):
        rows = without(good_rows(), "dropped\tREMOVE")
        self.assertEqual(["dropped book row missing in REMOVE"], problems_of(rows))

    def test_tossedBookChangedToNothingIsReported(self):
        rows = without(good_rows(), "tossed\tKEEP") + ["tossed\tKEEP\t2\t%s\t" % DROPPED_NBT]
        self.assertEqual(
            ["tossed book changed in KEEP: %s became nothing" % DROPPED_NBT],
            problems_of(rows))


class GenerationSpeedTest(unittest.TestCase):
    def record(self, **changes):
        values = dict(total_ns="1000000", scope_ns="40000", load_ns="10000",
                      populate_calls="288", disk_calls="40", closer_calls="288",
                      load_calls="288", tick_calls="20", targets_done="288", mode="REPLACE")
        values.update(changes)
        return "\n".join("%s\t%s" % item for item in values.items()) + "\ndone\n"

    def test_acceptsAtOrBelowTenPercent(self):
        self.assertEqual([], speed_record_problems(
            self.record(scope_ns="40000", load_ns="50909"), 0))

    def test_rejectsOverTenPercent(self):
        self.assertIn("overhead 11.11% exceeds 10%",
                      speed_record_problems(self.record(scope_ns="40000", load_ns="60000"), 0))

    def test_countsScopeAndLoadTogether(self):
        self.assertIn("overhead 11.11% exceeds 10%",
                      speed_record_problems(self.record(scope_ns="60000", load_ns="40000"), 0))

    def test_rejectsZeroPopulateCloserAndLoadCalls(self):
        self.assertEqual(["populate wrapper had zero calls", "closer wrapper had zero calls",
                          "load wrapper had zero calls"],
                         speed_record_problems(self.record(
                             populate_calls="0", closer_calls="0", load_calls="0"), 0))

    def test_rejectsMissingTargets(self):
        self.assertEqual(["completed 287 of 288 targets"],
                         speed_record_problems(self.record(targets_done="287"), 0))

    def test_rejectsBadTimeAndUnfinishedRun(self):
        self.assertEqual(["game exited with 1"], speed_record_problems(self.record(), 1))
        self.assertIn("invalid total or measured nanoseconds",
                      speed_record_problems(
                          self.record(total_ns="100", scope_ns="60", load_ns="40"), 0))

    def test_rejectsMissingTimingFields(self):
        self.assertIn("missing closer_calls", speed_record_problems("done\n", 0))

    def test_rejectsUnknownMode(self):
        self.assertEqual(["speed run mode was not REPLACE or OFF"],
                         speed_record_problems(self.record(mode="KEEP"), 0))

    def test_acceptsOffRunWhoseLoadStepIsNegligible(self):
        self.assertEqual([], speed_record_problems(
            self.record(mode="OFF", scope_ns="0", load_ns="5000"), 0))

    def test_rejectsOffRunWhoseLoadStepDoesWork(self):
        self.assertEqual(["load step took 2.04% with the option off, limit 1%"],
                         speed_record_problems(
                             self.record(mode="OFF", scope_ns="0", load_ns="20000"), 0))

    def test_summaryShowsTheTimingsAndOverhead(self):
        lines = speed_summary(self.record(total_ns="1000000000", scope_ns="30000000",
                                          load_ns="5000000"))
        self.assertIn("scope work: 30.0 ms", lines)
        self.assertIn("load work: 5.0 ms", lines)
        self.assertIn("targets generated: 288 of 288", lines)
        self.assertIn("overhead (scope plus load over generation without them): 3.63%, limit 10%",
                      lines)

    def test_summaryIsEmptyWithoutATimingRecord(self):
        self.assertEqual([], speed_summary(None))
        self.assertEqual([], speed_summary("done\n"))

    def test_summaryStatesTheLoadLimitForOffRunsOnly(self):
        timings = dict(total_ns="1000000000", scope_ns="0", load_ns="5000000")
        self.assertIn("load share of that generation: 0.503%",
                      speed_summary(self.record(**timings)))
        self.assertIn("load share of that generation: 0.503%, limit 1%",
                      speed_summary(self.record(mode="OFF", **timings)))


if __name__ == "__main__":
    unittest.main()
