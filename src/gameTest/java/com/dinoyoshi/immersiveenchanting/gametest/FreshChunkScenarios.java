package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig.EnchantedBookLootMode;
import com.dinoyoshi.immersiveenchanting.loot.FreshChunks;
import java.util.Arrays;
import java.util.List;

/**
 * Containers of chunks that generate with no population scope open. A stand-in fills a chest on the
 * chunk's load event, which the mod's load step must convert. Each scenario switches the option or
 * the mode, then sets them back.
 */
final class FreshChunkScenarios {

  private static final int OVERWORLD = 0;
  private static final int ROW = 1000;
  private static final String FRESH_POINT = "GENERATED";
  private static final String LATE_POINT = "LATE";
  private static final String POST_POINT = "POST";
  private static final String FRESH_COUNT = "generated";
  private static final String VANILLA_BOOK = "enchanted_book";
  private static final String ANCIENT_BOOK = "ancient_book";
  private static final String ANCIENT_SHARPNESS = "ancient_book+minecraft:sharpness";
  private static final String ANCIENT_PROTECTION = "ancient_book+minecraft:protection";

  private FreshChunkScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario("generated-chest-fresh-chunk-replace", FreshChunkScenarios::replace),
        new Scenario("generated-chest-fresh-chunk-remove", FreshChunkScenarios::remove),
        new Scenario("generated-chest-fresh-chunk-keep", FreshChunkScenarios::keep),
        new Scenario("generated-chest-fresh-chunk-option-off", FreshChunkScenarios::optionOff),
        new Scenario("generated-chest-fresh-chunk-from-disk", FreshChunkScenarios::fromDisk),
        new Scenario("generated-chest-fresh-chunk-late-replace", FreshChunkScenarios::lateReplace),
        new Scenario("generated-chest-fresh-chunk-late-off", FreshChunkScenarios::lateOff),
        new Scenario(
            "generated-chest-fresh-chunk-after-populate", FreshChunkScenarios::afterPopulate),
        new Scenario(
            "generated-chest-fresh-chunk-nested-populate", FreshChunkScenarios::nestedPopulate));
  }

  /** The chest of a fresh chunk ends with two Ancient Books, not the vanilla book. */
  private static String replace(Harness h) throws Exception {
    setOption(h, true);
    setMode(h, EnchantedBookLootMode.REPLACE);
    try {
      int chunkX = 1300;
      plan(h, chunkX);
      GeneratedChestScenarios.request(h, chunkX);
      checkFilled(h, chunkX);
      String chests = GeneratedChestScenarios.chests(h, chunkX);
      h.check(isConverted(chests), "the fresh chunk's chest was not converted: " + chests);
      return chests;
    } finally {
      restore(h);
    }
  }

  /** With REMOVE the vanilla book is deleted from the fresh chunk's chest. */
  private static String remove(Harness h) throws Exception {
    setOption(h, true);
    setMode(h, EnchantedBookLootMode.REMOVE);
    try {
      int chunkX = 1302;
      plan(h, chunkX);
      GeneratedChestScenarios.request(h, chunkX);
      checkFilled(h, chunkX);
      String chests = GeneratedChestScenarios.chests(h, chunkX);
      h.check(chests.endsWith("=none"), "the fresh chunk's chest kept its book: " + chests);
      return chests;
    } finally {
      restore(h);
    }
  }

  /** With KEEP the vanilla book stays in the fresh chunk's chest. */
  private static String keep(Harness h) throws Exception {
    setOption(h, true);
    setMode(h, EnchantedBookLootMode.KEEP);
    try {
      int chunkX = 1304;
      plan(h, chunkX);
      GeneratedChestScenarios.request(h, chunkX);
      checkFilled(h, chunkX);
      String chests = GeneratedChestScenarios.chests(h, chunkX);
      h.check(chests.contains(VANILLA_BOOK), "KEEP changed the fresh chunk's chest: " + chests);
      return chests;
    } finally {
      restore(h);
    }
  }

  /** With the option off the vanilla book stays in the fresh chunk's chest. */
  private static String optionOff(Harness h) throws Exception {
    setOption(h, false);
    setMode(h, EnchantedBookLootMode.REPLACE);
    try {
      int chunkX = 1306;
      plan(h, chunkX);
      GeneratedChestScenarios.request(h, chunkX);
      checkFilled(h, chunkX);
      String chests = GeneratedChestScenarios.chests(h, chunkX);
      h.check(
          chests.contains(VANILLA_BOOK),
          "the option off changed the fresh chunk's chest: " + chests);
      return chests;
    } finally {
      restore(h);
    }
  }

  /**
   * A chunk generated with the option off keeps its vanilla book, and it still does after the chunk
   * is unloaded and read from disk with the option on.
   */
  private static String fromDisk(Harness h) throws Exception {
    int chunkX = 1308;
    setMode(h, EnchantedBookLootMode.REPLACE);
    try {
      setOption(h, false);
      plan(h, chunkX);
      GeneratedChestScenarios.request(h, chunkX);
      checkFilled(h, chunkX);
      String generated = GeneratedChestScenarios.chests(h, chunkX);
      h.check(isVanilla(generated), "the option off changed the chest: " + generated);

      String unloaded = unload(h, chunkX);
      h.check(unloaded.contains("loaded=false"), "the chunk did not unload: " + unloaded);
      setOption(h, true);
      String reloaded = provide(h, chunkX);
      h.check(reloaded.contains("loaded=true"), "the chunk did not load again: " + reloaded);
      String fromDisk = GeneratedChestScenarios.chests(h, chunkX);
      h.check(isVanilla(fromDisk), "the chunk read from disk changed: " + fromDisk);
      return fromDisk;
    } finally {
      restore(h);
    }
  }

  /**
   * A chest that a structure adds after the chunk has loaded, outside any scope, is converted by
   * the end-of-tick sweep.
   */
  private static String lateReplace(Harness h) throws Exception {
    setOption(h, true);
    setMode(h, EnchantedBookLootMode.REPLACE);
    try {
      int chunkX = 1310;
      planLate(h, chunkX);
      GeneratedChestScenarios.request(h, chunkX);
      String chests = GeneratedChestScenarios.chests(h, chunkX);
      h.check(isConverted(chests), "the late chest was not converted: " + chests);
      return chests;
    } finally {
      restore(h);
    }
  }

  /** With the option off the late chest keeps its vanilla book. */
  private static String lateOff(Harness h) throws Exception {
    setOption(h, false);
    setMode(h, EnchantedBookLootMode.REPLACE);
    try {
      int chunkX = 1312;
      planLate(h, chunkX);
      GeneratedChestScenarios.request(h, chunkX);
      String chests = GeneratedChestScenarios.chests(h, chunkX);
      h.check(isVanilla(chests), "the option off changed the late chest: " + chests);
      return chests;
    } finally {
      restore(h);
    }
  }

  /**
   * A chunk that loaded long before it populates still has its chest converted, when a structure
   * adds the chest after the populate step has finished.
   */
  private static String afterPopulate(Harness h) throws Exception {
    setOption(h, true);
    setMode(h, EnchantedBookLootMode.REPLACE);
    try {
      int chunkX = 1314;
      provide(h, chunkX);
      h.awaitTicks(FreshChunks.RECENT_TICKS + 3);
      GeneratedChestScenarios.query(
          h, "plan " + OVERWORLD + " " + chunkX + " " + ROW + " " + POST_POINT);
      GeneratedChestScenarios.request(h, chunkX);
      String chests = GeneratedChestScenarios.chests(h, chunkX);
      h.check(isConverted(chests), "the chest added after populate was not converted: " + chests);
      return chests;
    } finally {
      restore(h);
    }
  }

  /**
   * A chest added after the populate step is still converted when another populate starts at once,
   * inside the first, next to it.
   */
  private static String nestedPopulate(Harness h) throws Exception {
    setOption(h, true);
    setMode(h, EnchantedBookLootMode.REPLACE);
    try {
      int chunkX = 1318;
      provide(h, chunkX);
      provide(h, chunkX + 2);
      GeneratedChestScenarios.query(
          h, "provide " + OVERWORLD + " " + (chunkX + 2) + " " + (ROW + 1));
      h.awaitTicks(FreshChunks.RECENT_TICKS + 3);
      GeneratedChestScenarios.query(
          h,
          "plan "
              + OVERWORLD
              + " "
              + chunkX
              + " "
              + ROW
              + " "
              + POST_POINT
              + " NEST "
              + (chunkX + 1)
              + " "
              + ROW);
      GeneratedChestScenarios.request(h, chunkX);
      String chests = GeneratedChestScenarios.chests(h, chunkX);
      h.check(
          isConverted(chests), "the chest next to a nested populate was not converted: " + chests);
      return chests;
    } finally {
      restore(h);
    }
  }

  private static void planLate(Harness h, int chunkX) throws Exception {
    GeneratedChestScenarios.query(
        h, "plan " + OVERWORLD + " " + chunkX + " " + ROW + " " + LATE_POINT);
  }

  private static void checkFilled(Harness h, int chunkX) throws Exception {
    String counts = GeneratedChestScenarios.counts(h, chunkX);
    h.check(
        GeneratedChestScenarios.callsOf(counts, FRESH_COUNT) >= 1,
        "the load stand-in did not run: " + counts);
  }

  private static boolean isConverted(String chests) {
    return chests.contains(ANCIENT_SHARPNESS)
        && chests.contains(ANCIENT_PROTECTION)
        && !chests.contains(VANILLA_BOOK);
  }

  private static boolean isVanilla(String chests) {
    return chests.contains(VANILLA_BOOK) && !chests.contains(ANCIENT_BOOK);
  }

  private static void restore(Harness h) throws Exception {
    setOption(h, true);
    setMode(h, EnchantedBookLootMode.REPLACE);
  }

  private static void setOption(Harness h, boolean on) throws Exception {
    GeneratedChestScenarios.setOption(h, on);
  }

  private static void setMode(Harness h, EnchantedBookLootMode mode) throws Exception {
    GeneratedChestScenarios.setMode(h, mode);
  }

  private static void plan(Harness h, int chunkX) throws Exception {
    GeneratedChestScenarios.query(
        h, "plan " + OVERWORLD + " " + chunkX + " " + ROW + " " + FRESH_POINT);
  }

  private static String unload(Harness h, int chunkX) throws Exception {
    return GeneratedChestScenarios.query(h, "unload " + OVERWORLD + " " + chunkX + " " + ROW);
  }

  private static String provide(Harness h, int chunkX) throws Exception {
    return GeneratedChestScenarios.query(h, "provide " + OVERWORLD + " " + chunkX + " " + ROW);
  }
}
