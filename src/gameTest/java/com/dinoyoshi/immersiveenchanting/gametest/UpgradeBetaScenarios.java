package com.dinoyoshi.immersiveenchanting.gametest;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;

/**
 * The upgrade block of the player's beta config, in launch D: the same Sharpness upgrade as stable.
 */
final class UpgradeBetaScenarios {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String ADVANCED_SHARPNESS = "somanyenchantments:advancedsharpness";
  private static final String SMITE = "minecraft:smite";
  private static final String ADVANCED_SMITE = "somanyenchantments:advancedsmite";
  private static final String SUPREME_SHARPNESS = "somanyenchantments:supremesharpness";
  private static final String SPELL_BREAKER = "somanyenchantments:spellbreaker";
  private static final String EMERALD = "minecraft:emerald";
  private static final int SHARPNESS_V_NODE = 6;
  private static final int UPGRADE_NODE = 6;

  private UpgradeBetaScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario(
            "variant-beta",
            Scenario.Launch.SME_BETA,
            UpgradeBetaScenarios::offersAndBuysAdvancedOne),
        new Scenario(
            "clash-upgrade-advanced-smite",
            Scenario.Launch.SME_BETA,
            UpgradeBetaScenarios::advancedSmiteClashHidden),
        new Scenario(
            "clash-upgrade-supreme-sharpness",
            Scenario.Launch.SME_BETA,
            UpgradeBetaScenarios::supremeSharpnessClashHidden),
        new Scenario(
            "clash-upgrade-control",
            Scenario.Launch.SME_BETA,
            UpgradeBetaScenarios::smiteAloneStillUpgrades),
        new Scenario(
            "clash-removal-no-fallback",
            Scenario.Launch.SME_BETA,
            UpgradeBetaScenarios::clashRemovalNoFallback),
        new Scenario(
            "clash-removal-control",
            Scenario.Launch.SME_BETA,
            UpgradeBetaScenarios::clashRemovalControl),
        new Scenario(
            "removal-hint-leaves",
            Scenario.Launch.SME_BETA,
            UpgradeBetaScenarios::removalHintLeaves),
        new Scenario(
            "removal-hint-none-above-one",
            Scenario.Launch.SME_BETA,
            UpgradeBetaScenarios::removalHintNoneAboveOne),
        new Scenario(
            "removal-hint-clash",
            Scenario.Launch.SME_BETA,
            UpgradeBetaScenarios::removalHintClash));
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

  /**
   * Smite V beside Advanced Sharpness V offers no Advanced Smite node, and a forged buy changes
   * nothing.
   */
  private static String advancedSmiteClashHidden(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3540, ADVANCED_SMITE);
    UpgradeScenarios.withCosts(
        h,
        UpgradeScenarios.enabled(ADVANCED_SMITE, 5),
        () -> {
          UpgradeScenarios.giveSword(h, pair(SMITE, 5, ADVANCED_SHARPNESS, 5));
          EnchantingScenarios.openTable(h, table);
          EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
          EnchantScenarios.loadLapis(h);
          EnchantScenarios.give(h, EMERALD, Items.EMERALD, 0, 2);
          EnchantScenarios.load(h, Items.EMERALD, 0, EnchantScenarios::cost);
          EnchantScenarios.awaitNode(h, SMITE, 5);
          boolean smiteShown = h.onClient(() -> UpgradeScenarios.hasNode(SMITE, 5));
          h.check(smiteShown, "Smite V has no node at its level");
          boolean upgradeShown = h.onClient(() -> UpgradeScenarios.hasNode(SMITE, UPGRADE_NODE));
          h.check(!upgradeShown, "Advanced Smite is offered beside Advanced Sharpness");
          UpgradeScenarios.refusePurchase(h, ADVANCED_SMITE, 1);
          h.check(UpgradeScenarios.level(h, Enchantments.SMITE) == 5, "Smite V was changed");
          h.check(
              UpgradeScenarios.level(h, UpgradeScenarios.enchantmentOf(ADVANCED_SHARPNESS)) == 5,
              "Advanced Sharpness V was changed");
          h.check(
              UpgradeScenarios.level(h, UpgradeScenarios.enchantmentOf(ADVANCED_SMITE)) == 0,
              "Advanced Smite was added to the sword");
          h.check(EnchantScenarios.costCount(h) == 2, "the emeralds were taken");
          EnchantingScenarios.closeScreen(h);
        });
    return "Smite V beside Advanced Sharpness V offers no Advanced Smite, and a forged buy"
        + " is refused";
  }

  /**
   * Advanced Sharpness V beside Spell Breaker offers no Supreme Sharpness node, and a forged buy
   * changes nothing.
   */
  private static String supremeSharpnessClashHidden(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3560, SUPREME_SHARPNESS);
    UpgradeScenarios.withCosts(
        h,
        UpgradeScenarios.enabledBoth(ADVANCED_SHARPNESS, SUPREME_SHARPNESS, 5),
        () -> {
          UpgradeScenarios.giveSword(h, pair(ADVANCED_SHARPNESS, 5, SPELL_BREAKER, 1));
          EnchantingScenarios.openTable(h, table);
          EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
          EnchantScenarios.loadLapis(h);
          EnchantScenarios.give(h, EMERALD, Items.EMERALD, 0, 2);
          EnchantScenarios.load(h, Items.EMERALD, 0, EnchantScenarios::cost);
          EnchantScenarios.awaitNode(h, ADVANCED_SHARPNESS, 5);
          boolean upgradeShown =
              h.onClient(() -> UpgradeScenarios.hasNode(ADVANCED_SHARPNESS, UPGRADE_NODE));
          h.check(!upgradeShown, "Supreme Sharpness is offered beside Spell Breaker");
          UpgradeScenarios.refusePurchase(h, SUPREME_SHARPNESS, 1);
          h.check(
              UpgradeScenarios.level(h, UpgradeScenarios.enchantmentOf(ADVANCED_SHARPNESS)) == 5,
              "Advanced Sharpness V was changed");
          h.check(
              UpgradeScenarios.level(h, UpgradeScenarios.enchantmentOf(SPELL_BREAKER)) == 1,
              "Spell Breaker was changed");
          h.check(
              UpgradeScenarios.level(h, UpgradeScenarios.enchantmentOf(SUPREME_SHARPNESS)) == 0,
              "Supreme Sharpness was added to the sword");
          h.check(EnchantScenarios.costCount(h) == 2, "the emeralds were taken");
          EnchantingScenarios.closeScreen(h);
        });
    return "Advanced Sharpness V beside Spell Breaker offers no Supreme Sharpness, and a forged buy"
        + " is refused";
  }

  /** Smite V alone still offers Advanced Smite I, and buying it swaps the tier. */
  private static String smiteAloneStillUpgrades(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3580, ADVANCED_SMITE);
    UpgradeScenarios.withCosts(
        h,
        UpgradeScenarios.enabled(ADVANCED_SMITE, 5),
        () -> {
          UpgradeScenarios.giveSword(h, UpgradeScenarios.sword(SMITE, 5));
          EnchantingScenarios.openTable(h, table);
          EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
          EnchantScenarios.loadLapis(h);
          EnchantScenarios.give(h, EMERALD, Items.EMERALD, 0, 2);
          EnchantScenarios.load(h, Items.EMERALD, 0, EnchantScenarios::cost);
          EnchantScenarios.awaitNode(h, SMITE, UPGRADE_NODE);
          EnchantScenarios.clickNode(h, SMITE, UPGRADE_NODE);
          EnchantScenarios.awaitServerEnchant(h, UpgradeScenarios.enchantmentOf(ADVANCED_SMITE), 1);
          h.check(
              UpgradeScenarios.level(h, Enchantments.SMITE) == 0, "Smite V is still on the sword");
          h.check(EnchantScenarios.costCount(h) == 1, "emerald is not 1 (cost 1 of 2)");
          EnchantingScenarios.closeScreen(h);
        });
    return "Smite V alone offers Advanced Smite I, and buying it swaps the tier";
  }

  /**
   * Removing Advanced Sharpness I beside Smite V leaves Smite V alone: Sharpness would clash with
   * it, so it does not come back.
   */
  private static String clashRemovalNoFallback(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3600, ADVANCED_SHARPNESS);
    UpgradeScenarios.withCosts(
        h,
        UpgradeScenarios.enabled(ADVANCED_SHARPNESS, 5),
        () -> {
          UpgradeScenarios.giveSword(h, pair(ADVANCED_SHARPNESS, 1, SMITE, 5));
          EnchantingScenarios.openTable(h, table);
          RemovalScenarios.loadTable(h, Items.DIAMOND_SWORD);
          EnchantScenarios.awaitNode(h, ADVANCED_SHARPNESS, 1);
          Enchantment advanced = UpgradeScenarios.enchantmentOf(ADVANCED_SHARPNESS);
          UpgradeRemovalScenarios.holdOn(h, ADVANCED_SHARPNESS, 1, advanced, 0);

          EnchantScenarios.awaitClientEnchant(h, advanced, 0);
          h.check(UpgradeScenarios.level(h, Enchantments.SHARPNESS) == 0, "Sharpness came back");
          h.check(UpgradeScenarios.level(h, Enchantments.SMITE) == 5, "Smite V was changed");
          h.check(UpgradeScenarios.level(h, advanced) == 0, "Advanced Sharpness is still there");
          boolean smiteShown = h.onClient(() -> UpgradeScenarios.hasNode(SMITE, 5));
          h.check(smiteShown, "Smite V has no node at its level");
          EnchantingScenarios.closeScreen(h);
        });
    return "removing Advanced Sharpness I beside Smite V leaves Smite V and no Sharpness";
  }

  /** Removing Advanced Sharpness I alone restores Sharpness V, as the removal rule says. */
  private static String clashRemovalControl(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3620, ADVANCED_SHARPNESS);
    UpgradeScenarios.withCosts(
        h,
        UpgradeScenarios.enabled(ADVANCED_SHARPNESS, 5),
        () -> {
          UpgradeScenarios.giveSword(h, UpgradeScenarios.sword(ADVANCED_SHARPNESS, 1));
          EnchantingScenarios.openTable(h, table);
          RemovalScenarios.loadTable(h, Items.DIAMOND_SWORD);
          EnchantScenarios.awaitNode(h, ADVANCED_SHARPNESS, 1);
          Enchantment advanced = UpgradeScenarios.enchantmentOf(ADVANCED_SHARPNESS);
          UpgradeRemovalScenarios.holdOn(h, ADVANCED_SHARPNESS, 1, advanced, 0);

          EnchantScenarios.awaitServerEnchant(h, Enchantments.SHARPNESS, 5);
          h.check(UpgradeScenarios.level(h, advanced) == 0, "Advanced Sharpness is still there");
          EnchantingScenarios.closeScreen(h);
        });
    return "removing Advanced Sharpness I alone leaves Sharpness V";
  }

  /** Advanced Sharpness I alone says that removing it leaves Sharpness V. */
  private static String removalHintLeaves(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3640, ADVANCED_SHARPNESS);
    UpgradeScenarios.withCosts(
        h,
        UpgradeScenarios.enabled(ADVANCED_SHARPNESS, 5),
        () -> {
          UpgradeScenarios.giveSword(h, UpgradeScenarios.sword(ADVANCED_SHARPNESS, 1));
          EnchantingScenarios.openTable(h, table);
          RemovalScenarios.loadTable(h, Items.DIAMOND_SWORD);
          EnchantScenarios.awaitNode(h, ADVANCED_SHARPNESS, 1);
          String text = UpgradeScenarios.hoverText(h, ADVANCED_SHARPNESS, 1);
          h.check(text.contains("Hold to remove"), "no removal hint: " + text);
          h.check(text.contains("Leaves Sharpness V."), "no leaves line: " + text);
          EnchantingScenarios.closeScreen(h);
        });
    return "Advanced Sharpness I alone says it leaves Sharpness V";
  }

  /** Advanced Sharpness II shows the removal hint and no leaves line. */
  private static String removalHintNoneAboveOne(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3660, ADVANCED_SHARPNESS);
    UpgradeScenarios.withCosts(
        h,
        UpgradeScenarios.enabled(ADVANCED_SHARPNESS, 5),
        () -> {
          UpgradeScenarios.giveSword(h, UpgradeScenarios.sword(ADVANCED_SHARPNESS, 2));
          EnchantingScenarios.openTable(h, table);
          RemovalScenarios.loadTable(h, Items.DIAMOND_SWORD);
          EnchantScenarios.awaitNode(h, ADVANCED_SHARPNESS, 2);
          String text = UpgradeScenarios.hoverText(h, ADVANCED_SHARPNESS, 2);
          h.check(text.contains("Hold to remove"), "no removal hint: " + text);
          h.check(!text.contains("Leaves"), "a leaves line on level II: " + text);
          EnchantingScenarios.closeScreen(h);
        });
    return "Advanced Sharpness II shows no leaves line";
  }

  /** Advanced Sharpness I beside Smite V says Sharpness V won't come back. */
  private static String removalHintClash(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3680, ADVANCED_SHARPNESS);
    UpgradeScenarios.withCosts(
        h,
        UpgradeScenarios.enabled(ADVANCED_SHARPNESS, 5),
        () -> {
          UpgradeScenarios.giveSword(h, pair(ADVANCED_SHARPNESS, 1, SMITE, 5));
          EnchantingScenarios.openTable(h, table);
          RemovalScenarios.loadTable(h, Items.DIAMOND_SWORD);
          EnchantScenarios.awaitNode(h, ADVANCED_SHARPNESS, 1);
          String text = UpgradeScenarios.hoverText(h, ADVANCED_SHARPNESS, 1);
          h.check(text.contains("Hold to remove"), "no removal hint: " + text);
          h.check(text.contains("No Sharpness V: clashes with Smite V."), "no clash line: " + text);
          h.check(
              text.contains(TextFormatting.RED + "No Sharpness V"),
              "the clash line is not red: " + text);
          h.check(!text.contains("Leaves"), "a leaves line beside Smite V: " + text);
          EnchantingScenarios.closeScreen(h);
        });
    return "Advanced Sharpness I beside Smite V says Sharpness V won't come back";
  }

  /** A sword with two enchantments at their levels, in the order given. */
  private static Map<Enchantment, Integer> pair(
      String first, int firstLevel, String second, int secondLevel) {
    Map<Enchantment, Integer> enchantments = new LinkedHashMap<>();
    enchantments.put(UpgradeScenarios.enchantmentOf(first), firstLevel);
    enchantments.put(UpgradeScenarios.enchantmentOf(second), secondLevel);
    return enchantments;
  }
}
