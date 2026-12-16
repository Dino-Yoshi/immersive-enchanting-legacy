package com.dinoyoshi.immersiveenchanting.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig.EnchantedBookLootMode;
import org.junit.jupiter.api.Test;

class ServerConfigDefaultsTest {

  @Test
  void searchesTwoThreeTwoBlocksAroundTheTable() {
    ServerConfig.Bookshelves bookshelves = new ServerConfig.Bookshelves();

    assertEquals(2, bookshelves.bookshelfSearchX);
    assertEquals(3, bookshelves.bookshelfSearchY);
    assertEquals(2, bookshelves.bookshelfSearchZ);
  }

  @Test
  void readsAncientBooksInInspirationsShelvesByDefault() {
    assertTrue(new ServerConfig.Bookshelves().enableInspirationsBookshelves);
  }

  @Test
  void allowsRemovalAndObfuscatesLockedEnchantmentsByDefault() {
    ServerConfig.EnchantingTable table = new ServerConfig.EnchantingTable();

    assertTrue(table.allowEnchantmentRemoval);
    assertTrue(table.obfuscateLockedEnchantments);
  }

  @Test
  void requiresAncientBooksByDefault() {
    ServerConfig.EnchantingTable table = new ServerConfig.EnchantingTable();

    assertFalse(table.disableAncientBookRequirement);
  }

  @Test
  void replacesEnchantedBookLootByDefault() {
    ServerConfig.Loot loot = new ServerConfig.Loot();

    assertEquals(EnchantedBookLootMode.REPLACE, loot.enchantedBookLootMode);
  }

  @Test
  void worldGenBooksFollowTheModeByDefault() {
    ServerConfig.Loot loot = new ServerConfig.Loot();

    assertTrue(loot.worldGenBooksFollowMode);
  }

  @Test
  void disablesEnchantedBookTradesByDefault() {
    ServerConfig.Villagers villagers = new ServerConfig.Villagers();

    assertTrue(villagers.disableEnchantedBookTrades);
  }
}
