package com.dinoyoshi.immersiveenchanting.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * The values are copied from upstream's all_tables_ancient_books.json (flat layer, 6.0.1), keeping
 * only the tables that exist in 1.12.2.
 */
class InjectionDefaultsTest {

  private static final Map<String, Double> UPSTREAM_FLAT_CHANCES = upstreamFlatChances();

  @Test
  void flatLayerTargetsTheTenKeptTables() {
    Set<String> expected = new TreeSet<>(UPSTREAM_FLAT_CHANCES.keySet());
    assertEquals(10, expected.size());
    assertEquals(expected, new TreeSet<>(tableNames()));
  }

  @Test
  void strongholdCrossingAndVillageBlacksmithGetNoBooks() {
    List<String> tables = tableNames();
    assertFalse(tables.contains("minecraft:chests/stronghold_crossing"));
    assertFalse(tables.contains("minecraft:chests/village_blacksmith"));
  }

  @Test
  void flatChanceIsTenPercentExceptEndCityAndStrongholdLibrary() {
    for (InjectionDefaults.TableInjection injection : InjectionDefaults.tables()) {
      double expected = UPSTREAM_FLAT_CHANCES.get(injection.table());
      assertEquals(expected, injection.flat().chance(), 0.0, injection.table());
    }
  }

  @Test
  void flatLayerAddsOneOrTwoBooks() {
    for (InjectionDefaults.TableInjection injection : InjectionDefaults.tables()) {
      assertEquals(1, injection.flat().minBooks(), injection.table());
      assertEquals(2, injection.flat().maxBooks(), injection.table());
    }
  }

  private static List<String> tableNames() {
    List<String> names = new ArrayList<>();
    for (InjectionDefaults.TableInjection injection : InjectionDefaults.tables()) {
      names.add(injection.table());
    }
    return names;
  }

  private static Map<String, Double> upstreamFlatChances() {
    Map<String, Double> chances = new LinkedHashMap<>();
    chances.put("minecraft:chests/abandoned_mineshaft", 0.1);
    chances.put("minecraft:chests/desert_pyramid", 0.1);
    chances.put("minecraft:chests/end_city_treasure", 0.5);
    chances.put("minecraft:chests/igloo_chest", 0.1);
    chances.put("minecraft:chests/jungle_temple", 0.1);
    chances.put("minecraft:chests/nether_bridge", 0.1);
    chances.put("minecraft:chests/simple_dungeon", 0.1);
    chances.put("minecraft:chests/stronghold_corridor", 0.1);
    chances.put("minecraft:chests/stronghold_library", 0.5);
    chances.put("minecraft:chests/woodland_mansion", 0.1);
    return Collections.unmodifiableMap(chances);
  }
}
