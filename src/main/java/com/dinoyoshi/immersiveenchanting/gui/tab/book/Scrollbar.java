package com.dinoyoshi.immersiveenchanting.gui.tab.book;

import com.dinoyoshi.immersiveenchanting.gui.core.Sprite;

/**
 * The scrollbar beside the enchantment boxes. Dragging its scroller or the wheel moves the list.
 */
final class Scrollbar {

  private static final int X = 121;
  private static final int Y = 6;
  private static final int TRACK_HEIGHT = 114;
  private static final int SCROLLER_HEIGHT = 15;

  private final BookTab tab;
  private int scrollIndex;
  private boolean dragging;

  Scrollbar(BookTab tab) {
    this.tab = tab;
  }

  int scrollIndex() {
    return scrollIndex;
  }

  void resetScrollIndex() {
    scrollIndex = 0;
  }

  /** The most the list can scroll: the rows past the ones that fit. */
  int maxScrollIndex(int total) {
    return Math.max(0, total - BookTab.MAX_BOXES_RENDERED);
  }

  void render(int total) {
    int barX = tab.left() + X;
    int barY = tab.top() + Y;
    Sprite.SCROLLBAR.draw(barX, barY);
    Sprite.SCROLLER.draw(barX + 1, barY + 1 + scrollerOffset(total));
  }

  private int scrollerOffset(int total) {
    int maxIndex = maxScrollIndex(total);
    if (maxIndex == 0) {
      return 0;
    }
    int trackHeight = TRACK_HEIGHT - SCROLLER_HEIGHT - 2;
    double percent = (double) scrollIndex / maxIndex;
    return (int) Math.round(percent * trackHeight);
  }

  /** Starts a drag when the click lands on the bar, and returns whether it did. */
  boolean onClick(int mouseX, int mouseY) {
    int barX = tab.left() + X;
    int barY = tab.top() + Y;
    if (mouseX >= barX
        && mouseX < barX + Sprite.SCROLLBAR.width()
        && mouseY >= barY
        && mouseY < barY + Sprite.SCROLLBAR.height()) {
      dragging = true;
      return true;
    }
    return false;
  }

  /** Moves the scroller to the mouse while a drag is on, and returns whether one is. */
  boolean onDrag(int mouseY, int total) {
    if (!dragging) {
      return false;
    }
    int minY = tab.top() + Y + 1;
    int maxY = tab.top() + Y + TRACK_HEIGHT - SCROLLER_HEIGHT - 1;
    int clamped = Math.max(minY, Math.min(mouseY - SCROLLER_HEIGHT / 2, maxY));
    double percent = (double) (clamped - minY) / (maxY - minY);
    scrollIndex = (int) Math.round(percent * maxScrollIndex(total));
    return true;
  }

  void onRelease() {
    dragging = false;
  }

  /** Scrolls by whole rows, clamped to the list. Positive notches scroll up, as in vanilla. */
  void onScroll(int notches, int total) {
    scrollIndex = Math.max(0, Math.min(scrollIndex - notches, maxScrollIndex(total)));
  }
}
