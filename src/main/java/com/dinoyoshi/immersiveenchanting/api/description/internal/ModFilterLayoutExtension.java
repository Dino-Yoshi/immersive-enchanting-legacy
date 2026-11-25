package com.dinoyoshi.immersiveenchanting.api.description.internal;

import com.dinoyoshi.immersiveenchanting.api.description.DescriptionHelper;
import com.dinoyoshi.immersiveenchanting.api.description.DescriptionLayout;
import com.dinoyoshi.immersiveenchanting.api.description.DescriptionLayoutExtension;
import com.dinoyoshi.immersiveenchanting.api.description.internal.lines.ModFilterLine;
import com.dinoyoshi.immersiveenchanting.api.node.internal.ModFilterNodeData;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.NodeState;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.NodeTooltip;
import java.util.List;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;

/**
 * Fills a mod filter node's description: what a click shows when the filter is off, or that the
 * filter is showing when it is on. A filter tooltip cannot be locked open.
 */
public class ModFilterLayoutExtension implements DescriptionLayoutExtension {

  @Override
  public void extendLayout(DescriptionLayout description, NodeTooltip tooltip) {
    Node node = tooltip.node();
    if (!node.data().type().equals(ModFilterNodeData.TYPE)) {
      return;
    }
    tooltip.setLockingAllowed(false);

    if (node.isState(NodeState.OBTAINED)) {
      line(
          "immersiveenchanting.mod_filter.selected",
          node,
          TextFormatting.LIGHT_PURPLE,
          description);
    } else if (node.isState(NodeState.UNOBTAINED)) {
      line("immersiveenchanting.mod_filter.desc", node, TextFormatting.RESET, description);
    }
  }

  private static void line(
      String key, Node node, TextFormatting colour, DescriptionLayout description) {
    List<String> chunks =
        DescriptionHelper.wrap(
            I18n.format(key, node.getTitle()), DescriptionHelper.DEFAULT_LINE_WIDTH);
    for (int i = 0; i < chunks.size(); i++) {
      description.insertLine(i, new ModFilterLine(colour + chunks.get(i)));
    }
  }
}
