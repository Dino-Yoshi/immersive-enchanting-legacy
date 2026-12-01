package com.dinoyoshi.immersiveenchanting.loot;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig.EnchantedBookLootMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.storage.loot.ILootContainer;

/** Converts the vanilla enchanted books in a container that a world generator filled. */
public final class GeneratedContainer {

  private GeneratedContainer() {}

  /**
   * Converts the vanilla enchanted books of the tile in the mode, if it is an inventory that has no
   * loot table. Reading the slots of a container with a table would roll it, so such a container,
   * and anything that is not a loot container, is left without reading it.
   */
  public static void convertBooks(TileEntity tile, EnchantedBookLootMode mode) {
    if (!(tile instanceof IInventory)
        || !(tile instanceof ILootContainer)
        || ((ILootContainer) tile).getLootTable() != null) {
      return;
    }
    IInventory inventory = (IInventory) tile;
    List<ItemStack> contents = new ArrayList<>(inventory.getSizeInventory());
    for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
      contents.add(inventory.getStackInSlot(slot));
    }
    Map<Integer, ItemStack> changes = BookSlots.place(contents, new Rules(inventory, mode));
    changes.forEach(inventory::setInventorySlotContents);
  }

  /** The vanilla book rules for one container, in one mode. */
  private static final class Rules implements BookSlots.Rules<ItemStack> {
    private final IInventory inventory;
    private final EnchantedBookLootMode mode;

    Rules(IInventory inventory, EnchantedBookLootMode mode) {
      this.inventory = inventory;
      this.mode = mode;
    }

    @Override
    public boolean isVanillaBook(ItemStack stack) {
      return stack.getItem() == Items.ENCHANTED_BOOK;
    }

    @Override
    public List<ItemStack> becomes(ItemStack book) {
      return EnchantedBookLoot.convert(book, mode);
    }

    @Override
    public boolean isEmpty(ItemStack stack) {
      return stack.isEmpty();
    }

    @Override
    public ItemStack empty() {
      return ItemStack.EMPTY;
    }

    @Override
    public boolean accepts(int slot, ItemStack stack) {
      return inventory.isItemValidForSlot(slot, stack);
    }
  }
}
