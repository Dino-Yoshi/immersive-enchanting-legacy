package com.dinoyoshi.immersiveenchanting.loot;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.item.ItemStack;

/**
 * Adds Ancient Books to a table's generated loot. Each layer of the table rolls on its own, with
 * the random source of the generation. A table with no injection data is returned as it is, and
 * consumes no random numbers.
 */
final class LootInjection {

  private LootInjection() {}

  static List<ItemStack> apply(String table, List<ItemStack> loot, Random rand) {
    InjectionDefaults.TableInjection injection = InjectionDefaults.forTable(table);
    if (injection == null) {
      return loot;
    }
    List<ItemStack> result = new ArrayList<>(loot);
    result.addAll(injection.flat().roll(rand));
    return result;
  }
}
