package com.dinoyoshi.immersiveenchanting.gametest;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Scenarios for books a mod spawns into the world while a mob's drop event runs. A book at the
 * mob's spot follows the mode, and every other book stays as it is. The dedicated server runs them
 * through {@link SpawnedDropCommand}, one mode at a time in one process.
 */
final class SpawnedDropScenarios {

  private static final String REPLY = SpawnedDropCommand.REPLY;
  private static final String ZOMBIE = "minecraft:zombie";
  private static final String VANILLA_ID = "minecraft:enchanted_book";
  private static final String ADDED =
      VANILLA_ID + "=minecraft:sharpness@2+minecraft:looting@1+minecraft:unbreaking@3";
  private static final String ONE = VANILLA_ID + "=minecraft:sharpness@2";
  private static final String CARRIED = VANILLA_ID + "=minecraft:sharpness@2+minecraft:looting@1";
  private static final String ANCIENT = "immersiveenchanting:ancient_book=";
  private static final String ANCIENT_SHARPNESS = ANCIENT + "minecraft:sharpness";
  private static final List<String> MODES = Arrays.asList("REPLACE", "REMOVE", "KEEP");
  private static final int TICKS_AFTER = 3;

  /** Where the player stands for the toss scenarios, so a toss lands exactly at a mob's spot. */
  private static final String PLAYER_SPOT = "2300.5 4 0.5";

  private SpawnedDropScenarios() {}

  static List<Scenario> dedicated() {
    return Arrays.asList(
        new Scenario("spawned-book-follows-mode", SpawnedDropScenarios::followsMode),
        new Scenario("spawned-ancient-book-left", SpawnedDropScenarios::ancientBookLeft),
        new Scenario("spawned-book-nested-death", SpawnedDropScenarios::nestedDeath),
        new Scenario("spawned-book-cancelled-event", SpawnedDropScenarios::cancelledEvent),
        new Scenario("spawned-book-throwing-handler", SpawnedDropScenarios::throwingHandler),
        new Scenario(
            "spawned-book-other-world-and-thread", SpawnedDropScenarios::otherWorldAndThread),
        new Scenario("spawned-book-during-event-left", SpawnedDropScenarios::duringEventLeft),
        new Scenario("spawned-book-outside-event-left", SpawnedDropScenarios::outsideEventLeft));
  }

  /** Spawns one book with three enchantments, then one with one, at the spot where a mob dies. */
  private static String followsMode(Harness h) throws Exception {
    try {
      for (String mode : MODES) {
        DedicatedScenarios.setLootMode(h, mode);
        boolean replace = "REPLACE".equals(mode);
        boolean keep = "KEEP".equals(mode);

        listener(h, "spawn");
        List<String> three = drops(h, "mob " + ZOMBIE + " 2200.5 4 0.5");
        String what = "the spawned book in " + mode.toLowerCase() + " mode";
        expectCount(h, what, three, ADDED, keep ? 1 : 0);
        expectCount(h, what, three, ANCIENT_SHARPNESS, replace ? 1 : 0);
        expectAncient(h, what, three, replace ? 3 : 0);

        listener(h, "spawn_one");
        List<String> one = drops(h, "mob " + ZOMBIE + " 2200.5 4 0.5");
        what = "the one-enchantment book in " + mode.toLowerCase() + " mode";
        expectCount(h, what, one, ONE, keep ? 1 : 0);
        expectAncient(h, what, one, replace ? 1 : 0);
      }
    } finally {
      listener(h, "none");
      DedicatedScenarios.setLootMode(h, "REPLACE");
    }
    return "a book spawned at a mob's spot gives one Ancient Book per enchantment in replace mode,"
        + " nothing in remove mode, and stays vanilla in keep mode";
  }

  private static String ancientBookLeft(Harness h) throws Exception {
    try {
      listener(h, "ancient");
      for (String mode : MODES) {
        DedicatedScenarios.setLootMode(h, mode);
        List<String> drops = drops(h, "mob " + ZOMBIE + " 2205.5 4 0.5");
        String what = "the spawned Ancient Book in " + mode.toLowerCase() + " mode";
        expectCount(h, what, drops, ANCIENT_SHARPNESS, 1);
        expectAncient(h, what, drops, 1);
        expectCount(h, what, drops, ADDED, 0);
      }
    } finally {
      listener(h, "none");
      DedicatedScenarios.setLootMode(h, "REPLACE");
    }
    return "a spawned Ancient Book is left as it is in every mode";
  }

