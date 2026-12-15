package com.dinoyoshi.immersiveenchanting.loot;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FreshChunksTest {

  private static final String OVERWORLD = "overworld";
  private static final String NETHER = "nether";

  @Test
  void chunkWithoutADiskReadIsFresh() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();

    assertTrue(chunks.takeFresh(true, OVERWORLD, 1, 1));
  }

  @Test
  void chunkReadFromDiskIsNotFresh() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    chunks.noteDiskRead(true, OVERWORLD, 1, 1);

    assertFalse(chunks.takeFresh(true, OVERWORLD, 1, 1));
  }

  @Test
  void diskReadNoteIsForgottenOnceUsed() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    chunks.noteDiskRead(true, OVERWORLD, 1, 1);
    chunks.takeFresh(true, OVERWORLD, 1, 1);

    assertTrue(chunks.takeFresh(true, OVERWORLD, 1, 1));
  }

  @Test
  void reloadFromDiskAfterAFreshLoadIsNotFresh() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    assertTrue(chunks.takeFresh(true, OVERWORLD, 1, 1));

    chunks.noteDiskRead(true, OVERWORLD, 1, 1);

    assertFalse(chunks.takeFresh(true, OVERWORLD, 1, 1));
  }

  @Test
  void diskReadOfAnotherChunkLeavesThisChunkFresh() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    chunks.noteDiskRead(true, OVERWORLD, 2, 2);

    assertTrue(chunks.takeFresh(true, OVERWORLD, 1, 1));
  }

  @Test
  void diskReadInAnotherWorldLeavesTheSameChunkFresh() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    chunks.noteDiskRead(true, NETHER, 1, 1);

    assertTrue(chunks.takeFresh(true, OVERWORLD, 1, 1));
    assertFalse(chunks.takeFresh(true, NETHER, 1, 1));
  }

  @Test
  void chunkIsNeverFreshOffTheServerThread() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();

    assertFalse(chunks.takeFresh(false, OVERWORLD, 1, 1));
  }

  @Test
  void diskReadOffTheServerThreadIsNotNoted() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    chunks.noteDiskRead(false, OVERWORLD, 1, 1);

    assertTrue(chunks.takeFresh(true, OVERWORLD, 1, 1));
  }

  @Test
  void loadOffTheServerThreadKeepsTheDiskNoteForTheServerThread() {
    FreshChunks<String, Tile> chunks = new FreshChunks<>();
    chunks.noteDiskRead(true, OVERWORLD, 1, 1);

    assertFalse(chunks.takeFresh(false, OVERWORLD, 1, 1));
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
