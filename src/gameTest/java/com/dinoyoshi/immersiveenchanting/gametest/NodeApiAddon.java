package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.api.node.BranchBuilder;
import com.dinoyoshi.immersiveenchanting.api.node.BuildBranchesEvent;
import com.dinoyoshi.immersiveenchanting.api.node.NodeClickContext;
import com.dinoyoshi.immersiveenchanting.api.node.NodeData;
import com.dinoyoshi.immersiveenchanting.api.node.NodePayload;
import com.dinoyoshi.immersiveenchanting.api.node.NodeTemplate;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.NodeState;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.NodeTier;
import net.minecraft.init.Items;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Test-only addon. It adds one probe branch while the tool slot holds the trigger item, and records
 * the click context of each click on that branch's node.
 */
final class NodeApiAddon {

  static final String BRANCH = "immersiveenchantinggametest:probe";

  private static final ResourceLocation PROBE_TYPE =
      new ResourceLocation("immersiveenchantinggametest", "probe");

  private static volatile NodeClickContext lastClick;

  @SubscribeEvent
  public void onBuildBranches(BuildBranchesEvent event) {
    if (event.getStack().getItem() != Items.BLAZE_ROD) {
      return;
    }
    NodeData<ProbePayload> data =
        new NodeData<>(new ProbePayload(), (payload, context) -> lastClick = context);
    NodeTemplate node =
        new NodeTemplate("Probe", 0, NodeState.UNOBTAINED, NodeTier.BASIC, null, data);
    event.addBranch(BranchBuilder.of(event.getCanvas(), BRANCH).node(node).build());
  }

  /** The context of the last click on the probe node, or null if there was none. */
  static NodeClickContext lastClick() {
    return lastClick;
  }

  static void clearClicks() {
    lastClick = null;
  }

  /** The payload of the probe node. */
  static final class ProbePayload implements NodePayload {

    @Override
    public ResourceLocation type() {
      return PROBE_TYPE;
    }
  }
}
