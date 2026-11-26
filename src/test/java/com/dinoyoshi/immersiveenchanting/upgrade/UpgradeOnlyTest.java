package com.dinoyoshi.immersiveenchanting.upgrade;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class UpgradeOnlyTest {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String ADVANCED_SHARPNESS = "somanyenchantments:advancedsharpness";

  static String[] fixtureNames() {
    return SmeFixtures.NAMES;
  }

  private static boolean isKept(SmeFixtures.Row row) {
    return !row.toId.startsWith("minecraft:")
        && !row.fromId.equals(row.toId)
        && row.resultLevel >= 1;
  }

  @ParameterizedTest
  @MethodSource("fixtureNames")
  void everyKeptTargetIsUpgradeOnly(String name) throws IOException {
    UpgradeRules rules = new UpgradeRules(SmeFixtures.upgrades(name));
    for (SmeFixtures.Row row : SmeFixtures.rows(name)) {
      if (isKept(row)) {
        assertTrue(rules.isUpgradeOnly(row.toId), name + ": " + row.toId);
      }
    }
  }

  @ParameterizedTest
  @MethodSource("fixtureNames")
  void vanillaEnchantmentsAreNeverUpgradeOnly(String name) throws IOException {
    UpgradeRules rules = new UpgradeRules(SmeFixtures.upgrades(name));
    for (SmeFixtures.Row row : SmeFixtures.rows(name)) {
      if (row.toId.startsWith("minecraft:")) {
        assertFalse(rules.isUpgradeOnly(row.toId), name + ": " + row.toId);
      }
    }
  }

  @ParameterizedTest
  @MethodSource("fixtureNames")
  void sourceThatIsNeverATargetIsNotUpgradeOnly(String name) throws IOException {
    UpgradeRules rules = new UpgradeRules(SmeFixtures.upgrades(name));
    Set<String> targets = new HashSet<>();
    for (SmeFixtures.Row row : SmeFixtures.rows(name)) {
      if (isKept(row)) {
        targets.add(row.toId);
      }
    }
    for (SmeFixtures.Row row : SmeFixtures.rows(name)) {
      if (!targets.contains(row.fromId)) {
        assertFalse(rules.isUpgradeOnly(row.fromId), name + ": " + row.fromId);
      }
    }
  }

  @Test
  void sharpnessIsNotUpgradeOnlyUnderSmeDefault() throws IOException {
    UpgradeRules rules = new UpgradeRules(SmeFixtures.upgrades("sme-default"));
    assertFalse(rules.isUpgradeOnly(SHARPNESS));
    assertTrue(rules.isUpgradeOnly(ADVANCED_SHARPNESS));
  }

  @ParameterizedTest
  @MethodSource("fixtureNames")
  void directPurchaseOfUpgradeOnlyTierNeedsTheTierAlreadyOnTheItem(String name) throws IOException {
    UpgradeRules rules = new UpgradeRules(SmeFixtures.upgrades(name));
    for (SmeFixtures.Row row : SmeFixtures.rows(name)) {
      if (isKept(row)) {
        assertFalse(rules.allowsDirectPurchase(row.toId, 0), name + ": " + row.toId);
        assertTrue(rules.allowsDirectPurchase(row.toId, 1), name + ": " + row.toId);
      }
    }
  }

  @Test
  void directPurchaseOfVanillaSharpnessIsAlwaysAllowed() throws IOException {
    UpgradeRules rules = new UpgradeRules(SmeFixtures.upgrades("sme-default"));
    assertTrue(rules.allowsDirectPurchase(SHARPNESS, 0));
  }
}
