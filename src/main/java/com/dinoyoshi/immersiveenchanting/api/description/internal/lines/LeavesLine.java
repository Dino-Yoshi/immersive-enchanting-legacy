package com.dinoyoshi.immersiveenchanting.api.description.internal.lines;

import com.dinoyoshi.immersiveenchanting.api.description.DescriptionHelper;
import com.dinoyoshi.immersiveenchanting.api.description.DescriptionLine;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;

/** The line on the last level's removal naming the tier that comes back, such as Sharpness V. */
public class LeavesLine implements DescriptionLine {

  private final String left;

  public LeavesLine(String left) {
    this.left = left;
  }

  @Override
  public void render(int lineX, int lineY, int mouseX, int mouseY) {
    DescriptionHelper.text(getText(), lineX, lineY);
  }

  @Override
  public String getText() {
    return TextFormatting.GRAY + I18n.format("immersiveenchanting.tooltip.desc.leaves", left);
  }
}
