package com.dinoyoshi.immersiveenchanting.api.description.internal;

import com.dinoyoshi.immersiveenchanting.api.description.DescriptionHelper;
import com.dinoyoshi.immersiveenchanting.api.description.DescriptionLayout;
import com.dinoyoshi.immersiveenchanting.api.description.DescriptionLayoutExtension;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.NodeState;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.NodeTooltip;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;

/**
 * Fills the transmute node's description by state: its text and cost lines when unobtained, a hint
 * when locked, and a warning when the book is replicated.
 */
public class TransmuteLayoutExtension implements DescriptionLayoutExtension {

  private static final int WIDTH_PADDING = 16;

  @Override
  public void extendLayout(DescriptionLayout description, NodeTooltip tooltip) {
    if (!tooltip.node().branchId().equals(CostRegistry.TRANSMUTE)) {
      return;
    }
    description.widthPadding = WIDTH_PADDING;

    if (tooltip.node().isState(NodeState.UNOBTAINED)) {
      int linesCreated = line("immersiveenchanting.tooltip.desc.transmute", description, 0);
      DescriptionHelper.insertCostLines(tooltip, description, linesCreated + 1);
    } else if (tooltip.node().isState(NodeState.LOCKED)) {
      line("immersiveenchanting.tooltip.desc.transmute_hint", description, 0);
    } else if (tooltip.node().isState(NodeState.ALERT)) {
      line("immersiveenchanting.tooltip.desc.not_transmutable", description, 0);
    }
  }

  private static int line(String key, DescriptionLayout description, int lineStart) {
    return DescriptionHelper.lineWrap(
        I18n.format(key),
        TextFormatting.GRAY,
        DescriptionHelper.DEFAULT_LINE_WIDTH,
        description,
        lineStart);
  }
}
