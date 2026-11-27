package com.dinoyoshi.immersiveenchanting.gui;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Where the controls hint sits and which lines it lists. Pure, so tests need no game. */
final class ControlsHintLayout {

  static final int SIZE = 12;
  static final int MARGIN = 3;
  static final List<String> LINE_KEYS =
      Collections.unmodifiableList(
          Arrays.asList(
              "immersiveenchanting.controls.title",
              "immersiveenchanting.controls.drag",
              "immersiveenchanting.controls.scroll",
              "immersiveenchanting.controls.tab",
              "immersiveenchanting.controls.click"));

  private ControlsHintLayout() {}

  /** The hint's left edge, MARGIN in from the viewport's right edge. */
  static int left(int viewportX, int viewportWidth) {
    return viewportX + viewportWidth - SIZE - MARGIN;
  }

  /** The hint's top edge, MARGIN down from the viewport's top. */
  static int top(int viewportY) {
    return viewportY + MARGIN;
  }

  static boolean contains(int viewportX, int viewportY, int viewportWidth, int mouseX, int mouseY) {
    int left = left(viewportX, viewportWidth);
    int top = top(viewportY);
    return mouseX >= left && mouseX < left + SIZE && mouseY >= top && mouseY < top + SIZE;
  }
}
