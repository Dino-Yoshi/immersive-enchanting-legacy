package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip;

import com.dinoyoshi.immersiveenchanting.gui.core.NineSliceSprite;

/** A rectangle drawn from a nine-slice texture. */
public class NineSliceBox {

  private final NineSliceSprite sprite;
  private int x;
  private int y;
  private int width = 16;
  private int height = 16;

  public NineSliceBox(NineSliceSprite sprite) {
    this.sprite = sprite;
  }

  public void blitNineSliceSprite() {
    sprite.draw(x, y, width, height);
  }

  public void setWidth(int width) {
    this.width = width;
  }

  public void setHeight(int height) {
    this.height = height;
  }

  public int getWidth() {
    return width;
  }

  public int getHeight() {
    return height;
  }

  public void setPos(int x, int y) {
    this.x = x;
    this.y = y;
  }

  public int x() {
    return x;
  }

  public int y() {
    return y;
  }
}
