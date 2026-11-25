package com.dinoyoshi.immersiveenchanting.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.Rotation;
import org.junit.jupiter.api.Test;

class LibrarySiteTest {

  // Chunk (10, -3) has origin block (160, -48). Unrotated the footprint is 19 by 21, so the
  // centre is origin + (9, 10). A 90 degree turn swaps the sides, giving origin + (10, 9).

  @Test
  void centreIsOriginPlusHalfTheFootprintWithoutRotation() {
    LibrarySite site = new LibrarySite(10, -3, Rotation.NONE);

    assertEquals(169, site.centreX());
    assertEquals(-38, site.centreZ());
  }

  @Test
  void centreSwapsTheHalfSidesAfterANinetyDegreeTurn() {
    assertEquals(170, new LibrarySite(10, -3, Rotation.CLOCKWISE_90).centreX());
    assertEquals(-39, new LibrarySite(10, -3, Rotation.CLOCKWISE_90).centreZ());
    assertEquals(170, new LibrarySite(10, -3, Rotation.COUNTERCLOCKWISE_90).centreX());
    assertEquals(-39, new LibrarySite(10, -3, Rotation.COUNTERCLOCKWISE_90).centreZ());
  }

  @Test
  void centreDoesNotSwapAfterAHalfTurn() {
    LibrarySite site = new LibrarySite(10, -3, Rotation.CLOCKWISE_180);

    assertEquals(169, site.centreX());
    assertEquals(-38, site.centreZ());
  }
}
