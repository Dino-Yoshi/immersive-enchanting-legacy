package com.dinoyoshi.immersiveenchanting.block;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.EnumFacing;
import org.junit.jupiter.api.Test;

class ChiseledBookshelfSlotsTest {

  @Test
  void numbersTheSlotsTopRowFirstFromTheLeftWhenFacingNorth() {
    assertSixSlots(EnumFacing.NORTH);
  }

  @Test
  void numbersTheSlotsTopRowFirstFromTheLeftWhenFacingEast() {
    assertSixSlots(EnumFacing.EAST);
  }

  @Test
  void numbersTheSlotsTopRowFirstFromTheLeftWhenFacingSouth() {
    assertSixSlots(EnumFacing.SOUTH);
  }

  @Test
  void numbersTheSlotsTopRowFirstFromTheLeftWhenFacingWest() {
    assertSixSlots(EnumFacing.WEST);
  }

  @Test
  void hitsExactlyOnTheMiddleRowLineFallInTheLowerRow() {
    assertEquals(4, slot(EnumFacing.SOUTH, 0.5, 0.5));
  }

  @Test
  void ignoresHitsOnFacesOtherThanTheFront() {
    assertEquals(
        -1, ChiseledBookshelfSlots.slotAt(EnumFacing.NORTH, EnumFacing.SOUTH, 0.5, 0.5, 0.0));
    assertEquals(
        -1, ChiseledBookshelfSlots.slotAt(EnumFacing.NORTH, EnumFacing.EAST, 1.0, 0.5, 0.5));
    assertEquals(-1, ChiseledBookshelfSlots.slotAt(EnumFacing.NORTH, EnumFacing.UP, 0.5, 1.0, 0.5));
  }

  private static void assertSixSlots(EnumFacing facing) {
    assertEquals(0, slot(facing, 0.1, 0.9));
    assertEquals(1, slot(facing, 0.5, 0.9));
    assertEquals(2, slot(facing, 0.9, 0.9));
    assertEquals(3, slot(facing, 0.1, 0.1));
    assertEquals(4, slot(facing, 0.5, 0.1));
    assertEquals(5, slot(facing, 0.9, 0.1));
  }

  /** Aims at the front face at the given position across the face (0 is the viewer's left). */
  private static int slot(EnumFacing facing, double across, double height) {
    double hitX = 0.5;
    double hitZ = 0.5;
    switch (facing) {
      case NORTH:
        hitX = 1.0 - across;
        hitZ = 0.0;
        break;
      case SOUTH:
        hitX = across;
        hitZ = 1.0;
        break;
      case EAST:
        hitX = 1.0;
        hitZ = 1.0 - across;
        break;
      default:
        hitX = 0.0;
        hitZ = across;
        break;
    }
    return ChiseledBookshelfSlots.slotAt(facing, facing, hitX, height, hitZ);
  }
}
