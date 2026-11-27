package com.dinoyoshi.immersiveenchanting.item;

import static net.minecraft.util.text.TextFormatting.DARK_GRAY;
import static net.minecraft.util.text.TextFormatting.GRAY;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.util.text.TextFormatting;

/** Chooses the Shift lines of an Ancient Book's tooltip. */
final class AncientBookUses {

  static final String HOLD_SHIFT = "item.immersiveenchanting.ancient_book.desc.hold_shift";
  static final String USE_IN_BOOKSHELF =
      "item.immersiveenchanting.ancient_book.desc.use_in_bookshelf";
  static final String TRANSMUTABLE = "item.immersiveenchanting.ancient_book.desc.transmutable";
  static final String NOT_TRANSMUTABLE =
      "item.immersiveenchanting.ancient_book.desc.not_transmutable";

  private AncientBookUses() {}

  /** A lang key with the colour of its tooltip line. */
  static final class Line {
    final String key;
    final TextFormatting color;

    Line(String key, TextFormatting color) {
      this.key = key;
      this.color = color;
    }

    @Override
    public boolean equals(Object other) {
      if (!(other instanceof Line)) {
        return false;
      }
      Line line = (Line) other;
      return key.equals(line.key) && color == line.color;
    }

    @Override
    public int hashCode() {
      return 31 * key.hashCode() + color.hashCode();
    }

    @Override
    public String toString() {
      return color.name() + " " + key;
    }
  }

  static List<Line> lines(
      boolean shiftHeld, boolean replicated, boolean transmuteShown, boolean booksRequired) {
    List<Line> uses = new ArrayList<>();
    if (booksRequired) {
      uses.add(new Line(USE_IN_BOOKSHELF, GRAY));
    }
    if (transmuteShown) {
      uses.add(new Line(replicated ? NOT_TRANSMUTABLE : TRANSMUTABLE, GRAY));
    }
    if (uses.isEmpty()) {
      return Collections.emptyList();
    }
    if (shiftHeld) {
      return Collections.unmodifiableList(uses);
    }
    return Collections.singletonList(new Line(HOLD_SHIFT, DARK_GRAY));
  }
}
