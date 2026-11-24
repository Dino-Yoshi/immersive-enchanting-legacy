package com.dinoyoshi.immersiveenchanting.gui.tab.book;

import com.dinoyoshi.immersiveenchanting.gui.core.Sprite;
import net.minecraft.client.Minecraft;

/** The search field under the filters, with a caret that blinks while it is typed in. */
final class Searchbar {

  private static final int X = 138;
  private static final int Y = 100;
  private static final int PADDING = 4;
  private static final long CARET_MS = 500L;

  private final BookTab tab;
  private final StringBuilder query = new StringBuilder();
  private long lastCaretTime;
  private boolean caretVisible;

  Searchbar(BookTab tab) {
    this.tab = tab;
  }

  String query() {
    return query.toString();
  }

  void type(char character) {
    query.append(character);
    tab.scrollbar().resetScrollIndex();
  }

  void backspace() {
    if (query.length() > 0) {
      query.setLength(query.length() - 1);
      tab.scrollbar().resetScrollIndex();
    }
  }

  void clear() {
    query.setLength(0);
  }

  void render() {
    int x = tab.left() + X;
    int y = tab.top() + Y;
    Sprite.SEARCH.draw(x, y);
    int textX = x + PADDING;
    int textY = y + PADDING + 2;
    Minecraft.getMinecraft()
        .fontRenderer
        .drawStringWithShadow(query.toString(), textX, textY, 0xFFFFFF);
    renderCaret(textX, textY);
  }

  private void renderCaret(int x, int y) {
    long now = System.currentTimeMillis();
    if (now - lastCaretTime > CARET_MS) {
      caretVisible = !caretVisible;
      lastCaretTime = now;
    }
    if (caretVisible) {
      int width = Minecraft.getMinecraft().fontRenderer.getStringWidth(query.toString());
      Minecraft.getMinecraft().fontRenderer.drawStringWithShadow("_", x + width, y, 0xFFFFFF);
    }
  }
}
