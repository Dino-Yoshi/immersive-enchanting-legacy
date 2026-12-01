package com.dinoyoshi.immersiveenchanting.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import org.junit.jupiter.api.Test;

class BookSlotsTest {

  private static final String EMPTY = "";

  @Test
  void aSingleEnchantmentBookTakesItsOwnSlot() {
    assertEquals(
        Collections.singletonMap(0, "ancient:sharpness"),
        place(Arrays.asList("book:sharpness"), accepting()));
  }

  @Test
  void theFirstEnchantmentTakesTheBookSlotAndTheRestTakeEmptySlots() {
    assertEquals(
        map(0, "ancient:sharpness", 1, "ancient:protection"),
        place(Arrays.asList("book:sharpness,protection", EMPTY, EMPTY), accepting()));
  }

  @Test
  void extraBooksTakeEmptySlotsInSlotOrder() {
    assertEquals(
        map(0, "ancient:sharpness", 2, "ancient:protection"),
        place(Arrays.asList("book:sharpness,protection", "sword", EMPTY, EMPTY), accepting()));
  }

  @Test
  void aBookThatDoesNotFitStaysAndLaterBooksAreStillHandled() {
    assertEquals(
        Collections.singletonMap(2, "ancient:mending"),
        place(Arrays.asList("book:sharpness,protection", "gem", "book:mending"), accepting()));
  }

  @Test
  void aFullContainerLeavesEveryBookAsItIs() {
    assertEquals(
        Collections.emptyMap(),
        place(Arrays.asList("book:sharpness,protection", "gem", "gem"), accepting()));
  }

  @Test
  void aSlotThatRejectsTheBookIsSkipped() {
    BiPredicate<Integer, String> rejectsSlotOne = (slot, stack) -> slot != 1;

    assertEquals(
        map(0, "ancient:sharpness", 2, "ancient:protection"),
        place(Arrays.asList("book:sharpness,protection", EMPTY, EMPTY), rejectsSlotOne));
  }

  @Test
  void aBookWithNothingStoredIsEmptied() {
    assertEquals(Collections.singletonMap(0, EMPTY), place(Arrays.asList("book:"), accepting()));
  }

  @Test
  void slotsTakenByEarlierBooksAreNotUsedAgain() {
    assertEquals(
        map(0, "ancient:x", 1, "ancient:y", 2, "ancient:w", 3, "ancient:z"),
        place(Arrays.asList("book:x,y", EMPTY, EMPTY, "book:z,w"), accepting()));
  }

  @Test
  void ancientBooksAndOtherItemsAreNotChanged() {
    assertEquals(
        Collections.singletonMap(1, "ancient:protection"),
        place(Arrays.asList("ancient:sharpness", "book:protection"), accepting()));
  }

  private static BiPredicate<Integer, String> accepting() {
    return (slot, stack) -> true;
  }

  private static Map<Integer, String> place(
      List<String> contents, BiPredicate<Integer, String> accepts) {
    return BookSlots.place(
        contents,
        new BookSlots.Rules<String>() {
          @Override
          public boolean isVanillaBook(String stack) {
            return stack.startsWith("book:");
          }

          @Override
          public List<String> becomes(String book) {
            String enchantments = book.substring("book:".length());
            if (enchantments.isEmpty()) {
              return Collections.emptyList();
            }
            List<String> books = new java.util.ArrayList<>();
            for (String enchantment : enchantments.split(",")) {
              books.add("ancient:" + enchantment);
            }
            return books;
          }

          @Override
          public boolean isEmpty(String stack) {
            return EMPTY.equals(stack);
          }

          @Override
          public String empty() {
            return EMPTY;
          }

          @Override
          public boolean accepts(int slot, String stack) {
            return accepts.test(slot, stack);
          }
        });
  }

  private static Map<Integer, String> map(Object... keysAndValues) {
    java.util.Map<Integer, String> map = new java.util.LinkedHashMap<>();
    for (int i = 0; i < keysAndValues.length; i += 2) {
      map.put((Integer) keysAndValues[i], (String) keysAndValues[i + 1]);
    }
    return map;
  }
}
