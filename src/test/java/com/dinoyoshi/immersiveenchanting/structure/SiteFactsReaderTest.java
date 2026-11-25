package com.dinoyoshi.immersiveenchanting.structure;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

class SiteFactsReaderTest {

  @Test
  void overlapSamplesReachTheFootprintEdgesAndHighAndLowHeights() {
    LibrarySite site = new LibrarySite(0, 0, Rotation.NONE);

    assertTrue(SiteFactsReader.overlapSamples(site).contains(new BlockPos(18, 40, 20)));
    assertTrue(SiteFactsReader.overlapSamples(site).contains(new BlockPos(0, 160, 0)));
  }

  @Test
  void overlapSamplesStayInsideTheRotatedFootprint() {
    LibrarySite site = new LibrarySite(2, -3, Rotation.CLOCKWISE_90);
    int minX = 32;
    int maxX = minX + LibrarySite.sizeX(Rotation.CLOCKWISE_90) - 1;
    int minZ = -48;
    int maxZ = minZ + LibrarySite.sizeZ(Rotation.CLOCKWISE_90) - 1;

    for (BlockPos point : SiteFactsReader.overlapSamples(site)) {
      assertTrue(point.getX() >= minX && point.getX() <= maxX, point.toString());
      assertTrue(point.getZ() >= minZ && point.getZ() <= maxZ, point.toString());
    }
  }
}
