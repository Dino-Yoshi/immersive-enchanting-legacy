package com.dinoyoshi.immersiveenchanting.loot;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/**
 * The flat layer of a table: one chance per generation to add Ancient Books. When it fires, the
 * count is drawn between the minimum and maximum, and each book takes any Enabled enchantment.
 */
final class FlatLayer {

  private final double chance;
  private final int minBooks;
  private final int maxBooks;

  FlatLayer(double chance, int minBooks, int maxBooks) {
    this.chance = chance;
    this.minBooks = minBooks;
    this.maxBooks = maxBooks;
  }

  double chance() {
    return chance;
  }

  int minBooks() {
    return minBooks;
  }

  int maxBooks() {
    return maxBooks;
  }

  /**
   * Rolls the chance once with the given random source. Nothing is added when it misses. The
   * Enabled enchantments are read now, so a disabled one is never drawn.
   */
  List<ItemStack> roll(Random rand) {
    List<ItemStack> books = new ArrayList<>();
    if (rand.nextDouble() >= chance) {
      return books;
    }
    int count = minBooks + rand.nextInt(maxBooks - minBooks + 1);
    for (int i = 0; i < count; i++) {
      Enchantment enchantment = randomEnabledEnchantment(rand);
      if (enchantment != null) {
        books.add(EnchantedBookLoot.ancientBook(enchantment));
      }
    }
    return books;
  }

  @Nullable
  private static Enchantment randomEnabledEnchantment(Random rand) {
    String id = CostRegistry.server().randomEnabledEnchantment(rand);
    return id == null ? null : Enchantment.REGISTRY.getObject(new ResourceLocation(id));
  }
}
