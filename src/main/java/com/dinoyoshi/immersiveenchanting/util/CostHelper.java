package com.dinoyoshi.immersiveenchanting.util;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.Payer;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.StackView;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableMenu;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.oredict.OreDictionary;

/** Decides and pays for enchanting, using the server's cost registry. */
public final class CostHelper {

  private CostHelper() {}

  /**
   * Whether the tool in the menu may take the enchantment at the level, and pays for it if so. The
   * server looks the bookshelves up itself. A plain book takes any level. Any other item takes only
   * the level after the one it has, and only if the enchantment applies to it.
   */
  public static boolean canEnchant(
      EnchantingTableMenu menu, String enchantmentId, int level, EntityPlayer player) {
    return purchase(menu, enchantmentId, level, player, true);
  }

  /**
   * Whether the tool may take an upgrade to the enchantment at the level, and pays for it if so.
   * Every check of {@link #canEnchant} applies except the next-level one: an upgrade's level can be
   * above the level the tool has, since the source leaves the tool.
   */
  public static boolean canUpgrade(
      EnchantingTableMenu menu, String enchantmentId, int level, EntityPlayer player) {
    return purchase(menu, enchantmentId, level, player, false);
  }

  private static boolean purchase(
      EnchantingTableMenu menu,
      String enchantmentId,
      int level,
      EntityPlayer player,
      boolean nextLevelOnly) {
    CostRegistry registry = CostRegistry.server();
    if (!registry.isRegistered(enchantmentId)
        || !registry.isRegistered(CostRegistry.ENCHANTING_FUELS)) {
      return false;
    }
    if (!registry.get(enchantmentId).enabled()) {
      return false;
    }
    if (!BookshelfChecker.enchantmentsNear(menu.getBlockPos(), player.world)
        .contains(enchantmentId)) {
      return false;
    }

    ItemStack tool = menu.getToolSlot().getStack();
    if (tool.isEmpty()) {
      return false;
    }
    Enchantment enchantment = Enchantment.REGISTRY.getObject(new ResourceLocation(enchantmentId));
    if (enchantment == null) {
      return false;
    }
    boolean plainBook = tool.getItem() == Items.BOOK;
    int equipped = EnchantmentUtil.getEnchantmentLevel(tool, enchantment);
    if (nextLevelOnly && !isNextLevel(plainBook, equipped, level)) {
      return false;
    }
    boolean book = plainBook || tool.getItem() == Items.ENCHANTED_BOOK;
    if (!itemAccepts(book, enchantment.canApply(tool))) {
      return false;
    }

    Slot cost = menu.getCostSlot();
    Slot fuel = menu.getFuelSlot();
    if (!tryConsumeValidCostAndFuel(
        enchantmentId, level, cost.getStack(), fuel.getStack(), player)) {
      return false;
    }
    markChanged(cost);
    markChanged(fuel);
    return true;
  }

  /**
   * Whether the table may transmute its Ancient Book, and pays for it if so: level 1 of the
   * transmute entry, with its fuel. The book's enchantment must be on the shelves, and a replicated
   * book is refused. Only an Ancient Book can be transmuted.
   */
  public static boolean canTransmute(EnchantingTableMenu menu, String oldId, EntityPlayer player) {
    CostRegistry registry = CostRegistry.server();
    boolean registered = registry.isRegistered(CostRegistry.TRANSMUTE);
    boolean enabled = registered && registry.get(CostRegistry.TRANSMUTE).enabled();
    if (!transmuteEnabled(registered, enabled)
        || !registry.isRegistered(CostRegistry.ENCHANTING_FUELS)) {
      return false;
    }
    ItemStack book = menu.getToolSlot().getStack();
    if (book.getItem() != ModItems.ANCIENT_BOOK || EnchantmentUtil.isReplicated(book)) {
      return false;
    }
    if (!BookshelfChecker.enchantmentsNear(menu.getBlockPos(), player.world).contains(oldId)) {
      return false;
    }

    Slot cost = menu.getCostSlot();
    Slot fuel = menu.getFuelSlot();
    if (!tryConsumeValidCostAndFuel(
        CostRegistry.TRANSMUTE, 1, cost.getStack(), fuel.getStack(), player)) {
      return false;
    }
    markChanged(cost);
    markChanged(fuel);
    return true;
  }

