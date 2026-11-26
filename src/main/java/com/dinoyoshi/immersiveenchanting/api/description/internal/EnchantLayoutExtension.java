package com.dinoyoshi.immersiveenchanting.api.description.internal;

import com.dinoyoshi.immersiveenchanting.api.description.DescriptionHelper;
import com.dinoyoshi.immersiveenchanting.api.description.DescriptionLayout;
import com.dinoyoshi.immersiveenchanting.api.description.DescriptionLayoutExtension;
import com.dinoyoshi.immersiveenchanting.api.description.DescriptionLine;
import com.dinoyoshi.immersiveenchanting.api.description.internal.lines.ClashLine;
import com.dinoyoshi.immersiveenchanting.api.description.internal.lines.EquippedLine;
import com.dinoyoshi.immersiveenchanting.api.description.internal.lines.LeavesLine;
import com.dinoyoshi.immersiveenchanting.api.description.internal.lines.RemoveHintLine;
import com.dinoyoshi.immersiveenchanting.api.description.internal.lines.RemoveProgressLine;
import com.dinoyoshi.immersiveenchanting.api.description.internal.lines.RemovingLine;
import com.dinoyoshi.immersiveenchanting.api.description.internal.lines.ReplacesLine;
import com.dinoyoshi.immersiveenchanting.api.description.internal.lines.UnavailableEnchantmentLine;
import com.dinoyoshi.immersiveenchanting.api.node.internal.EnchantmentNodeData;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.NodeState;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.NodeTooltip;
import com.dinoyoshi.immersiveenchanting.upgrade.Removal;
import com.dinoyoshi.immersiveenchanting.upgrade.UpgradeList;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/**
 * Fills an enchantment node's description from its state: the cost when it is not yet bought,
 * "Equipped" when it is, with the hold to remove hint or its progress and what removing the last
 * level of an upgraded tier leaves, and "Unknown" when the enchantment is not available.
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
          DescriptionLine left = removalLine(tooltip);
          if (left != null) {
            description.insertLine(2, left);
          }
        }
      }
    } else if (node.isState(NodeState.LOCKED)) {
      description.insertLine(0, new UnavailableEnchantmentLine());
    }
  }

  /**
   * The line on what removing the node's last level leaves: the tier that comes back, or the tier
   * that won't and the enchantment it clashes with. Null when neither applies.
   */
  @Nullable
  private static DescriptionLine removalLine(NodeTooltip tooltip) {
    ItemStack tool = tooltip.screen().getMenu().getToolSlot().getStack();
    Map<String, Integer> ids = EnchantmentUtil.enchantmentIds(tool);
    Removal.Outcome outcome =
        Removal.outcome(
            ids,
            tooltip.node().branchId(),
            UpgradeList.client(),
            EnchantLayoutExtension::clientMaxLevel,
            EnchantmentUtil.removalCompatibility(tool));
    if (outcome.kind() == Removal.Outcome.Kind.COMES_BACK) {
      Enchantment source = registered(outcome.sourceId());
      return source == null
          ? null
          : new LeavesLine(source.getTranslatedName(outcome.sourceLevel()));
    }
    if (outcome.kind() == Removal.Outcome.Kind.CLASHES) {
      Enchantment source = registered(outcome.sourceId());
      Enchantment clash = registered(outcome.clashId());
      return source == null || clash == null
          ? null
          : new ClashLine(
              source.getTranslatedName(outcome.sourceLevel()),
              clash.getTranslatedName(ids.get(outcome.clashId())));
    }
    return null;
  }

  @Nullable
  private static Enchantment registered(String id) {
    return Enchantment.REGISTRY.getObject(new ResourceLocation(id));
  }

  private static int clientMaxLevel(String id) {
    Enchantment enchantment = Enchantment.REGISTRY.getObject(new ResourceLocation(id));
    return enchantment == null
        ? 0
        : EnchantmentUtil.maxLevel(id, enchantment, CostRegistry.client());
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
