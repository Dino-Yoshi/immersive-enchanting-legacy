package com.dinoyoshi.immersiveenchanting.datapack.pack_icons;

import java.util.List;
import net.minecraft.util.ResourceLocation;

/**
 * One CIT rule: the picture a resource pack gives an enchanted book with some enchantments at some
 * levels.
 */
final class CitRule {

  private final List<String> enchantmentIds;
  private final List<Integer> numericIds;
  private final List<LevelRange> levels;
  private final int weight;
  private final ResourceLocation texture;

  CitRule(
      List<String> enchantmentIds,
      List<Integer> numericIds,
      List<LevelRange> levels,
      int weight,
      ResourceLocation texture) {
    this.enchantmentIds = enchantmentIds;
    this.numericIds = numericIds;
    this.levels = levels;
    this.weight = weight;
    this.texture = texture;
  }

  /** Whether the rule names the enchantment by its full id or by its numeric id. */
  boolean names(String enchantmentId, int numericId) {
    return enchantmentIds.contains(enchantmentId)
        || (numericId != -1 && numericIds.contains(numericId));
  }

  /** Whether the rule is for this level. A rule with no levels is for every level. */
  boolean matches(int level) {
    if (levels.isEmpty()) {
      return true;
    }
    for (LevelRange range : levels) {
      if (range.contains(level)) {
        return true;
      }
    }
    return false;
  }

  List<LevelRange> levels() {
    return levels;
  }

  int weight() {
    return weight;
  }

  ResourceLocation texture() {
    return texture;
  }

  /** The levels from min to max, both included. */
  static final class LevelRange {

    private final int min;
    private final int max;

    LevelRange(int min, int max) {
      this.min = min;
      this.max = max;
    }

    int min() {
      return min;
    }

    int max() {
      return max;
    }

    boolean contains(int level) {
      return min <= level && level <= max;
    }
  }
}
