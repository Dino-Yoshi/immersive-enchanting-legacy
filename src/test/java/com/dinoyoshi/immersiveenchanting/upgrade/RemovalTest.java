package com.dinoyoshi.immersiveenchanting.upgrade;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RemovalTest {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String SMITE = "minecraft:smite";
  private static final String UNBREAKING = "minecraft:unbreaking";
  private static final String ADVANCED_SHARPNESS = "somanyenchantments:advancedsharpness";

  private static final UpgradeRules RULES =
      new UpgradeRules(
          Collections.singletonList(new TierUpgrade(SHARPNESS, ADVANCED_SHARPNESS, 1)));

  @Test
  void removingALevelAboveOneLowersItByOne() {
    Map<String, Integer> item = item(SHARPNESS, 3);
    assertEquals(item(SHARPNESS, 2), after(item, SHARPNESS));
  }

  @Test
  void removingAnAbsentEnchantmentChangesNothing() {
    Map<String, Integer> item = item(SMITE, 5);
    assertEquals(item(SMITE, 5), after(item, SHARPNESS));
  }

  @Test
  void theInputItemIsNotChanged() {
    Map<String, Integer> item = item(ADVANCED_SHARPNESS, 1);
    after(item, ADVANCED_SHARPNESS);
    assertEquals(item(ADVANCED_SHARPNESS, 1), item);
  }

  @Test
  void removingTheLastLevelOfAnUpgradeRestoresItsSourceAtMax() {
    assertEquals(item(SHARPNESS, 5), after(item(ADVANCED_SHARPNESS, 1), ADVANCED_SHARPNESS));
  }

  @Test
  void theFallbackIsNotRestoredWhenItWouldClash() {
    Map<String, Integer> item = pair(ADVANCED_SHARPNESS, 1, SMITE, 5);
    assertEquals(item(SMITE, 5), after(item, ADVANCED_SHARPNESS));
  }

  @Test
  void theFallbackIsRestoredBesideAnEnchantmentItDoesNotClashWith() {
    Map<String, Integer> item = pair(ADVANCED_SHARPNESS, 1, UNBREAKING, 3);
    assertEquals(pair(SHARPNESS, 5, UNBREAKING, 3), after(item, ADVANCED_SHARPNESS));
  }

  private static Map<String, Integer> after(Map<String, Integer> item, String removedId) {
    return Removal.after(
        item, removedId, RULES, id -> id.equals(SHARPNESS) ? 5 : 1, RemovalTest::compatible);
  }

  /** Sharpness and Smite clash; everything else is compatible. */
  private static boolean compatible(String a, String b) {
    return !(a.equals(SHARPNESS) && b.equals(SMITE) || a.equals(SMITE) && b.equals(SHARPNESS));
  }

  private static Map<String, Integer> item(String id, int level) {
    return pair(id, level, null, 0);
  }

  private static Map<String, Integer> pair(
      String first, int firstLevel, String second, int secondLevel) {
    Map<String, Integer> item = new LinkedHashMap<>();
    item.put(first, firstLevel);
    if (second != null) {
      item.put(second, secondLevel);
    }
    return item;
  }
}
