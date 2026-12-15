package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig.EnchantedBookLootMode;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** First-fill behavior for ordinary generated chests that contain both items and a loot table. */
final class GeneratedChestDeferredScenarios {

  private static final int OVERWORLD = 0;
  private static final int ROW = 1000;
  private static final int REPLACE_CHUNK = 1200;
  private static final int REMOVE_CHUNK = 1202;
  private static final int KEEP_CHUNK = 1204;
  private static final int OFF_CHUNK = 1206;
  private static final int PLAYER_CHUNK = 1208;
  private static final int FULL_CHUNK = 1210;
  private static final int UNMARKED_CHUNK = 1214;
  private static final int COMPARATOR_CHUNK = 1216;
  private static final int NESTED_CHUNK = 1218;
  private static final int DIFFERENT_TABLE_CHUNK = 1220;
  private static final int UNMARKED_CONTROL_CHUNK = 1212;

  private GeneratedChestDeferredScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario("generated-chest-deferred-replace", GeneratedChestDeferredScenarios::replace),
        new Scenario("generated-chest-deferred-remove", GeneratedChestDeferredScenarios::remove),
        new Scenario(
            "generated-chest-deferred-keep-consumes", GeneratedChestDeferredScenarios::keep),
        new Scenario(
            "generated-chest-deferred-option-off-consumes",
            GeneratedChestDeferredScenarios::optionOff),
        new Scenario(
            "generated-chest-deferred-player-luck", GeneratedChestDeferredScenarios::playerLuck),
        new Scenario(
            "generated-chest-deferred-normal-loot-has-priority",
            GeneratedChestDeferredScenarios::normalLootHasPriority),
        new Scenario(
            "generated-chest-deferred-comparator-access",
            GeneratedChestDeferredScenarios::comparatorAccess),
        new Scenario(
            "generated-chest-deferred-nested-consumed-record",
            GeneratedChestDeferredScenarios::nestedConsumedRecord),
        new Scenario(
            "generated-chest-deferred-unmarked-stays-unmarked",
            GeneratedChestDeferredScenarios::unmarkedStaysUnmarked),
        new Scenario(
            "generated-chest-deferred-different-table",
            GeneratedChestDeferredScenarios::differentTable));
  }

  static List<Scenario> noSme() {
    return Collections.singletonList(
        new Scenario("generated-chest-deferred-no-sme", GeneratedChestDeferredScenarios::replace));
  }

  private static String replace(Harness h) throws Exception {
    setup(h, REPLACE_CHUNK);
    try {
      String after = open(h, REPLACE_CHUNK);
      assertDeferredRollCount(h, 1);
      h.check(
          after.contains("ancient_book+minecraft:sharpness")
              && after.contains("ancient_book+minecraft:protection"),
          "the original book was not replaced: " + after);
      h.check(
          after.contains("ancient_book+minecraft:looting")
              && after.contains("ancient_book+minecraft:unbreaking"),
          "normal loot did not roll through the wrapper: " + after);
      h.check(!after.contains("enchanted_book"), "a vanilla book remained: " + after);
      String baseline = baseline(h, REPLACE_CHUNK);
      String exact = exact(h, REPLACE_CHUNK);
      h.check(
          stackAt(baseline, 2).equals(stackAt(exact, 2))
              && stackAt(baseline, 4).equals(stackAt(exact, 4)),
          "an existing Ancient Book or unrelated item changed: " + exact);
      h.check(stackAt(exact, 3).isEmpty(), "the empty-enchantment book remained: " + exact);
      h.check(
          count(after, "ancient_book+minecraft:sharpness") == 2,
          "the normal Ancient Book loot was lost: " + after);
      String repeated = open(h, REPLACE_CHUNK);
      h.check(exact.equals(exact(h, REPLACE_CHUNK)), "repeat access changed chest contents");
      h.check(repeated.equals(after), "repeat access duplicated or changed visible loot");
      assertDeferredRollCount(h, 1);
      return after;
    } finally {
      restore(h);
    }
  }

  private static String comparatorAccess(Harness h) throws Exception {
    GeneratedChestScenarios.query(h, "rolls reset");
    GeneratedChestScenarios.setOption(h, true);
    GeneratedChestScenarios.setMode(h, EnchantedBookLootMode.REPLACE);
    GeneratedChestScenarios.query(
        h, "plan " + OVERWORLD + " " + COMPARATOR_CHUNK + " " + ROW + " LOW MIXED_LOOT");
    String request = GeneratedChestScenarios.requestKeepingComparator(h, COMPARATOR_CHUNK);
    h.check(
        request.contains("deferredTable=" + LootRig.DEFERRED)
            && request.contains("deferredRolls=0"),
        "the chest was not pending at provider return: " + request);
    String comparator =
        GeneratedChestScenarios.query(
            h, "comparator " + OVERWORLD + " " + COMPARATOR_CHUNK + " " + ROW);
    h.check(
        comparator.contains("blockedNow=false") && comparator.contains("table=none"),
        "the accessible comparator did not read the chest: " + comparator);
    assertDeferredRollCount(h, 1);
    String after = open(h, COMPARATOR_CHUNK);
    assertDeferredRollCount(h, 1);
    h.check(
        GeneratedChestScenarios.query(h, "rolltrace")
                .contains("BlockRedstoneComparator.calculateInputStrength")
            && GeneratedChestScenarios.query(h, "rolltrace")
                .contains("BlockChest.getComparatorInputOverride"),
        "the diagnostic roll did not originate from comparator update: "
            + GeneratedChestScenarios.query(h, "rolltrace"));
    h.check(
        after.contains("ancient_book+minecraft:sharpness"),
        "the first comparator-triggered roll did not convert the original book: " + after);
    return after;
  }

  private static String nestedConsumedRecord(Harness h) throws Exception {
    GeneratedChestScenarios.query(h, "rolls reset");
    GeneratedChestScenarios.setOption(h, true);
    GeneratedChestScenarios.setMode(h, EnchantedBookLootMode.REPLACE);
    int innerChunk = NESTED_CHUNK + 1;
    GeneratedChestScenarios.query(
        h, "plan " + OVERWORLD + " " + innerChunk + " " + ROW + " LOW MIXED_LOOT");
    GeneratedChestScenarios.query(
        h,
        "plan "
            + OVERWORLD
            + " "
            + NESTED_CHUNK
            + " "
            + ROW
            + " LOW NEST_ACCESS "
            + innerChunk
            + " "
            + ROW);
    GeneratedChestScenarios.request(h, NESTED_CHUNK);
    String innerCounts = GeneratedChestScenarios.counts(h, innerChunk);
    h.check(
        GeneratedChestScenarios.callsOf(innerCounts, "low") >= 1
            && innerCounts.contains("nestedLoadedInOuterScope=true"),
        "the real nested generator did not leave its chest for the outer close: " + innerCounts);
    int lateBookSlot = Integer.parseInt(innerCounts.split("lateBookSlot=")[1].split(" ")[0]);
    String beforeOuterClose = baseline(h, innerChunk);
    String afterOuterClose =
        GeneratedChestSafetyScenarios.exactAt(
            h, OVERWORLD, innerChunk * 16 + GeneratedChestStandIns.Point.LOW.offset, ROW * 16 + 2);
    h.check(
        beforeOuterClose.equals(afterOuterClose),
        "the outer close changed the consumed inner chest or player book: " + afterOuterClose);
    h.check(
        stackAt(beforeOuterClose, lateBookSlot).contains("minecraft:enchanted_book"),
        "the inner stand-in did not insert a vanilla book after opening: " + beforeOuterClose);
    String outerControl = GeneratedChestScenarios.chests(h, NESTED_CHUNK);
    h.check(
        outerControl.contains("ancient_book+minecraft:sharpness")
            && outerControl.contains("ancient_book+minecraft:protection"),
        "the outer control chest was not converted: " + outerControl);
    assertDeferredRollCount(h, 1);
    return "inner " + beforeOuterClose + "; outer " + outerControl;
  }

  private static String remove(Harness h) throws Exception {
    setup(h, REMOVE_CHUNK);
    try {
      GeneratedChestScenarios.setMode(h, EnchantedBookLootMode.REMOVE);
      String after = open(h, REMOVE_CHUNK);
      assertDeferredRollCount(h, 1);
      String baseline = baseline(h, REMOVE_CHUNK);
      String exact = exact(h, REMOVE_CHUNK);
      h.check(stackAt(exact, 0).isEmpty(), "REMOVE kept the original book: " + exact);
      h.check(stackAt(exact, 3).isEmpty(), "REMOVE kept the empty-enchantment book: " + exact);
      h.check(
          stackAt(baseline, 2).equals(stackAt(exact, 2))
              && stackAt(baseline, 4).equals(stackAt(exact, 4)),
          "REMOVE changed existing Ancient or unrelated items: " + exact);
      h.check(
          count(after, ":diamond") == 2 && stackAt(exact, 4).contains("minecraft:diamond"),
          "REMOVE lost the deterministic rolled diamond or changed the original: " + exact);
      String repeated = open(h, REMOVE_CHUNK);
      h.check(exact.equals(exact(h, REMOVE_CHUNK)), "repeat REMOVE changed chest contents");
      h.check(repeated.equals(after), "repeat REMOVE changed visible loot");
      assertDeferredRollCount(h, 1);
      return after;
    } finally {
      restore(h);
    }
  }

  private static String keep(Harness h) throws Exception {
    setup(h, KEEP_CHUNK);
    try {
      GeneratedChestScenarios.setMode(h, EnchantedBookLootMode.KEEP);
      String first = open(h, KEEP_CHUNK);
      assertDeferredRollCount(h, 1);
      String baseline = baseline(h, KEEP_CHUNK);
      String firstExact = exact(h, KEEP_CHUNK);
      h.check(
          preservedSlots(baseline, firstExact, 0, 2, 3, 4),
          "KEEP changed an original complete stack on first access: " + firstExact);
      GeneratedChestScenarios.setMode(h, EnchantedBookLootMode.REPLACE);
      String second = open(h, KEEP_CHUNK);
      h.check(
          firstExact.equals(exact(h, KEEP_CHUNK)),
          "a consumed KEEP attempt changed original stacks after settings changed: " + second);
      assertDeferredRollCount(h, 1);
      return second;
    } finally {
      restore(h);
    }
  }

  private static String optionOff(Harness h) throws Exception {
    setup(h, OFF_CHUNK);
    try {
      GeneratedChestScenarios.setOption(h, false);
      String first = open(h, OFF_CHUNK);
      assertDeferredRollCount(h, 1);
      String baseline = baseline(h, OFF_CHUNK);
      String firstExact = exact(h, OFF_CHUNK);
      h.check(
          preservedSlots(baseline, firstExact, 0, 2, 3, 4),
          "option-off changed an original complete stack: " + firstExact);
      GeneratedChestScenarios.setOption(h, true);
      String second = open(h, OFF_CHUNK);
      h.check(
          firstExact.equals(exact(h, OFF_CHUNK)),
          "an option-off attempt changed original stacks after settings changed: " + second);
      assertDeferredRollCount(h, 1);
      return second;
    } finally {
      restore(h);
    }
  }

  private static String playerLuck(Harness h) throws Exception {
    setup(h, PLAYER_CHUNK);
    try {
      String result =
          GeneratedChestScenarios.query(
              h, "openplayer " + OVERWORLD + " " + PLAYER_CHUNK + " " + ROW);
      h.check(result.contains("biblioclasm"), "the loot context lost player luck: " + result);
      String[] luck = result.substring(result.lastIndexOf(" luck=") + 6).split("/");
      h.check(luck.length == 2 && luck[0].equals(luck[1]), "the player luck changed: " + result);
      assertDeferredRollCount(h, 1);
      return result;
    } finally {
      restore(h);
    }
  }

  private static String normalLootHasPriority(Harness h) throws Exception {
    GeneratedChestScenarios.query(h, "rolls reset");
    GeneratedChestScenarios.setOption(h, true);
    GeneratedChestScenarios.setMode(h, EnchantedBookLootMode.REPLACE);
    try {
      GeneratedChestScenarios.query(
          h, "plan " + OVERWORLD + " " + FULL_CHUNK + " " + ROW + " LOW MIXED_FULL");
      GeneratedChestScenarios.request(h, FULL_CHUNK);
      String before = GeneratedChestScenarios.query(h, "loot 0 " + FULL_CHUNK + " " + ROW);
      h.check(
          before.contains("immersiveenchanting:deferred_full"),
          "the full test chest rolled during generation: " + before);
      String baseline = baseline(h, FULL_CHUNK);
      String after = open(h, FULL_CHUNK);
      String exact = exact(h, FULL_CHUNK);
      h.check(
          stackAt(baseline, 0).equals(stackAt(exact, 0)),
          "the original book changed despite having no post-roll room: " + exact);
      h.check(
          count(after, "diamond") == 26,
          "normal loot did not fill all 26 empty slots first: " + after);
      String repeated = open(h, FULL_CHUNK);
      h.check(exact.equals(exact(h, FULL_CHUNK)), "repeat access changed the full chest");
      h.check(repeated.equals(after), "repeat access changed the full chest contents");
      return after;
    } finally {
      restore(h);
    }
  }

  private static String unmarkedStaysUnmarked(Harness h) throws Exception {
    GeneratedChestScenarios.query(h, "rolls reset");
    GeneratedChestScenarios.setOption(h, false);
    GeneratedChestScenarios.setMode(h, EnchantedBookLootMode.REPLACE);
    try {
      GeneratedChestScenarios.query(
          h, "plan " + OVERWORLD + " " + UNMARKED_CHUNK + " " + ROW + " LOW MIXED_LOOT");
      String request = GeneratedChestScenarios.request(h, UNMARKED_CHUNK);
      h.check(
          request.contains("deferredTable=" + LootRig.DEFERRED)
              && request.contains("deferredRolls=0"),
          "the unmarked chest rolled eagerly: " + request);
      String baseline = baseline(h, UNMARKED_CHUNK);
      assertDeferredRollCount(h, 0);
      GeneratedChestScenarios.setOption(h, true);
      String after = open(h, UNMARKED_CHUNK);
      h.check(
          preservedSlots(baseline, exact(h, UNMARKED_CHUNK), 0, 2, 3, 4),
          "enabling the option marked an old unmarked chest: " + after);
      assertDeferredRollCount(h, 1);
      setup(h, UNMARKED_CONTROL_CHUNK);
      String control = open(h, UNMARKED_CONTROL_CHUNK);
      h.check(
          control.contains("ancient_book+minecraft:sharpness")
              && control.contains("ancient_book+minecraft:protection")
              && !control.contains("enchanted_book"),
          "the option-on control chest was not converted: " + control);
      return after;
    } finally {
      restore(h);
    }
  }

  private static String differentTable(Harness h) throws Exception {
    setup(h, DIFFERENT_TABLE_CHUNK);
    try {
      String changedTable =
          GeneratedChestScenarios.query(
              h,
              "retable "
                  + OVERWORLD
                  + " "
                  + DIFFERENT_TABLE_CHUNK
                  + " "
                  + ROW
                  + " minecraft:chests/stronghold_crossing");
      h.check(
          changedTable.contains("stronghold_crossing"),
          "the test chest was not assigned the alternate table: " + changedTable);
      String baseline = baseline(h, DIFFERENT_TABLE_CHUNK);
      String after = open(h, DIFFERENT_TABLE_CHUNK);
      String exact = exact(h, DIFFERENT_TABLE_CHUNK);
      h.check(
          stackAt(baseline, 0).equals(stackAt(exact, 0)),
          "a chest assigned a different table had its pre-placed book converted: " + exact);
      h.check(
          GeneratedChestScenarios.query(
                  h, "loot " + OVERWORLD + " " + DIFFERENT_TABLE_CHUNK + " " + ROW)
              .equals("none"),
          "the alternate table did not fill normally: " + after);
      return after;
    } finally {
      restore(h);
    }
  }

  private static void setup(Harness h, int chunkX) throws Exception {
    GeneratedChestScenarios.query(h, "rolls reset");
    GeneratedChestScenarios.setOption(h, true);
    GeneratedChestScenarios.setMode(h, EnchantedBookLootMode.REPLACE);
    GeneratedChestScenarios.query(
        h, "plan " + OVERWORLD + " " + chunkX + " " + ROW + " LOW MIXED_LOOT");
    String request = GeneratedChestScenarios.request(h, chunkX);
    String counts = GeneratedChestScenarios.counts(h, chunkX);
    h.check(
        GeneratedChestScenarios.callsOf(counts, "low") >= 1,
        "the low stand-in did not run: " + counts);
    h.check(
        request.contains("deferredTable=" + LootRig.DEFERRED)
            && request.contains("deferredRolls=0"),
        "generation eagerly rolled before provider return: " + request);
    assertDeferredRollCount(h, 0);
  }

  private static String open(Harness h, int chunkX) throws Exception {
    return GeneratedChestScenarios.query(h, "open " + OVERWORLD + " " + chunkX + " " + ROW);
  }

  private static String baseline(Harness h, int chunkX) throws Exception {
    return GeneratedChestScenarios.query(h, "baseline 0 " + chunkX + " " + ROW);
  }

  private static String exact(Harness h, int chunkX) throws Exception {
    int chestX = chunkX * 16 + GeneratedChestStandIns.Point.LOW.offset;
    int chestZ = ROW * 16 + 2;
    return GeneratedChestSafetyScenarios.exactAt(h, OVERWORLD, chestX, chestZ);
  }

  private static String stackAt(String snapshot, int index) {
    for (String stack : snapshot.split(";")) {
      if (stack.startsWith(index + ":")) {
        return stack;
      }
    }
    return "";
  }

  private static boolean preservedSlots(String before, String after, int... slots) {
    for (int slot : slots) {
      if (!stackAt(before, slot).equals(stackAt(after, slot))) {
        return false;
      }
    }
    return true;
  }

  private static int count(String text, String substring) {
    int count = 0;
    int from = 0;
    while ((from = text.indexOf(substring, from)) >= 0) {
      count++;
      from += substring.length();
    }
    return count;
  }

  private static void assertDeferredRollCount(Harness h, int expected) throws Exception {
    String rolls = GeneratedChestScenarios.query(h, "rolls current");
    if (!rolls.contains("deferred=" + expected)) {
      String trace = GeneratedChestScenarios.query(h, "rolltrace");
      h.check(false, "unexpected deferred test table roll count: " + rolls + " trace=" + trace);
    }
  }

  private static void restore(Harness h) throws Exception {
    GeneratedChestScenarios.setOption(h, true);
    GeneratedChestScenarios.setMode(h, EnchantedBookLootMode.REPLACE);
  }
}
