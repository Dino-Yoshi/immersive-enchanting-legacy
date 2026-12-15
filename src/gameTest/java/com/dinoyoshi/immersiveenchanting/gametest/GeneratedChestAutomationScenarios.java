package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig.EnchantedBookLootMode;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Covers deferred conversion through real hopper ticks and the vanilla chest break path. */
final class GeneratedChestAutomationScenarios {

  private static final int OVERWORLD = 0;
  private static final int ROW = 1000;
  private static final int HOPPER_CHUNK = 1270;
  private static final int BREAK_CHUNK = 1272;
  private static final int CHEST_Y = GeneratedChestStandIns.CHEST_Y;
  private static final Pattern COUNT = Pattern.compile("Count:(\\d+)b,?");

  private GeneratedChestAutomationScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario(
            "generated-chest-automation-hopper", GeneratedChestAutomationScenarios::hopper),
        new Scenario(
            "generated-chest-automation-break", GeneratedChestAutomationScenarios::breakChest));
  }

  private static String hopper(Harness h) throws Exception {
    setup(h, HOPPER_CHUNK);
    try {
      int x = chestX(HOPPER_CHUNK);
      int z = chestZ();
      h.check(
          query(h, "hopper " + OVERWORLD + " " + HOPPER_CHUNK + " " + ROW).equals("placed"),
          "the real hopper was not placed");
      h.awaitTicks(24);
      String hopper = query(h, "hopperitems " + OVERWORLD + " " + HOPPER_CHUNK + " " + ROW);
      h.check(
          hopper.startsWith("0:{id:\"immersiveenchanting:ancient_book\"")
              && !hopper.contains("minecraft:enchanted_book"),
          "the first pulled book was not converted before transfer: " + hopper);
      String rollsAfterPull = query(h, "rolls current");
      h.check(
          rollsAfterPull.equals("dungeon=1 deferred=1"),
          "hopper access did not consume exactly one fill: " + rollsAfterPull);
      h.runServerCommand(String.format("setblock %d %d %d air", x, CHEST_Y - 1, z));
      String inserted = query(h, "insertbook " + OVERWORLD + " " + HOPPER_CHUNK + " " + ROW);
      String withBook = GeneratedChestSafetyScenarios.exactAt(h, OVERWORLD, x, z);
      h.check(
          withBook.contains(inserted),
          "the player-inserted vanilla book was not stored: " + withBook);
      h.awaitTicks(24);
      String repeated = GeneratedChestSafetyScenarios.exactAt(h, OVERWORLD, x, z);
      h.check(withBook.equals(repeated), "hopper-free ticks changed the inserted book or chest");
      assertRolls(h, 1);
      return "pull hopper received converted book; later inserted vanilla book stayed exact";
    } finally {
      restore(h);
    }
  }

  private static String breakChest(Harness h) throws Exception {
    setup(h, BREAK_CHUNK);
    try {
      int x = chestX(BREAK_CHUNK);
      int z = chestZ();
      String baseline = query(h, "baseline " + OVERWORLD + " " + BREAK_CHUNK + " " + ROW);
      h.runServerCommand(String.format("setblock %d %d %d air 0 destroy", x, CHEST_Y, z));
      String air = query(h, "at " + OVERWORLD + " " + x + " " + z);
      h.check(air.equals("none"), "the vanilla break command did not remove the chest: " + air);
      String drops = query(h, "drops " + OVERWORLD + " " + BREAK_CHUNK + " " + ROW);
      h.check(
          drops.contains("immersiveenchanting:ancient_book")
              && !drops.contains("minecraft:enchanted_book"),
          "breaking did not roll and convert before spilling: " + drops);
      h.check(
          drops.contains(stackDataAt(baseline, 2)) && drops.contains(stackDataAt(baseline, 4)),
          "breaking changed an existing full stack: " + drops);
      h.check(
          drops.contains("id:\"minecraft:diamond\""),
          "the normal loot table did not roll as a positive control: " + drops);
      h.check(
          !drops.contains("biblioclasm"), "the no-player break unexpectedly received player luck");
      h.awaitTicks(24);
      String later = query(h, "drops " + OVERWORLD + " " + BREAK_CHUNK + " " + ROW);
      h.check(
          totals(drops).equals(totals(later)),
          "a spilled stack changed after the break: " + drops + " then " + later);
      assertRolls(h, 1);
      return "vanilla break rolled, converted, and spilled full stacks unchanged";
    } finally {
      restore(h);
    }
  }

  /** Counts per stack, so two spilled stacks of one item that merge on the ground are equal. */
  private static Map<String, Integer> totals(String drops) {
    Map<String, Integer> totals = new TreeMap<>();
    for (String stack : drops.split(";")) {
      Matcher count = COUNT.matcher(stack);
      int size = count.find() ? Integer.parseInt(count.group(1)) : 1;
      totals.merge(COUNT.matcher(stack).replaceFirst(""), size, Integer::sum);
    }
    return totals;
  }

  private static void setup(Harness h, int chunkX) throws Exception {
    query(h, "rolls reset");
    GeneratedChestScenarios.setOption(h, true);
    GeneratedChestScenarios.setMode(h, EnchantedBookLootMode.REPLACE);
    query(h, "plan " + OVERWORLD + " " + chunkX + " " + ROW + " LOW MIXED_LOOT");
    String request = GeneratedChestScenarios.request(h, chunkX);
    h.check(
        request.contains("deferredRolls=0"), "generation rolled loot before access: " + request);
    String counts = GeneratedChestScenarios.counts(h, chunkX);
    h.check(
        GeneratedChestScenarios.callsOf(counts, "low") > 0,
        "the stand-in generator did not run: " + counts);
  }

  private static void restore(Harness h) throws Exception {
    GeneratedChestScenarios.setOption(h, true);
    GeneratedChestScenarios.setMode(h, EnchantedBookLootMode.REPLACE);
  }

  private static String query(Harness h, String args) throws Exception {
    String result = GeneratedChestScenarios.query(h, args);
    h.check(!result.startsWith("error"), "generated chest command failed: " + result);
    return result;
  }

  private static void assertRolls(Harness h, int count) throws Exception {
    String result = query(h, "rolls current");
    h.check(
        result.equals("dungeon=" + count + " deferred=" + count),
        "unexpected loot table roll counts: " + result);
  }

  private static int chestX(int chunkX) {
    return chunkX * 16 + GeneratedChestStandIns.Point.LOW.offset;
  }

  private static int chestZ() {
    return ROW * 16 + 2;
  }

  private static String stackAt(String snapshot, int slot) {
    for (String stack : snapshot.split(";")) {
      if (stack.startsWith(slot + ":")) {
        return stack;
      }
    }
    return "";
  }

  private static String stackDataAt(String snapshot, int slot) {
    String stack = stackAt(snapshot, slot);
    return stack.isEmpty() ? "" : stack.substring(stack.indexOf(':') + 1);
  }
}
