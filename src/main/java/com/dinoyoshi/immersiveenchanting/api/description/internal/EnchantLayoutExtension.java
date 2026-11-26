package com.dinoyoshi.immersiveenchanting.api.description.internal;

import com.dinoyoshi.immersiveenchanting.api.description.DescriptionHelper;
import com.dinoyoshi.immersiveenchanting.api.description.DescriptionLayout;
import com.dinoyoshi.immersiveenchanting.api.description.DescriptionLayoutExtension;
import com.dinoyoshi.immersiveenchanting.api.description.internal.lines.EquippedLine;
import com.dinoyoshi.immersiveenchanting.api.description.internal.lines.RemoveHintLine;
import com.dinoyoshi.immersiveenchanting.api.description.internal.lines.RemoveProgressLine;
import com.dinoyoshi.immersiveenchanting.api.description.internal.lines.RemovingLine;
import com.dinoyoshi.immersiveenchanting.api.description.internal.lines.ReplacesLine;
import com.dinoyoshi.immersiveenchanting.api.description.internal.lines.UnavailableEnchantmentLine;
import com.dinoyoshi.immersiveenchanting.api.node.internal.EnchantmentNodeData;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.NodeState;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.NodeTooltip;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.util.ResourceLocation;

/**
 * Fills an enchantment node's description from its state: the cost when it is not yet bought,
 * "Equipped" when it is, with the hold to remove hint or its progress, and "Unknown" when the
 * enchantment is not available.
 */
public class EnchantLayoutExtension implements DescriptionLayoutExtension {

  private static final int WIDTH_PADDING = 16;

  @Override
  public void extendLayout(DescriptionLayout description, NodeTooltip tooltip) {
    if (!tooltip.node().data().type().equals(EnchantmentNodeData.TYPE)) {
      return;
    }
    description.widthPadding = WIDTH_PADDING;

    Node node = tooltip.node();
    if (node.isState(NodeState.UNOBTAINED)) {
      String replaced = replacedName(node);
      if (replaced == null) {
        DescriptionHelper.insertCostLines(tooltip, description);
      } else {
        description.insertLine(0, new ReplacesLine(replaced));
        DescriptionHelper.insertCostLines(tooltip, description, 1);
      }
    } else if (node.isState(NodeState.OBTAINED)) {
      if (tooltip.screen().tooltipManager().isHoldingTooltip()) {
        description.insertLine(0, new RemovingLine());
        description.insertLine(1, new RemoveProgressLine(tooltip));
      } else {
        description.insertLine(0, new EquippedLine());
        if (node.canRemove()) {
          description.insertLine(1, new RemoveHintLine());
        }
      }
    } else if (node.isState(NodeState.LOCKED)) {
      description.insertLine(0, new UnavailableEnchantmentLine());
    }
  }

  /**
   * The enchantment a tier upgrade node replaces, at the level it has on the item, or null for any
   * other node. An upgrade node sits on its source's branch, one past the source's last level.
   */
  private static String replacedName(Node node) {
    if (node.costId().equals(node.branchId())) {
      return null;
    }
    Enchantment source = Enchantment.REGISTRY.getObject(new ResourceLocation(node.branchId()));
    return source == null ? null : source.getTranslatedName(node.getPosition());
  }
}
