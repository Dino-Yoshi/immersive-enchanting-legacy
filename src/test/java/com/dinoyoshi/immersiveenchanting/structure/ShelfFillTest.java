package com.dinoyoshi.immersiveenchanting.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dinoyoshi.immersiveenchanting.structure.ShelfFill.Entry;
import com.dinoyoshi.immersiveenchanting.structure.ShelfFill.Yield;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

class ShelfFillTest {

  private static final int SLOT_SAMPLES = 600000;
  private static final long SAMPLE_SEED = 20261124L;

  @Test
  void entriesFollowUpstreamOrderAndChances() {
    List<Entry> entries = ShelfFill.entries();

    assertEquals(4, entries.size());
    assertEquals(Yield.ANCIENT_BOOK, entries.get(0).yield());
    assertEquals(0.04, entries.get(0).chance(), 0.0);
    assertEquals(Yield.BOOK, entries.get(1).yield());
    assertEquals(0.4, entries.get(1).chance(), 0.0);
    assertEquals(Yield.ARCANE_MEMORIES, entries.get(2).yield());
    assertEquals(0.001, entries.get(2).chance(), 0.0);
    assertEquals(Yield.BIBLIOCLASM, entries.get(3).yield());
    assertEquals(0.001, entries.get(3).chance(), 0.0);
  }

  @Test
  void discEntriesYieldTheirDisc() {
    assertEquals(Yield.ARCANE_MEMORIES, ShelfFill.roll(ShelfFill.entries(), landingOn(2)));
    assertEquals(Yield.BIBLIOCLASM, ShelfFill.roll(ShelfFill.entries(), landingOn(3)));
  }

  @Test
  void ancientBookRateIsOnePercentOfSlots() {
    int ancient = countSlots(Yield.ANCIENT_BOOK);

    double rate = (double) ancient / SLOT_SAMPLES;
    double tolerance = 0.0005;
    assertTrue(Math.abs(rate - 0.01) <= tolerance, "Ancient Book rate " + rate);
  }

  @Test
  void bookRateIsTenPercentOfSlots() {
    int books = countSlots(Yield.BOOK);

    double rate = (double) books / SLOT_SAMPLES;
    double tolerance = 0.0016;
    assertTrue(Math.abs(rate - 0.10) <= tolerance, "book rate " + rate);
  }

  @Test
  void sameWorldSeedAndPositionGiveSameRolls() {
    BlockPos pos = new BlockPos(40012, 66, -40007);

    assertEquals(rolls(ShelfFill.random(777L, pos)), rolls(ShelfFill.random(777L, pos)));
  }

  @Test
  void differentWorldSeedOrPositionGivesDifferentRolls() {
    BlockPos pos = new BlockPos(40012, 66, -40007);
    List<Yield> here = rolls(ShelfFill.random(777L, pos));

    assertNotEquals(here, rolls(ShelfFill.random(778L, pos)));
    assertNotEquals(here, rolls(ShelfFill.random(777L, pos.east())));
  }

  private static int countSlots(Yield wanted) {
    Random random = new Random(SAMPLE_SEED);
    int count = 0;
    for (int i = 0; i < SLOT_SAMPLES; i++) {
      if (ShelfFill.rollSlot(random) == wanted) {
        count++;
      }
    }
    return count;
  }

  /** A random source whose entry pick is the given index and whose chance roll always fires. */
  private static Random landingOn(int index) {
    return new Random() {
      @Override
      public int nextInt(int bound) {
        return index;
      }

      @Override
      public double nextDouble() {
        return 0.0;
      }
    };
  }

  private static List<Yield> rolls(Random random) {
    List<Yield> rolls = new ArrayList<>();
    for (int slot = 0; slot < 6 * 20; slot++) {
      rolls.add(ShelfFill.rollSlot(random));
    }
    return rolls;
  }
}
