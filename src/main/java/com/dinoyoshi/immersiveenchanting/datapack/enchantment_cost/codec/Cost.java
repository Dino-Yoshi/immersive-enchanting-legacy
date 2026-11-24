package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.StackView;

/** One option of a level: an item cost and the experience levels it takes. */
public final class Cost {

  private final ItemCost itemCost;
  private final int xpLevels;

  Cost(ItemCost itemCost, int xpLevels) {
    this.itemCost = itemCost;
    this.xpLevels = xpLevels;
  }

  public ItemCost itemCost() {
    return itemCost;
  }

  public int xpLevels() {
    return xpLevels;
  }

  /** An air item cost needs no item, so only the experience check applies. */
  boolean accepts(StackView stack, int experienceLevel) {
    return (itemCost.isValid(stack) || itemCost.allowsAir()) && experienceLevel >= xpLevels;
  }
}
