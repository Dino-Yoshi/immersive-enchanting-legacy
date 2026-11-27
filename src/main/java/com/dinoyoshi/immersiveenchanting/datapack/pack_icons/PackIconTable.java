package com.dinoyoshi.immersiveenchanting.datapack.pack_icons;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.TreeSet;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import net.minecraft.util.ResourceLocation;

/** The picture each resource pack gives an enchanted book, by enchantment and level. */
public final class PackIconTable {

  private static final String MCPATCHER = "assets/minecraft/mcpatcher/cit/";
  private static final String OPTIFINE = "assets/minecraft/optifine/cit/";
  private static final PackIconTable EMPTY =
      new PackIconTable(Collections.emptyList(), id -> -1, 0);

  private final List<CitRule> rules;
  private final ToIntFunction<String> numericIdOf;
  private final int rejected;

  private PackIconTable(List<CitRule> rules, ToIntFunction<String> numericIdOf, int rejected) {
    this.rules = rules;
    this.numericIdOf = numericIdOf;
    this.rejected = rejected;
  }

  /**
   * The table for these packs, given lowest priority first. Each pack maps a path inside it to the
   * file's text. Only rule files under the CIT folders are read. The numeric id of an enchantment
   * is asked for on each lookup, because it depends on the world.
   */
  public static PackIconTable build(
      List<Map<String, String>> packs, ToIntFunction<String> numericIdOf) {
    List<CitRule> rules = new ArrayList<>();
    int rejected = 0;
    for (int index = packs.size() - 1; index >= 0; index--) {
      Map<String, String> pack = packs.get(index);
      List<CitRule> packRules = new ArrayList<>();
      for (String path : new TreeSet<>(pack.keySet())) {
        if (!isRuleFile(path)) {
          continue;
        }
        Optional<CitRule> rule = CitRuleParser.parse(path, pack.get(path));
        if (rule.isPresent()) {
          packRules.add(rule.get());
        } else {
          rejected++;
        }
      }
      packRules.sort(Comparator.comparingInt(CitRule::weight).reversed());
      rules.addAll(packRules);
    }
    return new PackIconTable(rules, numericIdOf, rejected);
  }

  public static PackIconTable empty() {
    return EMPTY;
  }

  /**
   * The picture for an enchantment at a level. Rules are tried in overlap order: the highest pack,
   * then the highest weight, then the path. A rule for the level wins. With none, the rules of the
   * nearest lower level that has one win, or of the lowest level when none is lower.
   */
  public Optional<ResourceLocation> texture(String enchantmentId, int level) {
    int numericId = numericIdOf.applyAsInt(enchantmentId);
    List<CitRule> candidates =
        rules.stream()
            .filter(rule -> rule.names(enchantmentId, numericId))
            .collect(Collectors.toList());
    OptionalInt served = servedLevel(candidates, level);
    if (!served.isPresent()) {
      return Optional.empty();
    }
    int target = served.getAsInt();
    return candidates.stream()
        .filter(rule -> rule.matches(target))
        .findFirst()
        .map(CitRule::texture);
  }

  /** The rule files read into the table. */
  public int ruleFiles() {
    return rules.size();
  }

  /** The rule files that were skipped for not following the supported format. */
  public int rejected() {
    return rejected;
  }

  private static OptionalInt servedLevel(List<CitRule> candidates, int level) {
    if (candidates.stream().anyMatch(rule -> rule.matches(level))) {
      return OptionalInt.of(level);
    }
    List<CitRule.LevelRange> ranges = new ArrayList<>();
    candidates.forEach(rule -> ranges.addAll(rule.levels()));
    OptionalInt below =
        ranges.stream()
            .filter(range -> range.min() < level)
            .mapToInt(range -> Math.min(range.max(), level - 1))
            .max();
    if (below.isPresent()) {
      return below;
    }
    return ranges.stream().mapToInt(CitRule.LevelRange::min).min();
  }

  private static boolean isRuleFile(String path) {
    return (path.startsWith(MCPATCHER) || path.startsWith(OPTIFINE))
        && path.endsWith(".properties");
  }
}
