package com.dinoyoshi.immersiveenchanting.api.description.internal;

import com.dinoyoshi.immersiveenchanting.api.description.DescriptionHelper;
import com.dinoyoshi.immersiveenchanting.api.description.DescriptionLayout;
import com.dinoyoshi.immersiveenchanting.api.description.DescriptionLayoutExtension;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.NodeTooltip;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;

/** Fills the replicate node's description: its text, then the cost lines, in every state. */
public class ReplicateLayoutExtension implements DescriptionLayoutExtension {

  private static final int WIDTH_PADDING = 16;

  @Override
  public void extendLayout(DescriptionLayout description, NodeTooltip tooltip) {
    if (!tooltip.node().branchId().equals(CostRegistry.REPLICATE)) {
      return;
    }
    description.widthPadding = WIDTH_PADDING;

    int linesCreated =
        DescriptionHelper.lineWrap(
            I18n.format("immersiveenchanting.tooltip.desc.replicate"),
            TextFormatting.GRAY,
            DescriptionHelper.DEFAULT_LINE_WIDTH,
            description,
            0);
    DescriptionHelper.insertCostLines(tooltip, description, linesCreated + 1);
  }
}
