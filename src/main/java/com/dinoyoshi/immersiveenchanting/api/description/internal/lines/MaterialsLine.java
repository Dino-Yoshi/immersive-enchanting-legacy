package com.dinoyoshi.immersiveenchanting.api.description.internal.lines;

import com.dinoyoshi.immersiveenchanting.api.description.DescriptionHelper;
import com.dinoyoshi.immersiveenchanting.api.description.DescriptionLine;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.NodeTooltip;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.RenderedCost;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;

/** The materials the cost takes, as an item icon after the label. */
public class MaterialsLine implements DescriptionLine {

  private static final int ICON_UP = 4;

  private final NodeTooltip tooltip;

  public MaterialsLine(NodeTooltip tooltip) {
    this.tooltip = tooltip;
  }

  @Override
  public void render(int lineX, int lineY, int mouseX, int mouseY) {
    DescriptionHelper.text(getText(), lineX, lineY);
    RenderedCost cost = tooltip.screen().enchantmentCostRenderer().getCurrentRenderedCost();
    int labelWidth = Minecraft.getMinecraft().fontRenderer.getStringWidth(getText());
    ItemIconDraw.draw(
        tooltip.screen(), cost.stack(), lineX + labelWidth, lineY - ICON_UP, mouseX, mouseY);
  }

  @Override
  public String getText() {
    return TextFormatting.GRAY + I18n.format("immersiveenchanting.tooltip.desc.materials");
  }
}
