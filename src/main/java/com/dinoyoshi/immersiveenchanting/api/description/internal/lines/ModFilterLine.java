package com.dinoyoshi.immersiveenchanting.api.description.internal.lines;

import com.dinoyoshi.immersiveenchanting.api.description.DescriptionHelper;
import com.dinoyoshi.immersiveenchanting.api.description.DescriptionLine;

/** One line of a mod filter's description, already formatted and wrapped. */
public class ModFilterLine implements DescriptionLine {

  private final String text;

  public ModFilterLine(String text) {
    this.text = text;
  }

  @Override
  public void render(int lineX, int lineY, int mouseX, int mouseY) {
    DescriptionHelper.text(text, lineX, lineY);
  }

  @Override
  public String getText() {
    return text;
  }
}
