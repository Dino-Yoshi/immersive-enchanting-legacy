package com.dinoyoshi.immersiveenchanting.util;

/** The rule for which enchantment level a hold to remove may take off. */
public final class EnchantmentRemoval {

  private EnchantmentRemoval() {}

  /**
   * Only the top level an item has can be removed, and only while the server allows removal. Levels
   * are one-based, as the enchanting tab shows them.
   */
  public static boolean canRemove(int nodeLevel, int equippedLevel, boolean allowed) {
    return allowed && nodeLevel == equippedLevel;
  }
}
