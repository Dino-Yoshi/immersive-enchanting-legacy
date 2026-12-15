package com.dinoyoshi.immersiveenchanting.loot;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.ToLongFunction;

/**
 * The generation scopes open on the server thread. A scope opens when a chunk starts populating and
 * closes after its last world generator, and reports the elements added to the world's list in
 * between.
 *
 * <p>Additions outside tile ticking are appended to the list and removals only shift later elements
 * left. An element that was in the last {@link #TAIL} entries at open is therefore never reported,
 * and every new element sits at or after the window start. Removals beyond the window can hide new
 * elements, and additions made while tiles tick go to another list. Both fail safe: the container
 * is not converted.
 *
 * <p>An element that one close returned is excluded from the scopes around it, so nothing is
 * handled twice: a player may have used the container in between.
 *
 * @param <W> the world type
 * @param <T> the element type
 */
public final class GenerationScopes<W, T> {

  static final int TAIL = 256;

  private final Deque<Scope<W, T>> open = new ArrayDeque<>();

  /** Opens a scope for the chunk, remembering the list's current end. */
  public void open(W world, int chunkX, int chunkZ, List<T> loaded) {
    open.push(new Scope<>(world, chunkKey(chunkX, chunkZ), loaded));
  }

  /** Notes that the chunk was read from disk, for each open scope of the world. */
  public void readFromDisk(W world, int chunkX, int chunkZ) {
    long key = chunkKey(chunkX, chunkZ);
    for (Scope<W, T> scope : open) {
      if (scope.world == world) {
        scope.fromDisk.add(key);
      }
    }
  }

  /**
   * Closes the topmost scope for the chunk and returns the elements it added, in list order, less
   * those an inner close already returned. Scopes above it are discarded unprocessed. With no
   * matching scope, nothing changes and nothing is returned.
   */
  public List<T> close(
      W world, int chunkX, int chunkZ, List<T> loaded, ToLongFunction<T> chunkKeyOf) {
    Scope<W, T> scope = takeTopmost(world, chunkKey(chunkX, chunkZ));
    if (scope == null) {
      return Collections.emptyList();
    }
    List<T> added = new ArrayList<>();
    for (int i = scope.windowStart(); i < loaded.size(); i++) {
      T element = loaded.get(i);
      if (!scope.remembered.contains(element)
          && !scope.excluded.contains(element)
          && !scope.fromDisk.contains(chunkKeyOf.applyAsLong(element))) {
        added.add(element);
      }
    }
    excludeFromOpen(scope.world, added);
    return added;
  }

  /** Discards every open scope. The server calls this at the end of each tick. */
  public void dropAll() {
    open.clear();
  }

  /** The key of a chunk, from its coordinates. */
  public static long chunkKey(int chunkX, int chunkZ) {
    return ((long) chunkX << 32) ^ (chunkZ & 0xffffffffL);
  }

  private Scope<W, T> takeTopmost(W world, long chunk) {
    int depth = 0;
    Scope<W, T> found = null;
    for (Scope<W, T> scope : open) {
      if (scope.world == world && scope.chunk == chunk) {
        found = scope;
        break;
      }
      depth++;
    }
    if (found != null) {
      for (int i = 0; i <= depth; i++) {
        Scope<W, T> discarded = open.pop();
        if (discarded != found) {
          // An unmatched inner scope failed: exclude its new elements from every ancestor in
          // the same world, including containers spilled into neighboring chunks.
          List<T> failed = new ArrayList<>(discarded.excluded);
          for (int j = discarded.windowStart(); j < discarded.loaded.size(); j++) {
            T element = discarded.loaded.get(j);
            if (!discarded.remembered.contains(element)) {
              failed.add(element);
            }
          }
          excludeFromOpen(discarded.world, failed);
        }
      }
    }
    return found;
  }

  private void excludeFromOpen(W world, List<T> elements) {
    for (Scope<W, T> scope : open) {
      if (scope.world == world) {
        scope.excluded.addAll(elements);
      }
    }
  }

  /** What one open scope remembers. */
  private static final class Scope<W, T> {
    final W world;
    final long chunk;
    final int openSize;
    final Set<T> remembered = Collections.newSetFromMap(new IdentityHashMap<>());
    final Set<T> excluded = Collections.newSetFromMap(new IdentityHashMap<>());
    final Set<Long> fromDisk = new HashSet<>();
    final List<T> loaded;

    Scope(W world, long chunk, List<T> loaded) {
      this.world = world;
      this.chunk = chunk;
      this.openSize = loaded.size();
      this.loaded = loaded;
      for (int i = Math.max(0, openSize - TAIL); i < openSize; i++) {
        remembered.add(loaded.get(i));
      }
    }

    int windowStart() {
      return Math.max(0, openSize - TAIL);
    }
  }
}
