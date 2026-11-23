package com.dinoyoshi.immersiveenchanting.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EnchantmentRemovalTest {

  @Test
  void topEquippedLevelCanBeRemovedWhenAllowed() {
    assertTrue(EnchantmentRemoval.canRemove(2, 2, true));
  }

  @Test
  void lowerLevelCannotBeRemovedWhileHigherIsEquipped() {
    assertFalse(EnchantmentRemoval.canRemove(1, 2, true));
  }

  @Test
  void levelNotEquippedCannotBeRemoved() {
    assertFalse(EnchantmentRemoval.canRemove(1, 0, true));
  }

  @Test
  void topEquippedLevelCannotBeRemovedWhenDisabled() {
    assertFalse(EnchantmentRemoval.canRemove(2, 2, false));
  }
}
