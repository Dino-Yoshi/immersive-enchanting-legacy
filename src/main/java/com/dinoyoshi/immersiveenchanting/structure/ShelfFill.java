package com.dinoyoshi.immersiveenchanting.structure;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.util.math.BlockPos;

/**
 * The roll for one slot of a library's chiseled bookshelves, as upstream's fill processor makes it:
 * one entry is picked uniformly from the table, then the entry's chance is rolled. Each music disc
 * entry is 1 in 4,000 slots, which leaves an Ancient Book at 1% of slots and a book at 10%.
 */
final class ShelfFill {

  /** What a slot holds after its roll. */
  enum Yield {
    ANCIENT_BOOK,
    BOOK,
    ARCANE_MEMORIES,
    BIBLIOCLASM,
    NOTHING
  }

  /** One table entry: what it yields and the chance per slot that it fires. */
  static final class Entry {

    private final Yield yield;
    private final double chance;

    Entry(Yield yield, double chance) {
      this.yield = yield;
      this.chance = chance;
    }

    Yield yield() {
      return yield;
    }

    double chance() {
      return chance;
    }
  }

  /**
   * Mixed into a shelf's position before it meets the world seed. Odd, so the mix is one-to-one.
   */
  private static final long POSITION_MIX = 0x9E3779B97F4A7C15L;

  /** Upstream's entries, in upstream's order. */
  private static final List<Entry> ENTRIES =
      Collections.unmodifiableList(
          Arrays.asList(
              new Entry(Yield.ANCIENT_BOOK, 0.04),
              new Entry(Yield.BOOK, 0.4),
              new Entry(Yield.ARCANE_MEMORIES, 0.001),
              new Entry(Yield.BIBLIOCLASM, 0.001)));

  private ShelfFill() {}

  /** The table's entries, in upstream's order. */
  static List<Entry> entries() {
    return ENTRIES;
  }

  /** Rolls one slot of the table with the given random source. */
  static Yield rollSlot(Random random) {
    return roll(ENTRIES, random);
  }

  /**
   * A random source for one shelf. It is seeded from the world seed and the shelf's position, so
   * the same world and position give the same six rolls on every build.
   */
  static Random random(long worldSeed, BlockPos pos) {
    return new Random(worldSeed ^ (pos.toLong() * POSITION_MIX));
  }

  /** Picks one entry uniformly, then fires it with its chance. */
  static Yield roll(List<Entry> entries, Random random) {
    Entry entry = entries.get(random.nextInt(entries.size()));
    return random.nextDouble() < entry.chance ? entry.yield : Yield.NOTHING;
  }
}
