package com.dinoyoshi.immersiveenchanting.upgrade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.ToIntFunction;
import org.junit.jupiter.api.Test;

class RemovalTest {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String SMITE = "minecraft:smite";
  private static final String UNBREAKING = "minecraft:unbreaking";
  private static final String BANE = "minecraft:bane_of_arthropods";
  private static final String ADVANCED_SHARPNESS = "somanyenchantments:advancedsharpness";

  private static final UpgradeRules RULES =
      new UpgradeRules(
          Collections.singletonList(new TierUpgrade(SHARPNESS, ADVANCED_SHARPNESS, 1)));
  private static final ToIntFunction<String> MAX_LEVEL = id -> id.equals(SHARPNESS) ? 5 : 1;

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

  @Test
  void outcomeIsNothingAboveTheLastLevel() {
    assertEquals(
        Removal.Outcome.nothing(), outcome(item(ADVANCED_SHARPNESS, 2), ADVANCED_SHARPNESS));
  }

  @Test
  void outcomeIsNothingWhenNoUpgradeLeadsIn() {
    assertEquals(Removal.Outcome.nothing(), outcome(item(SMITE, 1), SMITE));
  }

  @Test
  void outcomeIsNothingForAnAbsentEnchantment() {
    assertEquals(Removal.Outcome.nothing(), outcome(item(SMITE, 5), SHARPNESS));
  }

  @Test
  void outcomeNamesTheSourceThatComesBack() {
    assertEquals(
        Removal.Outcome.comesBack(SHARPNESS, 5),
        outcome(item(ADVANCED_SHARPNESS, 1), ADVANCED_SHARPNESS));
  }

  @Test
  void outcomeComesBackBesideACompatibleEnchantment() {
    Map<String, Integer> item = pair(ADVANCED_SHARPNESS, 1, UNBREAKING, 3);
    assertEquals(Removal.Outcome.comesBack(SHARPNESS, 5), outcome(item, ADVANCED_SHARPNESS));
  }

  @Test
  void outcomeNamesTheEnchantmentTheSourceClashesWith() {
    assertEquals(
        Removal.Outcome.clashes(SHARPNESS, 5, SMITE),
        outcome(pair(ADVANCED_SHARPNESS, 1, SMITE, 5), ADVANCED_SHARPNESS));
  }

  @Test
  void outcomeNamesTheFirstOfSeveralClashes() {
    Map<String, Integer> item = new LinkedHashMap<>();
    item.put(ADVANCED_SHARPNESS, 1);
    item.put(UNBREAKING, 3);
    item.put(BANE, 5);
    item.put(SMITE, 5);
    assertEquals(Removal.Outcome.clashes(SHARPNESS, 5, BANE), outcome(item, ADVANCED_SHARPNESS));
  }

  @Test
  void booksNeverClash() {
    Removal.Outcome outcome =
        Removal.outcome(
            pair(ADVANCED_SHARPNESS, 1, SMITE, 5),
            ADVANCED_SHARPNESS,
            RULES,
            MAX_LEVEL,
            (a, b) -> true);
    assertEquals(Removal.Outcome.comesBack(SHARPNESS, 5), outcome);
  }

  @Test
  void afterAgreesWithTheOutcome() {
    assertAgreesWithOutcome(item(ADVANCED_SHARPNESS, 2), ADVANCED_SHARPNESS);
    assertAgreesWithOutcome(item(SMITE, 1), SMITE);
    assertAgreesWithOutcome(item(SMITE, 5), SHARPNESS);
    assertAgreesWithOutcome(item(ADVANCED_SHARPNESS, 1), ADVANCED_SHARPNESS);
    assertAgreesWithOutcome(pair(ADVANCED_SHARPNESS, 1, UNBREAKING, 3), ADVANCED_SHARPNESS);
    assertAgreesWithOutcome(pair(ADVANCED_SHARPNESS, 1, SMITE, 5), ADVANCED_SHARPNESS);
  }

  private static void assertAgreesWithOutcome(Map<String, Integer> item, String removedId) {
    Removal.Outcome outcome = outcome(item, removedId);
    Map<String, Integer> result = after(item, removedId);
    if (outcome.kind() == Removal.Outcome.Kind.COMES_BACK) {
      assertEquals(outcome.sourceLevel(), result.get(outcome.sourceId()).intValue());
    } else {
      assertNull(result.get(SHARPNESS));
    }
  }

  private static Map<String, Integer> after(Map<String, Integer> item, String removedId) {
    return Removal.after(item, removedId, RULES, MAX_LEVEL, RemovalTest::compatible);
  }

  private static Removal.Outcome outcome(Map<String, Integer> item, String removedId) {
    return Removal.outcome(item, removedId, RULES, MAX_LEVEL, RemovalTest::compatible);
  }

  /** Sharpness clashes with Smite and with Bane of Arthropods; everything else is compatible. */
  private static boolean compatible(String a, String b) {
    return !clashPair(a, b, SHARPNESS, SMITE) && !clashPair(a, b, SHARPNESS, BANE);
  }

  private static boolean clashPair(String a, String b, String x, String y) {
    return a.equals(x) && b.equals(y) || a.equals(y) && b.equals(x);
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
