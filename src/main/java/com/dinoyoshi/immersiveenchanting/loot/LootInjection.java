package com.dinoyoshi.immersiveenchanting.loot;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.item.ItemStack;

/**
 * Adds Ancient Books to a table's generated loot. The flat layer rolls first, then the themed
 * layer, both with the random source of the generation. A table with no injection data is returned
 * as it is, and consumes no random numbers.
 */
public final class LootInjection {

  /** One of a table's two layers. */
  public enum Layer {
    FLAT,
    THEMED
  }

  private LootInjection() {}

  static List<ItemStack> apply(String table, List<ItemStack> loot, Random rand) {
    InjectionDefaults.TableInjection injection = InjectionDefaults.forTable(table);
    if (injection == null) {
      return loot;
    }
    List<ItemStack> result = new ArrayList<>(loot);
    result.addAll(injection.flat().roll(rand));
    result.addAll(injection.themed().roll(rand));
    return result;
  }

  /**
   * Rolls one layer of a table on its own, with the given random source. Only the development
   * sampling command uses it, to see one layer without the other or the table's own loot.
   */
  public static List<ItemStack> sample(String table, Layer layer, Random rand) {
    InjectionDefaults.TableInjection injection = InjectionDefaults.forTable(table);
    if (injection == null) {
      return new ArrayList<>();
    }
    InjectionLayer chosen = layer == Layer.FLAT ? injection.flat() : injection.themed();
    return chosen.roll(rand);
  }
}
