package com.dinoyoshi.immersiveenchanting.upgrade;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The tier upgrades the table offers. Plain data in and out, so the client's drawing and the
 * server's checks ask the same rules. Vanilla targets, level upgrades and rows below level 1 are
 * dropped on the way in.
 */
public final class UpgradeRules {

  /** No upgrades at all: the default, and what SME's switched-off config gives. */
  public static final UpgradeRules NONE = new UpgradeRules(Collections.<TierUpgrade>emptyList());

  private static final String VANILLA_PREFIX = "minecraft:";

  private final List<TierUpgrade> kept;
  private final Map<String, TierUpgrade> bySource;
  private final Set<String> upgradeOnly;

  public UpgradeRules(List<TierUpgrade> upgrades) {
    List<TierUpgrade> rows = new ArrayList<>();
    Map<String, TierUpgrade> map = new HashMap<>();
    Set<String> targets = new HashSet<>();
    for (TierUpgrade upgrade : upgrades) {
      if (isKept(upgrade)) {
        rows.add(upgrade);
        targets.add(upgrade.toId());
        map.putIfAbsent(upgrade.fromId(), upgrade);
      }
    }
    this.kept = Collections.unmodifiableList(rows);
    this.bySource = map;
    this.upgradeOnly = targets;
  }

  /** Every kept row, including a second row from a source that already has one. */
  public List<TierUpgrade> upgrades() {
    return kept;
  }

  private static boolean isKept(TierUpgrade upgrade) {
    return !upgrade.toId().startsWith(VANILLA_PREFIX)
        && !upgrade.fromId().equals(upgrade.toId())
        && upgrade.resultLevel() >= 1;
  }

  /** Whether a live upgrade leads into the enchantment, so it is only reached by upgrading. */
  public boolean isUpgradeOnly(String enchantmentId) {
    return upgradeOnly.contains(enchantmentId);
  }

  /**
   * Whether the enchantment may be bought directly at the item's current level. An upgrade-only
   * tier is not, until the item already has it.
   */
  public boolean allowsDirectPurchase(String enchantmentId, int equippedLevel) {
    return equippedLevel > 0 || !isUpgradeOnly(enchantmentId);
  }

  /**
   * The source a removal of the enchantment's last level falls back to: the kept upgrade that leads
   * into it. Several sources can lead into one target; the one that sorts first by id wins.
   */
  public Optional<String> fallbackAfterRemoving(String enchantmentId, int equippedLevel) {
    if (equippedLevel != 1) {
      return Optional.empty();
    }
    return bySource.values().stream()
        .filter(upgrade -> upgrade.toId().equals(enchantmentId))
        .map(TierUpgrade::fromId)
        .sorted()
        .findFirst();
  }

  /** The upgrade offered for an enchantment, present only when it is at its max level. */
  public Optional<TierUpgrade> upgradeFor(String enchantmentId, int equippedLevel, int maxLevel) {
    if (equippedLevel < maxLevel) {
      return Optional.empty();
    }
    return Optional.ofNullable(bySource.get(enchantmentId));
  }

  /**
   * Whether buying the enchantment at the level continues one of the item's enchantments at its max
   * level, so the purchase is that upgrade and nothing else.
   */
  public boolean isValidUpgrade(
      Map<String, Integer> equipped, Map<String, Integer> maxLevels, String toId, int level) {
    return upgradeInto(equipped, maxLevels, toId, level).isPresent();
  }

  /** The upgrade from one of the item's enchantments into the target at the level, if any. */
  public Optional<TierUpgrade> upgradeInto(
      Map<String, Integer> equipped, Map<String, Integer> maxLevels, String toId, int level) {
    for (Map.Entry<String, Integer> entry : equipped.entrySet()) {
      Integer max = maxLevels.get(entry.getKey());
      if (max == null) {
        continue;
      }
      Optional<TierUpgrade> upgrade = upgradeFor(entry.getKey(), entry.getValue(), max);
      if (upgrade.isPresent()
          && upgrade.get().toId().equals(toId)
          && upgrade.get().resultLevel() == level) {
        return upgrade;
      }
    }
    return Optional.empty();
  }
}
