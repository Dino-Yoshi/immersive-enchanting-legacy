package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class JoinWarningsTest {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String KNOCKBACK = "minecraft:knockback";
  private static final String CACTUS_ONCE =
      "{\"levels\": {\"1\": [{\"item_cost\": {\"item\": \"minecraft:cactus\"}}]}}";
  private static final String SPLIT_LEVELS =
      "{\"levels\": {\"1\": [{\"item_cost\": {\"item\": \"minecraft:cactus\"}}],"
          + "\"3\": [{\"item_cost\": {\"item\": \"minecraft:cactus\"}}]}}";
  private static final List<String> ENCHANTMENTS = Arrays.asList(SHARPNESS, KNOCKBACK);

  @Test
  void aCompleteRegistryShowsNoWarnings() {
    assertKeys(select(complete(), ENCHANTMENTS, false));
  }

  @Test
  void anEnchantmentWithoutACostFileShowsCostFilesMissing() {
    Map<String, String> files = complete();
    files.remove("minecraft/knockback");

    List<JoinWarnings.Warning> warnings = select(files, ENCHANTMENTS, false);

    assertKeys(warnings, JoinWarnings.COST_FILES_MISSING);
    assertEquals(null, warnings.get(0).argument());
  }

  @Test
  void aLevelWithNoOptionsShowsInvalidCostFileNamingTheEnchantment() {
    Map<String, String> files = complete();
    files.put("minecraft/sharpness", SPLIT_LEVELS);

    List<JoinWarnings.Warning> warnings = select(files, ENCHANTMENTS, false);

    assertKeys(warnings, JoinWarnings.INVALID_COST_FILE);
    assertEquals(SHARPNESS, warnings.get(0).argument());
  }

  @Test
  void unrecognisedCostFilesShowTooManyCostFiles() {
    assertKeys(select(complete(), ENCHANTMENTS, true), JoinWarnings.TOO_MANY_COST_FILES);
  }

  @Test
  void missingFuelsShowEnchantingFuelsMissing() {
    Map<String, String> files = complete();
    files.remove("immersiveenchanting/enchanting_fuels");

    assertKeys(select(files, ENCHANTMENTS, false), JoinWarnings.ENCHANTING_FUELS_MISSING);
  }

  @Test
  void missingTransmuteAndReplicateEachShowCostFilesMissing() {
    Map<String, String> files = complete();
    files.remove("immersiveenchanting/transmute");
    files.remove("immersiveenchanting/replicate");

    assertKeys(
        select(files, ENCHANTMENTS, false),
        JoinWarnings.COST_FILES_MISSING,
        JoinWarnings.COST_FILES_MISSING);
  }

  private static Map<String, String> complete() {
    Map<String, String> files = new HashMap<>();
    files.put("minecraft/sharpness", CACTUS_ONCE);
    files.put("minecraft/knockback", CACTUS_ONCE);
    files.put("immersiveenchanting/enchanting_fuels", CACTUS_ONCE);
    files.put("immersiveenchanting/replicate", CACTUS_ONCE);
    files.put("immersiveenchanting/transmute", CACTUS_ONCE);
    return files;
  }

  private static List<JoinWarnings.Warning> select(
      Map<String, String> files, List<String> enchantments, boolean unrecognised) {
    Map<String, String> withUnknown = new HashMap<>(files);
    if (unrecognised) {
      withUnknown.put("minecraft/not_an_enchantment", CACTUS_ONCE);
    }
    CostRegistry registry = CostRegistry.load(withUnknown, null, FakeItems.known(), enchantments);
    return JoinWarnings.select(registry, enchantments);
  }

  private static void assertKeys(List<JoinWarnings.Warning> warnings, String... keys) {
    List<String> actual = new ArrayList<>();
    for (JoinWarnings.Warning warning : warnings) {
      actual.add(warning.key());
    }
    List<String> expected = new ArrayList<>();
    for (String key : keys) {
      expected.add(key);
    }
    assertEquals(expected, actual);
  }
}
