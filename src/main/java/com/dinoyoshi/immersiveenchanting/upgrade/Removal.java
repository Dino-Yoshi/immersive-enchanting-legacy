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
    if (!source.isPresent()) {
      return Outcome.nothing();
    }
    int sourceLevel = maxLevel.applyAsInt(source.get());
    Optional<String> clash = Clashes.firstClash(source.get(), item.keySet(), removedId, compatible);
    if (clash.isPresent()) {
      return Outcome.clashes(source.get(), sourceLevel, clash.get());
    }
    return Outcome.comesBack(source.get(), sourceLevel);
  }

  /** The result of removing the last level of an enchantment: what, if anything, comes back. */
  public static final class Outcome {

    /** Whether anything comes back. */
    public enum Kind {
      NOTHING,
      COMES_BACK,
      CLASHES
    }

    private final Kind kind;
    @Nullable private final String sourceId;
    private final int sourceLevel;
    @Nullable private final String clashId;

    private Outcome(
        Kind kind, @Nullable String sourceId, int sourceLevel, @Nullable String clashId) {
      this.kind = kind;
      this.sourceId = sourceId;
      this.sourceLevel = sourceLevel;
      this.clashId = clashId;
    }

    static Outcome nothing() {
      return new Outcome(Kind.NOTHING, null, 0, null);
    }

    static Outcome comesBack(String sourceId, int sourceLevel) {
      return new Outcome(Kind.COMES_BACK, sourceId, sourceLevel, null);
    }

    /** The previous tier would come back, but the item already has {@code clashId}. */
    static Outcome clashes(String sourceId, int sourceLevel, String clashId) {
      return new Outcome(Kind.CLASHES, sourceId, sourceLevel, clashId);
    }

    public Kind kind() {
      return kind;
    }

    /** The previous tier, which comes back or would have, or null when nothing is in play. */
    @Nullable
    public String sourceId() {
      return sourceId;
    }

    public int sourceLevel() {
      return sourceLevel;
    }

    /** The enchantment on the item that the previous tier clashes with, or null. */
    @Nullable
    public String clashId() {
      return clashId;
    }

    @Override
    public boolean equals(Object other) {
      if (!(other instanceof Outcome)) {
        return false;
      }
      Outcome that = (Outcome) other;
      return kind == that.kind
          && sourceLevel == that.sourceLevel
          && Objects.equals(sourceId, that.sourceId)
          && Objects.equals(clashId, that.clashId);
    }

    @Override
    public int hashCode() {
      return Objects.hash(kind, sourceId, sourceLevel, clashId);
    }

    @Override
    public String toString() {
      if (kind == Kind.NOTHING) {
        return "NOTHING";
      }
      String text = kind + " " + sourceId + " " + sourceLevel;
      return clashId == null ? text : text + " " + clashId;
    }
  }
}
