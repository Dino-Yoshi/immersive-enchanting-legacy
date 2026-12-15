package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig.EnchantedBookLootMode;
import java.util.Arrays;
import java.util.List;

/**
 * Containers and books that generation must leave alone, in the default worldgen server. Each
 * scenario uses chunks of its own that were never generated, and each one also converts a chest of
 * its own, so an unchanged item cannot pass because nothing ran. Each check reads the chest's state
 * after its chunk's stand-in calls are seen.
 */
final class GeneratedChestSafetyScenarios {

  private static final int OVERWORLD = 0;
  private static final int NETHER = -1;
  private static final int ROW = 1000;
  private static final String VANILLA_BOOK = "enchanted_book";
  private static final String ANCIENT_BOOK = "ancient_book";
  private static final String ANCIENT_SHARPNESS = "ancient_book+minecraft:sharpness";
  private static final String ANCIENT_PROTECTION = "ancient_book+minecraft:protection";
  private static final String STRONGHOLD_LIBRARY = "minecraft:chests/stronghold_library";

  private GeneratedChestSafetyScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario(
            "generated-chest-player-chest-unpopulated", GeneratedChestSafetyScenarios::unpopulated),
        new Scenario("generated-chest-player-chest-spill", GeneratedChestSafetyScenarios::spill),
        new Scenario(
            "generated-chest-old-generated-storage", GeneratedChestSafetyScenarios::oldStorage),
        new Scenario("generated-chest-chunk-from-disk", GeneratedChestSafetyScenarios::fromDisk),
        new Scenario("generated-chest-nested-population", GeneratedChestSafetyScenarios::nested),
        new Scenario(
            "generated-chest-caught-inner-failure",
            GeneratedChestSafetyScenarios::caughtInnerFailure),
        new Scenario("generated-chest-generator-throws", GeneratedChestSafetyScenarios::throwing),
        new Scenario("generated-chest-off-thread-closer", GeneratedChestSafetyScenarios::offThread),
        new Scenario("generated-chest-nether", GeneratedChestSafetyScenarios::nether),
        new Scenario(
            "generated-chest-unrolled-loot-table", GeneratedChestSafetyScenarios::lootTable),
        new Scenario(
            "generated-chest-drops-frames-inventory",
            GeneratedChestSafetyScenarios::dropsFramesInventory));
  }

  /**
   * A player chest in a chunk that exists but is not populated keeps its book when it populates.
   */
  private static String unpopulated(Harness h) throws Exception {
    setOption(h, true);
    setMode(h, EnchantedBookLootMode.REPLACE);
    try {
      int chunkX = 1100;
      String before = provide(h, OVERWORLD, chunkX, ROW);
      h.check(before.contains("populated=false"), "the chunk populated too early: " + before);
      int playerX = chunkX * 16 + 4;
      int playerZ = ROW * 16 + 10;
      place(h, OVERWORLD, playerX, playerZ, "CHEST");
      String playerBefore = exactAt(h, OVERWORLD, playerX, playerZ);
      plan(h, OVERWORLD, chunkX, ROW, "LOW", "BOOKS");
      request(h, OVERWORLD, chunkX, ROW);
      String counts = counts(h, OVERWORLD, chunkX, ROW);
      h.check(callsOf(counts, "low") >= 1, "the low stand-in did not run: " + counts);
      String player = at(h, OVERWORLD, playerX, playerZ);
      h.check(isVanilla(player), "the player chest changed: " + player);
      h.check(
          playerBefore.equals(exactAt(h, OVERWORLD, playerX, playerZ)),
          "the player chest stack changed: " + player);
      String generated = chests(h, OVERWORLD, chunkX, ROW);
      h.check(isConverted(generated), "the generated chest was not converted: " + generated);
      return "player " + player + "; generated " + generated;
    } finally {
      restore(h);
    }
  }

  /** A neighboring stand-in spills a generated chest beside a pre-existing player chest. */
  private static String spill(Harness h) throws Exception {
    setOption(h, true);
    setMode(h, EnchantedBookLootMode.REPLACE);
    try {
      int chunkX = 1105;
      int neighbour = 1106;
      provide(h, OVERWORLD, chunkX, ROW);
      int playerX = chunkX * 16 + 13;
      int spillX = neighbour * 16 - 2;
      int z = ROW * 16 + 2;
      place(h, OVERWORLD, playerX, z, "CHEST");
      String playerBefore = exactAt(h, OVERWORLD, playerX, z);
      plan(h, OVERWORLD, neighbour, ROW, "LOW", "SPILL");
      request(h, OVERWORLD, neighbour, ROW);
      String counts = counts(h, OVERWORLD, neighbour, ROW);
      h.check(callsOf(counts, "low") >= 1, "the low stand-in did not run: " + counts);
      String player = at(h, OVERWORLD, playerX, z);
      h.check(isVanilla(player), "the player chest changed: " + player);
      h.check(
          playerBefore.equals(exactAt(h, OVERWORLD, playerX, z)),
          "the player chest stack changed: " + player);
      String spilled = at(h, OVERWORLD, spillX, z);
      h.check(isConverted(spilled), "the spilled chest was not converted: " + spilled);
      return "player " + player + "; spilled " + spilled;
    } finally {
      restore(h);
    }
  }

  /** A chest in a chunk unloaded to disk keeps its book when a stand-in loads that chunk back. */
  private static String fromDisk(Harness h) throws Exception {
    int saved = 1108;
    int loader = 1110;
    setMode(h, EnchantedBookLootMode.REPLACE);
    try {
      setOption(h, false);
      plan(h, OVERWORLD, saved, ROW, "LOW", "BOOKS");
      request(h, OVERWORLD, saved, ROW);
      String savedBefore = exactAt(h, OVERWORLD, saved * 16 + 10, ROW * 16 + 2);
      int playerX = saved * 16 + 4;
      int playerZ = ROW * 16 + 10;
      place(h, OVERWORLD, playerX, playerZ, "CHEST");
      String playerBefore = exactAt(h, OVERWORLD, playerX, playerZ);
      String unloaded = unload(h, OVERWORLD, saved, ROW);
      h.check(unloaded.contains("loaded=false"), "the chunk did not unload: " + unloaded);
      setOption(h, true);
      plan(h, OVERWORLD, loader, ROW, "LOW", "LOAD", saved, ROW);
      request(h, OVERWORLD, loader, ROW);
      String counts = counts(h, OVERWORLD, loader, ROW);
      h.check(callsOf(counts, "low") >= 1, "the low stand-in did not run: " + counts);
      String generated = chests(h, OVERWORLD, loader, ROW);
      h.check(isConverted(generated), "the loader's chest was not converted: " + generated);
      String fromDisk = chests(h, OVERWORLD, saved, ROW);
      h.check(isVanilla(fromDisk), "the chunk from disk changed: " + fromDisk);
      h.check(
          savedBefore.equals(exactAt(h, OVERWORLD, saved * 16 + 10, ROW * 16 + 2)),
          "the generated storage stack changed after disk load: " + fromDisk);
      String player = at(h, OVERWORLD, playerX, playerZ);
      h.check(isVanilla(player), "the player chest from disk changed: " + player);
      h.check(
          playerBefore.equals(exactAt(h, OVERWORLD, playerX, playerZ)),
          "the player chest stack changed after disk load: " + player);
      return "from disk " + fromDisk + "; player " + player + "; loader " + generated;
    } finally {
      restore(h);
    }
  }

  /** A chest generated before the current population is outside the new scope. */
  private static String oldStorage(Harness h) throws Exception {
    int old = 1130;
    int current = 1132;
    setMode(h, EnchantedBookLootMode.REPLACE);
    try {
      setOption(h, false);
      plan(h, OVERWORLD, old, ROW, "LOW", "BOOKS");
      request(h, OVERWORLD, old, ROW);
      String oldBefore = exactAt(h, OVERWORLD, old * 16 + 10, ROW * 16 + 2);
      h.check(isVanilla(chests(h, OVERWORLD, old, ROW)), "old chest was not vanilla: " + oldBefore);
      setOption(h, true);
      plan(h, OVERWORLD, current, ROW, "LOW", "BOOKS");
      request(h, OVERWORLD, current, ROW);
      String generated = chests(h, OVERWORLD, current, ROW);
      h.check(
          isConverted(generated), "the current generated chest was not converted: " + generated);
      String oldChest = chests(h, OVERWORLD, old, ROW);
      h.check(isVanilla(oldChest), "old generated storage changed: " + oldChest);
      h.check(
          oldBefore.equals(exactAt(h, OVERWORLD, old * 16 + 10, ROW * 16 + 2)),
          "old generated storage stack changed: " + oldChest);
      return "old " + oldChest + "; current " + generated;
    } finally {
      restore(h);
    }
  }

  /** A chunk that populates inside another's population keeps its player chest, converts once. */
  private static String nested(Harness h) throws Exception {
    setOption(h, true);
    setMode(h, EnchantedBookLootMode.REPLACE);
    try {
      int inner = 1112;
      int outer = 1114;
      String before = provide(h, OVERWORLD, inner, ROW);
      h.check(before.contains("populated=false"), "the inner chunk populated too early: " + before);
      int playerX = inner * 16 + 4;
      int playerZ = ROW * 16 + 10;
      place(h, OVERWORLD, playerX, playerZ, "CHEST");
      String playerBefore = exactAt(h, OVERWORLD, playerX, playerZ);
      plan(h, OVERWORLD, inner, ROW, "LOW", "BOOKS");
      plan(h, OVERWORLD, outer, ROW, "LOW", "NEST", inner, ROW);
      request(h, OVERWORLD, outer, ROW);
      String outerCounts = counts(h, OVERWORLD, outer, ROW);
      String innerCounts = counts(h, OVERWORLD, inner, ROW);
      h.check(callsOf(outerCounts, "low") >= 1, "the outer stand-in did not run: " + outerCounts);
      h.check(callsOf(innerCounts, "low") >= 1, "the inner stand-in did not run: " + innerCounts);
      String player = at(h, OVERWORLD, playerX, playerZ);
      h.check(isVanilla(player), "the player chest changed: " + player);
      h.check(
          playerBefore.equals(exactAt(h, OVERWORLD, playerX, playerZ)),
          "the player chest stack changed: " + player);
      String innerChests = chests(h, OVERWORLD, inner, ROW);
      String outerChests = chests(h, OVERWORLD, outer, ROW);
      h.check(
          isConvertedOnce(innerChests), "the inner chest was not converted once: " + innerChests);
      h.check(
          isConvertedOnce(outerChests), "the outer chest was not converted once: " + outerChests);
      return "player " + player + "; inner " + innerChests + "; outer " + outerChests;
    } finally {
      restore(h);
    }
  }

  /**
   * A stand-in places a chest, then throws. The command that asked for the chunk catches the throw
   * and places a player chest in the same tick. The next chunk converts again.
   */
  private static String throwing(Harness h) throws Exception {
    setOption(h, true);
    setMode(h, EnchantedBookLootMode.REPLACE);
    try {
      int failing = 1116;
      int next = 1118;
      plan(h, OVERWORLD, failing, ROW, "LOW", "THROW");
      plan(h, OVERWORLD, next, ROW, "LOW", "BOOKS");
      int playerX = failing * 16 + 13;
      int playerZ = ROW * 16 + 10;
      String reply = requestAndPlace(h, OVERWORLD, failing, ROW, playerX, playerZ);
      h.check(!reply.contains("threw=none"), "the generator did not throw: " + reply);
      h.check(reply.contains("placed"), "the player chest was not placed: " + reply);
      String player = at(h, OVERWORLD, playerX, playerZ);
      String playerExact = exactAt(h, OVERWORLD, playerX, playerZ);
      h.check(isVanilla(player), "the player chest changed: " + player);
      String failed = chests(h, OVERWORLD, failing, ROW);
      h.check(isVanilla(failed), "the failed chunk was converted: " + failed);
      String failedBaseline = query(h, "baseline " + OVERWORLD + " " + failing + " " + ROW);
      String failedExact = exactAt(h, OVERWORLD, failing * 16 + 10, ROW * 16 + 2);
      h.check(
          failedBaseline.equals(failedExact), "the failed chunk's stack changed: " + failedExact);
      String counts = counts(h, OVERWORLD, failing, ROW);
      h.check(callsOf(counts, "low") >= 1, "the low stand-in did not run: " + counts);
      request(h, OVERWORLD, next, ROW);
      String nextCounts = counts(h, OVERWORLD, next, ROW);
      h.check(callsOf(nextCounts, "low") >= 1, "the next stand-in did not run: " + nextCounts);
      h.check(
          playerExact.equals(exactAt(h, OVERWORLD, playerX, playerZ)),
          "the chest placed after failure changed: " + player);
      String converted = chests(h, OVERWORLD, next, ROW);
      h.check(isConverted(converted), "the next tick did not convert: " + converted);
      return "player " + player + "; failed " + failed + "; next " + converted;
    } finally {
      restore(h);
    }
  }

  /**
   * A caught inner generation failure cannot authorize its container, while outer work can close.
   */
  private static String caughtInnerFailure(Harness h) throws Exception {
    setOption(h, true);
    setMode(h, EnchantedBookLootMode.REPLACE);
    try {
      int outer = 1016;
      int inner = 1018;
      plan(h, OVERWORLD, inner, ROW, "LOW", "THROW");
      plan(h, OVERWORLD, outer, ROW, "LOW", "NEST_CATCH", inner, ROW);
      request(h, OVERWORLD, outer, ROW);
      String outerCounts = counts(h, OVERWORLD, outer, ROW);
      String innerCounts = counts(h, OVERWORLD, inner, ROW);
      h.check(callsOf(outerCounts, "low") >= 1, "outer stand-in did not run: " + outerCounts);
      h.check(
          outerCounts.contains("nested=IllegalStateException"),
          "outer did not catch the inner failure: " + outerCounts);
      h.check(callsOf(innerCounts, "low") >= 1, "inner stand-in did not run: " + innerCounts);
      String outerChest = chests(h, OVERWORLD, outer, ROW);
      String innerChest = chests(h, OVERWORLD, inner, ROW);
      h.check(isConvertedOnce(outerChest), "the outer chest was not converted once: " + outerChest);
      h.check(isVanilla(innerChest), "the failed inner chest changed: " + innerChest);
      String innerBaseline = query(h, "baseline " + OVERWORLD + " " + inner + " " + ROW);
      String innerExact = exactAt(h, OVERWORLD, inner * 16 + 10, ROW * 16 + 2);
      h.check(innerBaseline.equals(innerExact), "the failed inner stack changed: " + innerExact);
      return "outer " + outerChest + "; inner " + innerChest;
    } finally {
      restore(h);
    }
  }

  /** The production closer returns off-thread, then converts when population closes normally. */
  private static String offThread(Harness h) throws Exception {
    setOption(h, true);
    setMode(h, EnchantedBookLootMode.REPLACE);
    try {
      int chunkX = 1024;
      plan(h, OVERWORLD, chunkX, ROW, "LOW", "OFF_THREAD");
      request(h, OVERWORLD, chunkX, ROW);
      String counts = counts(h, OVERWORLD, chunkX, ROW);
      h.check(callsOf(counts, "low") >= 1, "the stand-in did not run: " + counts);
      String offThread = query(h, "thread " + OVERWORLD + " " + chunkX + " " + ROW);
      String baseline = query(h, "baseline " + OVERWORLD + " " + chunkX + " " + ROW);
      h.check(baseline.equals(offThread), "the off-thread closer changed the chest: " + offThread);
      String generated = chests(h, OVERWORLD, chunkX, ROW);
      h.check(isConvertedOnce(generated), "the server closer did not convert once: " + generated);
      return "off-thread " + offThread + "; server " + generated;
    } finally {
      restore(h);
    }
  }

  /** A nether chunk's chest converts, and an overworld player chest stays unchanged. */
  private static String nether(Harness h) throws Exception {
    setOption(h, true);
    setMode(h, EnchantedBookLootMode.REPLACE);
    try {
      int overworldX = 1122;
      int netherX = 1120;
      provide(h, OVERWORLD, overworldX, ROW);
      int playerX = overworldX * 16 + 13;
      int playerZ = ROW * 16 + 10;
      place(h, OVERWORLD, playerX, playerZ, "CHEST");
      String playerBefore = exactAt(h, OVERWORLD, playerX, playerZ);
      plan(h, NETHER, netherX, ROW, "LOW", "BOOKS");
      request(h, NETHER, netherX, ROW);
      String counts = counts(h, NETHER, netherX, ROW);
      h.check(callsOf(counts, "low") >= 1, "the nether stand-in did not run: " + counts);
      String generated = chests(h, NETHER, netherX, ROW);
      h.check(isConverted(generated), "the nether chest was not converted: " + generated);
      String player = at(h, OVERWORLD, playerX, playerZ);
      h.check(isVanilla(player), "the overworld chest changed: " + player);
      h.check(
          playerBefore.equals(exactAt(h, OVERWORLD, playerX, playerZ)),
          "the overworld chest stack changed: " + player);
      return "player " + player + "; nether " + generated;
    } finally {
      restore(h);
    }
  }

  /**
   * A stand-in places a chest with a loot table. The table is still there after generation, and
   * opening the chest as a player follows the mode through the loot wrapper.
   */
  private static String lootTable(Harness h) throws Exception {
    setOption(h, true);
    setMode(h, EnchantedBookLootMode.REPLACE);
    try {
      int chunkX = 1124;
      plan(h, OVERWORLD, chunkX, ROW, "LOW", "LOOT");
      request(h, OVERWORLD, chunkX, ROW);
      String counts = counts(h, OVERWORLD, chunkX, ROW);
      h.check(callsOf(counts, "low") >= 1, "the low stand-in did not run: " + counts);
      String table = loot(h, OVERWORLD, chunkX, ROW);
      h.check(STRONGHOLD_LIBRARY.equals(table), "the loot table is gone: " + table);
      int control = 1134;
      plan(h, OVERWORLD, control, ROW, "LOW", "BOOKS");
      request(h, OVERWORLD, control, ROW);
      String converted = chests(h, OVERWORLD, control, ROW);
      h.check(isConverted(converted), "the positive control was not converted: " + converted);
      String opened = open(h, OVERWORLD, chunkX, ROW);
      h.check(!opened.equals("none"), "the chest held nothing when opened: " + opened);
      h.check(!opened.contains(VANILLA_BOOK), "REPLACE left a vanilla book: " + opened);
      return "table " + table + "; opened " + opened + "; control " + converted;
    } finally {
      restore(h);
    }
  }

  /**
   * A drop and an item frame with books, and the op's own inventory, stay unchanged while a chunk
   * next to them populates and converts its own chest.
   */
  private static String dropsFramesInventory(Harness h) throws Exception {
    setOption(h, true);
    setMode(h, EnchantedBookLootMode.REPLACE);
    try {
      int chunkX = 1126;
      provide(h, OVERWORLD, chunkX, ROW);
      int x = chunkX * 16 + 4;
      int z = ROW * 16 + 4;
      place(h, OVERWORLD, x, z, "DROP");
      place(h, OVERWORLD, x + 4, z, "FRAME");
      place(h, OVERWORLD, x, z, "INVENTORY");
      String itemsBefore = exactItems(h, OVERWORLD, chunkX, ROW);
      plan(h, OVERWORLD, chunkX, ROW, "LOW", "BOOKS");
      request(h, OVERWORLD, chunkX, ROW);
      String counts = counts(h, OVERWORLD, chunkX, ROW);
      h.check(callsOf(counts, "low") >= 1, "the low stand-in did not run: " + counts);
      String generated = chests(h, OVERWORLD, chunkX, ROW);
      h.check(isConverted(generated), "the generated chest was not converted: " + generated);
      String items = items(h, OVERWORLD, chunkX, ROW);
      h.check(
          itemsBefore.equals(exactItems(h, OVERWORLD, chunkX, ROW)),
          "a protected item stack changed: " + items);
      h.check(items.contains("drop=" + VANILLA_BOOK), "the drop changed: " + items);
      h.check(items.contains("frame=" + VANILLA_BOOK), "the frame changed: " + items);
      String inventory = items.substring(items.indexOf("inv="));
      h.check(inventory.contains(VANILLA_BOOK), "the inventory changed: " + items);
      h.check(!items.contains(ANCIENT_BOOK), "an entity or the inventory was converted: " + items);
      return items + "; generated " + generated;
    } finally {
      restore(h);
    }
  }

  private static void restore(Harness h) throws Exception {
    setOption(h, true);
    setMode(h, EnchantedBookLootMode.REPLACE);
  }

  private static boolean isVanilla(String chest) {
    return chest.contains(VANILLA_BOOK) && !chest.contains(ANCIENT_BOOK);
  }

  private static boolean isConverted(String chests) {
    return chests.contains(ANCIENT_SHARPNESS)
        && chests.contains(ANCIENT_PROTECTION)
        && !chests.contains(VANILLA_BOOK);
  }

  /** Converted, and each chest holds exactly its two Ancient Books, not a second conversion. */
  private static boolean isConvertedOnce(String chests) {
    return isConverted(chests) && occurrences(chests, ANCIENT_BOOK) == 2;
  }

  private static int occurrences(String text, String token) {
    int count = 0;
    for (int at = text.indexOf(token); at >= 0; at = text.indexOf(token, at + 1)) {
      count++;
    }
    return count;
  }

  /** The stand-in calls of one point, read from a counts reply. */
  private static int callsOf(String counts, String point) {
    for (String token : counts.split(" ")) {
      if (token.startsWith(point + "=")) {
        return Integer.parseInt(token.substring(point.length() + 1));
      }
    }
    throw new ScenarioFailed("no calls for " + point + " in " + counts);
  }

  private static void setOption(Harness h, boolean on) throws Exception {
    query(h, "option " + on);
  }

  private static void setMode(Harness h, EnchantedBookLootMode mode) throws Exception {
    query(h, "mode " + mode.name());
  }

  private static void plan(Harness h, int dim, int chunkX, int chunkZ, String point, String action)
      throws Exception {
    query(h, "plan " + dim + " " + chunkX + " " + chunkZ + " " + point + " " + action);
  }

  private static void plan(
      Harness h, int dim, int chunkX, int chunkZ, String point, String action, int tx, int tz)
      throws Exception {
    query(
        h,
        "plan " + dim + " " + chunkX + " " + chunkZ + " " + point + " " + action + " " + tx + " "
            + tz);
  }

  private static String provide(Harness h, int dim, int chunkX, int chunkZ) throws Exception {
    return query(h, "provide " + dim + " " + chunkX + " " + chunkZ);
  }

  private static String unload(Harness h, int dim, int chunkX, int chunkZ) throws Exception {
    return query(h, "unload " + dim + " " + chunkX + " " + chunkZ);
  }

  private static String request(Harness h, int dim, int chunkX, int chunkZ) throws Exception {
    String reply = query(h, "request " + dim + " " + chunkX + " " + chunkZ);
    h.check(reply.contains("threw=none"), "the request threw: " + reply);
    h.check(reply.contains("populated=true"), "the chunk is not populated: " + reply);
    return reply;
  }

  private static String requestAndPlace(Harness h, int dim, int chunkX, int chunkZ, int x, int z)
      throws Exception {
    return query(h, "request " + dim + " " + chunkX + " " + chunkZ + " " + x + " " + z);
  }

  private static void place(Harness h, int dim, int x, int z, String kind) throws Exception {
    String reply = query(h, "place " + dim + " " + x + " " + z + " " + kind);
    h.check(reply.startsWith("placed"), "could not place " + kind + ": " + reply);
  }

  private static String at(Harness h, int dim, int x, int z) throws Exception {
    return query(h, "at " + dim + " " + x + " " + z);
  }

  private static String exactAt(Harness h, int dim, int x, int z) throws Exception {
    return query(h, "exact " + dim + " " + x + " " + z);
  }

  private static String counts(Harness h, int dim, int chunkX, int chunkZ) throws Exception {
    return query(h, "counts " + dim + " " + chunkX + " " + chunkZ);
  }

  private static String chests(Harness h, int dim, int chunkX, int chunkZ) throws Exception {
    return query(h, "chests " + dim + " " + chunkX + " " + chunkZ);
  }

  private static String items(Harness h, int dim, int chunkX, int chunkZ) throws Exception {
    return query(h, "items " + dim + " " + chunkX + " " + chunkZ);
  }

  private static String exactItems(Harness h, int dim, int chunkX, int chunkZ) throws Exception {
    return query(h, "exactitems " + dim + " " + chunkX + " " + chunkZ);
  }

  private static String loot(Harness h, int dim, int chunkX, int chunkZ) throws Exception {
    return query(h, "loot " + dim + " " + chunkX + " " + chunkZ);
  }

  private static String open(Harness h, int dim, int chunkX, int chunkZ) throws Exception {
    return query(h, "open " + dim + " " + chunkX + " " + chunkZ);
  }

  private static String query(Harness h, String args) throws Exception {
    String sub = args.split(" ")[0];
    String prefix = GeneratedChestCommand.REPLY + sub + ": ";
    h.onClient(
        () -> {
          ChatRecorder.clear();
          return null;
        });
    h.runServerCommand("ietestgen " + args);
    h.awaitUntil("the server to answer " + args, false, () -> replyText(prefix) != null, 200);
    return h.onClient(() -> replyText(prefix));
  }

  private static String replyText(String prefix) {
    for (String text : ChatRecorder.texts()) {
      if (text.startsWith(prefix)) {
        return text.substring(prefix.length());
      }
    }
    return null;
  }
}
