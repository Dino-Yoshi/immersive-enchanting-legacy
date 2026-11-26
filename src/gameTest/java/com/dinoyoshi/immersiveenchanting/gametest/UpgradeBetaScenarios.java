package com.dinoyoshi.immersiveenchanting.gametest;

import java.util.Arrays;
import java.util.List;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.util.math.BlockPos;

/**
 * The upgrade block of the player's beta config, in launch D: the same Sharpness upgrade as stable.
 */
final class UpgradeBetaScenarios {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String ADVANCED_SHARPNESS = "somanyenchantments:advancedsharpness";
  private static final String EMERALD = "minecraft:emerald";
  private static final int SHARPNESS_V_NODE = 6;

  private UpgradeBetaScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario(
            "variant-beta",
            Scenario.Launch.SME_BETA,
            UpgradeBetaScenarios::offersAndBuysAdvancedOne));
  }

  /**
   * Sharpness V offers Advanced Sharpness I, and buying it takes one emerald and swaps the tier.
   */
  private static String offersAndBuysAdvancedOne(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3520, ADVANCED_SHARPNESS);
    UpgradeScenarios.withCosts(
        h,
        UpgradeScenarios.enabled(ADVANCED_SHARPNESS, 5),
        () -> {
          UpgradeScenarios.giveSword(h, UpgradeScenarios.sword(SHARPNESS, 5));
          EnchantingScenarios.openTable(h, table);
          EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
          EnchantScenarios.loadLapis(h);
          EnchantScenarios.give(h, EMERALD, Items.EMERALD, 0, 2);
          EnchantScenarios.load(h, Items.EMERALD, 0, EnchantScenarios::cost);
          EnchantScenarios.awaitNode(h, SHARPNESS, SHARPNESS_V_NODE);
          EnchantScenarios.clickNode(h, SHARPNESS, SHARPNESS_V_NODE);
          EnchantScenarios.awaitServerEnchant(
              h, UpgradeScenarios.enchantmentOf(ADVANCED_SHARPNESS), 1);
          h.check(
              UpgradeScenarios.level(h, Enchantments.SHARPNESS) == 0,
              "Sharpness V is still on the sword");
          h.check(EnchantScenarios.costCount(h) == 1, "emerald is not 1 (cost 1 of 2)");
          EnchantingScenarios.closeScreen(h);
        });
    return "beta: Sharpness V offers Advanced Sharpness I, and buying it swaps the tier";
  }
}
