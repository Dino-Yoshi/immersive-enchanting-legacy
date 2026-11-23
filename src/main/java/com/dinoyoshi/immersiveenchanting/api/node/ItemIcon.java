package com.dinoyoshi.immersiveenchanting.api.node;

import net.minecraft.item.ItemStack;

/** An item stack drawn on a node. */
public final class ItemIcon implements NodeIcon {

  private final ItemStack stack;

  public ItemIcon(ItemStack stack) {
    this.stack = stack;
  }

  public ItemStack stack() {
    return stack;
  }
}
