package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.StackView;
import java.util.ArrayList;
import java.util.List;

/** What one option pays: one of several items, or an ore dictionary name, and a count. */
public final class ItemCost {

  private static final String AIR = "minecraft:air";

  private final List<ItemRef> items;
  private final String tag;
  private final int count;

  private ItemCost(List<ItemRef> items, String tag, int count) {
    this.items = items;
    this.tag = tag;
    this.count = count;
  }

  static ItemCost ofItems(List<ItemRef> items, int count) {
    return new ItemCost(items, null, count);
  }

  static ItemCost ofTag(String tag, int count) {
    return new ItemCost(new ArrayList<ItemRef>(), tag, count);
  }

  /** The item ids, without metadata. Empty for a tag cost. */
  public List<String> items() {
    List<String> ids = new ArrayList<>();
    for (ItemRef item : items) {
      ids.add(item.id());
    }
    return ids;
  }

  /** The metadata of each item, in the same order as {@link #items()}. */
  public List<Integer> metas() {
    List<Integer> metas = new ArrayList<>();
    for (ItemRef item : items) {
      metas.add(item.meta());
    }
    return metas;
  }

  /** The ore dictionary name, or null for an item cost. */
  public String tag() {
    return tag;
  }

  List<ItemRef> refs() {
    return items;
  }

  public int count() {
    return count;
  }

  boolean allowsAir() {
    for (ItemRef item : items) {
      if (AIR.equals(item.id())) {
        return true;
      }
    }
    return false;
  }

  /** Whether the stack is one of this cost's items or ore names, whatever its count. */
  public boolean matchesKind(StackView stack) {
    return tag != null ? stack.isOre(tag) : matchesAnyItem(stack);
  }

  boolean isValid(StackView stack) {
    return matchesKind(stack) && stack.count() >= count;
  }

  public void tryConsume(StackView stack) {
    if (isValid(stack)) {
      stack.shrink(count);
    }
  }

  private boolean matchesAnyItem(StackView stack) {
    for (ItemRef item : items) {
      if (item.matches(stack)) {
        return true;
      }
    }
    return false;
  }
}
