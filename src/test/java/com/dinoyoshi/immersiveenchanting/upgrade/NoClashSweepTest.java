package com.dinoyoshi.immersiveenchanting.upgrade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.ToIntFunction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Every upgrade of each recorded config, against every enchantment, never leaves a clash. */
class NoClashSweepTest {

  private static final String SMITE = "minecraft:smite";
  private static final String ADVANCED_SHARPNESS = "somanyenchantments:advancedsharpness";

  @ParameterizedTest
  @ValueSource(strings = {"player-stable", "player-beta", "sme-default"})
  void removalNeverLeavesAClashingPair(String name) throws IOException {
    UpgradeRules rules = new UpgradeRules(SmeFixtures.upgrades(name));
    SmeFixtures.ClashTable table = SmeFixtures.clashes(name);
    ToIntFunction<String> maxLevel = maxLevels(name);
    int checked = 0;
    for (TierUpgrade upgrade : rules.upgrades()) {
      String target = upgrade.toId();
      for (String other : table.ids()) {
        if (other.equals(target) || !table.compatible(target, other)) {
          continue;
        }
        Map<String, Integer> item = pair(target, 1, other, 1);
        Map<String, Integer> result =
            Removal.after(item, target, rules, maxLevel, table::compatible);
        assertNoClash(result, table, name + ": removing " + target + " from " + item);
        checked++;
      }
    }
    assertTrue(checked > 0, name + ": no removal was checked");
  }

  @ParameterizedTest
  @ValueSource(strings = {"player-stable", "player-beta", "sme-default"})
  void upgradeNeverLeavesAClashingPair(String name) throws IOException {
    UpgradeRules rules = new UpgradeRules(SmeFixtures.upgrades(name));
    SmeFixtures.ClashTable table = SmeFixtures.clashes(name);
    int checked = 0;
    for (TierUpgrade upgrade : rules.upgrades()) {
      String source = upgrade.fromId();
      String target = upgrade.toId();
      for (String other : table.ids()) {
        if (other.equals(source)
            || other.equals(target)
            || !table.compatible(source, other)
            || Clashes.clashes(target, Arrays.asList(source, other), source, table::compatible)) {
          continue;
        }
        Map<String, Integer> result = pair(target, upgrade.resultLevel(), other, 1);
        assertNoClash(result, table, name + ": upgrading " + source + " to " + target);
        checked++;
      }
    }
    assertTrue(checked > 0, name + ": no upgrade was checked");
  }

  @ParameterizedTest
  @ValueSource(strings = {"player-stable", "player-beta", "sme-default"})
  void purchaseNeverLeavesAClashingPair(String name) throws IOException {
    SmeFixtures.ClashTable table = SmeFixtures.clashes(name);
    int checked = 0;
    for (String held : table.ids()) {
      for (String bought : table.ids()) {
        if (held.equals(bought)
            || Clashes.clashes(bought, Collections.singletonList(held), null, table::compatible)) {
          continue;
        }
        assertNoClash(
            pair(held, 1, bought, 1), table, name + ": buying " + bought + " beside " + held);
        checked++;
      }
    }
    assertTrue(checked > 0, name + ": no purchase was checked");
  }

  @ParameterizedTest
  @ValueSource(strings = {"player-stable", "player-beta", "sme-default"})
  void removalOutcomeAgreesWithTheItemAfter(String name) throws IOException {
    UpgradeRules rules = new UpgradeRules(SmeFixtures.upgrades(name));
    SmeFixtures.ClashTable table = SmeFixtures.clashes(name);
    ToIntFunction<String> maxLevel = maxLevels(name);
    int checked = 0;
    for (TierUpgrade upgrade : rules.upgrades()) {
      String target = upgrade.toId();
      Optional<String> source = rules.fallbackAfterRemoving(target, 1);
      if (!source.isPresent()) {
        continue;
      }
      for (String other : table.ids()) {
        if (other.equals(target) || other.equals(source.get())) {
          continue;
        }
        String context = name + ": removing " + target + " beside " + other;
        Map<String, Integer> item = pair(target, 1, other, 1);
        Removal.Outcome outcome = Removal.outcome(item, target, rules, maxLevel, table::compatible);
        Map<String, Integer> result =
            Removal.after(item, target, rules, maxLevel, table::compatible);
        assertNotEquals(Removal.Outcome.Kind.NOTHING, outcome.kind(), context);
        if (outcome.kind() == Removal.Outcome.Kind.COMES_BACK) {
          assertEquals(outcome.sourceLevel(), result.get(source.get()).intValue(), context);
        } else {
          assertFalse(result.containsKey(source.get()), context);
        }
        if (outcome.kind() == Removal.Outcome.Kind.CLASHES) {
          assertEquals(other, outcome.clashId(), context);
          assertFalse(table.compatible(source.get(), other), context);
        }
        checked++;
      }
    }
    assertTrue(checked > 0, name + ": no removal outcome was checked");
  }

  @Test
  void removingAdvancedSharpnessBesideSmiteLeavesSmiteOnlyOnBeta() throws IOException {
    UpgradeRules rules = new UpgradeRules(SmeFixtures.upgrades("player-beta"));
    Map<String, Integer> result =
        Removal.after(
            pair(ADVANCED_SHARPNESS, 1, SMITE, 5),
            ADVANCED_SHARPNESS,
            rules,
            maxLevels("player-beta"),
            SmeFixtures.clashes("player-beta")::compatible);
    assertEquals(Collections.singletonMap(SMITE, 5), result);
  }

  private static ToIntFunction<String> maxLevels(String name) throws IOException {
    Map<String, Integer> max = new HashMap<>();
    for (SmeFixtures.Row row : SmeFixtures.rows(name)) {
      max.put(row.fromId, row.fromMax);
      max.put(row.toId, row.toMax);
    }
    return id -> max.getOrDefault(id, 1);
  }

  private static Map<String, Integer> pair(
      String first, int firstLevel, String second, int secondLevel) {
    Map<String, Integer> item = new LinkedHashMap<>();
    item.put(first, firstLevel);
    item.put(second, secondLevel);
    return item;
  }

  private static void assertNoClash(
      Map<String, Integer> item, SmeFixtures.ClashTable table, String context) {
    List<String> ids = new ArrayList<>(item.keySet());
    for (int i = 0; i < ids.size(); i++) {
      for (int j = i + 1; j < ids.size(); j++) {
        if (!table.compatible(ids.get(i), ids.get(j))) {
          fail(context + " leaves " + ids.get(i) + " beside " + ids.get(j));
        }
      }
    }
  }
}
