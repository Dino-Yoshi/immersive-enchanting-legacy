package com.dinoyoshi.immersiveenchanting.upgrade;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiPredicate;
import java.util.function.ToIntFunction;
import javax.annotation.Nullable;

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
      Outcome outcome = outcome(item, removedId, rules, maxLevel, compatible);
      if (outcome.kind() == Outcome.Kind.COMES_BACK) {
        result.put(outcome.sourceId(), outcome.sourceLevel());
      }
    }
    return result;
  }

  /** What removing the item's last level of the enchantment leaves, without changing the item. */
  public static Outcome outcome(
      Map<String, Integer> item,
      String removedId,
      UpgradeRules rules,
      ToIntFunction<String> maxLevel,
      BiPredicate<String, String> compatible) {
    if (item.getOrDefault(removedId, 0) != 1) {
      return Outcome.nothing();
    }
    Optional<String> source = rules.fallbackAfterRemoving(removedId, 1);
    if (!source.isPresent()
        || Clashes.clashes(source.get(), item.keySet(), removedId, compatible)) {
      return Outcome.nothing();
    }
    return Outcome.comesBack(source.get(), maxLevel.applyAsInt(source.get()));
  }

  /** The result of removing the last level of an enchantment: what, if anything, comes back. */
  public static final class Outcome {

    /** Whether anything comes back. */
    public enum Kind {
      NOTHING,
      COMES_BACK
    }

    private final Kind kind;
    @Nullable private final String sourceId;
    private final int sourceLevel;

    private Outcome(Kind kind, @Nullable String sourceId, int sourceLevel) {
      this.kind = kind;
      this.sourceId = sourceId;
      this.sourceLevel = sourceLevel;
    }

    static Outcome nothing() {
      return new Outcome(Kind.NOTHING, null, 0);
    }

    static Outcome comesBack(String sourceId, int sourceLevel) {
      return new Outcome(Kind.COMES_BACK, sourceId, sourceLevel);
    }

    public Kind kind() {
      return kind;
    }

    /** The enchantment that comes back, or null when nothing does. */
    @Nullable
    public String sourceId() {
      return sourceId;
    }

    public int sourceLevel() {
      return sourceLevel;
    }

    @Override
    public boolean equals(Object other) {
      if (!(other instanceof Outcome)) {
        return false;
      }
      Outcome that = (Outcome) other;
      return kind == that.kind
          && sourceLevel == that.sourceLevel
          && Objects.equals(sourceId, that.sourceId);
    }

    @Override
    public int hashCode() {
      return Objects.hash(kind, sourceId, sourceLevel);
    }

    @Override
    public String toString() {
      return kind == Kind.NOTHING ? "NOTHING" : "COMES_BACK " + sourceId + " " + sourceLevel;
    }
  }
}
