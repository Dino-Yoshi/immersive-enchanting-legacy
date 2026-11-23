package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip;

import com.dinoyoshi.immersiveenchanting.gui.core.NineSliceSprite;

/** A part of a node tooltip, with the point its text starts at. */
public abstract class TooltipComponent extends NineSliceBox {

  private int textX;
  private int textY;

  public TooltipComponent(NineSliceSprite sprite) {
    super(sprite);
  }

  public void setTextStartPos(int x, int y) {
    textX = x;
    textY = y;
  }

  public int getTextStartX() {
    return textX;
  }

  public int getTextStartY() {
    return textY;
  }
}
