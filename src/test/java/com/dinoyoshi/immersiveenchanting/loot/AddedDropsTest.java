package com.dinoyoshi.immersiveenchanting.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;

class AddedDropsTest {

  @Test
  void noDropsAtStartAndNoneLaterMeansNothingAdded() {
    assertEquals(Collections.emptyList(), addedAmong(noted(), Collections.<Drop>emptyList()));
  }

  @Test
  void oneNewDropIsAdded() {
    Drop book = new Drop("book");
    assertEquals(Arrays.asList(book), addedAmong(noted(), Arrays.asList(book)));
  }

  @Test
  void dropPresentAtStartIsNotAdded() {
    Drop carried = new Drop("book");
    assertEquals(Collections.emptyList(), addedAmong(noted(carried), Arrays.asList(carried)));
  }

  @Test
  void newDropWithStackEqualToOneNotedAtStartIsNotAdded() {
    AddedDrops<Drop, String> drops = noted(new Drop("book"));
    assertEquals(Collections.emptyList(), addedAmong(drops, Arrays.asList(new Drop("book"))));
  }

  @Test
  void dropRemovedSinceStartIsNotReported() {
    assertEquals(
        Collections.emptyList(),
        addedAmong(noted(new Drop("book")), Collections.<Drop>emptyList()));
  }

  @Test
  void severalAddedDropsComeOutInTheOrderTheyWereGiven() {
    Drop carried = new Drop("carried");
    Drop first = new Drop("first");
    Drop second = new Drop("second");
    assertEquals(
        Arrays.asList(first, second),
        addedAmong(noted(carried), Arrays.asList(carried, first, second)));
  }

  @Test
  void addedDropIsAddedAlongsideCarriedOnes() {
    Drop carried = new Drop("carried");
    Drop added = new Drop("added");
    AddedDrops<Drop, String> drops = noted(carried);
    assertTrue(drops.isAdded(added));
    assertFalse(drops.isAdded(carried));
  }

  private static AddedDrops<Drop, String> noted(Drop... drops) {
    UnaryOperator<String> copy = UnaryOperator.identity();
    return new AddedDrops<>(Arrays.asList(drops), drop -> drop.stack, copy, String::equals);
  }

  private static List<Drop> addedAmong(AddedDrops<Drop, String> drops, List<Drop> current) {
    List<Drop> added = new ArrayList<>();
    for (Drop drop : current) {
      if (drops.isAdded(drop)) {
        added.add(drop);
      }
    }
    return added;
  }

  /** A drop whose identity matters, carrying a stack described by its content. */
  private static final class Drop {
    final String stack;

    Drop(String stack) {
      this.stack = stack;
    }
  }
}
