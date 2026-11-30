package com.dinoyoshi.immersiveenchanting.loot;

import java.util.function.BooleanSupplier;

/**
 * Decides whether a vanilla enchanted book that a mod spawns into the world follows the loot mode.
 * Only a book that appears at the spot where a mob died, while that mob's drop event is being
 * posted and no other death has happened since, follows it. A book that already existed, was tossed
 * by a player or belongs to another world or thread never does.
 */
public final class SpawnedBookRule {

  private SpawnedBookRule() {}

  /**
   * Whether the book follows the mode. The posting check is asked last, because it is the costly
   * one, and only when every fact in the book's own state holds.
   */
  public static boolean followsMode(Facts facts, BooleanSupplier posting) {
    return facts.frameOpen
        && facts.sameWorld
        && facts.notInChunk
        && facts.atMobSpot
        && facts.addedDrop
        && !facts.tossed
        && !facts.anotherDeath
        && posting.getAsBoolean();
  }

  /** What is known about one spawned entity and the drop event open on its thread. */
  public static final class Facts {

    private final boolean frameOpen;
    private final boolean sameWorld;
    private final boolean notInChunk;
    private final boolean atMobSpot;
    private final boolean addedDrop;
    private final boolean tossed;
    private final boolean anotherDeath;

    public Facts(
        boolean frameOpen,
        boolean sameWorld,
        boolean notInChunk,
        boolean atMobSpot,
        boolean addedDrop,
        boolean tossed,
        boolean anotherDeath) {
      this.frameOpen = frameOpen;
      this.sameWorld = sameWorld;
      this.notInChunk = notInChunk;
      this.atMobSpot = atMobSpot;
      this.addedDrop = addedDrop;
      this.tossed = tossed;
      this.anotherDeath = anotherDeath;
    }

    /** The facts when no drop event is open on the thread. */
    public static Facts noFrame() {
      return new Facts(false, false, false, false, false, false, false);
    }
  }
}
