package com.dinoyoshi.immersiveenchanting.structure;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.function.Function;

/** Seeded candidate spots for each grid cell, in a fixed order. */
public final class LibraryGrid {

  static final int CANDIDATES_PER_CELL = 8;

  private LibraryGrid() {}

  /**
   * The eight candidate sites of one cell, in order. Candidate 0 is the vanilla random_spread pick:
   * the cell's stream is seeded the way vanilla seeds its scattered features, and each candidate
   * takes an x offset then a z offset in [0, spacing - separation).
   */
  public static List<LibrarySite> candidates(long seed, LibraryType type, int cellX, int cellZ) {
    Random random = new Random(seedFor(seed, cellX, cellZ, type.salt()));
    int window = type.spacing() - type.separation();
    List<LibrarySite> sites = new ArrayList<>(CANDIDATES_PER_CELL);
    for (int i = 0; i < CANDIDATES_PER_CELL; i++) {
      int chunkX = cellX * type.spacing() + random.nextInt(window);
      int chunkZ = cellZ * type.spacing() + random.nextInt(window);
      sites.add(
          new LibrarySite(chunkX, chunkZ, LibrarySite.rotationFor(seed, type, chunkX, chunkZ)));
    }
    return sites;
  }

  /** The grid cell that holds a chunk coordinate, rounding towards negative infinity. */
  public static int cellOf(int chunk, int spacing) {
    return Math.floorDiv(chunk, spacing);
  }

  /**
   * The first candidate of the cell whose facts pass the site rules, or empty when none does. The
   * facts function is only called until a candidate passes.
   */
  public static Optional<LibrarySite> resolve(
      long seed,
      LibraryType type,
      int cellX,
      int cellZ,
      Function<LibrarySite, SiteFacts> factsFor) {
    for (LibrarySite site : candidates(seed, type, cellX, cellZ)) {
      if (SiteRules.allows(type, factsFor.apply(site))) {
        return Optional.of(site);
      }
    }
    return Optional.empty();
  }

  /** Vanilla's setRandomSeed(x, z, salt) mixing, so the streams match 1.12.2 features. */
  static long seedFor(long seed, int x, int z, int salt) {
    return x * 341873128712L + z * 132897987541L + seed + salt;
  }
}
