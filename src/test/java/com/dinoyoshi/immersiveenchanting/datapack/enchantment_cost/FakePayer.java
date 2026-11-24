package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost;

/** A player with a fixed mode and an experience level that payments change. */
final class FakePayer implements Payer {

  private final boolean creative;
  private int experienceLevel;

  FakePayer(boolean creative, int experienceLevel) {
    this.creative = creative;
    this.experienceLevel = experienceLevel;
  }

  @Override
  public boolean creative() {
    return creative;
  }

  @Override
  public int experienceLevel() {
    return experienceLevel;
  }

  @Override
  public void addExperienceLevels(int amount) {
    experienceLevel += amount;
  }
}
