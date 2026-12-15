package com.dinoyoshi.immersiveenchanting.packrun;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityLockableLoot;
import net.minecraft.util.NonNullList;

/**
 * Counts what a container holds before its loot table is rolled. Its items are read from its item
 * list by reflection, so the table is never rolled to see them.
 */
final class UnrolledItems {

  private static final String ANCIENT_BOOK = "immersiveenchanting:ancient_book";
  private static final Set<String> UNREADABLE = new TreeSet<>();

  private UnrolledItems() {}

  /** The items of one container: vanilla enchanted books, Ancient Books and the other items. */
  static final class Counts {
    final int vanilla;
    final int ancient;
    final int other;
    final int slots;
    final int occupied;

    Counts(int vanilla, int ancient, int other, int slots, int occupied) {
      this.vanilla = vanilla;
      this.ancient = ancient;
      this.other = other;
      this.slots = slots;
      this.occupied = occupied;
    }
  }

  /** The counts, or null when the container's item list cannot be found by type. */
  static Counts count(TileEntityLockableLoot container) {
    NonNullList<ItemStack> items = itemList(container);
    if (items == null) {
      return null;
    }
    int vanilla = 0;
    int ancient = 0;
    int other = 0;
    int occupied = 0;
    for (ItemStack stack : items) {
      if (stack.isEmpty()) {
        continue;
      }
      occupied++;
      if (stack.getItem() == Items.ENCHANTED_BOOK) {
        vanilla += stack.getCount();
      } else if (ANCIENT_BOOK.equals(String.valueOf(stack.getItem().getRegistryName()))) {
        ancient += stack.getCount();
      } else {
        other += stack.getCount();
      }
    }
    return new Counts(vanilla, ancient, other, items.size(), occupied);
  }

  /** The counts as three record cells, or dashes when the container could not be read. */
  static String cells(Counts counts) {
    if (counts == null) {
      return "-\t-\t-";
    }
    return counts.vanilla + "\t" + counts.ancient + "\t" + counts.other;
  }

  /** One row per class whose item list was not found, so no unreadable class hides another. */
  static List<String> unreadableRows() {
    List<String> rows = new ArrayList<>();
    for (String name : UNREADABLE) {
      rows.add("noitems\t" + name);
    }
    return rows;
  }

  private static NonNullList<ItemStack> itemList(TileEntityLockableLoot container) {
    for (Class<?> type = container.getClass(); type != null; type = type.getSuperclass()) {
      for (Field field : type.getDeclaredFields()) {
        if (NonNullList.class.isAssignableFrom(field.getType())) {
          try {
            field.setAccessible(true);
            @SuppressWarnings("unchecked")
            NonNullList<ItemStack> items = (NonNullList<ItemStack>) field.get(container);
            return items;
          } catch (IllegalAccessException e) {
            break;
          }
        }
      }
    }
    UNREADABLE.add(container.getClass().getName());
    return null;
  }
}
