package com.dinoyoshi.immersiveenchanting.api.description.internal.lines;

import com.dinoyoshi.immersiveenchanting.api.description.DescriptionHelper;
import com.dinoyoshi.immersiveenchanting.api.description.DescriptionLine;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;

/** The hint shown for an enchantment that no bookshelf has unlocked. */
public class UnavailableEnchantmentLine implements DescriptionLine {

  @Override
  public void render(int lineX, int lineY, int mouseX, int mouseY) {
    DescriptionHelper.text(getText(), lineX, lineY);
  }

  @Override
  public String getText() {
    return TextFormatting.GRAY.toString()
        + TextFormatting.OBFUSCATED
        + I18n.format("immersiveenchanting.tooltip.desc.unavailable_enchantment");
  }
}
