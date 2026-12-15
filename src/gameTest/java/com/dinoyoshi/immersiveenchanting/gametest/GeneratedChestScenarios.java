package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig.EnchantedBookLootMode;
import java.util.Arrays;
import java.util.List;

/**
 * Generated chests in the default worldgen server: stand-ins fill chests at each point of a chunk's
 * population, and each scenario checks that the stand-in ran before it checks the chest. Each
 * scenario switches the option or the mode, then sets them back.
 */
final class GeneratedChestScenarios {

  private static final int OVERWORLD = 0;
  private static final int PRE_AT = 0;
  private static final String VANILLA_BOOK = "enchanted_book";
  private static final String ANCIENT_SHARPNESS = "ancient_book+minecraft:sharpness";
  private static final String ANCIENT_PROTECTION = "ancient_book+minecraft:protection";

  private GeneratedChestScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario("generated-chest-replace-at-every-point", GeneratedChestScenarios::replace),
        new Scenario("generated-chest-remove-mode", GeneratedChestScenarios::remove),
        new Scenario("generated-chest-keep-mode", GeneratedChestScenarios::keep),
        new Scenario("generated-chest-option-off", GeneratedChestScenarios::optionOff));
  }

  /**
   * Each stand-in point fills a chunk of its own, and each chest comes out as two Ancient Books.
   */
  private static String replace(Harness h) throws Exception {
    setOption(h, true);
    setMode(h, EnchantedBookLootMode.REPLACE);
    try {
      String[] points = {"pre", "populate", "low", "high"};
      StringBuilder text = new StringBuilder();
      for (int i = 0; i < points.length; i++) {
        int chunkX = 1000 + 2 * i;
        plan(h, chunkX, points[i]);
        request(h, chunkX);
        String counts = counts(h, chunkX);
        String chests = chests(h, chunkX);
        h.check(callsOf(counts, points[i]) >= 1, points[i] + " did not run: " + counts);
        h.check(
            chests.contains(ANCIENT_SHARPNESS) && chests.contains(ANCIENT_PROTECTION),
            points[i] + " chest does not hold both Ancient Books: " + chests);
        h.check(
            !chests.contains(VANILLA_BOOK), points[i] + " chest kept a vanilla book: " + chests);
        text.append(points[i]).append(" ").append(chests).append("; ");
      }
      return text.toString();
    } finally {
      restore(h);
    }
  }

  /** With REMOVE the vanilla book is deleted from the chest. */
  private static String remove(Harness h) throws Exception {
    setOption(h, true);
    setMode(h, EnchantedBookLootMode.REMOVE);
    try {
      int chunkX = 1010;
      plan(h, chunkX, "pre");
      request(h, chunkX);
      String chests = chests(h, chunkX);
      h.check(chests.endsWith("=none"), "the chest kept its book: " + chests);
      return chests;
    } finally {
      restore(h);
    }
  }

  /** With KEEP no scope opens, so the vanilla book stays with its levels. */
  private static String keep(Harness h) throws Exception {
    setOption(h, true);
    setMode(h, EnchantedBookLootMode.KEEP);
    try {
      int chunkX = 1020;
      plan(h, chunkX, "pre");
      request(h, chunkX);
      String chests = chests(h, chunkX);
      h.check(chests.contains(VANILLA_BOOK), "KEEP changed the chest: " + chests);
      return chests;
    } finally {
      restore(h);
    }
  }

  /** With the option off the book stays vanilla in a chest of the same chunk shape. */
  private static String optionOff(Harness h) throws Exception {
    setOption(h, false);
    setMode(h, EnchantedBookLootMode.REPLACE);
    try {
      String[] points = {"pre", "populate"};
      StringBuilder text = new StringBuilder();
      for (int i = 0; i < points.length; i++) {
        int chunkX = 1030 + 2 * i;
        plan(h, chunkX, points[i]);
        request(h, chunkX);
        String counts = counts(h, chunkX);
        String chests = chests(h, chunkX);
        h.check(callsOf(counts, points[i]) >= 1, points[i] + " did not run: " + counts);
        h.check(chests.contains(VANILLA_BOOK), "the option off changed the chest: " + chests);
        text.append(points[i]).append(" ").append(chests).append("; ");
      }
      return text.toString();
    } finally {
      restore(h);
    }
  }

  private static void restore(Harness h) throws Exception {
    setOption(h, true);
    setMode(h, EnchantedBookLootMode.REPLACE);
  }

  static void setOption(Harness h, boolean on) throws Exception {
    query(h, "option " + on);
  }

  static void setMode(Harness h, EnchantedBookLootMode mode) throws Exception {
    query(h, "mode " + mode.name());
  }

  private static void plan(Harness h, int chunkX, String point) throws Exception {
    query(h, "plan " + OVERWORLD + " " + chunkX + " 1000 " + point.toUpperCase());
  }

  static String request(Harness h, int chunkX) throws Exception {
    return request(h, chunkX, "request");
  }

  static String requestKeepingComparator(Harness h, int chunkX) throws Exception {
    return request(h, chunkX, "requestkeep");
  }

  private static String request(Harness h, int chunkX, String command) throws Exception {
    String reply = query(h, command + " " + OVERWORLD + " " + chunkX + " 1000");
    h.check(reply.contains("threw=none"), "the request threw: " + reply);
    h.check(reply.contains("populated=true"), "the chunk is not populated: " + reply);
    return reply;
  }

  /** The stand-in calls of one point, read from a counts reply. */
  static int callsOf(String counts, String point) {
    for (String token : counts.split(" ")) {
      if (token.startsWith(point + "=")) {
        return Integer.parseInt(token.substring(point.length() + 1));
      }
    }
    throw new ScenarioFailed("no calls for " + point + " in " + counts);
  }

  static String counts(Harness h, int chunkX) throws Exception {
    return query(h, "counts " + OVERWORLD + " " + chunkX + " 1000");
  }

  static String chests(Harness h, int chunkX) throws Exception {
    return query(h, "chests " + OVERWORLD + " " + chunkX + " 1000");
  }

  static String query(Harness h, String args) throws Exception {
    String sub = args.split(" ")[0];
    String prefix = GeneratedChestCommand.REPLY + sub + ": ";
    if (!Harness.dedicated()) {
      h.runServerCommand("ietestgen " + args);
      return lastReply(prefix);
    }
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

  /** The text of the latest reply with the prefix, for the integrated server. */
  private static String lastReply(String prefix) throws ScenarioFailed {
    List<String> replies = GeneratedChestCommand.REPLIES;
    for (int i = replies.size() - 1; i >= 0; i--) {
      if (replies.get(i).startsWith(prefix)) {
        return replies.get(i).substring(prefix.length());
      }
    }
    throw new ScenarioFailed("no reply with prefix " + prefix);
  }
}
