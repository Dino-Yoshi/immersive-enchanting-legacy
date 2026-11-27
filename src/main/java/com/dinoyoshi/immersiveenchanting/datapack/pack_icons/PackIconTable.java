package com.dinoyoshi.immersiveenchanting.datapack.pack_icons;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.TreeSet;
import net.minecraft.util.ResourceLocation;

/** The picture each resource pack gives an enchanted book, by enchantment and level. */
public final class PackIconTable {

  private static final String MCPATCHER = "assets/minecraft/mcpatcher/cit/";
  private static final String OPTIFINE = "assets/minecraft/optifine/cit/";
  private static final PackIconTable EMPTY = new PackIconTable(Collections.emptyMap(), 0, 0);

  private final Map<String, List<CitRule>> rules;
  private final int ruleFiles;
  private final int rejected;

  private PackIconTable(Map<String, List<CitRule>> rules, int ruleFiles, int rejected) {
    this.rules = rules;
    this.ruleFiles = ruleFiles;
    this.rejected = rejected;
  }

  /**
   * The table for these packs, given lowest priority first. Each pack maps a path inside it to the
   * file's text. Only rule files under the CIT folders are read.
   */
  public static PackIconTable build(List<Map<String, String>> packs) {
    Map<String, List<CitRule>> rules = new HashMap<>();
    int ruleFiles = 0;
    int rejected = 0;
    for (int index = packs.size() - 1; index >= 0; index--) {
      Map<String, String> pack = packs.get(index);
      for (String path : new TreeSet<>(pack.keySet())) {
        if (!isRuleFile(path)) {
          continue;
        }
        Optional<CitRule> rule = CitRuleParser.parse(path, pack.get(path));
        if (rule.isPresent()) {
          rules
              .computeIfAbsent(rule.get().enchantmentId(), id -> new ArrayList<>())
              .add(rule.get());
          ruleFiles++;
        } else {
          rejected++;
        }
      }
    }
    return new PackIconTable(rules, ruleFiles, rejected);
  }

  public static PackIconTable empty() {
    return EMPTY;
  }

  /**
   * The picture for an enchantment at a level. A rule for the level wins, the highest pack first.
   * With none, the nearest lower level that has one wins, or the lowest level when none is lower.
   */
  public Optional<ResourceLocation> texture(String enchantmentId, int level) {
    List<CitRule> candidates = rules.getOrDefault(enchantmentId, Collections.emptyList());
    for (CitRule rule : candidates) {
      if (!rule.level().isPresent() || rule.level().getAsInt() == level) {
        return Optional.of(rule.texture());
      }
    }
    return fallback(candidates, level);
  }

  /** The rule files read into the table. */
  public int ruleFiles() {
    return ruleFiles;
  }

  /** The rule files that were skipped for not following the supported format. */
  public int rejected() {
    return rejected;
  }

  private static Optional<ResourceLocation> fallback(List<CitRule> candidates, int level) {
    OptionalInt below = OptionalInt.empty();
    OptionalInt lowest = OptionalInt.empty();
    for (CitRule rule : candidates) {
      if (!rule.level().isPresent()) {
        continue;
      }
      int candidate = rule.level().getAsInt();
      if (candidate < level && (!below.isPresent() || candidate > below.getAsInt())) {
        below = OptionalInt.of(candidate);
      }
      if (!lowest.isPresent() || candidate < lowest.getAsInt()) {
        lowest = OptionalInt.of(candidate);
      }
    }
    OptionalInt target = below.isPresent() ? below : lowest;
    if (!target.isPresent()) {
      return Optional.empty();
    }
    for (CitRule rule : candidates) {
      if (rule.level().equals(target)) {
        return Optional.of(rule.texture());
      }
    }
    return Optional.empty();
  }

  private static boolean isRuleFile(String path) {
    return (path.startsWith(MCPATCHER) || path.startsWith(OPTIFINE))
        && path.endsWith(".properties");
  }
}
