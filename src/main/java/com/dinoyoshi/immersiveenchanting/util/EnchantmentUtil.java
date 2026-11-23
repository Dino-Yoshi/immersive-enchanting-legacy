package com.dinoyoshi.immersiveenchanting.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.init.Items;
import net.minecraft.item.ItemEnchantedBook;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;

/** Reads and writes the enchantment and replicated flag of an Ancient Book. */
public final class EnchantmentUtil {

  private static final String STORED_ENCHANTMENTS = "StoredEnchantments";
  private static final String REPLICATED = "immersiveenchanting:replicated";

  private EnchantmentUtil() {}

  /** Stores the enchantment at level 1 in the same NBT list a vanilla enchanted book uses. */
  public static void setStoredEnchantment(ItemStack book, Enchantment enchantment) {
    NBTTagCompound entry = new NBTTagCompound();
    entry.setShort("id", (short) Enchantment.getEnchantmentID(enchantment));
    entry.setShort("lvl", (short) 1);
    NBTTagList list = new NBTTagList();
    list.appendTag(entry);
    tag(book).setTag(STORED_ENCHANTMENTS, list);
  }

  @Nullable
  public static Enchantment getStoredEnchantment(ItemStack book) {
    if (!book.hasTagCompound()) {
      return null;
    }
    NBTTagList list = book.getTagCompound().getTagList(STORED_ENCHANTMENTS, 10);
    if (list.tagCount() == 0) {
      return null;
    }
    return Enchantment.getEnchantmentByID(list.getCompoundTagAt(0).getShort("id"));
  }

  /** The registry ids of every enchantment in the game. */
  public static List<String> registeredIds() {
    List<String> ids = new ArrayList<>();
    for (ResourceLocation key : Enchantment.REGISTRY.getKeys()) {
      ids.add(key.toString());
    }
    return ids;
  }

  /** The level of the enchantment on the stack, read from its stored enchantments if it has any. */
  public static int getEnchantmentLevel(ItemStack stack, Enchantment enchantment) {
    if (stack.getItem() == Items.ENCHANTED_BOOK) {
      NBTTagList stored = ItemEnchantedBook.getEnchantments(stack);
      for (int i = 0; i < stored.tagCount(); i++) {
        NBTTagCompound entry = stored.getCompoundTagAt(i);
        if (Enchantment.getEnchantmentByID(entry.getShort("id")) == enchantment) {
          return entry.getShort("lvl");
        }
      }
      return 0;
    }
    return EnchantmentHelper.getEnchantmentLevel(enchantment, stack);
  }

  /** Puts the enchantment at the level on the stack, replacing any level it already has. */
  public static void addEnchantment(ItemStack stack, Enchantment enchantment, int level) {
    if (stack.getItem() == Items.ENCHANTED_BOOK) {
      ItemEnchantedBook.addEnchantment(stack, new EnchantmentData(enchantment, level));
      return;
    }
    Map<Enchantment, Integer> enchantments = EnchantmentHelper.getEnchantments(stack);
    enchantments.put(enchantment, level);
    EnchantmentHelper.setEnchantments(enchantments, stack);
  }

  /**
   * A plain book that has enchantments becomes an enchanted book storing them. An enchanted book
   * with nothing stored becomes a plain book. Anything else is returned as it is.
   */
  public static ItemStack tryConvertVanillaBook(ItemStack book) {
    if (book.getItem() == Items.ENCHANTED_BOOK
        && ItemEnchantedBook.getEnchantments(book).tagCount() == 0) {
      return new ItemStack(Items.BOOK);
    }
    if (book.getItem() == Items.BOOK && EnchantmentHelper.getEnchantments(book).size() > 0) {
      ItemStack enchantedBook = new ItemStack(Items.ENCHANTED_BOOK);
      for (Map.Entry<Enchantment, Integer> entry :
          EnchantmentHelper.getEnchantments(book).entrySet()) {
        ItemEnchantedBook.addEnchantment(
            enchantedBook, new EnchantmentData(entry.getKey(), entry.getValue()));
      }
      return enchantedBook;
    }
    return book;
  }

  public static void setReplicated(ItemStack book) {
    tag(book).setBoolean(REPLICATED, true);
  }

  public static boolean isReplicated(ItemStack book) {
    return book.hasTagCompound() && book.getTagCompound().getBoolean(REPLICATED);
  }

  private static NBTTagCompound tag(ItemStack stack) {
    if (!stack.hasTagCompound()) {
      stack.setTagCompound(new NBTTagCompound());
    }
    return stack.getTagCompound();
  }
}
