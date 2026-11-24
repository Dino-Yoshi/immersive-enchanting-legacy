package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip;

import net.minecraft.item.ItemStack;

/** One item that a cost shows, with the experience levels it takes. */
public final class RenderedCost {

  private final ItemStack stack;
  private final int xpLevels;

  RenderedCost(ItemStack stack, int xpLevels) {
    this.stack = stack;
    this.xpLevels = xpLevels;
  }

  public ItemStack stack() {
    return stack;
  }

  public int xpLevels() {
    return xpLevels;
  }
}
