package com.dinoyoshi.immersiveenchanting.api.description;

/** One row of a node's description. */
public interface DescriptionLine {

  /** Draws the line with its top-left corner at lineX, lineY. */
  void render(int lineX, int lineY, int mouseX, int mouseY);

  /** The formatted text the line shows, used to size the box. Empty when it shows no text. */
  default String getText() {
    return "";
  }
}
