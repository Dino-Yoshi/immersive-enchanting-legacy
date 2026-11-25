package com.dinoyoshi.immersiveenchanting.creativetab;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.block.ModBlocks;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;

public final class ModCreativeTab {

  public static final CreativeTabs ENCHANTING =
      new CreativeTabs(ImmersiveEnchanting.MODID + ".enchanting") {
        @Override
        public ItemStack createIcon() {
          return new ItemStack(Blocks.ENCHANTING_TABLE);
        }

        @Override
        public void displayAllRelevantItems(NonNullList<ItemStack> items) {
          items.add(new ItemStack(Blocks.ENCHANTING_TABLE));
          items.add(new ItemStack(ModBlocks.CHISELED_BOOKSHELF));
          items.add(new ItemStack(ModBlocks.CREATIVE_BOOKSHELF));
          items.add(new ItemStack(Items.DYE, 1, 4));
          for (Enchantment enchantment : Enchantment.REGISTRY) {
            ItemStack book = new ItemStack(ModItems.ANCIENT_BOOK);
            EnchantmentUtil.setStoredEnchantment(book, enchantment);
            items.add(book);
          }
          items.add(new ItemStack(ModItems.MUSIC_DISC_ARCANE_MEMORIES));
          items.add(new ItemStack(ModItems.MUSIC_DISC_BIBLIOCLASM));
        }
      };

  private ModCreativeTab() {}
}
