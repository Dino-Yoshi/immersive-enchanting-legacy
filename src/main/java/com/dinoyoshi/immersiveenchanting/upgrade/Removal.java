package com.dinoyoshi.immersiveenchanting.upgrade;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiPredicate;
import java.util.function.ToIntFunction;

/** What an item holds after one level of an enchantment is removed. */
public final class Removal {

  private Removal() {}

  /**
   * A copy of the item with one level of the removed enchantment taken off. When that was its last
   * level, the tier it was bought from comes back at its max level, unless it would clash with what
   * is left.
   */
  public static Map<String, Integer> after(
      Map<String, Integer> item,
      String removedId,
      UpgradeRules rules,
      ToIntFunction<String> maxLevel,
      BiPredicate<String, String> compatible) {
    Map<String, Integer> result = new LinkedHashMap<>(item);
    int level = item.getOrDefault(removedId, 0);
    if (level > 1) {
      result.put(removedId, level - 1);
    } else if (level == 1) {
      result.remove(removedId);
      Optional<String> source = rules.fallbackAfterRemoving(removedId, level);
      if (source.isPresent() && !Clashes.clashes(source.get(), result.keySet(), null, compatible)) {
        result.put(source.get(), maxLevel.applyAsInt(source.get()));
      }
    }
    return result;
  }
}
