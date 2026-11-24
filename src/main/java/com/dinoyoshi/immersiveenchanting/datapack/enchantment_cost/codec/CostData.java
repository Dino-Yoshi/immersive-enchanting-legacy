package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec;

import java.util.Collections;

/** One cost file: whether it is enabled and what each level costs. */
public final class CostData {

  public static final CostData EMPTY =
      new CostData(true, new CostLevels(Collections.<Integer, CostHolder>emptyMap()));

  private final boolean enabled;
  private final CostLevels levelCosts;

  CostData(boolean enabled, CostLevels levelCosts) {
    this.enabled = enabled;
    this.levelCosts = levelCosts;
  }

  public boolean enabled() {
    return enabled;
  }

  public CostLevels levelCosts() {
    return levelCosts;
  }
}
