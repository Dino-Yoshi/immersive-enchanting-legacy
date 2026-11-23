package com.dinoyoshi.immersiveenchanting.gui.tab.book;

/** The checkboxes that choose which enchantments the book tab lists. */
enum BookFilters {
  UNLOCKED("immersiveenchanting.filter.unlocked"),
  LOCKED("immersiveenchanting.filter.locked");

  private final String key;

  BookFilters(String key) {
    this.key = key;
  }

  String key() {
    return key;
  }
}
