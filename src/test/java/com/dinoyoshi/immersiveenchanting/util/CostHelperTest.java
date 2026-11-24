package com.dinoyoshi.immersiveenchanting.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CostHelperTest {

  @Test
  void firstLevelIsAcceptedOnAnUnenchantedItem() {
    assertTrue(CostHelper.isNextLevel(false, 0, 1));
  }

  @Test
  void nextLevelIsAcceptedAfterTheEquippedOne() {
    assertTrue(CostHelper.isNextLevel(false, 2, 3));
  }

  @Test
  void skippingALevelIsRefused() {
    assertFalse(CostHelper.isNextLevel(false, 1, 3));
  }

  @Test
  void repeatingTheEquippedLevelIsRefused() {
    assertFalse(CostHelper.isNextLevel(false, 2, 2));
  }

  @Test
  void bookAcceptsAnEnchantmentItCannotApplyTo() {
    assertTrue(CostHelper.itemAccepts(true, false));
  }

  @Test
  void itemRefusesAnEnchantmentItCannotApplyTo() {
    assertFalse(CostHelper.itemAccepts(false, false));
  }

  @Test
  void itemAcceptsAnEnchantmentItCanApplyTo() {
    assertTrue(CostHelper.itemAccepts(false, true));
  }

  @Test
  void plainBookAcceptsAnyLevel() {
    assertTrue(CostHelper.isNextLevel(true, 0, 4));
  }

  @Test
  void replicateRunsWhenItsEntryIsRegisteredAndEnabled() {
    assertTrue(CostHelper.replicateEnabled(true, true));
  }

  @Test
  void replicateIsRefusedWhenItsEntryIsDisabled() {
    assertFalse(CostHelper.replicateEnabled(true, false));
  }

  @Test
  void replicateIsRefusedWhenItsEntryIsMissing() {
    assertFalse(CostHelper.replicateEnabled(false, true));
  }

  @Test
  void transmuteRunsWhenItsEntryIsRegisteredAndEnabled() {
    assertTrue(CostHelper.transmuteEnabled(true, true));
  }

  @Test
  void transmuteIsRefusedWhenItsEntryIsDisabled() {
    assertFalse(CostHelper.transmuteEnabled(true, false));
  }

  @Test
  void transmuteIsRefusedWhenItsEntryIsMissing() {
    assertFalse(CostHelper.transmuteEnabled(false, true));
  }
}
