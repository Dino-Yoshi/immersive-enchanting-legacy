package com.dinoyoshi.immersiveenchanting.api.description.internal.lines;

import com.dinoyoshi.immersiveenchanting.api.description.DescriptionHelper;
import com.dinoyoshi.immersiveenchanting.api.description.DescriptionLine;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.NodeTooltip;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.RenderedCost;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;

/** The enchanting fuel the cost takes, as an item icon after the label. */
public class FuelsLine implements DescriptionLine {

  private static final int ICON_UP = 4;

  private final NodeTooltip tooltip;

  public FuelsLine(NodeTooltip tooltip) {
    this.tooltip = tooltip;
  }

  @Override
  public void render(int lineX, int lineY, int mouseX, int mouseY) {
    DescriptionHelper.text(getText(), lineX, lineY);
    RenderedCost fuel = tooltip.screen().enchantmentCostRenderer().getCurrentRenderedFuel();
    int labelWidth = Minecraft.getMinecraft().fontRenderer.getStringWidth(getText());
    ItemIconDraw.draw(
        tooltip.screen(), fuel.stack(), lineX + labelWidth, lineY - ICON_UP, mouseX, mouseY);
  }

  @Override
  public String getText() {
    return TextFormatting.GRAY + I18n.format("immersiveenchanting.tooltip.desc.enchanting_fuel");
  }
}
