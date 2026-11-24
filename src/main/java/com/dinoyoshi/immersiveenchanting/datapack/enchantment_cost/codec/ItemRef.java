package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.StackView;

/** An item written as {@code namespace:path} or {@code namespace:path:meta}. */
final class ItemRef {

  private final String id;
  private final int meta;

  private ItemRef(String id, int meta) {
    this.id = id;
    this.meta = meta;
  }

  static ItemRef parse(String text) {
    String[] parts = text.split(":", -1);
    if (parts.length < 2 || parts.length > 3 || parts[0].isEmpty() || parts[1].isEmpty()) {
      throw new IllegalArgumentException("'" + text + "' is not an item id");
    }
    int meta = 0;
    if (parts.length == 3) {
      try {
        meta = Integer.parseInt(parts[2]);
      } catch (NumberFormatException e) {
        throw new IllegalArgumentException("'" + text + "' has a metadata that is not a number");
      }
      if (meta < 0) {
        throw new IllegalArgumentException("'" + text + "' has a negative metadata");
      }
    }
    return new ItemRef(parts[0] + ":" + parts[1], meta);
  }

  static ItemRef of(String id, int meta) {
    return new ItemRef(id, meta);
  }

  int meta() {
    return meta;
  }

  String id() {
    return id;
  }

  boolean matches(StackView stack) {
    return id.equals(stack.itemId()) && meta == stack.meta();
  }
}
