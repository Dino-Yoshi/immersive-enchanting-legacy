package com.dinoyoshi.immersiveenchanting.loot;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig.EnchantedBookLootMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** What a vanilla enchanted book becomes under a loot mode, given its stored enchantments. */
final class BookRules {

  private BookRules() {}

  /** Whether a vanilla enchanted book stays as it is, with its levels, under the mode. */
  static boolean keepsBookAsIs(EnchantedBookLootMode mode) {
    return mode == EnchantedBookLootMode.KEEP;
  }

  /**
   * One entry per Ancient Book the book becomes, in the order given. A book kept as it is makes
   * none; check {@link #keepsBookAsIs} first.
   */
  static <E> List<E> enchantmentsBecomingBooks(
      EnchantedBookLootMode mode, Collection<E> storedEnchantments) {
    List<E> books = new ArrayList<>();
    if (mode == EnchantedBookLootMode.REPLACE) {
      books.addAll(storedEnchantments);
    }
    return books;
  }
}
