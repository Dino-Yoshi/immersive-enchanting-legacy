package com.dinoyoshi.immersiveenchanting.api.description.internal.lines;

import com.dinoyoshi.immersiveenchanting.api.description.DescriptionHelper;
import com.dinoyoshi.immersiveenchanting.api.description.DescriptionLine;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;

/**
 * The line on the last level's removal naming the tier that won't come back and what it clashes
 * with, such as Sharpness V and Smite V.
 */
public class ClashLine implements DescriptionLine {

  private final String lost;
  private final String clashing;

  public ClashLine(String lost, String clashing) {
    this.lost = lost;
    this.clashing = clashing;
  }

  @Override
  public void render(int lineX, int lineY, int mouseX, int mouseY) {
    DescriptionHelper.text(getText(), lineX, lineY);
  }

  @Override
  public String getText() {
    return TextFormatting.GRAY
        + I18n.format("immersiveenchanting.tooltip.desc.clashes", lost, clashing);
  }
}
