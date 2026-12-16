package com.dinoyoshi.immersiveenchanting.loot;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FreshChunksTest {

  private static final String OVERWORLD = "overworld";
  private static final String NETHER = "nether";

  @Test
  void freshChunkIsRecent() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    chunks.takeFresh(true, OVERWORLD, 1, 1);

    assertTrue(chunks.isRecent(true, OVERWORLD, 1, 1));
    assertTrue(chunks.hasRecent());
  }

  @Test
  void chunkReadFromDiskIsNotRecent() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    chunks.noteDiskRead(OVERWORLD, 1, 1);
    chunks.takeFresh(true, OVERWORLD, 1, 1);

    assertFalse(chunks.isRecent(true, OVERWORLD, 1, 1));
    assertFalse(chunks.hasRecent());
  }

  @Test
  void freshChunkStaysRecentForTheWindowThenExpires() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    chunks.takeFresh(true, OVERWORLD, 1, 1);

    for (int tick = 1; tick < FreshChunks.RECENT_TICKS; tick++) {
      chunks.advance(true);
    }
    assertTrue(chunks.isRecent(true, OVERWORLD, 1, 1));

    chunks.advance(true);

    assertFalse(chunks.isRecent(true, OVERWORLD, 1, 1));
    assertFalse(chunks.hasRecent());
  }

  @Test
  void chunkReadFromDiskAfterBeingFreshIsNoLongerRecent() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    chunks.takeFresh(true, OVERWORLD, 1, 1);
    chunks.noteDiskRead(OVERWORLD, 1, 1);
    chunks.takeFresh(true, OVERWORLD, 1, 1);

    assertFalse(chunks.isRecent(true, OVERWORLD, 1, 1));
  }

  @Test
  void recentChunksOfAnotherWorldAreSeparate() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    chunks.takeFresh(true, OVERWORLD, 1, 1);

    assertFalse(chunks.isRecent(true, NETHER, 1, 1));
  }

  @Test
  void offTheServerThreadNothingIsRecentAndTimeDoesNotPass() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    chunks.takeFresh(true, OVERWORLD, 1, 1);

    assertFalse(chunks.isRecent(false, OVERWORLD, 1, 1));
    for (int tick = 0; tick < FreshChunks.RECENT_TICKS; tick++) {
      chunks.advance(false);
    }
    assertTrue(chunks.isRecent(true, OVERWORLD, 1, 1));
  }

  @Test
  void freshChunkStaysFreshAfterItIsNoLongerRecent() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    chunks.takeFresh(true, OVERWORLD, 1, 1);
    for (int tick = 0; tick < FreshChunks.RECENT_TICKS; tick++) {
      chunks.advance(true);
    }

    assertTrue(chunks.isFresh(true, OVERWORLD, 1, 1));
    assertFalse(chunks.isRecent(true, OVERWORLD, 1, 1));
  }

  @Test
  void refreshMakesAFreshChunkRecentAgain() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    chunks.takeFresh(true, OVERWORLD, 1, 1);
    for (int tick = 0; tick < FreshChunks.RECENT_TICKS; tick++) {
      chunks.advance(true);
    }

    chunks.refresh(true, OVERWORLD, 1, 1);

    assertTrue(chunks.isRecent(true, OVERWORLD, 1, 1));
  }

  @Test
  void refreshLeavesAChunkThatWasNeverFreshAlone() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    chunks.noteDiskRead(OVERWORLD, 1, 1);
    chunks.takeFresh(true, OVERWORLD, 1, 1);

    chunks.refresh(true, OVERWORLD, 1, 1);
    chunks.refresh(true, OVERWORLD, 5, 5);

    assertFalse(chunks.isRecent(true, OVERWORLD, 1, 1));
    assertFalse(chunks.isRecent(true, OVERWORLD, 5, 5));
  }

  @Test
  void unloadedChunkIsNoLongerFreshOrRecent() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    chunks.takeFresh(true, OVERWORLD, 1, 1);

    chunks.forget(true, OVERWORLD, 1, 1);
    chunks.refresh(true, OVERWORLD, 1, 1);

    assertFalse(chunks.isFresh(true, OVERWORLD, 1, 1));
    assertFalse(chunks.isRecent(true, OVERWORLD, 1, 1));
  }

  @Test
  void chunkReadFromDiskAfterBeingFreshIsNoLongerFresh() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    chunks.takeFresh(true, OVERWORLD, 1, 1);
    chunks.noteDiskRead(OVERWORLD, 1, 1);
    chunks.takeFresh(true, OVERWORLD, 1, 1);

    assertFalse(chunks.isFresh(true, OVERWORLD, 1, 1));
  }

  @Test
  void offTheServerThreadRefreshAndForgetDoNothing() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    chunks.takeFresh(true, OVERWORLD, 1, 1);
    for (int tick = 0; tick < FreshChunks.RECENT_TICKS; tick++) {
      chunks.advance(true);
    }

    chunks.refresh(false, OVERWORLD, 1, 1);
    chunks.forget(false, OVERWORLD, 1, 1);

    assertFalse(chunks.isRecent(true, OVERWORLD, 1, 1));
    assertTrue(chunks.isFresh(true, OVERWORLD, 1, 1));
  }

  @Test
  void shieldedTileIsNotClaimedForTheSweep() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    Tile tile = new Tile(1);
    chunks.shield(true, tile);

    assertFalse(chunks.claimForSweep(true, tile));
  }

  @Test
  void shieldedTileCanStillBeClaimedByAScope() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    Tile tile = new Tile(1);
    chunks.shield(true, tile);

    assertTrue(chunks.claim(true, tile));
    assertFalse(chunks.claim(true, tile));
  }

  @Test
  void sweepClaimStopsALaterClaim() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    Tile tile = new Tile(1);

    assertTrue(chunks.claimForSweep(true, tile));

    assertFalse(chunks.claim(true, tile));
  }

  @Test
  void offTheServerThreadNothingIsClaimedForTheSweep() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();

    assertFalse(chunks.claimForSweep(false, new Tile(1)));
  }

  @Test
  void chunkWithoutADiskReadIsFresh() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();

    assertTrue(chunks.takeFresh(true, OVERWORLD, 1, 1));
  }

  @Test
  void chunkReadFromDiskIsNotFresh() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    chunks.noteDiskRead(OVERWORLD, 1, 1);

    assertFalse(chunks.takeFresh(true, OVERWORLD, 1, 1));
  }

  @Test
  void diskReadNoteIsForgottenOnceUsed() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    chunks.noteDiskRead(OVERWORLD, 1, 1);
    chunks.takeFresh(true, OVERWORLD, 1, 1);

    assertTrue(chunks.takeFresh(true, OVERWORLD, 1, 1));
  }

  @Test
  void reloadFromDiskAfterAFreshLoadIsNotFresh() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    assertTrue(chunks.takeFresh(true, OVERWORLD, 1, 1));

    chunks.noteDiskRead(OVERWORLD, 1, 1);

    assertFalse(chunks.takeFresh(true, OVERWORLD, 1, 1));
  }

  @Test
  void diskReadOfAnotherChunkLeavesThisChunkFresh() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    chunks.noteDiskRead(OVERWORLD, 2, 2);

    assertTrue(chunks.takeFresh(true, OVERWORLD, 1, 1));
  }

  @Test
  void diskReadInAnotherWorldLeavesTheSameChunkFresh() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    chunks.noteDiskRead(NETHER, 1, 1);

    assertTrue(chunks.takeFresh(true, OVERWORLD, 1, 1));
    assertFalse(chunks.takeFresh(true, NETHER, 1, 1));
  }

  @Test
  void chunkIsNeverFreshOffTheServerThread() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();

    assertFalse(chunks.takeFresh(false, OVERWORLD, 1, 1));
  }

  @Test
  void diskReadNoteSurvivesAnOffThreadLoadForTheServerThreadLoad() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    chunks.noteDiskRead(OVERWORLD, 1, 1);

    assertFalse(chunks.takeFresh(false, OVERWORLD, 1, 1));
    assertFalse(chunks.takeFresh(true, OVERWORLD, 1, 1));
  }

  @Test
  void diskReadNoteFromAnotherThreadStillMarksTheChunk() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    Thread loader = new Thread(() -> chunks.noteDiskRead(OVERWORLD, 1, 1));
    loader.start();
    join(loader);

    assertFalse(chunks.takeFresh(true, OVERWORLD, 1, 1));
  }

  @Test
  void tileIsClaimedOnlyOnce() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    Tile chest = new Tile(1);

    assertTrue(chunks.claim(true, chest));
    assertFalse(chunks.claim(true, chest));
  }

  @Test
  void differentTilesAreClaimedSeparately() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();

    assertTrue(chunks.claim(true, new Tile(1)));
    assertTrue(chunks.claim(true, new Tile(2)));
  }

  @Test
  void tilesAreClaimedByIdentityNotByEquality() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();

    assertTrue(chunks.claim(true, new Tile(1)));
    assertTrue(chunks.claim(true, new Tile(1)));
  }

  @Test
  void claimOffTheServerThreadIsRefusedAndLeavesTheTileClaimable() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    Tile chest = new Tile(1);

    assertFalse(chunks.claim(false, chest));
    assertTrue(chunks.claim(true, chest));
  }

  private static void join(Thread thread) {
    try {
      thread.join();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException(e);
    }
  }

  /** A stand-in for a tile entity. Equal ids are equal tiles, so identity is what matters. */
  private static final class Tile {
    private final int id;

    Tile(int id) {
      this.id = id;
    }

    @Override
    public boolean equals(Object other) {
      return other instanceof Tile && ((Tile) other).id == id;
    }

    @Override
    public int hashCode() {
      return id;
    }
  }
}
