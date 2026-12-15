package com.dinoyoshi.immersiveenchanting.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
  void severalEnchantmentsTakeTheBookSlotAndEmptySlotsInOrder() {
    assertEquals(
        map(0, "ancient:sharpness", 1, "ancient:protection", 2, "ancient:unbreaking"),
        place(Arrays.asList("book:sharpness,protection,unbreaking", EMPTY, EMPTY), accepting()));
  }

  @Test
  void aBookWithTooFewEmptySlotsStaysWhileLaterBooksAreStillHandled() {
    assertEquals(
        Collections.singletonMap(3, "ancient:x"),
        place(
            Arrays.asList("book:sharpness,protection,unbreaking", "gem", EMPTY, "book:x"),
            accepting()));
  }

  @Test
  void removeModeEmptiesEveryBookEvenWithoutRoom() {
    assertEquals(
        map(0, EMPTY, 2, EMPTY),
        place(
            Arrays.asList("book:sharpness,protection", "gem", "book:mending"), accepting(), true));
  }

  @Test
  void placingTheBooksAgainChangesNothing() {
    List<String> once =
        apply(
            Arrays.asList("book:sharpness,protection", EMPTY, "book:mending", "gem"),
            place(
                Arrays.asList("book:sharpness,protection", EMPTY, "book:mending", "gem"),
                accepting()));

    assertEquals(Collections.emptyMap(), place(once, accepting()));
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

  @Test
  void onlySelectedOriginalBookSlotsAreConverted() {
    assertEquals(
        Collections.singletonMap(1, "ancient:protection"),
        BookSlots.place(
            Arrays.asList("book:sharpness", "book:protection", EMPTY),
            rules(accepting()),
            Collections.singleton(1)));
  }

  @Test
  void selectedBookStaysWhenNormalLootTookItsEmptyDestination() {
    assertEquals(
        Collections.emptyMap(),
        BookSlots.place(
            Arrays.asList("book:sharpness,protection", "normal-loot", "book:efficiency"),
            rules(accepting()),
            Collections.singleton(0)));
  }

  @Test
  void aPlanningErrorOnTheSecondBookProducesNoChanges() {
    List<String> contents = Arrays.asList("book:sharpness", "book:protection");
    Rules rules =
        new Rules(accepting()) {
          private int conversions;

          @Override
          public List<String> becomes(String book) {
            if (++conversions == 2) {
              throw new IllegalStateException("conversion failed");
            }
            return super.becomes(book);
          }
        };

    assertThrows(IllegalStateException.class, () -> BookSlots.place(contents, rules));
    assertEquals(Arrays.asList("book:sharpness", "book:protection"), contents);
  }

  private static BiPredicate<Integer, String> accepting() {
    return (slot, stack) -> true;
  }

  private static class Rules implements BookSlots.Rules<String> {
    private final BiPredicate<Integer, String> accepts;

    Rules(BiPredicate<Integer, String> accepts) {
      this.accepts = accepts;
    }

    @Override
    public boolean isVanillaBook(String stack) {
      return stack.startsWith("book:");
    }

    @Override
    public List<String> becomes(String book) {
      return Collections.singletonList("ancient:" + book.substring("book:".length()));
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
  }

  private static Map<Integer, String> place(
      List<String> contents, BiPredicate<Integer, String> accepts) {
    return place(contents, accepts, false);
  }

  private static Map<Integer, String> place(
      List<String> contents, BiPredicate<Integer, String> accepts, boolean removes) {
    return BookSlots.place(contents, rules(accepts, removes));
  }

  private static BookSlots.Rules<String> rules(BiPredicate<Integer, String> accepts) {
    return rules(accepts, false);
  }

  private static BookSlots.Rules<String> rules(
      BiPredicate<Integer, String> accepts, boolean removes) {
    return new BookSlots.Rules<String>() {
      @Override
      public boolean isVanillaBook(String stack) {
        return stack.startsWith("book:");
      }

      @Override
      public List<String> becomes(String book) {
        String enchantments = book.substring("book:".length());
        if (removes || enchantments.isEmpty()) {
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
    };
  }

  private static List<String> apply(List<String> contents, Map<Integer, String> changes) {
    List<String> result = new java.util.ArrayList<>(contents);
    changes.forEach(result::set);
    return result;
  }

  private static Map<Integer, String> map(Object... keysAndValues) {
    java.util.Map<Integer, String> map = new java.util.LinkedHashMap<>();
    for (int i = 0; i < keysAndValues.length; i += 2) {
      map.put((Integer) keysAndValues[i], (String) keysAndValues[i + 1]);
    }
    return map;
  }
}
