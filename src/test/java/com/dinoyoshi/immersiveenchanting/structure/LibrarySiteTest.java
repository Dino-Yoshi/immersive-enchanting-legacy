package com.dinoyoshi.immersiveenchanting.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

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

  @Test
  void degreesMapToRotationsAndBack() {
    assertEquals(Rotation.NONE, LibrarySite.rotationOf(0));
    assertEquals(Rotation.CLOCKWISE_90, LibrarySite.rotationOf(90));
    assertEquals(Rotation.CLOCKWISE_180, LibrarySite.rotationOf(180));
    assertEquals(Rotation.COUNTERCLOCKWISE_90, LibrarySite.rotationOf(270));

    assertEquals(0, LibrarySite.degreesOf(Rotation.NONE));
    assertEquals(90, LibrarySite.degreesOf(Rotation.CLOCKWISE_90));
    assertEquals(180, LibrarySite.degreesOf(Rotation.CLOCKWISE_180));
    assertEquals(270, LibrarySite.degreesOf(Rotation.COUNTERCLOCKWISE_90));
  }

  @Test
  void anotherAngleHasNoRotation() {
    assertNull(LibrarySite.rotationOf(45));
  }
}
