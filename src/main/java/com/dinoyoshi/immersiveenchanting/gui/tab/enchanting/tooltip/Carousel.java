package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip;

/** Picks which of several options a tooltip shows, changing every speed interval. */
final class Carousel {

  private Carousel() {}

  /** The option shown at a time: the first when speed is not positive, -1 with no options. */
  static int index(int options, long speedMs, long nowMs) {
    if (options == 0) {
      return -1;
    }
    if (speedMs <= 0) {
      return 0;
    }
    return (int) ((nowMs / speedMs) % options);
  }
}
