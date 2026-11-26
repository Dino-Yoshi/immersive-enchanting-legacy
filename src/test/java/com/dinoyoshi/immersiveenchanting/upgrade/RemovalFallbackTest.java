package com.dinoyoshi.immersiveenchanting.upgrade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RemovalFallbackTest {

  @ParameterizedTest
  @ValueSource(
      strings = {"dregora-stable", "dregora-beta", "sme-default", "mode-0", "edited-order"})
  void removingTheLastLevelFallsBackToItsKeptSource(String name) throws IOException {
    UpgradeRules rules = new UpgradeRules(SmeFixtures.upgrades(name));
    Map<String, TierUpgrade> keptBySource = keptBySource(name);
    for (TierUpgrade upgrade : keptBySource.values()) {
      Optional<String> fallback = rules.fallbackAfterRemoving(upgrade.toId(), 1);
      assertTrue(fallback.isPresent(), name + ": no fallback into " + upgrade.toId());
      assertTrue(
          keptBySource.containsKey(fallback.get())
              && keptBySource.get(fallback.get()).toId().equals(upgrade.toId()),
          name + ": " + fallback.get() + " does not lead into " + upgrade.toId());
    }
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"dregora-stable", "dregora-beta", "sme-default", "mode-0", "edited-order"})
  void fallsBackToTheOnlySourceWhenOneRowLeadsIn(String name) throws IOException {
    UpgradeRules rules = new UpgradeRules(SmeFixtures.upgrades(name));
    Map<String, Set<String>> sourcesByTarget = sourcesByTarget(keptBySource(name));
    for (Map.Entry<String, Set<String>> entry : sourcesByTarget.entrySet()) {
      if (entry.getValue().size() == 1) {
        assertEquals(
            Optional.of(entry.getValue().iterator().next()),
            rules.fallbackAfterRemoving(entry.getKey(), 1),
            name + ": " + entry.getKey());
      }
    }
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"dregora-stable", "dregora-beta", "sme-default", "mode-0", "edited-order"})
  void removingAnyLevelAboveOneHasNoFallback(String name) throws IOException {
    UpgradeRules rules = new UpgradeRules(SmeFixtures.upgrades(name));
    for (TierUpgrade upgrade : keptBySource(name).values()) {
      assertFalse(rules.fallbackAfterRemoving(upgrade.toId(), 2).isPresent(), name);
      assertFalse(rules.fallbackAfterRemoving(upgrade.toId(), 5).isPresent(), name);
    }
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"dregora-stable", "dregora-beta", "sme-default", "mode-0", "edited-order"})
  void anEnchantmentNoKeptRowTargetsHasNoFallback(String name) throws IOException {
    UpgradeRules rules = new UpgradeRules(SmeFixtures.upgrades(name));
    Set<String> targets = sourcesByTarget(keptBySource(name)).keySet();
    for (SmeFixtures.Row row : SmeFixtures.rows(name)) {
      if (!targets.contains(row.fromId)) {
        assertFalse(
            rules.fallbackAfterRemoving(row.fromId, 1).isPresent(), name + ": " + row.fromId);
      }
    }
    assertFalse(rules.fallbackAfterRemoving("somanyenchantments:unknown", 1).isPresent(), name);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"dregora-stable", "dregora-beta", "sme-default", "mode-0", "edited-order"})
  void aVanillaTargetHasNoFallback(String name) throws IOException {
    UpgradeRules rules = new UpgradeRules(SmeFixtures.upgrades(name));
    for (SmeFixtures.Row row : SmeFixtures.rows(name)) {
      if (row.toId.startsWith("minecraft:")) {
        assertFalse(rules.fallbackAfterRemoving(row.toId, 1).isPresent(), name + ": " + row.toId);
      }
    }
  }

  @Test
  void upgradingOffHasNoFallback() throws IOException {
    UpgradeRules rules = new UpgradeRules(SmeFixtures.upgrades("upgrading-off"));
    for (SmeFixtures.Row row : SmeFixtures.rows("dregora-stable")) {
      assertFalse(rules.fallbackAfterRemoving(row.toId, 1).isPresent(), row.toId);
    }
  }

  @Test
  void severalSourcesIntoOneTargetFallBackToTheFirstById() {
    UpgradeRules rules =
        new UpgradeRules(
            Arrays.asList(
                new TierUpgrade("somanyenchantments:zeta", "somanyenchantments:target", 1),
                new TierUpgrade("somanyenchantments:alpha", "somanyenchantments:target", 1)));
    assertEquals(
        Optional.of("somanyenchantments:alpha"),
        rules.fallbackAfterRemoving("somanyenchantments:target", 1));
  }

  /** The first kept row for each source, as the rules keep them. */
  private static Map<String, TierUpgrade> keptBySource(String name) throws IOException {
    Map<String, TierUpgrade> kept = new HashMap<>();
    for (SmeFixtures.Row row : SmeFixtures.rows(name)) {
      boolean keep =
          !row.toId.startsWith("minecraft:")
              && !row.fromId.equals(row.toId)
              && row.resultLevel >= 1;
      if (keep && !kept.containsKey(row.fromId)) {
        kept.put(row.fromId, row.upgrade());
      }
    }
    return kept;
  }

  private static Map<String, Set<String>> sourcesByTarget(Map<String, TierUpgrade> keptBySource) {
    Map<String, Set<String>> sources = new HashMap<>();
    for (TierUpgrade upgrade : keptBySource.values()) {
      Set<String> set = sources.get(upgrade.toId());
      if (set == null) {
        set = new HashSet<>();
        sources.put(upgrade.toId(), set);
      }
      set.add(upgrade.fromId());
    }
    return sources;
  }
}
