package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.StackView;
import java.util.Collections;
import java.util.List;

/** The options for one level. Paying takes the first option that is accepted. */
public final class CostHolder {

  public static final CostHolder EMPTY = new CostHolder(Collections.<Cost>emptyList());

  private final List<Cost> costs;

  CostHolder(List<Cost> costs) {
    this.costs = costs;
  }

  public List<Cost> costs() {
    return costs;
  }

  public Cost firstAccepted(StackView stack, int experienceLevel) {
    for (Cost cost : costs) {
      if (cost.accepts(stack, experienceLevel)) {
        return cost;
      }
    }
    return null;
  }
}
