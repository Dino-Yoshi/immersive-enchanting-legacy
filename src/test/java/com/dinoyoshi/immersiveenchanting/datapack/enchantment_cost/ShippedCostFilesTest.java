package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.Cost;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.CostData;
import com.dinoyoshi.immersiveenchanting.datapack.node_sounds.NodeSoundMap;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ShippedCostFilesTest {

  /** Items a survival player cannot obtain, so a cost that asks for one cannot be paid. */
  private static final Set<String> CREATIVE_ONLY =
      new HashSet<>(
          Arrays.asList(
              "minecraft:bedrock",
              "minecraft:barrier",
              "minecraft:command_block",
              "minecraft:chain_command_block",
              "minecraft:repeating_command_block",
              "minecraft:structure_block",
              "minecraft:structure_void",
              "minecraft:mob_spawner",
              "minecraft:monster_egg",
              "minecraft:farmland"));

  @TempDir Path noOverrides;

  private CostRegistry registry;
  private List<String> enchantments;

  @BeforeEach
  void loadShippedFiles() throws IOException {
    Map<String, String> defaults = CostDefaults.read();
    enchantments = new ArrayList<>();
    for (String key : defaults.keySet()) {
      if (key.startsWith("minecraft/")) {
        enchantments.add(key.replace('/', ':'));
      }
    }
    registry = CostRegistry.load(defaults, noOverrides, FakeItems.anything(), enchantments);
  }

  @Test
  void twentySevenEnchantmentsAreEnabled() {
    assertEquals(27, registry.enabledEnchantments().size(), registry.enabledEnchantments() + "");
  }

  @Test
  void everyEnabledEnchantmentPricesEveryLevelFromOneUpToItsTop() {
    for (String id : registry.enabledEnchantments()) {
      CostData data = registry.get(id);
      int top = data.levelCosts().maxLevel();
      assertTrue(top >= 1, id + " has no levels");
      for (int level = 1; level <= top; level++) {
        assertFalse(
            data.levelCosts().getLevel(level).costs().isEmpty(), id + " has no cost at " + level);
      }
    }
  }

  @Test
  void everyEnabledLevelHasAnEnchantingFuel() {
    CostData fuels = registry.get(CostRegistry.ENCHANTING_FUELS);
    for (String id : registry.enabledEnchantments()) {
      int top = registry.get(id).levelCosts().maxLevel();
      for (int level = 1; level <= top; level++) {
        assertFalse(
            fuels.levelCosts().getLevel(level).costs().isEmpty(),
            id + " level " + level + " has no fuel entry");
      }
    }
  }

  @Test
  void everyEnabledEnchantmentHasANodeSound() {
    NodeSoundMap sounds = NodeSoundMap.bundled();
    for (String id : registry.enabledEnchantments()) {
      assertTrue(sounds.contains(id), id + " has no node sound");
    }
  }

  @Test
  void noCostAsksForAnItemOnlyCreativeCanGet() {
    for (String id : registry.enabledEnchantments()) {
      for (Cost cost : registry.get(id).levelCosts().getAllLevels()) {
        for (String item : cost.itemCost().items()) {
          assertFalse(CREATIVE_ONLY.contains(item), id + " asks for " + item);
        }
      }
    }
  }
}