  /** Transmute runs only when its entry is registered and enabled. */
  static boolean transmuteEnabled(boolean registered, boolean enabled) {
    return registered && enabled;
  }

  /**
   * Whether the table may replicate its Ancient Book, and pays for it if so: level 1 of the
   * replicate entry, with its fuel. Only an Ancient Book can be replicated.
   */
  public static boolean canReplicate(EnchantingTableMenu menu, EntityPlayer player) {
    CostRegistry registry = CostRegistry.server();
    boolean registered = registry.isRegistered(CostRegistry.REPLICATE);
    boolean enabled = registered && registry.get(CostRegistry.REPLICATE).enabled();
    if (!replicateEnabled(registered, enabled)
        || !registry.isRegistered(CostRegistry.ENCHANTING_FUELS)) {
      return false;
    }
    if (menu.getToolSlot().getStack().getItem() != ModItems.ANCIENT_BOOK) {
      return false;
    }

    Slot cost = menu.getCostSlot();
    Slot fuel = menu.getFuelSlot();
    if (!tryConsumeValidCostAndFuel(
        CostRegistry.REPLICATE, 1, cost.getStack(), fuel.getStack(), player)) {
      return false;
    }
    markChanged(cost);
    markChanged(fuel);
    return true;
  }

  /** Replicate runs only when its entry is registered and enabled. */
  static boolean replicateEnabled(boolean registered, boolean enabled) {
    return registered && enabled;
  }

  /**
   * Whether an item takes an enchantment: a book takes any, other items only those they apply to.
   */
  static boolean itemAccepts(boolean book, boolean canApply) {
    return book || canApply;
  }

  /** Whether the level may be put on an item: the next level, or any level on a plain book. */
  static boolean isNextLevel(boolean plainBook, int equippedLevel, int level) {
    return plainBook || level == equippedLevel + 1;
  }

  /** Takes the stack's count to zero as the empty stack, and tells the table it changed. */
  private static void markChanged(Slot slot) {
    ItemStack stack = slot.getStack();
    slot.putStack(stack.isEmpty() ? ItemStack.EMPTY : stack);
    slot.onSlotChanged();
  }

  public static boolean tryConsumeValidCostAndFuel(
      String costId, int level, ItemStack cost, ItemStack fuel, EntityPlayer player) {
    return CostRegistry.server().pay(costId, level, view(cost), view(fuel), payer(player));
  }

  /**
   * Whether a stack is an enchanting fuel at any level. The client asks its copy of the registry,
   * the server its own. Nothing is fuel without a registry.
   */
  public static boolean isEnchantingFuel(ItemStack stack, boolean clientSide) {
    CostRegistry registry = clientSide ? CostRegistry.client() : CostRegistry.server();
    return registry.isEnchantingFuel(view(stack));
  }

  private static StackView view(final ItemStack stack) {
    return new StackView() {
      @Override
      public String itemId() {
        return Item.REGISTRY.getNameForObject(stack.getItem()).toString();
      }

      @Override
      public int meta() {
        return stack.getMetadata();
      }

      @Override
      public int count() {
        return stack.getCount();
      }

      @Override
      public boolean isOre(String oreName) {
        for (ItemStack ore : OreDictionary.getOres(oreName, false)) {
          if (OreDictionary.itemMatches(ore, stack, false)) {
            return true;
          }
        }
        return false;
      }

      @Override
      public void shrink(int amount) {
        stack.shrink(amount);
      }
    };
  }

  private static Payer payer(final EntityPlayer player) {
    return new Payer() {
      @Override
      public boolean creative() {
        return player.capabilities.isCreativeMode;
      }

      @Override
      public int experienceLevel() {
        return player.experienceLevel;
      }

      @Override
      public void addExperienceLevels(int amount) {
        player.addExperienceLevel(amount);
      }
    };
  }
}
