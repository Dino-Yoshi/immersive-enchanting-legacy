package com.dinoyoshi.immersiveenchanting.api.description.internal.lines;

import com.dinoyoshi.immersiveenchanting.api.description.DescriptionHelper;
import com.dinoyoshi.immersiveenchanting.api.description.DescriptionLine;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;

/** The line shown for an enchantment the item already has. */
public class EquippedLine implements DescriptionLine {

  @Override
  public void render(int lineX, int lineY, int mouseX, int mouseY) {
    DescriptionHelper.text(getText(), lineX, lineY);
  }

  @Override
  public String getText() {
    return TextFormatting.LIGHT_PURPLE + I18n.format("immersiveenchanting.tooltip.desc.equipped");
  }
}
