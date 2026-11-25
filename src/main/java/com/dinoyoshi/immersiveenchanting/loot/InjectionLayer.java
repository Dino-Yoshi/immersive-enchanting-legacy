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
 * One layer of a table: one chance per generation to add Ancient Books. When it fires, the count is
 * drawn between the minimum and maximum, and each book takes its enchantment from the layer's list,
 * or from any Enabled enchantment when the layer has no list.
 */
final class InjectionLayer {

  private final double chance;
  private final int minBooks;
  private final int maxBooks;
  @Nullable private final List<String> enchantments;

  /** The enchantments are the list the books draw from, or null for any Enabled enchantment. */
  InjectionLayer(double chance, int minBooks, int maxBooks, @Nullable List<String> enchantments) {
    this.chance = chance;
    this.minBooks = minBooks;
    this.maxBooks = maxBooks;
    this.enchantments = enchantments;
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

  /** The list the books draw from, or null when they draw from any Enabled enchantment. */
  @Nullable
  List<String> enchantments() {
    return enchantments;
  }

  /**
   * Rolls the chance once with the given random source. Nothing is added when it misses. The
   * Enabled enchantments are read at roll time, so a disabled one is never drawn, and a book with
   * no Enabled candidate is left out.
   */
  List<ItemStack> roll(Random rand) {
    List<ItemStack> books = new ArrayList<>();
    if (rand.nextDouble() >= chance) {
      return books;
    }
    List<String> enabled = CostRegistry.server().enabledEnchantments();
    int count = minBooks + rand.nextInt(maxBooks - minBooks + 1);
    for (int i = 0; i < count; i++) {
      Enchantment enchantment = enchantment(enabled, rand);
      if (enchantment != null) {
        books.add(EnchantedBookLoot.ancientBook(enchantment));
      }
    }
    return books;
  }

  @Nullable
  private Enchantment enchantment(List<String> enabled, Random rand) {
    List<String> candidates = new ArrayList<>();
    for (String id : enabled) {
      if (enchantments == null || enchantments.contains(id)) {
        candidates.add(id);
      }
    }
    if (candidates.isEmpty()) {
      return null;
    }
    String id = candidates.get(rand.nextInt(candidates.size()));
    return Enchantment.REGISTRY.getObject(new ResourceLocation(id));
  }
}
