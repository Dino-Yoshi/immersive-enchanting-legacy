package com.dinoyoshi.immersiveenchanting.loot;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig.EnchantedBookLootMode;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

/**
 * Converts newly generated vanilla enchanted books, from a loot table's output or added to a mob's
 * drops. Callers pass only generated stacks, so a book that already exists is never touched.
 */
public final class EnchantedBookLoot {

  private EnchantedBookLoot() {}

  /**
   * Replaces each vanilla enchanted book with one Ancient Book per stored enchantment, removes it,
   * or keeps it as it is, in the given mode. Every other stack is kept as it is.
   */
  static List<ItemStack> apply(List<ItemStack> generated, EnchantedBookLootMode mode) {
    List<ItemStack> result = new ArrayList<>(generated.size());
    for (ItemStack stack : generated) {
      result.addAll(convert(stack, mode));
    }
    return result;
  }

  /**
   * What one stack becomes in the mode: one Ancient Book per stored enchantment for a vanilla
   * enchanted book in replace mode, nothing for it in remove mode, and the stack itself otherwise.
   */
  public static List<ItemStack> convert(ItemStack stack, EnchantedBookLootMode mode) {
    List<ItemStack> result = new ArrayList<>();
    if (stack.getItem() != Items.ENCHANTED_BOOK || BookRules.keepsBookAsIs(mode)) {
      result.add(stack);
      return result;
    }
    for (Enchantment enchantment :
        BookRules.enchantmentsBecomingBooks(
            mode, EnchantmentUtil.getEnchantments(stack).keySet())) {
      result.add(ancientBook(enchantment));
    }
    return result;
  }

  /** Whether the mode changes vanilla enchanted books at all. */
  public static boolean changesBooks(EnchantedBookLootMode mode) {
    return !BookRules.keepsBookAsIs(mode);
  }

  /** An Ancient Book storing the one enchantment, as replace mode and the flat layer make them. */
  static ItemStack ancientBook(Enchantment enchantment) {
    ItemStack book = new ItemStack(ModItems.ANCIENT_BOOK);
    EnchantmentUtil.setStoredEnchantment(book, enchantment);
    return book;
  }
}
