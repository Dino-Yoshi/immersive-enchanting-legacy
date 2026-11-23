package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost;

/** The parts of an item stack that cost matching and payment use. */
public interface StackView {

  String itemId();

  int meta();

  int count();

  boolean isOre(String oreName);

  void shrink(int amount);
}
