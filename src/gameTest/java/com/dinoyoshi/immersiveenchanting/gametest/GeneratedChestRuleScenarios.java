package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig.EnchantedBookLootMode;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Every conversion rule on generated chests, slot by slot. The mixed stand-in fills a chest with
 * room and a full chest beside it at the populate pre point, and each scenario checks both chests
 * after the chunk is populated. The option and the mode are set and then restored.
 */
final class GeneratedChestRuleScenarios {

  private static final int OVERWORLD = 0;
  private static final String POINT = "pre";
  private static final String FULL = "full-" + POINT + "=";
  private static final String ROOMY = POINT + "=";
  private static final String BOOK_SHARPNESS = "minecraft:sharpness";
  private static final String BOOK_PROTECTION = "minecraft:protection";
  private static final String BOOK_UNBREAKING = "minecraft:unbreaking";
  private static final String BOOK_EFFICIENCY = "minecraft:efficiency";
  private static final String BOOK_MENDING = "minecraft:mending";

  private GeneratedChestRuleScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario("generated-chest-rule-replace", GeneratedChestRuleScenarios::replace),
        new Scenario("generated-chest-rule-remove", GeneratedChestRuleScenarios::remove),
        new Scenario("generated-chest-rule-keep", GeneratedChestRuleScenarios::keep),
        new Scenario("generated-chest-rule-option-off", GeneratedChestRuleScenarios::optionOff));
  }

  /** Launch A, without So Many Enchantments: the stand-ins are on for that launch only. */
  static List<Scenario> noSme() {
    return Collections.singletonList(
        new Scenario("generated-chest-no-sme-replace", GeneratedChestRuleScenarios::noSmeReplace));
  }

  private static String replace(Harness h) throws Exception {
    return rules(
        h,
        1012,
        true,
        EnchantedBookLootMode.REPLACE,
        slots(
            0, "ancient_book+" + BOOK_SHARPNESS,
            1, "ancient_book+" + BOOK_EFFICIENCY,
            2, "ancient_book+" + BOOK_MENDING,
            4, "diamond",
            5, "ancient_book+" + BOOK_PROTECTION,
            6, "ancient_book+" + BOOK_UNBREAKING),
        fullKept());
  }

  private static String remove(Harness h) throws Exception {
    return rules(
        h,
        1014,
        true,
        EnchantedBookLootMode.REMOVE,
        slots(2, "ancient_book+" + BOOK_MENDING, 4, "diamond"),
        fullWith(Collections.emptyMap()));
  }

  private static String keep(Harness h) throws Exception {
    return rules(h, 1022, true, EnchantedBookLootMode.KEEP, roomyKept(), fullKept());
  }

  private static String optionOff(Harness h) throws Exception {
    return rules(h, 1034, false, EnchantedBookLootMode.REPLACE, roomyKept(), fullKept());
  }

  private static String noSmeReplace(Harness h) throws Exception {
    return rules(
        h,
        1036,
        true,
        EnchantedBookLootMode.REPLACE,
        slots(
            0, "ancient_book+" + BOOK_SHARPNESS,
            1, "ancient_book+" + BOOK_EFFICIENCY,
            2, "ancient_book+" + BOOK_MENDING,
            4, "diamond",
            5, "ancient_book+" + BOOK_PROTECTION,
            6, "ancient_book+" + BOOK_UNBREAKING),
        fullKept());
  }

  /** Runs one chunk with the option and the mode, and checks the roomy and the full chest. */
  private static String rules(
      Harness h,
      int chunkX,
      boolean option,
      EnchantedBookLootMode mode,
      Map<Integer, String> roomy,
      Map<Integer, String> full)
      throws Exception {
    GeneratedChestScenarios.setOption(h, option);
    GeneratedChestScenarios.setMode(h, mode);
    try {
      GeneratedChestScenarios.query(h, "plan 0 " + chunkX + " 1000 PRE mixed");
      GeneratedChestScenarios.request(h, chunkX);
      String counts = GeneratedChestScenarios.counts(h, chunkX);
      h.check(GeneratedChestScenarios.callsOf(counts, POINT) >= 1, "pre did not run: " + counts);
      String chests = GeneratedChestScenarios.chests(h, chunkX);
      Map<Integer, String> actualRoomy = slotsOf(chests, ROOMY);
      Map<Integer, String> actualFull = slotsOf(chests, FULL);
      h.check(
          actualRoomy.equals(roomy),
          "the roomy chest in " + mode + " is " + actualRoomy + ", expected " + roomy);
      h.check(
          actualFull.equals(full),
          "the full chest in " + mode + " is " + actualFull + ", expected " + full);
      return chests;
    } finally {
      GeneratedChestScenarios.setOption(h, true);
      GeneratedChestScenarios.setMode(h, EnchantedBookLootMode.REPLACE);
    }
  }

  /**
   * The roomy chest as it was filled: the books, the Ancient Book, the empty book and the diamond.
   */
  private static Map<Integer, String> roomyKept() {
    return slots(
        0, "enchanted_book+" + BOOK_SHARPNESS + "+" + BOOK_PROTECTION + "+" + BOOK_UNBREAKING,
        1, "enchanted_book+" + BOOK_EFFICIENCY,
        2, "ancient_book+" + BOOK_MENDING,
        3, "enchanted_book",
        4, "diamond");
  }

  /** The full chest as it was filled: cobblestone, and a vanilla book with no room. */
  private static Map<Integer, String> fullKept() {
    return fullWith(slots(26, "enchanted_book+" + BOOK_SHARPNESS + "+" + BOOK_PROTECTION));
  }

  /** The full chest's 26 cobblestones, with the given slots on top of them. */
  private static Map<Integer, String> fullWith(Map<Integer, String> others) {
    Map<Integer, String> full = new TreeMap<>();
    for (int slot = 0; slot < 26; slot++) {
      full.put(slot, "cobblestone");
    }
    full.putAll(others);
    return full;
  }

  /** Builds a slot map from alternating slot and text pairs. */
  private static Map<Integer, String> slots(Object... slotsAndText) {
    Map<Integer, String> slots = new TreeMap<>();
    for (int i = 0; i < slotsAndText.length; i += 2) {
      slots.put((Integer) slotsAndText[i], (String) slotsAndText[i + 1]);
    }
    return slots;
  }

  /**
   * The slots of one chest in a chests reply, read from its "key=" part. Each slot reads as
   * slot:item, with the stored enchantments after it.
   */
  private static Map<Integer, String> slotsOf(String chests, String key) {
    for (String part : chests.split(" ")) {
      if (part.startsWith(key)) {
        return parseSlots(part.substring(key.length()));
      }
    }
    throw new ScenarioFailed("no " + key + " chest in " + chests);
  }

  private static Map<Integer, String> parseSlots(String text) {
    Map<Integer, String> slots = new TreeMap<>();
    if ("none".equals(text)) {
      return slots;
    }
    for (String entry : text.split(",")) {
      int colon = entry.indexOf(':');
      slots.put(Integer.parseInt(entry.substring(0, colon)), entry.substring(colon + 1));
    }
    return slots;
  }
}
