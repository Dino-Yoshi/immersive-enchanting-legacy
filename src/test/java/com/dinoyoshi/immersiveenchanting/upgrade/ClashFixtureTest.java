package com.dinoyoshi.immersiveenchanting.upgrade;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ClashFixtureTest {

  private static final String ADVANCED_SMITE = "somanyenchantments:advancedsmite";
  private static final String ADVANCED_SHARPNESS = "somanyenchantments:advancedsharpness";
  private static final String SMITE = "minecraft:smite";
  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String SUPREME_SHARPNESS = "somanyenchantments:supremesharpness";
  private static final String SPELL_BREAKER = "somanyenchantments:spellbreaker";

  @Test
  void playerBetaReadsTheReportedPairs() throws IOException {
    SmeFixtures.ClashTable table = SmeFixtures.clashes("player-beta");

    assertFalse(table.compatible(ADVANCED_SMITE, ADVANCED_SHARPNESS));
    assertTrue(table.compatible(SMITE, ADVANCED_SHARPNESS));
    assertFalse(table.compatible(SHARPNESS, SMITE));
    assertFalse(table.compatible(SUPREME_SHARPNESS, SPELL_BREAKER));
  }

  @ParameterizedTest
  @ValueSource(strings = {"player-stable", "player-beta", "sme-default"})
  void everyConfigListsEnchantmentsAndAgreesWithItself(String config) throws IOException {
    SmeFixtures.ClashTable table = SmeFixtures.clashes(config);
    List<String> ids = table.ids();

    assertFalse(ids.isEmpty());
    for (String a : ids) {
      for (String b : ids) {
        if (!a.equals(b)) {
          assertTrue(table.compatible(a, b) == table.compatible(b, a), a + " and " + b);
        }
      }
    }
  }
}
