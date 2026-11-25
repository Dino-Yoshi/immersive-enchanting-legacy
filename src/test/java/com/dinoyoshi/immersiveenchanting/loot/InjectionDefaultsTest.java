package com.dinoyoshi.immersiveenchanting.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * The values are copied from upstream's 6.0.1 files: the flat layer from all_tables_ancient_books
 * and the themed layer from each structure's ancient_books file, keeping only the tables and
 * enchantments that exist in 1.12.2. Upstream's sweeping_edge is 1.12.2's sweeping.
 */
class InjectionDefaultsTest {

  private static final Map<String, Double> UPSTREAM_FLAT_CHANCES = upstreamFlatChances();
  private static final Map<String, List<String>> UPSTREAM_THEMED_LISTS = upstreamThemedLists();
  private static final Set<String> ANY_ENABLED_TABLES =
      new TreeSet<>(
          Arrays.asList(
              "minecraft:chests/end_city_treasure", "minecraft:chests/stronghold_library"));
  private static final List<String> DROPPED_ENCHANTMENTS =
      Arrays.asList(
          "minecraft:lunge",
          "minecraft:soul_speed",
          "minecraft:multishot",
          "minecraft:piercing",
          "minecraft:quick_charge");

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

  @Test
  void themedLayerChanceIsAQuarterOnEveryTable() {
    for (InjectionDefaults.TableInjection injection : InjectionDefaults.tables()) {
      assertEquals(0.25, injection.themed().chance(), 0.0, injection.table());
    }
  }

  @Test
  void themedListsAreUpstreamsAfterTheOneTwelveFilter() {
    for (Map.Entry<String, List<String>> expected : UPSTREAM_THEMED_LISTS.entrySet()) {
      assertEquals(
          expected.getValue(), themed(expected.getKey()).enchantments(), expected.getKey());
    }
  }

  @Test
  void endCityAndStrongholdLibraryThemedLayersDrawFromAnyEnabled() {
    for (String table : ANY_ENABLED_TABLES) {
      assertNull(themed(table).enchantments(), table);
    }
    assertEquals(
        UPSTREAM_THEMED_LISTS.size() + ANY_ENABLED_TABLES.size(),
        InjectionDefaults.tables().size());
  }

  @Test
  void themedListTablesAddOneBook() {
    for (String table : UPSTREAM_THEMED_LISTS.keySet()) {
      assertEquals(1, themed(table).minBooks(), table);
      assertEquals(1, themed(table).maxBooks(), table);
    }
  }

  @Test
  void endCityAddsOneOrTwoThemedBooksAndStrongholdLibraryOneToThree() {
    assertEquals(1, themed("minecraft:chests/end_city_treasure").minBooks());
    assertEquals(2, themed("minecraft:chests/end_city_treasure").maxBooks());
    assertEquals(1, themed("minecraft:chests/stronghold_library").minBooks());
    assertEquals(3, themed("minecraft:chests/stronghold_library").maxBooks());
  }

  @Test
  void droppedOneTwelveEnchantmentsAppearInNoThemedList() {
    for (InjectionDefaults.TableInjection injection : InjectionDefaults.tables()) {
      if (injection.themed().enchantments() == null) {
        continue;
      }
      for (String dropped : DROPPED_ENCHANTMENTS) {
        assertFalse(
            injection.themed().enchantments().contains(dropped),
            injection.table() + " still lists " + dropped);
      }
    }
  }

  private static InjectionDefaults.TableInjection injection(String table) {
    InjectionDefaults.TableInjection injection = InjectionDefaults.forTable(table);
    assertEquals(table, injection.table());
    return injection;
  }

  private static InjectionLayer themed(String table) {
    return injection(table).themed();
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

  private static Map<String, List<String>> upstreamThemedLists() {
    Map<String, List<String>> lists = new LinkedHashMap<>();
    lists.put(
        "minecraft:chests/abandoned_mineshaft",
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
            "minecraft:unbreaking"));
    lists.put(
        "minecraft:chests/desert_pyramid",
        Arrays.asList(
            "minecraft:efficiency",
            "minecraft:fortune",
            "minecraft:silk_touch",
            "minecraft:unbreaking"));
    lists.put("minecraft:chests/igloo_chest", Arrays.asList("minecraft:frost_walker"));
    lists.put(
        "minecraft:chests/jungle_temple",
        Arrays.asList(
            "minecraft:efficiency",
            "minecraft:fortune",
            "minecraft:silk_touch",
            "minecraft:unbreaking"));
    lists.put(
        "minecraft:chests/nether_bridge",
        Arrays.asList(
            "minecraft:bane_of_arthropods",
            "minecraft:fire_aspect",
            "minecraft:fire_protection",
            "minecraft:flame",
            "minecraft:knockback",
            "minecraft:looting",
            "minecraft:sharpness",
            "minecraft:smite",
            "minecraft:sweeping"));
    lists.put(
        "minecraft:chests/simple_dungeon",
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
            "minecraft:thorns"));
    lists.put(
        "minecraft:chests/stronghold_corridor",
        Arrays.asList(
            "minecraft:blast_protection",
            "minecraft:projectile_protection",
            "minecraft:protection",
            "minecraft:thorns"));
    lists.put(
        "minecraft:chests/woodland_mansion",
        Arrays.asList("minecraft:infinity", "minecraft:power", "minecraft:punch"));
    return Collections.unmodifiableMap(lists);
  }
}
