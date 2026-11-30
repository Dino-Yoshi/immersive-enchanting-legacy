package com.dinoyoshi.immersiveenchanting.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig.EnchantedBookLootMode;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class BookRulesTest {

  @Test
  void replaceWithNoStoredEnchantmentsMakesNoBooks() {
    assertEquals(
        Collections.emptyList(),
        BookRules.enchantmentsBecomingBooks(EnchantedBookLootMode.REPLACE, stored()));
  }

  @Test
  void replaceWithOneStoredEnchantmentMakesOneBook() {
    assertEquals(
        Arrays.asList("sharpness"),
        BookRules.enchantmentsBecomingBooks(EnchantedBookLootMode.REPLACE, stored("sharpness")));
  }

  @Test
  void replaceWithSeveralStoredEnchantmentsMakesOneBookEachInOrder() {
    assertEquals(
        Arrays.asList("sharpness", "unbreaking", "mending"),
        BookRules.enchantmentsBecomingBooks(
            EnchantedBookLootMode.REPLACE, stored("sharpness", "unbreaking", "mending")));
  }

  @Test
  void removeWithNoStoredEnchantmentsMakesNoBooks() {
    assertEquals(
        Collections.emptyList(),
        BookRules.enchantmentsBecomingBooks(EnchantedBookLootMode.REMOVE, stored()));
  }

  @Test
  void removeWithOneStoredEnchantmentMakesNoBooks() {
    assertEquals(
        Collections.emptyList(),
        BookRules.enchantmentsBecomingBooks(EnchantedBookLootMode.REMOVE, stored("sharpness")));
  }

  @Test
  void removeWithSeveralStoredEnchantmentsMakesNoBooks() {
    assertEquals(
        Collections.emptyList(),
        BookRules.enchantmentsBecomingBooks(
            EnchantedBookLootMode.REMOVE, stored("sharpness", "unbreaking", "mending")));
  }

  @Test
  void keepLeavesTheBookAsItIsWhateverItStores() {
    assertTrue(BookRules.keepsBookAsIs(EnchantedBookLootMode.KEEP));
  }

  @Test
  void replaceAndRemoveDoNotKeepTheBook() {
    assertFalse(BookRules.keepsBookAsIs(EnchantedBookLootMode.REPLACE));
    assertFalse(BookRules.keepsBookAsIs(EnchantedBookLootMode.REMOVE));
  }

  private static List<String> stored(String... enchantments) {
    return Arrays.asList(enchantments);
  }
}
