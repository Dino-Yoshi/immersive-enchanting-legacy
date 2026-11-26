package com.dinoyoshi.immersiveenchanting.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

class BookshelfCheckerTest {

  @Test
  void defaultRadiusVisitsSixteenRingCellsInEachOfFourLayers() {
    List<BlockPos> ring = BookshelfChecker.ringAround(BlockPos.ORIGIN, 2, 3, 2);

    assertEquals(64, ring.size());
  }

  @Test
  void ringNeverVisitsTheInnerThreeByThreeColumn() {
    for (BlockPos pos : BookshelfChecker.ringAround(BlockPos.ORIGIN, 2, 3, 2)) {
      assertFalse(Math.abs(pos.getX()) < 2 && Math.abs(pos.getZ()) < 2, pos.toString());
    }
  }

  @Test
  void defaultRingReachesTwoBlocksOutAndUpToTheTopLayerOnly() {
    List<BlockPos> ring = BookshelfChecker.ringAround(BlockPos.ORIGIN, 2, 3, 2);

    assertTrue(ring.contains(new BlockPos(2, 0, 0)));
    assertTrue(ring.contains(new BlockPos(0, 3, -2)));
    assertFalse(ring.contains(new BlockPos(3, 0, 0)));
    assertFalse(ring.contains(new BlockPos(0, 4, 0)));
    assertFalse(ring.contains(new BlockPos(0, -1, 2)));
  }

  @Test
  void ringNeverVisitsTheCentreOrTheBlocksBesideIt() {
    List<BlockPos> ring = BookshelfChecker.ringAround(BlockPos.ORIGIN, 2, 3, 2);

    assertFalse(ring.contains(BlockPos.ORIGIN));
    assertFalse(ring.contains(new BlockPos(1, 0, 0)));
    assertFalse(ring.contains(new BlockPos(1, 0, 1)));
  }

  @Test
  void largerXRadiusWidensTheRingOnlyInX() {
    List<BlockPos> ring = BookshelfChecker.ringAround(BlockPos.ORIGIN, 3, 3, 2);

    assertEquals(104, ring.size());
    assertTrue(ring.contains(new BlockPos(3, 0, 0)));
    assertFalse(ring.contains(new BlockPos(4, 0, 0)));
  }

  @Test
  void ringIsCentredOnTheTablePosition() {
    BlockPos table = new BlockPos(100, 4, -7);
    List<BlockPos> ring = BookshelfChecker.ringAround(table, 2, 0, 2);

    assertTrue(ring.contains(new BlockPos(102, 4, -7)));
    assertEquals(16, ring.size());
  }

  @Test
  void creativeRingLeavesOutTheTopLayer() {
    List<BlockPos> ring = BookshelfChecker.creativeRingAround(BlockPos.ORIGIN, 2, 3, 2);

    assertEquals(48, ring.size());
    assertTrue(ring.contains(new BlockPos(2, 2, 0)));
    assertFalse(ring.contains(new BlockPos(2, 3, 0)));
  }

  @Test
  void creativeRingWithTheSmallestHeightIsTheTableLayerOnly() {
    List<BlockPos> ring = BookshelfChecker.creativeRingAround(BlockPos.ORIGIN, 2, 1, 2);

    assertEquals(16, ring.size());
    assertFalse(ring.contains(new BlockPos(2, 1, 0)));
  }
}
