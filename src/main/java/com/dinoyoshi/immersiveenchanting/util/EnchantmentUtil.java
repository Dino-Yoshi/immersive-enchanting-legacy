package com.dinoyoshi.immersiveenchanting.util;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.upgrade.Clashes;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import javax.annotation.Nullable;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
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

  /**
   * The enchantments on the stack with their levels: an enchanted book's stored ones, or the
   * item's.
   */
  public static Map<Enchantment, Integer> getEnchantments(ItemStack stack) {
    if (stack.getItem() != Items.ENCHANTED_BOOK) {
      return EnchantmentHelper.getEnchantments(stack);
    }
    Map<Enchantment, Integer> enchantments = new LinkedHashMap<>();
    NBTTagList stored = ItemEnchantedBook.getEnchantments(stack);
    for (int i = 0; i < stored.tagCount(); i++) {
      NBTTagCompound entry = stored.getCompoundTagAt(i);
      Enchantment enchantment = Enchantment.getEnchantmentByID(entry.getShort("id"));
      if (enchantment != null) {
        enchantments.put(enchantment, (int) entry.getShort("lvl"));
      }
    }
    return enchantments;
  }

  /** The registry ids of the stack's enchantments with their levels, in the stack's order. */
  public static Map<String, Integer> enchantmentIds(ItemStack stack) {
    Map<String, Integer> ids = new LinkedHashMap<>();
    for (Map.Entry<Enchantment, Integer> entry : getEnchantments(stack).entrySet()) {
      ids.put(entry.getKey().getRegistryName().toString(), entry.getValue());
    }
    return ids;
  }

  /**
   * Replaces every enchantment on the stack with the given ones, in the same place they are read.
   */
  public static void setEnchantments(ItemStack stack, Map<Enchantment, Integer> enchantments) {
    if (stack.getItem() != Items.ENCHANTED_BOOK) {
      EnchantmentHelper.setEnchantments(enchantments, stack);
      return;
    }
    if (stack.hasTagCompound()) {
      stack.getTagCompound().removeTag(STORED_ENCHANTMENTS);
    }
    for (Map.Entry<Enchantment, Integer> entry : enchantments.entrySet()) {
      ItemEnchantedBook.addEnchantment(
          stack, new EnchantmentData(entry.getKey(), entry.getValue()));
    }
  }

  /** Puts the enchantment at the level on the stack, replacing any level it already has. */
  /**
   * The level the table caps an enchantment at: the cost registry's, else the enchantment's own.
   */
  public static int maxLevel(String id, Enchantment enchantment) {
    return maxLevel(id, enchantment, CostRegistry.server());
  }

  /** The level the table caps an enchantment at, as the given registry sets it. */
  public static int maxLevel(String id, Enchantment enchantment, CostRegistry registry) {
    return registry.isRegistered(id)
        ? registry.get(id).levelCosts().maxLevel()
        : enchantment.getMaxLevel();
  }

  public static void addEnchantment(ItemStack stack, Enchantment enchantment, int level) {
    Map<Enchantment, Integer> enchantments = getEnchantments(stack);
    enchantments.put(enchantment, level);
    setEnchantments(stack, enchantments);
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

  /**
   * Whether the item's tree offers every enchantment: a book, or a Creative Bookshelf, which
   * upstream browses the same way.
   */
  public static boolean takesEveryEnchantment(Item item) {
    return item == Items.BOOK
        || item == Items.ENCHANTED_BOOK
        || item == ModItems.CREATIVE_BOOKSHELF;
  }

  /**
   * Whether adding the candidate to the stack would clash with its enchantments, ignoring the
   * ignored one. Books and the Creative Bookshelf never clash.
   */
  public static boolean wouldClash(
      ItemStack stack, String candidateId, @Nullable String ignoredId) {
    if (takesEveryEnchantment(stack.getItem())) {
      return false;
    }
    List<String> ids = new ArrayList<>();
    for (Enchantment enchantment : EnchantmentHelper.getEnchantments(stack).keySet()) {
      ids.add(enchantment.getRegistryName().toString());
    }
    return Clashes.clashes(candidateId, ids, ignoredId, EnchantmentUtil::isCompatible);
  }

  /** The compatibility a removal uses on the stack: none for books and the Creative Bookshelf. */
  public static BiPredicate<String, String> removalCompatibility(ItemStack stack) {
    return takesEveryEnchantment(stack.getItem()) ? (a, b) -> true : EnchantmentUtil::isCompatible;
  }

  /** Whether two registered enchantments may share an item. Unregistered ids clash with nothing. */
  public static boolean isCompatible(String a, String b) {
    Enchantment first = Enchantment.REGISTRY.getObject(new ResourceLocation(a));
    Enchantment second = Enchantment.REGISTRY.getObject(new ResourceLocation(b));
    return first == null || second == null || first.isCompatibleWith(second);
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
