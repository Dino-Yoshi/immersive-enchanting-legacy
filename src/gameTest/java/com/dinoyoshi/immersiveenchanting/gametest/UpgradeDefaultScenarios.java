package com.dinoyoshi.immersiveenchanting.gametest;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.util.math.BlockPos;

/**
 * Upgrade rules on SME's generated default config, in launch C: the Lesser Sharpness rule and the
 * three-step Thorns chain.
 */
final class UpgradeDefaultScenarios {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String THORNS = "minecraft:thorns";
  private static final String LESSER_SHARPNESS = "somanyenchantments:lessersharpness";
  private static final String BURNING_THORNS = "somanyenchantments:burningthorns";
  private static final String ADVANCED_THORNS = "somanyenchantments:advancedthorns";
  private static final String EMERALD = "minecraft:emerald";
  private static final String CHESTPLATE = "minecraft:diamond_chestplate";
  private static final int THORNS_NODE = 4;

  private UpgradeDefaultScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario(
            "variant-lesser", Scenario.Launch.SME_DEFAULT, UpgradeDefaultScenarios::lesser),
        new Scenario(
            "variant-thorns-chain",
            Scenario.Launch.SME_DEFAULT,
            UpgradeDefaultScenarios::thornsChain));
  }

  /**
   * Lesser Sharpness V has no node into Sharpness. Lesser Sharpness is still buyable on a fresh
   * sword, and a Sharpness sword shows no Lesser Sharpness branch, since the two clash.
   */
  private static String lesser(Harness h) throws Exception {
    UpgradeScenarios.withCosts(
        h,
        UpgradeScenarios.enabled(LESSER_SHARPNESS, 5),
        () -> {
          BlockPos table = EnchantScenarios.setUp(h, 3420);
          UpgradeScenarios.giveSword(h, UpgradeScenarios.sword(LESSER_SHARPNESS, 5));
          EnchantingScenarios.openTable(h, table);
          EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
          EnchantScenarios.loadLapis(h);
          EnchantScenarios.awaitNode(h, LESSER_SHARPNESS, 5);
          h.check(
              !h.onClient(() -> UpgradeScenarios.hasNode(LESSER_SHARPNESS, 6)),
              "Lesser Sharpness V has a node into Sharpness");
          EnchantingScenarios.closeScreen(h);

          table = EnchantScenarios.setUp(h, 3440, LESSER_SHARPNESS);
          EnchantScenarios.give(h, "minecraft:diamond_sword", Items.DIAMOND_SWORD, 0, 1);
          EnchantScenarios.give(h, EMERALD, Items.EMERALD, 0, 1);
          EnchantingScenarios.openTable(h, table);
          EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
          EnchantScenarios.loadLapis(h);
          EnchantScenarios.load(h, Items.EMERALD, 0, EnchantScenarios::cost);
          EnchantScenarios.awaitNode(h, LESSER_SHARPNESS, 1);
          EnchantScenarios.clickNode(h, LESSER_SHARPNESS, 1);
          EnchantScenarios.awaitServerEnchant(
              h, UpgradeScenarios.enchantmentOf(LESSER_SHARPNESS), 1);
          EnchantingScenarios.closeScreen(h);

          table = EnchantScenarios.setUp(h, 3460);
          UpgradeScenarios.giveSword(h, UpgradeScenarios.sword(SHARPNESS, 5));
          EnchantingScenarios.openTable(h, table);
          EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
          EnchantScenarios.loadLapis(h);
          EnchantScenarios.awaitNode(h, SHARPNESS, 5);
          h.check(
              !UpgradeOnlyScenarios.hasBranch(h, LESSER_SHARPNESS),
              "a Sharpness sword offers the Lesser Sharpness branch");
          EnchantingScenarios.closeScreen(h);
        });
    return "Lesser Sharpness V has no node into Sharpness; it is buyable and clashes with Sharpness";
  }

  /**
   * Thorns III offers Burning Thorns I, and Burning Thorns at its max offers Advanced Thorns I.
   * Both steps are bought.
   */
  private static String thornsChain(Harness h) throws Exception {
    UpgradeScenarios.withCosts(
        h,
        UpgradeScenarios.enabledBoth(BURNING_THORNS, ADVANCED_THORNS, 3),
        () -> {
          BlockPos table = EnchantScenarios.setUp(h, 3480, BURNING_THORNS);
          openWithChestplate(h, table, UpgradeScenarios.sword(THORNS, 3));
          EnchantScenarios.awaitNode(h, THORNS, THORNS_NODE);
          EnchantScenarios.clickNode(h, THORNS, THORNS_NODE);
          EnchantScenarios.awaitServerEnchant(h, UpgradeScenarios.enchantmentOf(BURNING_THORNS), 1);
          h.check(
              UpgradeScenarios.level(h, Enchantments.THORNS) == 0,
              "Thorns III was still on the chestplate");
          EnchantingScenarios.closeScreen(h);

          table = EnchantScenarios.setUp(h, 3500, ADVANCED_THORNS);
          openWithChestplate(h, table, UpgradeScenarios.sword(BURNING_THORNS, 3));
          EnchantScenarios.awaitNode(h, BURNING_THORNS, THORNS_NODE);
          EnchantScenarios.clickNode(h, BURNING_THORNS, THORNS_NODE);
          EnchantScenarios.awaitServerEnchant(
              h, UpgradeScenarios.enchantmentOf(ADVANCED_THORNS), 1);
          h.check(
              UpgradeScenarios.level(h, UpgradeScenarios.enchantmentOf(BURNING_THORNS)) == 0,
              "Burning Thorns III was still on the chestplate");
          EnchantingScenarios.closeScreen(h);
        });
    return "Thorns III buys Burning Thorns I; Burning Thorns III buys Advanced Thorns I";
  }

  /** Gives a diamond chestplate with the enchantments and opens the table with it. */
  private static void openWithChestplate(
      Harness h, BlockPos table, Map<Enchantment, Integer> enchantments) throws Exception {
    UpgradeScenarios.giveItem(h, CHESTPLATE, Items.DIAMOND_CHESTPLATE, enchantments);
    EnchantingScenarios.openTable(h, table);
    EnchantScenarios.load(h, Items.DIAMOND_CHESTPLATE, 0, EnchantScenarios::tool);
    EnchantScenarios.loadLapis(h);
    EnchantScenarios.give(h, EMERALD, Items.EMERALD, 0, 2);
    EnchantScenarios.load(h, Items.EMERALD, 0, EnchantScenarios::cost);
  }
}
