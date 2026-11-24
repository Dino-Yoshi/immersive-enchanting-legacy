package com.dinoyoshi.immersiveenchanting.api.description.internal.lines;

import com.dinoyoshi.immersiveenchanting.api.description.DescriptionHelper;
import com.dinoyoshi.immersiveenchanting.api.description.DescriptionLine;
import com.dinoyoshi.immersiveenchanting.gui.core.Sprite;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.NodeTooltip;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.RenderedCost;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;

/** The experience levels the cost takes, with an orb icon. */
public class LevelsLine implements DescriptionLine {

  private static final int NUMBER_COLOR = 0xC8FF8F;
  private static final int ICON_UP = 4;
  private static final int NUMBER_GAP = 10;
  private static final int NUMBER_DOWN = 4;

  private final NodeTooltip tooltip;

  public LevelsLine(NodeTooltip tooltip) {
    this.tooltip = tooltip;
  }

  @Override
  public void render(int lineX, int lineY, int mouseX, int mouseY) {
    DescriptionHelper.text(getText(), lineX, lineY);
    RenderedCost cost = tooltip.screen().enchantmentCostRenderer().getCurrentRenderedCost();
    int labelWidth = Minecraft.getMinecraft().fontRenderer.getStringWidth(getText());

    Sprite.XP_LEVEL.draw(lineX + labelWidth, lineY - ICON_UP);
    Minecraft.getMinecraft()
        .fontRenderer
        .drawString(
            String.valueOf(cost.xpLevels()),
            lineX + labelWidth + NUMBER_GAP,
            lineY + NUMBER_DOWN,
            NUMBER_COLOR,
            true);
  }

  @Override
  public String getText() {
    return TextFormatting.GRAY + I18n.format("immersiveenchanting.tooltip.desc.xp_levels");
  }
}
