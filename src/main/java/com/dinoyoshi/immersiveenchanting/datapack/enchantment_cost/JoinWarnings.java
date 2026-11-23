package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.CostData;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Picks the warnings a player sees on joining, from the cost registry they were sent. */
public final class JoinWarnings {

  public static final String COST_FILES_MISSING = "immersiveenchanting.warn.cost_files_missing";
  public static final String INVALID_COST_FILE = "immersiveenchanting.warn.invalid_cost_file";
  public static final String TOO_MANY_COST_FILES = "immersiveenchanting.warn.too_many_cost_files";
  public static final String ENCHANTING_FUELS_MISSING =
      "immersiveenchanting.warn.enchanting_fuels_missing";

  private JoinWarnings() {}

  /** A translation key and the one argument it takes, or null when it takes none. */
  public static final class Warning {

    private final String key;
    private final String argument;

    Warning(String key, String argument) {
      this.key = key;
      this.argument = argument;
    }

    public String key() {
      return key;
    }

    public String argument() {
      return argument;
    }
  }

  /**
   * The warnings for a registry against every enchantment in the game, in upstream's order: missing
   * enchantments, invalid levels, unrecognised files, fuels, transmute, replicate.
   */
  public static List<Warning> select(CostRegistry registry, Collection<String> enchantments) {
    List<Warning> warnings = new ArrayList<>();
    boolean missing = false;
    List<String> invalid = new ArrayList<>();
    for (String enchantment : enchantments) {
      if (!registry.isRegistered(enchantment)) {
        missing = true;
      } else if (hasLevelGap(registry.get(enchantment))) {
        invalid.add(enchantment);
      }
    }
    if (missing) {
      warnings.add(new Warning(COST_FILES_MISSING, null));
    }
    if (!invalid.isEmpty()) {
      warnings.add(new Warning(INVALID_COST_FILE, join(invalid)));
    }
    if (registry.hasUnrecognised()) {
      warnings.add(new Warning(TOO_MANY_COST_FILES, null));
    }
    if (!registry.isRegistered(CostRegistry.ENCHANTING_FUELS)) {
      warnings.add(new Warning(ENCHANTING_FUELS_MISSING, null));
    }
    if (!registry.isRegistered(CostRegistry.TRANSMUTE)) {
      warnings.add(new Warning(COST_FILES_MISSING, null));
    }
    if (!registry.isRegistered(CostRegistry.REPLICATE)) {
      warnings.add(new Warning(COST_FILES_MISSING, null));
    }
    return warnings;
  }

  /** True when some level from 1 to the highest has no option. */
  private static boolean hasLevelGap(CostData data) {
    int max = data.levelCosts().maxLevel();
    for (int level = 1; level <= max; level++) {
      if (data.levelCosts().getLevel(level).costs().isEmpty()) {
        return true;
      }
    }
    return false;
  }

  private static String join(List<String> ids) {
    StringBuilder text = new StringBuilder();
    for (String id : ids) {
      if (text.length() > 0) {
        text.append(", ");
      }
      text.append(id);
    }
    return text.toString();
  }
}
