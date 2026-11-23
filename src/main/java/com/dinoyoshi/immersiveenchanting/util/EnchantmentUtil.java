package com.dinoyoshi.immersiveenchanting.util;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.enchantment.Enchantment;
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