  /**
   * A book spawned before a nested death follows the mode. The nested mobs' carried books (a
   * zombie, a donkey's chest and a rider) stay as they are, and a book after the deaths stays too.
   */
  private static String nestedDeath(Harness h) throws Exception {
    try {
      listener(h, "nested");
      for (String mode : MODES) {
        DedicatedScenarios.setLootMode(h, mode);
        boolean replace = "REPLACE".equals(mode);
        boolean keep = "KEEP".equals(mode);
        List<String> drops = drops(h, "mob " + ZOMBIE + " 2210.5 4 0.5 rider");
        String what = "the nested deaths in " + mode.toLowerCase() + " mode";
        expectCount(h, what, drops, CARRIED, 3);
        expectCount(h, what, drops, ADDED, keep ? 2 : 1);
        expectAncient(h, what, drops, replace ? 3 : 0);
      }
    } finally {
      listener(h, "none");
      DedicatedScenarios.setLootMode(h, "REPLACE");
    }
    return "after a nested death, carried books stay and later spawned books stay vanilla";
  }

  /**
   * A book spawned before the event is cancelled follows the mode, and a book spawned after the
   * cancelled event, in the same tick and the next, stays vanilla. A cancelled drop re-spawned by
   * the listener keeps the carried book unchanged.
   */
  private static String cancelledEvent(Harness h) throws Exception {
    try {
      listener(h, "cancel");
      for (String mode : MODES) {
        DedicatedScenarios.setLootMode(h, mode);
        boolean replace = "REPLACE".equals(mode);
        boolean keep = "KEEP".equals(mode);
        List<String> same = drops(h, "mob " + ZOMBIE + " 2220.5 4 0.5 after");
        String what = "the cancelled event in " + mode.toLowerCase() + " mode, same tick";
        expectCount(h, what, same, ADDED, keep ? 2 : 1);
        expectAncient(h, what, same, replace ? 3 : 0);

        h.awaitTicks(TICKS_AFTER);
        List<String> next = drops(h, "place book 2220.5 4 0.5");
        what = "the book dropped the tick after in " + mode.toLowerCase() + " mode";
        expectCount(h, what, next, ADDED, 1);
        expectAncient(h, what, next, 0);
      }
      listener(h, "respawn");
      for (String mode : MODES) {
        DedicatedScenarios.setLootMode(h, mode);
        List<String> respawned = drops(h, "mob " + ZOMBIE + " 2230.5 4 0.5 carried");
        String what = "the respawned carried book in " + mode.toLowerCase() + " mode";
        expectCount(h, what, respawned, CARRIED, 1);
        expectAncient(h, what, respawned, 0);
      }
    } finally {
      listener(h, "none");
      DedicatedScenarios.setLootMode(h, "REPLACE");
    }
    return "a cancelled event leaves no drop event open, and a carried book it re-spawns is unchanged";
  }

  /**
   * A listener throws from a player's attack, which the server logs. The server goes on: a book
   * dropped at that spot in a later tick stays vanilla, and the next mob's spawned book follows.
   */
  private static String throwingHandler(Harness h) throws Exception {
    try {
      for (String mode : MODES) {
        DedicatedScenarios.setLootMode(h, mode);
        boolean replace = "REPLACE".equals(mode);
        boolean keep = "KEEP".equals(mode);
        listener(h, "throw_once");
        List<String> same = drops(h, "tick 2245.5 4 0.5");
        String what = "the same tick after a throwing handler in " + mode.toLowerCase() + " mode";
        expectCount(h, what, same, ADDED, keep ? 2 : 1);
        expectCount(h, what, same, CARRIED, 1);
        expectAncient(h, what, same, replace ? 3 : 0);
      }
      DedicatedScenarios.setLootMode(h, "REPLACE");
      listener(h, "throw_once");
      reply(h, "attack 2240.5 4 0.5");
      h.awaitTicks(TICKS_AFTER);
      List<String> later = drops(h, "place book 2240.5 4 0.5");
      expectCount(h, "the book dropped after a throwing handler", later, ADDED, 1);
      expectAncient(h, "the book dropped after a throwing handler", later, 0);

      List<String> next = drops(h, "mob " + ZOMBIE + " 2250.5 4 0.5");
      expectAncient(h, "the next mob after a throwing handler", next, 3);
    } finally {
      listener(h, "none");
      DedicatedScenarios.setLootMode(h, "REPLACE");
    }
    return "a throwing handler leaves no drop event open in the same tick or the next,"
        + " and the next mob's books follow the mode";
  }

