package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost;

/** The player who pays a cost. */
public interface Payer {

  boolean creative();

  int experienceLevel();

  void addExperienceLevels(int amount);
}
