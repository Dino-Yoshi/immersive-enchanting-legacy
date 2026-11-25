package com.dinoyoshi.immersiveenchanting.loot;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;

/**
 * The built-in injection data: one entry per loot table that can get Ancient Books. Each entry
 * holds the flat layer and the themed layer, which roll independently. The lists are upstream's
 * per-structure lists, without the enchantments 1.12.2 lacks.
 */
final class InjectionDefaults {

  private static final double THEMED_CHANCE = 0.25;

  private static final List<String> MINESHAFT =
      Arrays.asList(
          "minecraft:bane_of_arthropods",
          "minecraft:blast_protection",
          "minecraft:knockback",
          "minecraft:looting",
          "minecraft:projectile_protection",
          "minecraft:protection",
          "minecraft:sharpness",
          "minecraft:silk_touch",
          "minecraft:smite",
          "minecraft:sweeping",
          "minecraft:unbreaking");
  private static final List<String> DESERT_PYRAMID =
      Arrays.asList(
          "minecraft:efficiency",
          "minecraft:fortune",
          "minecraft:silk_touch",
          "minecraft:unbreaking");
  private static final List<String> IGLOO = Arrays.asList("minecraft:frost_walker");
  private static final List<String> NETHER_BRIDGE =
      Arrays.asList(
          "minecraft:bane_of_arthropods",
          "minecraft:fire_aspect",
          "minecraft:fire_protection",
          "minecraft:flame",
          "minecraft:knockback",
          "minecraft:looting",
          "minecraft:sharpness",
          "minecraft:smite",
          "minecraft:sweeping");
  private static final List<String> DUNGEON =
      Arrays.asList(
          "minecraft:bane_of_arthropods",
          "minecraft:blast_protection",
          "minecraft:knockback",
          "minecraft:looting",
          "minecraft:projectile_protection",
          "minecraft:protection",
          "minecraft:sharpness",
          "minecraft:smite",
          "minecraft:sweeping",
          "minecraft:thorns");
  private static final List<String> STRONGHOLD_CORRIDOR =
      Arrays.asList(
          "minecraft:blast_protection",
          "minecraft:projectile_protection",
          "minecraft:protection",
          "minecraft:thorns");
  private static final List<String> WOODLAND_MANSION =
      Arrays.asList("minecraft:infinity", "minecraft:power", "minecraft:punch");

  private static final List<TableInjection> TABLES =
      Collections.unmodifiableList(
          Arrays.asList(
              table("minecraft:chests/abandoned_mineshaft", 0.1, MINESHAFT),
              table("minecraft:chests/desert_pyramid", 0.1, DESERT_PYRAMID),
              anyEnabledTable("minecraft:chests/end_city_treasure", 0.5, 1, 2),
              table("minecraft:chests/igloo_chest", 0.1, IGLOO),
              table("minecraft:chests/jungle_temple", 0.1, DESERT_PYRAMID),
              table("minecraft:chests/nether_bridge", 0.1, NETHER_BRIDGE),
              table("minecraft:chests/simple_dungeon", 0.1, DUNGEON),
              table("minecraft:chests/stronghold_corridor", 0.1, STRONGHOLD_CORRIDOR),
              anyEnabledTable("minecraft:chests/stronghold_library", 0.5, 1, 3),
              table("minecraft:chests/woodland_mansion", 0.1, WOODLAND_MANSION)));

  private InjectionDefaults() {}

  static List<TableInjection> tables() {
    return TABLES;
  }

  /** The injection for the loot table, or null when the table gets no Ancient Books. */
  @Nullable
  static TableInjection forTable(String table) {
    for (TableInjection injection : TABLES) {
      if (injection.table().equals(table)) {
        return injection;
      }
    }
    return null;
  }

  /** A table whose themed layer adds one book from its list. */
  private static TableInjection table(String table, double flatChance, List<String> list) {
    return new TableInjection(
        table,
        new InjectionLayer(flatChance, 1, 2, null),
        new InjectionLayer(THEMED_CHANCE, 1, 1, list));
  }

  /** A table whose themed layer draws its books from any Enabled enchantment. */
  private static TableInjection anyEnabledTable(
      String table, double flatChance, int minThemed, int maxThemed) {
    return new TableInjection(
        table,
        new InjectionLayer(flatChance, 1, 2, null),
        new InjectionLayer(THEMED_CHANCE, minThemed, maxThemed, null));
  }

  /** The layers of one loot table. */
  static final class TableInjection {

    private final String table;
    private final InjectionLayer flat;
    private final InjectionLayer themed;

    TableInjection(String table, InjectionLayer flat, InjectionLayer themed) {
      this.table = table;
      this.flat = flat;
      this.themed = themed;
    }

    String table() {
      return table;
    }

    InjectionLayer flat() {
      return flat;
    }

    InjectionLayer themed() {
      return themed;
    }
  }
}
