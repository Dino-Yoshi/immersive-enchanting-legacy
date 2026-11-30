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
 * Converts the vanilla enchanted books in a loot table's output. Only the output of the table is
 * read, so a book already stored in a container is never touched.
 */
final class EnchantedBookLoot {

  private EnchantedBookLoot() {}

  /**
   * Replaces each vanilla enchanted book with one Ancient Book per stored enchantment, removes it,
   * or keeps it as it is, in the given mode. Every other stack is kept as it is.
   */
  static List<ItemStack> apply(List<ItemStack> generated, EnchantedBookLootMode mode) {
    List<ItemStack> result = new ArrayList<>(generated.size());
    for (ItemStack stack : generated) {
      if (stack.getItem() != Items.ENCHANTED_BOOK || BookRules.keepsBookAsIs(mode)) {
        result.add(stack);
      } else {
        for (Enchantment enchantment :
            BookRules.enchantmentsBecomingBooks(
                mode, EnchantmentUtil.getEnchantments(stack).keySet())) {
          result.add(ancientBook(enchantment));
        }
      }
    }
    return result;
  }

  /** An Ancient Book storing the one enchantment, as replace mode and the flat layer make them. */
  static ItemStack ancientBook(Enchantment enchantment) {
    ItemStack book = new ItemStack(ModItems.ANCIENT_BOOK);
    EnchantmentUtil.setStoredEnchantment(book, enchantment);
    return book;
  }
}