  /** A book spawned into the Nether, and one posted from another thread, stay vanilla. */
  private static String otherWorldAndThread(Harness h) throws Exception {
    try {
      for (String mode : MODES) {
        DedicatedScenarios.setLootMode(h, mode);
        listener(h, "nether");
        List<String> nether = drops(h, "mob " + ZOMBIE + " 2260.5 4 0.5");
        String what = "the Nether book in " + mode.toLowerCase() + " mode";
        expectCount(h, what, nether, ADDED, 1);
        expectAncient(h, what, nether, 0);

        listener(h, "thread");
        List<String> thread = drops(h, "mob " + ZOMBIE + " 2265.5 4 0.5");
        what = "the book from another thread in " + mode.toLowerCase() + " mode";
        expectCount(h, what, thread, ADDED, 1);
        expectAncient(h, what, thread, 0);
      }
    } finally {
      listener(h, "none");
      DedicatedScenarios.setLootMode(h, "REPLACE");
    }
    return "a book in another world or posted from another thread stays vanilla";
  }

  /**
   * During a mob's drop event, a player's toss, a chest broken beside and at the spot, an item
   * frame broken beside the spot, and a chunk load with a ground book at the spot all stay vanilla.
   */
  private static String duringEventLeft(Harness h) throws Exception {
    try {
      for (String mode : MODES) {
        DedicatedScenarios.setLootMode(h, mode);
        String name = "in " + mode.toLowerCase() + " mode";
        h.teleport(2300.5, 4, 0.5, 0F, 0F);

        listener(h, "toss");
        expectCount(
            h,
            "the player's toss " + name,
            drops(h, "mob " + ZOMBIE + " " + PLAYER_SPOT),
            ADDED,
            1);

        listener(h, "chest");
        List<String> chest = drops(h, "mob " + ZOMBIE + " 2270.5 4 0.5");
        expectCount(h, "the broken chests " + name, chest, ADDED, 2);
        expectAncient(h, "the broken chests " + name, chest, 0);

        listener(h, "frame");
        List<String> frame = drops(h, "mob " + ZOMBIE + " 2280.5 4 0.5");
        expectCount(h, "the broken item frame " + name, frame, ADDED, 1);
        expectAncient(h, "the broken item frame " + name, frame, 0);

        listener(h, "chunk");
        List<String> chunk = drops(h, "mob " + ZOMBIE + " 2290.5 4 0.5");
        expectCount(h, "the chunk-loaded book " + name, chunk, ADDED, 1);
        expectAncient(h, "the chunk-loaded book " + name, chunk, 0);
      }
    } finally {
      listener(h, "none");
      DedicatedScenarios.setLootMode(h, "REPLACE");
    }
    return "books tossed, spilled, framed or loaded during a mob's drop event stay vanilla";
  }

  /** Outside any drop event, a player's toss, a spilled chest and a placed book stay vanilla. */
  private static String outsideEventLeft(Harness h) throws Exception {
    try {
      listener(h, "none");
      h.teleport(2300.5, 4, 0.5, 0F, 0F);
      for (String mode : MODES) {
        DedicatedScenarios.setLootMode(h, mode);
        String name = "outside an event in " + mode.toLowerCase() + " mode";
        expectCount(
            h, "the player's toss " + name, drops(h, "place toss " + PLAYER_SPOT), ADDED, 1);
        expectCount(h, "the spilled chest " + name, drops(h, "place spill 2300.5 4 0.5"), ADDED, 1);
        List<String> book = drops(h, "place book 2310.5 4 0.5");
        expectCount(h, "the placed book " + name, book, ADDED, 1);
        expectAncient(h, "the placed book " + name, book, 0);
      }
    } finally {
      DedicatedScenarios.setLootMode(h, "REPLACE");
    }
    return "books tossed or spilled outside a drop event stay vanilla in every mode";
  }

  private static void listener(Harness h, String kind) throws Exception {
    reply(h, "listener " + kind);
  }

  private static List<String> drops(Harness h, String arguments) throws Exception {
    return reply(h, arguments);
  }

  private static List<String> reply(Harness h, String arguments) throws Exception {
    return DedicatedScenarios.reply(h, "ietestspawn " + arguments, REPLY);
  }

  private static void expectCount(
      Harness h, String what, List<String> tokens, String token, int expected) {
    int count = Collections.frequency(tokens, token);
    h.check(count == expected, what + ": " + token + " x" + expected + " expected, got " + tokens);
  }

  private static void expectAncient(Harness h, String what, List<String> tokens, int expected) {
    long count = tokens.stream().filter(token -> token.startsWith(ANCIENT)).count();
    h.check(count == expected, what + ": " + expected + " Ancient Books expected, got " + tokens);
  }
}
