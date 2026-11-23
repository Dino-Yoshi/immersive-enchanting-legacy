package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost;

/** The item registry and the ore dictionary, as cost files need them. */
public interface ItemLookup {

  /** True when an item with this id, such as {@code minecraft:sharpness}, exists. */
  boolean hasItem(String id);

  /** True when this ore dictionary name, such as {@code gemLapis}, is known. */
  boolean hasOreName(String name);
}
