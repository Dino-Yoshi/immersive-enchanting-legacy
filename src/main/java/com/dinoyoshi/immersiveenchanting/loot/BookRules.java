package com.dinoyoshi.immersiveenchanting.loot;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig.EnchantedBookLootMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** What a vanilla enchanted book becomes under a loot mode, given its stored enchantments. */
final class BookRules {

  private BookRules() {}

  /** One entry per Ancient Book the book becomes, in the order given. */
  static <E> List<E> enchantmentsBecomingBooks(
      EnchantedBookLootMode mode, Collection<E> storedEnchantments) {
    List<E> books = new ArrayList<>();
    if (mode == EnchantedBookLootMode.REPLACE) {
      books.addAll(storedEnchantments);
    }
    return books;
  }
}
