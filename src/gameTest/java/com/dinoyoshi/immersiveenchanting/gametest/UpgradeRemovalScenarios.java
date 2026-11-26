package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import com.dinoyoshi.immersiveenchanting.networking.ModPackets;
import com.dinoyoshi.immersiveenchanting.networking.RemoveEnchantmentPacket;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.Arrays;
import java.util.List;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.util.math.BlockPos;

/**
 * Removing the last level of an upgraded tier in launch B: the tier it was bought from comes back
 * at its max level, and with removal off nothing changes.
 */
final class UpgradeRemovalScenarios {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String FIRE_ASPECT = "minecraft:fire_aspect";
  private static final String ADVANCED_SHARPNESS = "somanyenchantments:advancedsharpness";
  private static final String SUPREME_FIRE_ASPECT = "somanyenchantments:supremefireaspect";
  private static final int SETTLE_TICKS = 40;

  private UpgradeRemovalScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario(
            "upgrade-removal-advanced-sharpness-i-restores-sharpness-v",
            Scenario.Launch.SME_STABLE,
            UpgradeRemovalScenarios::advancedSharpnessOne),
        new Scenario(
            "upgrade-removal-supreme-fire-aspect-i-restores-fire-aspect-ii",
            Scenario.Launch.SME_STABLE,
            UpgradeRemovalScenarios::supremeFireAspectOne),
        new Scenario(
            "upgrade-removal-advanced-sharpness-iii-steps-down",
            Scenario.Launch.SME_STABLE,
            UpgradeRemovalScenarios::advancedSharpnessThree),
        new Scenario(
            "upgrade-removal-switched-off-changes-nothing",
            Scenario.Launch.SME_STABLE,
            UpgradeRemovalScenarios::switchedOff));
  }

  /**
   * Holding Advanced Sharpness I takes it off, and the sword is left with Sharpness V and the
   * Sharpness branch shows its upgrade node again.
   */
  private static String advancedSharpnessOne(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3200, ADVANCED_SHARPNESS);
    UpgradeScenarios.withCosts(
        h,
        UpgradeScenarios.enabled(ADVANCED_SHARPNESS, 5),
        () -> {
          UpgradeScenarios.giveSword(h, UpgradeScenarios.sword(ADVANCED_SHARPNESS, 1));
          EnchantingScenarios.openTable(h, table);
          RemovalScenarios.loadTable(h, Items.DIAMOND_SWORD);
          EnchantScenarios.awaitNode(h, ADVANCED_SHARPNESS, 1);
          holdOn(h, ADVANCED_SHARPNESS, 1, Enchantments.SHARPNESS, 5);

          EnchantScenarios.awaitServerEnchant(h, Enchantments.SHARPNESS, 5);
          h.check(
              UpgradeScenarios.level(h, UpgradeScenarios.enchantmentOf(ADVANCED_SHARPNESS)) == 0,
              "Advanced Sharpness is still on the sword");
          EnchantScenarios.awaitNode(h, SHARPNESS, 6);
          String state = h.onClient(() -> upgradeNodeState(SHARPNESS, 6));
          h.check("UNOBTAINED".equals(state), "the upgrade node is " + state + ", not UNOBTAINED");
          EnchantingScenarios.closeScreen(h);
        });
    return "removing Advanced Sharpness I leaves Sharpness V and the upgrade node again";
  }

  /** Holding Supreme Fire Aspect I takes it off, and the sword is left with Fire Aspect II. */
  private static String supremeFireAspectOne(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3220, SUPREME_FIRE_ASPECT);
    UpgradeScenarios.withCosts(
        h,
        UpgradeScenarios.enabled(SUPREME_FIRE_ASPECT, 2),
        () -> {
          UpgradeScenarios.giveSword(h, UpgradeScenarios.sword(SUPREME_FIRE_ASPECT, 1));
          EnchantingScenarios.openTable(h, table);
          RemovalScenarios.loadTable(h, Items.DIAMOND_SWORD);
          EnchantScenarios.awaitNode(h, SUPREME_FIRE_ASPECT, 1);
          holdOn(h, SUPREME_FIRE_ASPECT, 1, Enchantments.FIRE_ASPECT, 2);

          EnchantScenarios.awaitServerEnchant(h, Enchantments.FIRE_ASPECT, 2);
          h.check(
              UpgradeScenarios.level(h, UpgradeScenarios.enchantmentOf(SUPREME_FIRE_ASPECT)) == 0,
              "Supreme Fire Aspect is still on the sword");
          EnchantingScenarios.closeScreen(h);
        });
    return "removing Supreme Fire Aspect I leaves Fire Aspect II";
  }

  /** Holding Advanced Sharpness III takes one level off as removal does today: II is left. */
  private static String advancedSharpnessThree(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3240, ADVANCED_SHARPNESS);
    UpgradeScenarios.withCosts(
        h,
        UpgradeScenarios.enabled(ADVANCED_SHARPNESS, 5),
        () -> {
          UpgradeScenarios.giveSword(h, UpgradeScenarios.sword(ADVANCED_SHARPNESS, 3));
          EnchantingScenarios.openTable(h, table);
          RemovalScenarios.loadTable(h, Items.DIAMOND_SWORD);
          EnchantScenarios.awaitNode(h, ADVANCED_SHARPNESS, 3);
          Enchantment advanced = UpgradeScenarios.enchantmentOf(ADVANCED_SHARPNESS);
          holdOn(h, ADVANCED_SHARPNESS, 3, advanced, 2);

          EnchantScenarios.awaitServerEnchant(h, advanced, 2);
          h.check(UpgradeScenarios.level(h, Enchantments.SHARPNESS) == 0, "Sharpness was added");
          EnchantingScenarios.closeScreen(h);
        });
    return "removing Advanced Sharpness III leaves Advanced Sharpness II, as removal does today";
  }

  /**
   * With removal switched off on the server, a removal packet for Advanced Sharpness I is refused
   * and the sword keeps it, with no Sharpness restored.
   */
  private static String switchedOff(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3260, ADVANCED_SHARPNESS);
    UpgradeScenarios.withCosts(
        h,
        UpgradeScenarios.enabled(ADVANCED_SHARPNESS, 5),
        () -> {
          UpgradeScenarios.giveSword(h, UpgradeScenarios.sword(ADVANCED_SHARPNESS, 1));
          EnchantingScenarios.openTable(h, table);
          RemovalScenarios.loadTable(h, Items.DIAMOND_SWORD);
          EnchantScenarios.awaitNode(h, ADVANCED_SHARPNESS, 1);

          RemovalScenarios.setRemoval(h, false);
          try {
            h.onClient(
                () -> {
                  ModPackets.sendToServer(new RemoveEnchantmentPacket(ADVANCED_SHARPNESS));
                  return null;
                });
            h.awaitTicks(SETTLE_TICKS);
            h.check(
                UpgradeScenarios.level(h, UpgradeScenarios.enchantmentOf(ADVANCED_SHARPNESS)) == 1,
                "Advanced Sharpness was removed with removal off");
            h.check(
                UpgradeScenarios.level(h, Enchantments.SHARPNESS) == 0,
                "Sharpness was restored with removal off");
          } finally {
            EnchantingScenarios.closeScreen(h);
            RemovalScenarios.setRemoval(h, true);
          }
        });
    return "with removal switched off, removing Advanced Sharpness I changes nothing";
  }

  /**
   * Holds the mouse on the node until the tool shows the enchantment at the level, the way a
   * survival player removes a level.
   */
  private static void holdOn(
      Harness h, String branch, int position, Enchantment enchantment, int expectedLevel)
      throws Exception {
    int[] at = RemovalScenarios.hover(h, branch, position);
    RemovalScenarios.holdUntil(
        h,
        at[0],
        at[1],
        null,
        stack -> EnchantmentUtil.getEnchantmentLevel(stack, enchantment) == expectedLevel);
  }

  private static String upgradeNodeState(String branch, int position) {
    for (Node node : EnchantScenarios.screen().enchantingTab().branchManager().getAllNodes()) {
      if (node.branchId().equals(branch) && node.getPosition() == position - 1) {
        return node.getState().name();
      }
    }
    throw new IllegalStateException("no " + branch + " node at level " + position);
  }
}
