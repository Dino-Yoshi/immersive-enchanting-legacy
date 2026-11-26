package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.gui.canvas.Canvas;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.EnchantingTab;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Items;
import net.minecraft.util.math.BlockPos;

/**
 * Upgrade rules under SME config variants, in launch B. A variant edits SME's upgrade config (or
 * the mod filter and the canvas are checked on the stable config) and the scenario restores it.
 */
final class UpgradeVariantScenarios {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String LOOTING = "minecraft:looting";
  private static final String ADVANCED_SHARPNESS = "somanyenchantments:advancedsharpness";
  private static final String SUPREME_SHARPNESS = "somanyenchantments:supremesharpness";
  private static final String EMERALD = "minecraft:emerald";
  private static final String FILTER = "immersiveenchanting:mod_filter/";
  private static final String MINECRAFT = "minecraft";
  private static final String ALL = "all";
  private static final int SETTLE_TICKS = 10;
  private static final int SHARPNESS_V_NODE = 6;

  private UpgradeVariantScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario(
            "variant-upgrading-off",
            Scenario.Launch.SME_STABLE,
            UpgradeVariantScenarios::upgradingOff),
        new Scenario(
            "variant-edited-order",
            Scenario.Launch.SME_STABLE,
            UpgradeVariantScenarios::editedOrder),
        new Scenario("variant-mode-0", Scenario.Launch.SME_STABLE, UpgradeVariantScenarios::mode0),
        new Scenario(
            "variant-mod-filter", Scenario.Launch.SME_STABLE, UpgradeVariantScenarios::modFilter),
        new Scenario(
            "variant-canvas-reach",
            Scenario.Launch.SME_STABLE,
            UpgradeVariantScenarios::canvasReach));
  }

  /**
   * With upgrading off, Sharpness V has no upgrade node, but Advanced Sharpness II keeps its
   * branch.
   */
  private static String upgradingOff(Harness h) throws Exception {
    SmeRecipeScenarios.withVariant(
        h,
        SmeRecipeScenarios.set("allowTierUpgrades", false),
        () ->
            UpgradeScenarios.withCosts(
                h,
                UpgradeScenarios.enabled(ADVANCED_SHARPNESS, 5),
                () -> {
                  BlockPos table = EnchantScenarios.setUp(h, 3300, ADVANCED_SHARPNESS);
                  openWithSword(h, table, UpgradeScenarios.sword(SHARPNESS, 5));
                  EnchantScenarios.awaitNode(h, SHARPNESS, 5);
                  h.check(
                      !h.onClient(() -> UpgradeScenarios.hasNode(SHARPNESS, SHARPNESS_V_NODE)),
                      "Sharpness V offers an upgrade node with upgrading off");
                  EnchantingScenarios.closeScreen(h);

                  table = EnchantScenarios.setUp(h, 3320, ADVANCED_SHARPNESS);
                  openWithSword(h, table, UpgradeScenarios.sword(ADVANCED_SHARPNESS, 2));
                  EnchantScenarios.awaitNode(h, ADVANCED_SHARPNESS, 3);
                  EnchantingScenarios.closeScreen(h);
                }));
    return "upgrading off: Sharpness V has no upgrade node; Advanced Sharpness II keeps its branch";
  }

  /**
   * With the looting chain dropped and Advanced Sharpness removed from the sharpness chain, Looting
   * III has no upgrade node and Sharpness V's node leads to Supreme Sharpness I.
   */
  private static String editedOrder(Harness h) throws Exception {
    SmeRecipeScenarios.withVariant(
        h,
        SmeRecipeScenarios::dropChainAndBridge,
        () ->
            UpgradeScenarios.withCosts(
                h,
                UpgradeScenarios.enabled(SUPREME_SHARPNESS, 5),
                () -> {
                  BlockPos table = EnchantScenarios.setUp(h, 3340, SUPREME_SHARPNESS);
                  openWithSword(h, table, UpgradeScenarios.sword(LOOTING, 3));
                  EnchantScenarios.awaitNode(h, LOOTING, 3);
                  h.check(
                      !h.onClient(() -> UpgradeScenarios.hasNode(LOOTING, 4)),
                      "Looting III offers an upgrade node in the edited order");
                  EnchantingScenarios.closeScreen(h);

                  table = EnchantScenarios.setUp(h, 3360, SUPREME_SHARPNESS);
                  openWithSword(h, table, UpgradeScenarios.sword(SHARPNESS, 5));
                  EnchantScenarios.awaitNode(h, SHARPNESS, SHARPNESS_V_NODE);
                  Node upgrade =
                      h.onClient(() -> UpgradeScenarios.node(SHARPNESS, SHARPNESS_V_NODE));
                  h.check(
                      SUPREME_SHARPNESS.equals(upgrade.costId()) && upgrade.costLevel() == 1,
                      "Sharpness V's node is " + upgrade.costId() + " " + upgrade.costLevel());
                  EnchantingScenarios.closeScreen(h);
                }));
    return "edited order: Looting III has no node; Sharpness V's node is Supreme Sharpness I";
  }

  /**
   * Mode 0 offers Advanced Sharpness IV on Sharpness V's node, priced at level IV of the Advanced
   * Sharpness cost file. That file here costs one emerald per level, so level IV costs four.
   */
  private static String mode0(Harness h) throws Exception {
    SmeRecipeScenarios.withVariant(
        h,
        SmeRecipeScenarios.set("upgradedTierLevelMode", 0),
        () ->
            UpgradeScenarios.withCosts(
                h,
                Collections.singletonMap(ADVANCED_SHARPNESS, levelCost(5)),
                () -> {
                  BlockPos table = EnchantScenarios.setUp(h, 3380, ADVANCED_SHARPNESS);
                  openWithSword(h, table, UpgradeScenarios.sword(SHARPNESS, 5));
                  EnchantScenarios.awaitNode(h, SHARPNESS, SHARPNESS_V_NODE);
                  Node upgrade =
                      h.onClient(() -> UpgradeScenarios.node(SHARPNESS, SHARPNESS_V_NODE));
                  h.check(
                      ADVANCED_SHARPNESS.equals(upgrade.costId()) && upgrade.costLevel() == 4,
                      "Sharpness V's node is " + upgrade.costId() + " " + upgrade.costLevel());
                  UpgradeScenarios.hoverText(h, SHARPNESS, SHARPNESS_V_NODE);
                  int emeralds =
                      h.onClient(
                          () ->
                              EnchantScenarios.screen()
                                  .enchantmentCostRenderer()
                                  .getCurrentRenderedCost()
                                  .stack()
                                  .getCount());
                  h.check(emeralds == 4, "the upgrade costs " + emeralds + " emeralds, not 4");
                  EnchantingScenarios.closeScreen(h);
                }));
    return "mode 0: Sharpness V's node is Advanced Sharpness IV, priced at level IV";
  }

  /**
   * The upgrade node stays on the Sharpness branch under the Minecraft filter and under All, the
   * filters the tab's mod filter holds.
   */
  private static String modFilter(Harness h) throws Exception {
    BlockPos table = ModFilterScenarios.placeTable(h, 700);
    UpgradeScenarios.withCosts(
        h,
        UpgradeScenarios.enabled(ADVANCED_SHARPNESS, 5),
        () -> {
          ModFilterScenarios.openWithTool(h, table, "minecraft:diamond_sword", Items.DIAMOND_SWORD);
          try {
            h.onServer(
                () -> {
                  EnchantmentUtil.setEnchantments(
                      EnchantScenarios.serverMenu(h).getToolSlot().getStack(),
                      UpgradeScenarios.sword(SHARPNESS, 5));
                  return null;
                });
            EnchantScenarios.awaitSynced(h);
            EnchantScenarios.awaitNode(h, SHARPNESS, SHARPNESS_V_NODE);

            filterTo(h, MINECRAFT);
            EnchantScenarios.awaitNode(h, SHARPNESS, SHARPNESS_V_NODE);

            filterTo(h, ALL);
            EnchantScenarios.awaitNode(h, SHARPNESS, SHARPNESS_V_NODE);
          } finally {
            ModFilterScenarios.cleanUp(h);
          }
        });
    return "Sharpness V's upgrade node stays under the Minecraft filter and under All";
  }

  /** Holds Tab, clicks the filter's node and lets Tab go, which leaves the filter set. */
  private static void filterTo(Harness h, String mod) throws Exception {
    ModFilterScenarios.holdTab(h, true);
    ModFilterScenarios.awaitDisplay(h, EnchantingTab.Display.MOD_FILTERS);
    h.awaitTicks(SETTLE_TICKS);
    EnchantScenarios.clickNode(h, FILTER + mod, 1);
    ModFilterScenarios.holdTab(h, false);
    ModFilterScenarios.awaitDisplay(h, EnchantingTab.Display.ENCHANTMENTS);
    h.awaitTicks(SETTLE_TICKS);
  }

  /** The Sharpness V node is at the canvas's far end, and it lies inside the canvas bounds. */
  private static String canvasReach(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3400);
    UpgradeScenarios.withCosts(
        h,
        UpgradeScenarios.enabled(ADVANCED_SHARPNESS, 5),
        () -> {
          openWithSword(h, table, UpgradeScenarios.sword(SHARPNESS, 5));
          EnchantScenarios.awaitNode(h, SHARPNESS, SHARPNESS_V_NODE);
          boolean inside =
              h.onClient(
                  () -> {
                    Node node = UpgradeScenarios.node(SHARPNESS, SHARPNESS_V_NODE);
                    Canvas canvas = EnchantScenarios.screen().canvas();
                    return node.canvasX() >= 0
                        && node.canvasY() >= 0
                        && node.canvasX() + Node.WIDTH <= canvas.getSize()
                        && node.canvasY() + Node.HEIGHT <= canvas.getSize();
                  });
          h.check(inside, "the upgrade node lies outside the canvas");
          EnchantingScenarios.closeScreen(h);
        });
    return "the upgrade node on the longest branch lies inside the canvas";
  }

  /** Opens the table with the sword, loads the lapis and waits for the branches to show. */
  private static void openWithSword(Harness h, BlockPos table, Map<Enchantment, Integer> sword)
      throws Exception {
    UpgradeScenarios.giveSword(h, sword);
    EnchantingScenarios.openTable(h, table);
    EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
    EnchantScenarios.loadLapis(h);
  }

  /** A cost file where level n costs n emeralds, so a price shows which level it came from. */
  private static String levelCost(int maxLevel) {
    StringBuilder json = new StringBuilder("{\n  \"enabled\": true,\n  \"levels\": {\n");
    for (int level = 1; level <= maxLevel; level++) {
      json.append("    \"")
          .append(level)
          .append("\": [{\"item_cost\": {\"item\": \"")
          .append(EMERALD)
          .append("\", \"count\": ")
          .append(level)
          .append("}, \"xp_levels\": 0}]");
      json.append(level < maxLevel ? ",\n" : "\n");
    }
    return json.append("  }\n}\n").toString();
  }
}
