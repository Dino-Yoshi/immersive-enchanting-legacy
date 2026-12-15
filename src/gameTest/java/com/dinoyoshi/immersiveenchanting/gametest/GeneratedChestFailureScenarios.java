package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig.EnchantedBookLootMode;
import java.util.Arrays;
import java.util.List;

/** Checks one-shot deferred-fill hooks against exact chest contents. */
final class GeneratedChestFailureScenarios {

  private static final int ROW = 1000;
  private static final int THROW_CHUNK = 1222;
  private static final int MUTATE_CHUNK = 1226;
  private static final int REPLACE_CHUNK = 1230;
  private static final int REENTER_CHUNK = 1234;
  private static final int WRONG_WORLD_CHUNK = 1238;
  private static final int OFF_THREAD_CHUNK = 1242;
  private static final int UNROLLED_CHUNK = 1246;

  private GeneratedChestFailureScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario(
            "generated-chest-failure-roll-throws", GeneratedChestFailureScenarios::rollThrows),
        new Scenario(
            "generated-chest-failure-captured-book-changes",
            GeneratedChestFailureScenarios::capturedBookChanges),
        new Scenario(
            "generated-chest-failure-tile-replaced", GeneratedChestFailureScenarios::tileReplaced),
        new Scenario(
            "generated-chest-failure-reentrant-fill",
            GeneratedChestFailureScenarios::reentrantFill),
        new Scenario(
            "generated-chest-failure-wrong-world",
            h -> guardedFill(h, "wrong-world", WRONG_WORLD_CHUNK)),
        new Scenario(
            "generated-chest-failure-off-thread",
            h -> guardedFill(h, "off-thread", OFF_THREAD_CHUNK)),
        new Scenario(
            "generated-chest-failure-unrolled-table",
            h -> guardedFill(h, "unrolled", UNROLLED_CHUNK)));
  }

  private static String rollThrows(Harness h) throws Exception {
    String before = setup(h, THROW_CHUNK);
    try {
      arm(h, "throw", THROW_CHUNK);
      String failed = query(h, "openresult", THROW_CHUNK);
      String afterFailure = exact(h, THROW_CHUNK);
      h.check(
          failed.contains("threw=IllegalStateException"),
          "the roll error did not propagate: " + failed);
      h.check(before.equals(afterFailure), "the failed roll changed a full stack: " + afterFailure);
      String retry = query(h, "openresult", THROW_CHUNK);
      h.check(retry.contains("threw=none"), "the consumed attempt threw again: " + retry);
      h.check(
          afterFailure.equals(exact(h, THROW_CHUNK)),
          "retry changed the chest: " + exact(h, THROW_CHUNK));
      assertRolls(h, 1);
      return "the first fill propagated its error; retry retained the original full stacks";
    } finally {
      restore(h);
    }
  }

  private static String capturedBookChanges(Harness h) throws Exception {
    String before = setup(h, MUTATE_CHUNK);
    try {
      arm(h, "mutate", MUTATE_CHUNK);
      String filled = query(h, "openresult", MUTATE_CHUNK);
      String after = exact(h, MUTATE_CHUNK);
      h.check(filled.contains("threw=none"), "the normal fill failed: " + filled);
      h.check(
          !slot(before, 0).equals(slot(after, 0)),
          "the hook did not change the original slot: " + after);
      h.check(
          slot(after, 0).equals("0:" + query(h, "failureexpected", MUTATE_CHUNK)),
          "the changed full stack was converted: " + after);
      h.check(
          filled.contains("ancient_book+minecraft:looting"),
          "normal loot was not processed: " + filled);
      assertRolls(h, 1);
      return "the changed captured book stayed full-stack equal while normal loot filled";
    } finally {
      restore(h);
    }
  }

  private static String tileReplaced(Harness h) throws Exception {
    String before = setup(h, REPLACE_CHUNK);
    try {
      arm(h, "replace", REPLACE_CHUNK);
      String filled = query(h, "openresult", REPLACE_CHUNK);
      String live = exact(h, REPLACE_CHUNK);
      h.check(filled.contains("threw=none"), "the detached fill failed: " + filled);
      h.check("none".equals(live), "the replacement tile inherited stacks: " + live);
      String detached = query(h, "failuredetached", REPLACE_CHUNK);
      h.check(
          slot(before, 0).equals(slot(detached, 0)),
          "the replaced tile's captured book was converted: " + detached);
      assertRolls(h, 1);
      return "the replaced tile kept its original book and the new tile stayed empty";
    } finally {
      restore(h);
    }
  }

  private static String reentrantFill(Harness h) throws Exception {
    setup(h, REENTER_CHUNK);
    try {
      arm(h, "reenter", REENTER_CHUNK);
      String filled = query(h, "openresult", REENTER_CHUNK);
      String after = exact(h, REENTER_CHUNK);
      h.check(filled.contains("threw=none"), "the reentrant fill failed: " + filled);
      h.check(
          filled.contains("ancient_book+minecraft:sharpness"),
          "the original was not converted: " + filled);
      h.check(
          countItemsWithTag(after, "lvl:1s,id:0s}") == 1,
          "the original Protection book is not there exactly once: " + after + " filled=" + filled);
      h.check(!filled.contains("enchanted_book"), "a vanilla book remained: " + filled);
      String repeated = query(h, "openresult", REENTER_CHUNK);
      h.check(repeated.contains("threw=none"), "repeat access failed: " + repeated);
      h.check(
          after.equals(exact(h, REENTER_CHUNK)),
          "reentrant output changed on repeat: " + exact(h, REENTER_CHUNK));
      assertRolls(h, 2);
      return "reentrant fill and repeat access produced stable converted output";
    } finally {
      restore(h);
    }
  }

  private static String guardedFill(Harness h, String guard, int chunk) throws Exception {
    String before = setup(h, chunk);
    try {
      String result = query(h, "failureguard " + guard, chunk);
      String after = exact(h, chunk);
      h.check(
          result.equals("guard=" + guard + " threw=none"),
          "guarded wrapper call failed: " + result);
      h.check(
          slot(before, 0).equals(slot(after, 0)),
          "the rejected attempt changed the original full stack: " + after);
      h.check(
          after.contains("minecraft:diamond"),
          "normal loot did not fill after the guard: " + after);
      h.check(after.contains("ancient_book"), "normal wrapper output was not converted: " + after);
      // A direct call on a chest that still has its table rolls again when it reads a slot.
      int rolls = "unrolled".equals(guard) ? 2 : 1;
      assertRolls(h, rolls);
      String repeated = query(h, "openresult", chunk);
      h.check(
          repeated.contains("threw=none"),
          "later access failed after a rejected attempt: " + repeated);
      h.check(
          after.equals(exact(h, chunk)),
          "a rejected attempt was retried on later access: " + exact(h, chunk));
      assertRolls(h, rolls);
      return guard + " preserved the original full stack and allowed normal loot";
    } finally {
      restore(h);
    }
  }

  private static String setup(Harness h, int chunk) throws Exception {
    query(h, "rolls reset");
    GeneratedChestScenarios.setOption(h, true);
    GeneratedChestScenarios.setMode(h, EnchantedBookLootMode.REPLACE);
    query(h, "plan 0 " + chunk + " " + ROW + " LOW MIXED_LOOT");
    String request = query(h, "request 0 " + chunk + " " + ROW);
    h.check(
        request.contains("threw=none") && request.contains("deferredTable=" + LootRig.DEFERRED),
        "generation did not leave a marked chest: " + request);
    String baseline = query(h, "baseline 0 " + chunk + " " + ROW);
    assertConvertedControl(h, chunk + 2);
    query(h, "rolls reset");
    return baseline;
  }

  private static void assertConvertedControl(Harness h, int chunk) throws Exception {
    query(h, "rolls reset");
    query(h, "plan 0 " + chunk + " " + ROW + " LOW MIXED_LOOT");
    String request = query(h, "request 0 " + chunk + " " + ROW);
    h.check(
        request.contains("deferredTable=" + LootRig.DEFERRED),
        "the control was not marked: " + request);
    String filled = query(h, "openresult", chunk);
    h.check(filled.contains("threw=none"), "the control fill failed: " + filled);
    h.check(
        filled.contains("ancient_book+minecraft:sharpness"),
        "the control did not convert: " + filled);
  }

  private static void arm(Harness h, String action, int chunk) throws Exception {
    String reply = query(h, "failurehook " + action + " 0 " + chunk + " " + ROW);
    h.check(reply.equals("armed=" + action), "the hook was not armed: " + reply);
  }

  private static String query(Harness h, String command, int chunk) throws Exception {
    return GeneratedChestScenarios.query(h, command + " 0 " + chunk + " " + ROW);
  }

  private static String query(Harness h, String args) throws Exception {
    return GeneratedChestScenarios.query(h, args);
  }

  private static String exact(Harness h, int chunk) throws Exception {
    return GeneratedChestSafetyScenarios.exactAt(
        h, 0, chunk * 16 + GeneratedChestStandIns.Point.LOW.offset, ROW * 16 + 2);
  }

  private static String slot(String snapshot, int index) {
    for (String value : snapshot.split(";")) {
      if (value.startsWith(index + ":")) {
        return value;
      }
    }
    return "";
  }

  private static int countItemsWithTag(String snapshot, String tag) {
    int total = 0;
    for (String stack : snapshot.split(";")) {
      if (stack.contains(tag)) {
        int start = stack.indexOf("Count:") + "Count:".length();
        int end = stack.indexOf('b', start);
        total += Integer.parseInt(stack.substring(start, end));
      }
    }
    return total;
  }

  private static void assertRolls(Harness h, int expected) throws Exception {
    String rolls = GeneratedChestScenarios.query(h, "rolls current");
    h.check(
        rolls.equals("dungeon=" + expected + " deferred=" + expected),
        "unexpected deferred roll count: " + rolls);
  }

  private static void restore(Harness h) throws Exception {
    LootRig.clearDeferredHook();
    GeneratedChestScenarios.setOption(h, true);
    GeneratedChestScenarios.setMode(h, EnchantedBookLootMode.REPLACE);
  }
}
