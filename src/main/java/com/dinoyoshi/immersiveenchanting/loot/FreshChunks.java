package com.dinoyoshi.immersiveenchanting.loot;

import java.lang.ref.Reference;
import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * Tells the chunks that were generated apart from those read from disk, and keeps the tile entities
 * that the conversion has handled. Only the server thread may claim a tile, and off that thread no
 * chunk is fresh and no tile is claimed.
 *
 * <p>A chunk read from disk is noted before its load event, from any thread, since a missed note
 * would take a disk chunk for a fresh one. A load with no note is a fresh chunk, and a note is
 * forgotten once a load uses it, so a chunk loaded again needs a new note. A fresh chunk stays
 * recent for a number of ticks, because a structure built while it generates can add containers to
 * it after its load event. Generation next to it makes it recent again until it unloads. A claimed
 * tile entity is held weakly by identity, so the scope closer and the load step never both handle
 * one container.
 *
 * @param <W> the world type
 * @param <T> the tile entity type
 */
public final class FreshChunks<W, T> {

  /**
   * The ticks a fresh chunk stays recent: long enough for the generation that built it, too short
   * for a player.
   */
  public static final int RECENT_TICKS = 5;

  private final Set<ChunkKey<W>> fromDisk = new HashSet<>();
  private final Set<ChunkKey<W>> fresh = new HashSet<>();
  private final Map<ChunkKey<W>, Integer> recent = new HashMap<>();
  private final Set<ClaimedTile<T>> claimed = new HashSet<>();
  private final Set<ClaimedTile<T>> shielded = new HashSet<>();
  private final ReferenceQueue<T> collected = new ReferenceQueue<>();

  /** Notes that a chunk of the world was read from disk, on whichever thread reads it. */
  public synchronized void noteDiskRead(W world, int chunkX, int chunkZ) {
    fromDisk.add(new ChunkKey<>(world, chunkX, chunkZ));
  }

  /**
   * Tells whether a chunk that has just loaded was generated, and forgets its disk note. Off the
   * server thread the answer is false and the note is kept for the server thread's load.
   */
  public synchronized boolean takeFresh(boolean serverThread, W world, int chunkX, int chunkZ) {
    if (!serverThread) {
      return false;
    }
    ChunkKey<W> key = new ChunkKey<>(world, chunkX, chunkZ);
    if (fromDisk.remove(key)) {
      fresh.remove(key);
      recent.remove(key);
      return false;
    }
    fresh.add(key);
    recent.put(key, RECENT_TICKS);
    return true;
  }

  /** Tells whether a chunk was generated since it was last read from disk, and is still loaded. */
  public synchronized boolean isFresh(boolean serverThread, W world, int chunkX, int chunkZ) {
    return serverThread && fresh.contains(new ChunkKey<>(world, chunkX, chunkZ));
  }

  /**
   * Makes a fresh chunk recent again, because generation next to it can still add containers to it.
   * A chunk that is not fresh stays as it is.
   */
  public synchronized void refresh(boolean serverThread, W world, int chunkX, int chunkZ) {
    ChunkKey<W> key = new ChunkKey<>(world, chunkX, chunkZ);
    if (serverThread && fresh.contains(key)) {
      recent.put(key, RECENT_TICKS);
    }
  }

  /** Forgets a chunk that has unloaded. */
  public synchronized void forget(boolean serverThread, W world, int chunkX, int chunkZ) {
    if (serverThread) {
      ChunkKey<W> key = new ChunkKey<>(world, chunkX, chunkZ);
      fresh.remove(key);
      recent.remove(key);
    }
  }

  /** Tells whether a chunk was fresh within the last {@link #RECENT_TICKS} ticks. */
  public synchronized boolean isRecent(boolean serverThread, W world, int chunkX, int chunkZ) {
    return serverThread && recent.containsKey(new ChunkKey<>(world, chunkX, chunkZ));
  }

  /** Tells whether any chunk is still recent. */
  public synchronized boolean hasRecent() {
    return !recent.isEmpty();
  }

  /** Ages the recent chunks by one tick, and forgets those that are out of ticks. */
  public synchronized void advance(boolean serverThread) {
    if (!serverThread) {
      return;
    }
    Iterator<Map.Entry<ChunkKey<W>, Integer>> entries = recent.entrySet().iterator();
    while (entries.hasNext()) {
      Map.Entry<ChunkKey<W>, Integer> entry = entries.next();
      if (entry.getValue() <= 1) {
        entries.remove();
      } else {
        entry.setValue(entry.getValue() - 1);
      }
    }
  }

  /**
   * Claims a tile entity for the caller. Only the first claim on the server thread returns true,
   * whichever path makes it. Off the server thread the answer is always false.
   */
  public boolean claim(boolean serverThread, T tile) {
    if (!serverThread) {
      return false;
    }
    forgetCollected();
    if (claimed.contains(new ClaimedTile<>(tile))) {
      return false;
    }
    claimed.add(new ClaimedTile<>(tile, collected));
    return true;
  }

  /**
   * Shields a tile entity from the sweep alone, since it is older than the generation next to it. A
   * scope that finds it later may still claim it.
   */
  public void shield(boolean serverThread, T tile) {
    if (serverThread) {
      forgetCollected();
      shielded.add(new ClaimedTile<>(tile, collected));
    }
  }

  /** Claims a tile entity for the sweep, unless it is shielded or another path has claimed it. */
  public boolean claimForSweep(boolean serverThread, T tile) {
    return serverThread && !shielded.contains(new ClaimedTile<>(tile)) && claim(serverThread, tile);
  }

  private void forgetCollected() {
    Reference<? extends T> stale;
    while ((stale = collected.poll()) != null) {
      claimed.remove(stale);
      shielded.remove(stale);
    }
  }

  /** A chunk of one world. Worlds match by identity. */
  private static final class ChunkKey<W> {
    private final W world;
    private final long chunk;

    ChunkKey(W world, int chunkX, int chunkZ) {
      this.world = world;
      this.chunk = GenerationScopes.chunkKey(chunkX, chunkZ);
    }

    @Override
    public int hashCode() {
      return 31 * System.identityHashCode(world) + Long.hashCode(chunk);
    }

    @Override
    public boolean equals(Object other) {
      if (!(other instanceof ChunkKey)) {
        return false;
      }
      ChunkKey<?> key = (ChunkKey<?>) other;
      return world == key.world && chunk == key.chunk;
    }
  }

  /** A tile entity held weakly, compared by identity. */
  private static final class ClaimedTile<T> extends WeakReference<T> {
    private final int hash;

    ClaimedTile(T tile) {
      super(tile);
      hash = System.identityHashCode(tile);
    }

    ClaimedTile(T tile, ReferenceQueue<T> queue) {
      super(tile, queue);
      hash = System.identityHashCode(tile);
    }

    @Override
    public int hashCode() {
      return hash;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof ClaimedTile)) {
        return false;
      }
      T tile = get();
      return tile != null && tile == ((ClaimedTile<?>) other).get();
    }
  }
}
