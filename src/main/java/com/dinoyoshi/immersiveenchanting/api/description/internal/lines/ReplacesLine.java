package com.dinoyoshi.immersiveenchanting.api.description.internal.lines;

import com.dinoyoshi.immersiveenchanting.api.description.DescriptionHelper;
import com.dinoyoshi.immersiveenchanting.api.description.DescriptionLine;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;

/** The line on a tier upgrade naming the enchantment it replaces, such as Sharpness V. */
public class ReplacesLine implements DescriptionLine {

  private final String replaced;

  public ReplacesLine(String replaced) {
    this.replaced = replaced;
  }

  @Override
  public void render(int lineX, int lineY, int mouseX, int mouseY) {
    DescriptionHelper.text(getText(), lineX, lineY);
  }

  @Override
  public String getText() {
    return TextFormatting.GRAY + I18n.format("immersiveenchanting.tooltip.desc.replaces", replaced);
  }
}
