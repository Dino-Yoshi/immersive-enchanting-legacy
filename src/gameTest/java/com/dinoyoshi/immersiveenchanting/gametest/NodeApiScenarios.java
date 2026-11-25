package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.api.node.NodeClickContext;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.util.math.BlockPos;

/** Scenarios for the node API: the click context a node's handler gets. */
final class NodeApiScenarios {

  /** The test-only trigger: no other scenario puts a blaze rod in the tool slot. */
  private static final String TRIGGER_ID = "minecraft:blaze_rod";

  private static final int TABLE_ROW_Z = -500;
  private static final int TABLE_X = 600;

  private NodeApiScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(new Scenario("node-click-context", NodeApiScenarios::clickContext));
  }

  /**
   * A blaze rod in the tool slot makes the fake addon add its probe branch. Clicking its node runs
   * the handler with the open table screen and the clicked node.
   */
  private static String clickContext(Harness h) throws Exception {
    BlockPos table = new BlockPos(TABLE_X, 4, TABLE_ROW_Z);
    h.teleport(table.getX() + 0.5, 4, table.getZ() + 3.5, 180F, 0F);
    h.placeBlock(table, Blocks.ENCHANTING_TABLE.getDefaultState());
    ModFilterScenarios.clearInventory(h);
    ModFilterScenarios.openWithTool(h, table, TRIGGER_ID, Items.BLAZE_ROD);
    try {
      h.awaitUntil("the probe branch to appear", false, () -> probeShown(), 200);
      NodeApiAddon.clearClicks();
      EnchantScenarios.clickNode(h, NodeApiAddon.BRANCH, 1);

      NodeClickContext context = h.onClient(NodeApiAddon::lastClick);
      h.check(context != null, "clicking the probe node ran no handler");
      h.check(
          h.onClient(() -> Minecraft.getMinecraft().currentScreen == context.screen()),
          "the handler's screen is not the open enchanting table");
      h.check(
          h.onClient(
              () ->
                  context.node()
                      == EnchantScenarios.findNode(context.screen(), NodeApiAddon.BRANCH, 1)),
          "the handler's node is not the clicked probe node");
    } finally {
      NodeApiAddon.clearClicks();
      ModFilterScenarios.cleanUp(h);
    }
    return "a probe node's handler gets the open table screen and the clicked node";
  }

  private static boolean probeShown() {
    EnchantingTableScreen screen = EnchantScenarios.screen();
    if (screen == null) {
      return false;
    }
    return screen.enchantingTab().branchManager().getAllNodes().stream()
        .anyMatch(node -> node.branchId().equals(NodeApiAddon.BRANCH));
  }
}
