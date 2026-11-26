package com.dinoyoshi.immersiveenchanting.upgrade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiPredicate;
import org.junit.jupiter.api.Test;

class ClashesTest {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String SMITE = "minecraft:smite";
  private static final String BANE = "minecraft:bane_of_arthropods";
  private static final String ADVANCED_SHARPNESS = "somanyenchantments:advancedsharpness";
  private static final String ADVANCED_SMITE = "somanyenchantments:advancedsmite";
  private static final String ADVANCED_BANE = "somanyenchantments:advancedbaneofarthropods";
  private static final String SUPREME_SHARPNESS = "somanyenchantments:supremesharpness";
  private static final String SUPREME_SMITE = "somanyenchantments:supremesmite";
  private static final String SUPREME_BANE = "somanyenchantments:supremebaneofarthropods";
  private static final String PENETRATING_EDGE = "somanyenchantments:penetratingedge";
  private static final String SPELL_BREAKER = "somanyenchantments:spellbreaker";
  private static final String UNBREAKING = "minecraft:unbreaking";
  private static final String LOOTING = "minecraft:looting";

  private static final BiPredicate<String, String> GROUPS =
      compatibleWith(
          Arrays.asList(
              Arrays.asList(SHARPNESS, SMITE, BANE),
              Arrays.asList(ADVANCED_SHARPNESS, ADVANCED_SMITE, ADVANCED_BANE),
              Arrays.asList(
                  SUPREME_SHARPNESS,
                  SUPREME_SMITE,
                  SUPREME_BANE,
                  PENETRATING_EDGE,
                  SPELL_BREAKER)));

  @Test
  void advancedSmiteClashesWithAdvancedSharpness() {
    assertTrue(
        Clashes.clashes(ADVANCED_SMITE, Arrays.asList(SMITE, ADVANCED_SHARPNESS), SMITE, GROUPS));
  }

  @Test
  void advancedSmiteDoesNotClashWithoutAdvancedSharpness() {
    assertFalse(Clashes.clashes(ADVANCED_SMITE, Arrays.asList(SMITE), SMITE, GROUPS));
  }

  @Test
  void supremeSharpnessClashesWithSpellBreaker() {
    assertTrue(
        Clashes.clashes(
            SUPREME_SHARPNESS,
            Arrays.asList(ADVANCED_SHARPNESS, SPELL_BREAKER),
            ADVANCED_SHARPNESS,
            GROUPS));
  }

  @Test
  void supremeSharpnessDoesNotClashWithoutSpellBreaker() {
    assertFalse(
        Clashes.clashes(
            SUPREME_SHARPNESS, Arrays.asList(ADVANCED_SHARPNESS), ADVANCED_SHARPNESS, GROUPS));
  }

  @Test
  void ignoredIdNeverCounts() {
    assertFalse(
        Clashes.clashes(SUPREME_SHARPNESS, Arrays.asList(SPELL_BREAKER), SPELL_BREAKER, GROUPS));
  }

  @Test
  void nothingIsIgnoredWhenNoIdIsGiven() {
    assertTrue(Clashes.clashes(SUPREME_SHARPNESS, Arrays.asList(SPELL_BREAKER), null, GROUPS));
  }

  @Test
  void anEnchantmentNeverClashesWithItself() {
    assertFalse(Clashes.clashes(SHARPNESS, Arrays.asList(SHARPNESS), null, GROUPS));
  }

  @Test
  void anEmptyItemNeverClashes() {
    assertFalse(Clashes.clashes(ADVANCED_SMITE, Collections.emptyList(), null, GROUPS));
  }

  @Test
  void onlyTheClashingEnchantmentOfSeveralMatters() {
    List<String> items = Arrays.asList(UNBREAKING, LOOTING, SPELL_BREAKER);
    assertTrue(Clashes.clashes(SUPREME_SHARPNESS, items, null, GROUPS));
    assertFalse(
        Clashes.clashes(SUPREME_SHARPNESS, Arrays.asList(UNBREAKING, LOOTING), null, GROUPS));
  }

  @Test
  void firstClashNamesTheFirstClashingIdInOrder() {
    List<String> items = Arrays.asList(UNBREAKING, SMITE, BANE);
    assertEquals(Optional.of(SMITE), Clashes.firstClash(SHARPNESS, items, null, GROUPS));
    assertEquals(
        Optional.of(BANE),
        Clashes.firstClash(SHARPNESS, Arrays.asList(UNBREAKING, BANE, SMITE), null, GROUPS));
  }

  @Test
  void firstClashIsEmptyWhenNothingClashes() {
    assertEquals(
        Optional.empty(),
        Clashes.firstClash(SUPREME_SHARPNESS, Arrays.asList(UNBREAKING, LOOTING), null, GROUPS));
  }

  /** A predicate that is true unless both ids share a group, groups given as plain data. */
  private static BiPredicate<String, String> compatibleWith(List<List<String>> groups) {
    Map<String, Integer> groupOf = new HashMap<>();
    for (int i = 0; i < groups.size(); i++) {
      for (String id : groups.get(i)) {
        groupOf.put(id, i);
      }
    }
    return (a, b) -> {
      Integer groupA = groupOf.get(a);
      return groupA == null || !groupA.equals(groupOf.get(b));
    };
  }
}
