package com.dinoyoshi.immersiveenchanting.upgrade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class UpgradeRulesTest {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String ADVANCED_SHARPNESS = "somanyenchantments:advancedsharpness";
  private static final String SUPREME_SHARPNESS = "somanyenchantments:supremesharpness";

  @ParameterizedTest
  @ValueSource(
      strings = {"dregora-stable", "dregora-beta", "sme-default", "mode-0", "edited-order"})
  void offersEveryKeptRowAtItsMaxLevel(String name) throws IOException {
    UpgradeRules rules = new UpgradeRules(SmeFixtures.upgrades(name));
    for (SmeFixtures.Row row : SmeFixtures.rows(name)) {
      if (row.toId.startsWith("minecraft:") || row.fromId.equals(row.toId)) {
        continue;
      }
      if (row.resultLevel < 1) {
        continue;
      }
      assertEquals(
          Optional.of(row.upgrade()),
          rules.upgradeFor(row.fromId, row.fromMax, row.fromMax),
          name + ": " + row.fromId);
    }
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"dregora-stable", "dregora-beta", "sme-default", "mode-0", "edited-order"})
  void offersNothingBelowMaxLevel(String name) throws IOException {
    UpgradeRules rules = new UpgradeRules(SmeFixtures.upgrades(name));
    for (SmeFixtures.Row row : SmeFixtures.rows(name)) {
      if (row.fromMax > 1) {
        assertFalse(
            rules.upgradeFor(row.fromId, row.fromMax - 1, row.fromMax).isPresent(),
            name + ": " + row.fromId);
      }
    }
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"dregora-stable", "dregora-beta", "sme-default", "mode-0", "edited-order"})
  void neverOffersAVanillaResult(String name) throws IOException {
    UpgradeRules rules = new UpgradeRules(SmeFixtures.upgrades(name));
    for (SmeFixtures.Row row : SmeFixtures.rows(name)) {
      Optional<TierUpgrade> offered = rules.upgradeFor(row.fromId, row.fromMax, row.fromMax);
      offered.ifPresent(upgrade -> assertFalse(upgrade.toId().startsWith("minecraft:")));
    }
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"dregora-stable", "dregora-beta", "sme-default", "mode-0", "edited-order"})
  void neverOffersALevelUpgrade(String name) throws IOException {
    UpgradeRules rules = new UpgradeRules(SmeFixtures.upgrades(name));
    for (SmeFixtures.Row row : SmeFixtures.rows(name)) {
      Optional<TierUpgrade> offered = rules.upgradeFor(row.fromId, row.fromMax, row.fromMax);
      offered.ifPresent(upgrade -> assertFalse(upgrade.fromId().equals(upgrade.toId())));
    }
  }

  @Test
  void upgradingOffOffersNothing() throws IOException {
    UpgradeRules rules = new UpgradeRules(SmeFixtures.upgrades("upgrading-off"));
    for (SmeFixtures.Row row : SmeFixtures.rows("dregora-stable")) {
      assertFalse(rules.upgradeFor(row.fromId, row.fromMax, row.fromMax).isPresent());
    }
  }

  @Test
  void dropsASelfRowAndAVanillaTargetAndALevelBelowOne() {
    UpgradeRules rules =
        new UpgradeRules(
            Arrays.asList(
                new TierUpgrade(SHARPNESS, SHARPNESS, 1),
                new TierUpgrade("somanyenchantments:lesser", "minecraft:knockback", 1),
                new TierUpgrade("somanyenchantments:zero", ADVANCED_SHARPNESS, 0)));
    assertFalse(rules.upgradeFor(SHARPNESS, 5, 5).isPresent());
    assertFalse(rules.upgradeFor("somanyenchantments:lesser", 2, 2).isPresent());
    assertFalse(rules.upgradeFor("somanyenchantments:zero", 2, 2).isPresent());
  }

  @Test
  void listsEveryKeptRowIncludingASecondRowFromOneSource() {
    TierUpgrade first = new TierUpgrade(SHARPNESS, ADVANCED_SHARPNESS, 1);
    TierUpgrade second = new TierUpgrade(SHARPNESS, SUPREME_SHARPNESS, 1);
    UpgradeRules rules =
        new UpgradeRules(
            Arrays.asList(
                first,
                second,
                new TierUpgrade(SHARPNESS, SHARPNESS, 1),
                new TierUpgrade("somanyenchantments:lesser", "minecraft:knockback", 1),
                new TierUpgrade("somanyenchantments:zero", ADVANCED_SHARPNESS, 0)));
    assertEquals(Arrays.asList(first, second), rules.upgrades());
  }

  @Test
  void listsNothingWithNoRules() {
    assertTrue(UpgradeRules.NONE.upgrades().isEmpty());
  }

  @Test
  void offersTheUpgradeOfAnEnchantmentAtItsMaxLevel() {
    UpgradeRules rules = sharpnessChain();
    assertEquals(
        Optional.of(new TierUpgrade(SHARPNESS, ADVANCED_SHARPNESS, 1)),
        rules.upgradeFor(SHARPNESS, 5, 5));
  }

  @Test
  void validatesASharpnessVPurchaseOfAdvancedSharpnessI() {
    UpgradeRules rules = sharpnessChain();
    assertTrue(rules.isValidUpgrade(equipped(SHARPNESS, 5), maxes(), ADVANCED_SHARPNESS, 1));
  }

  @Test
  void refusesAWrongTargetAWrongLevelAndASourceBelowMax() {
    UpgradeRules rules = sharpnessChain();
    assertFalse(rules.isValidUpgrade(equipped(SHARPNESS, 5), maxes(), SUPREME_SHARPNESS, 1));
    assertFalse(rules.isValidUpgrade(equipped(SHARPNESS, 5), maxes(), ADVANCED_SHARPNESS, 2));
    assertFalse(rules.isValidUpgrade(equipped(SHARPNESS, 4), maxes(), ADVANCED_SHARPNESS, 1));
  }

  @Test
  void validatesAdvancedSharpnessVIntoSupremeSharpnessI() {
    UpgradeRules rules = sharpnessChain();
    assertTrue(
        rules.isValidUpgrade(equipped(ADVANCED_SHARPNESS, 5), maxes(), SUPREME_SHARPNESS, 1));
  }

  @Test
  void refusesEverythingWithNoRules() {
    assertFalse(
        UpgradeRules.NONE.isValidUpgrade(equipped(SHARPNESS, 5), maxes(), ADVANCED_SHARPNESS, 1));
  }

  private static UpgradeRules sharpnessChain() {
    return new UpgradeRules(
        Arrays.asList(
            new TierUpgrade(SHARPNESS, ADVANCED_SHARPNESS, 1),
            new TierUpgrade(ADVANCED_SHARPNESS, SUPREME_SHARPNESS, 1)));
  }

  private static Map<String, Integer> equipped(String id, int level) {
    return Collections.singletonMap(id, level);
  }

  private static Map<String, Integer> maxes() {
    Map<String, Integer> maxes = new HashMap<>();
    maxes.put(SHARPNESS, 5);
    maxes.put(ADVANCED_SHARPNESS, 5);
    return maxes;
  }
}
