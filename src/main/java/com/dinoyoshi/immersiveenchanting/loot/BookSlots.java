package com.dinoyoshi.immersiveenchanting.loot;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Decides where the Ancient Books of each vanilla book in one container go. */
public final class BookSlots {

  private BookSlots() {}

  /** What the placement needs to know about the stacks of one container. */
  public interface Rules<S> {
    boolean isVanillaBook(S stack);

    /** The Ancient Books a vanilla book becomes, none when it is removed. */
    List<S> becomes(S book);

    boolean isEmpty(S stack);

    S empty();

    /** Whether the slot takes the stack, as the container's own rules say. */
    boolean accepts(int slot, S stack);
  }

  /**
   * The new contents of each slot that changes. The first Ancient Book of a book takes the book's
   * slot, and the rest take empty slots that accept them, in slot order. A book whose books do not
   * all fit is left out, and so are its slots. Slots are judged by their contents before the call.
   */
  public static <S> Map<Integer, S> place(List<S> contents, Rules<S> rules) {
    return place(contents, rules, null);
  }

  /** Places only the books at the selected original slots; null selects every vanilla book. */
  public static <S> Map<Integer, S> place(
      List<S> contents, Rules<S> rules, Set<Integer> selectedSlots) {
    Map<Integer, S> changes = new LinkedHashMap<>();
    Set<Integer> taken = new HashSet<>();
    for (int slot = 0; slot < contents.size(); slot++) {
      S stack = contents.get(slot);
      if (taken.contains(slot)
          || (selectedSlots != null && !selectedSlots.contains(slot))
          || !rules.isVanillaBook(stack)) {
        continue;
      }
      List<S> books = rules.becomes(stack);
      if (books.isEmpty()) {
        changes.put(slot, rules.empty());
        continue;
      }
      Set<Integer> claimed = new HashSet<>(taken);
      claimed.add(slot);
      int[] targets = new int[books.size()];
      targets[0] = slot;
      boolean fits = true;
      for (int k = 1; k < books.size() && fits; k++) {
        targets[k] = emptySlotFor(contents, claimed, books.get(k), rules);
        fits = targets[k] >= 0;
        claimed.add(targets[k]);
      }
      if (!fits) {
        continue;
      }
      taken = claimed;
      for (int k = 0; k < books.size(); k++) {
        changes.put(targets[k], books.get(k));
      }
    }
    return changes;
  }

  private static <S> int emptySlotFor(
      List<S> contents, Set<Integer> claimed, S book, Rules<S> rules) {
    for (int slot = 0; slot < contents.size(); slot++) {
      if (!claimed.contains(slot)
          && rules.isEmpty(contents.get(slot))
          && rules.accepts(slot, book)) {
        return slot;
      }
    }
    return -1;
  }
}
