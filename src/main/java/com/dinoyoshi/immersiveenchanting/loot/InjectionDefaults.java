package com.dinoyoshi.immersiveenchanting.loot;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;

/**
 * The built-in injection data: one entry per loot table that can get Ancient Books. Each entry
 * holds one object per layer, and the layers roll independently.
 */
final class InjectionDefaults {

  private static final List<TableInjection> TABLES =
      Collections.unmodifiableList(
          Arrays.asList(
              flatOnly("minecraft:chests/abandoned_mineshaft", 0.1),
              flatOnly("minecraft:chests/desert_pyramid", 0.1),
              flatOnly("minecraft:chests/end_city_treasure", 0.5),
              flatOnly("minecraft:chests/igloo_chest", 0.1),
              flatOnly("minecraft:chests/jungle_temple", 0.1),
              flatOnly("minecraft:chests/nether_bridge", 0.1),
              flatOnly("minecraft:chests/simple_dungeon", 0.1),
              flatOnly("minecraft:chests/stronghold_corridor", 0.1),
              flatOnly("minecraft:chests/stronghold_library", 0.5),
              flatOnly("minecraft:chests/woodland_mansion", 0.1)));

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

  private static TableInjection flatOnly(String table, double chance) {
    return new TableInjection(table, new FlatLayer(chance, 1, 2));
  }

  /** The layers of one loot table. */
  static final class TableInjection {

    private final String table;
    private final FlatLayer flat;

    TableInjection(String table, FlatLayer flat) {
      this.table = table;
      this.flat = flat;
    }

    String table() {
      return table;
    }

    FlatLayer flat() {
      return flat;
    }
  }
}
