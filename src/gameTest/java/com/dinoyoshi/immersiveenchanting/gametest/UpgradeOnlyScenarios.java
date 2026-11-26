package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;

/**
 * Upgrade-only tiers in launch B: a higher tier is offered only as the upgrade node, and the server
 * refuses to sell it directly.
 */
final class UpgradeOnlyScenarios {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String ADVANCED_SHARPNESS = "somanyenchantments:advancedsharpness";
  private static final Item CACTUS = Item.getItemFromBlock(Blocks.CACTUS);
  private static final String EMERALD = "minecraft:emerald";
  private static final int XP_LEVELS = 10;

  private UpgradeOnlyScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario(
            "upgrade-only-fresh-sword-has-no-advanced-branch",
            Scenario.Launch.SME_STABLE,
            UpgradeOnlyScenarios::freshSwordNoAdvancedBranch),
        new Scenario(
            "upgrade-only-removed-sharpness-not-offered",
            Scenario.Launch.SME_STABLE,
            UpgradeOnlyScenarios::removedSharpnessNotOffered),
        new Scenario(
            "upgrade-only-advanced-ii-branch-buys-iii",
            Scenario.Launch.SME_STABLE,
            UpgradeOnlyScenarios::advancedTwoBranchBuysThree),
        new Scenario(
            "upgrade-only-sharpness-buyable-on-fresh-sword",
            Scenario.Launch.SME_STABLE,
            UpgradeOnlyScenarios::sharpnessBuyableOnFreshSword),
        new Scenario(
            "upgrade-only-raw-packet-refused",
            Scenario.Launch.SME_STABLE,
            UpgradeOnlyScenarios::rawPacketRefused));
  }

  /** A fresh sword with the Advanced Sharpness book and an enabled cost offers no such branch. */
  private static String freshSwordNoAdvancedBranch(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3200, ADVANCED_SHARPNESS);
    UpgradeScenarios.withCosts(
        h,
        UpgradeScenarios.enabled(ADVANCED_SHARPNESS, 5),
        () -> {
          EnchantScenarios.give(h, "minecraft:diamond_sword", Items.DIAMOND_SWORD, 0, 1);
          EnchantingScenarios.openTable(h, table);
          EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
          EnchantScenarios.loadLapis(h);
          EnchantScenarios.awaitNode(h, SHARPNESS, 1);
          h.check(!hasBranch(h, ADVANCED_SHARPNESS), "a fresh sword offers Advanced Sharpness");
          EnchantingScenarios.closeScreen(h);
        });
    return "a fresh sword with its book and cost offers no Advanced Sharpness branch";
  }

  /** Removing all Sharpness from a Sharpness V sword still offers no Advanced Sharpness branch. */
  private static String removedSharpnessNotOffered(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3220, ADVANCED_SHARPNESS);
    UpgradeScenarios.withCosts(
        h,
        UpgradeScenarios.enabled(ADVANCED_SHARPNESS, 5),
        () -> {
          UpgradeScenarios.giveSword(h, UpgradeScenarios.sword(SHARPNESS, 5));
          EnchantingScenarios.openTable(h, table);
          EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
          EnchantScenarios.loadLapis(h);
          EnchantScenarios.awaitNode(h, SHARPNESS, 6);
          h.onServer(
              () -> {
                ItemStack tool = EnchantScenarios.serverMenu(h).getToolSlot().getStack();
                EnchantmentUtil.setEnchantments(tool, Collections.emptyMap());
                return null;
              });
          EnchantScenarios.awaitSynced(h);
          EnchantScenarios.awaitNode(h, SHARPNESS, 1);
          h.check(!hasBranch(h, ADVANCED_SHARPNESS), "Advanced Sharpness is offered after removal");
          EnchantingScenarios.closeScreen(h);
        });
    return "after removing all Sharpness, Advanced Sharpness is still not offered";
  }

  /** A sword with Advanced Sharpness II shows its branch and buys level III directly. */
  private static String advancedTwoBranchBuysThree(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3240, ADVANCED_SHARPNESS);
    UpgradeScenarios.withCosts(
        h,
        UpgradeScenarios.enabled(ADVANCED_SHARPNESS, 5),
        () -> {
          UpgradeScenarios.giveSword(h, UpgradeScenarios.sword(ADVANCED_SHARPNESS, 2));
          EnchantingScenarios.openTable(h, table);
          EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
          EnchantScenarios.loadLapis(h);
          EnchantScenarios.give(h, EMERALD, Items.EMERALD, 0, 1);
          EnchantScenarios.load(h, Items.EMERALD, 0, EnchantScenarios::cost);
          EnchantScenarios.awaitNode(h, ADVANCED_SHARPNESS, 3);
          EnchantScenarios.clickNode(h, ADVANCED_SHARPNESS, 3);
          EnchantScenarios.awaitServerEnchant(
              h, UpgradeScenarios.enchantmentOf(ADVANCED_SHARPNESS), 3);
          EnchantingScenarios.closeScreen(h);
        });
    return "Advanced Sharpness II shows its branch and buys level III";
  }

  /** Sharpness stays directly buyable on a fresh sword. */
  private static String sharpnessBuyableOnFreshSword(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3260);
    EnchantScenarios.give(h, "minecraft:diamond_sword", Items.DIAMOND_SWORD, 0, 1);
    EnchantingScenarios.openTable(h, table);
    EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
    EnchantScenarios.loadLapis(h);
    EnchantScenarios.load(h, CACTUS, 0, EnchantScenarios::cost);
    EnchantScenarios.awaitNode(h, SHARPNESS, 1);
    EnchantScenarios.clickNode(h, SHARPNESS, 1);
    EnchantScenarios.awaitServerEnchant(h, Enchantments.SHARPNESS, 1);
    EnchantingScenarios.closeScreen(h);
    return "Sharpness I is bought directly on a fresh sword";
  }

  /** A raw packet for Advanced Sharpness I on a fresh sword changes nothing and takes no cost. */
  private static String rawPacketRefused(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3280, ADVANCED_SHARPNESS);
    UpgradeScenarios.withCosts(
        h,
        UpgradeScenarios.enabled(ADVANCED_SHARPNESS, 5),
        () -> {
          EnchantScenarios.give(h, "minecraft:diamond_sword", Items.DIAMOND_SWORD, 0, 1);
          EnchantScenarios.give(h, EMERALD, Items.EMERALD, 0, 2);
          EnchantingScenarios.openTable(h, table);
          EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
          EnchantScenarios.loadLapis(h);
          EnchantScenarios.load(h, Items.EMERALD, 0, EnchantScenarios::cost);
          EnchantScenarios.awaitNode(h, SHARPNESS, 1);
          UpgradeScenarios.refusePurchase(h, ADVANCED_SHARPNESS, 1);
          h.check(
              UpgradeScenarios.level(h, UpgradeScenarios.enchantmentOf(ADVANCED_SHARPNESS)) == 0,
              "Advanced Sharpness was applied to a fresh sword");
          h.check(EnchantScenarios.costCount(h) == 2, "the emerald was taken");
          h.check(EnchantScenarios.fuelCount(h) == XP_LEVELS, "the lapis was taken");
          EnchantingScenarios.closeScreen(h);
        });
    return "a raw packet for Advanced Sharpness I on a fresh sword is refused";
  }

  private static boolean hasBranch(Harness h, String branch) throws Exception {
    return h.onClient(
        () -> {
          for (Node node :
              EnchantScenarios.screen().enchantingTab().branchManager().getAllNodes()) {
            if (node.branchId().equals(branch)) {
              return true;
            }
          }
          return false;
        });
  }
}
