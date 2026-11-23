package com.dinoyoshi.immersiveenchanting.block;

import net.minecraft.util.EnumFacing;

/** Maps a hit on the front of a chiseled bookshelf to one of its six slots, as vanilla does. */
public final class ChiseledBookshelfSlots {

  private static final int COLUMNS = 3;
  private static final int ROWS = 2;

  private ChiseledBookshelfSlots() {}

  /**
   * Returns the slot under the hit, numbered top row first from the viewer's left, or -1 when the
   * hit is not on the front face. The hit position is relative to the block.
   */
  public static int slotAt(
      EnumFacing front, EnumFacing hitFace, double hitX, double hitY, double hitZ) {
    if (hitFace != front) {
      return -1;
    }
    double across;
    switch (front) {
      case NORTH:
        across = 1.0 - hitX;
        break;
      case SOUTH:
        across = hitX;
        break;
      case WEST:
        across = hitZ;
        break;
      default:
        across = 1.0 - hitZ;
        break;
    }
    int column = clamp((int) Math.floor(across * COLUMNS), COLUMNS);
    int row = clamp((int) Math.floor((1.0 - hitY) * ROWS), ROWS);
    return column + row * COLUMNS;
  }

  private static int clamp(int value, int sections) {
    return Math.max(0, Math.min(sections - 1, value));
  }
}
