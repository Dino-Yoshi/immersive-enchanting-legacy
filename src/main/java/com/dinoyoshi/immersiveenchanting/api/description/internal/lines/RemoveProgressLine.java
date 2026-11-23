package com.dinoyoshi.immersiveenchanting.api.description.internal.lines;

import com.dinoyoshi.immersiveenchanting.api.description.DescriptionLine;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.NodeTooltip;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.TooltipManager;
import com.dinoyoshi.immersiveenchanting.util.FxHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;

/** A bar that fills while the hold to remove runs, with the sound that climbs with it. */
public class RemoveProgressLine implements DescriptionLine {

  private static final int PADDING = 2;
  private static final int BLACK = 0xFF000000;
  private static final int RED = 0xFFFF5555;

  private final NodeTooltip tooltip;

  public RemoveProgressLine(NodeTooltip tooltip) {
    this.tooltip = tooltip;
  }

  @Override
  public void render(int lineX, int lineY, int mouseX, int mouseY) {
    FontRenderer font = Minecraft.getMinecraft().fontRenderer;
    int width = font.getStringWidth(getText());
    int height = font.FONT_HEIGHT;

    Gui.drawRect(lineX, lineY, lineX + width, lineY + height, BLACK);

    float progress =
        tooltip.screen().tooltipManager().getElapsedHeldTime()
            / (float) TooltipManager.HOLD_THRESHOLD_MILLIS;
    progress = Math.min(1f, Math.max(0f, progress));

    int innerX = lineX + PADDING;
    int innerY = lineY + PADDING;
    int innerWidth = width - PADDING * 2;
    int innerHeight = height - PADDING * 2;
    int filledWidth = (int) (innerWidth * progress);
    Gui.drawRect(innerX, innerY, innerX + filledWidth, innerY + innerHeight, RED);

    FxHelper.playRemoveProgress(progress);
  }

  @Override
  public String getText() {
    return TextFormatting.LIGHT_PURPLE + I18n.format("immersiveenchanting.tooltip.desc.equipped");
  }
}
