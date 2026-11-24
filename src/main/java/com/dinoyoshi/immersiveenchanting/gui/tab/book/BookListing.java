package com.dinoyoshi.immersiveenchanting.gui.tab.book;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;

/**
 * Which enchantments the book tab lists, in the order it shows them. Pure, so tests need no game.
 */
final class BookListing {

  private BookListing() {}

  /**
   * The unlocked enchantments when that filter is on, then the enabled ones that are not unlocked
   * when the locked filter is on. The search keeps names containing the query, ignoring case, and
   * the result is sorted by name.
   */
  static List<String> listed(
      Collection<String> available,
      Collection<String> enabled,
      Set<BookFilters> filters,
      String query,
      Function<String, String> names) {
    List<String> listed = new ArrayList<>();
    if (filters.contains(BookFilters.UNLOCKED)) {
      listed.addAll(available);
    }
    if (filters.contains(BookFilters.LOCKED)) {
      for (String id : enabled) {
        if (!available.contains(id)) {
          listed.add(id);
        }
      }
    }
    String wanted = query.toLowerCase(Locale.ROOT);
    listed.removeIf(id -> !names.apply(id).toLowerCase(Locale.ROOT).contains(wanted));
    listed.sort(Comparator.comparing(names));
    return listed;
  }
}
