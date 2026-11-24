package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** The options for each level of one enchantment or special entry. */
public final class CostLevels {

  private final Map<Integer, CostHolder> levels;

  CostLevels(Map<Integer, CostHolder> levels) {
    this.levels = levels;
  }

  Map<Integer, CostHolder> levels() {
    return levels;
  }

  public CostHolder getLevel(int level) {
    CostHolder holder = levels.get(level);
    return holder != null ? holder : CostHolder.EMPTY;
  }

  public int maxLevel() {
    return levels.isEmpty() ? 0 : Collections.max(levels.keySet());
  }

  /** Every option of every level, in no particular order. */
  public List<Cost> getAllLevels() {
    List<Cost> result = new ArrayList<>();
    for (CostHolder holder : levels.values()) {
      result.addAll(holder.costs());
    }
    return result;
  }
}
