package com.dinoyoshi.immersiveenchanting.util;

import com.dinoyoshi.immersiveenchanting.networking.ModPackets;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;

/** The table's inventory as a container. Changes are synced to the clients that watch the table. */
public final class EnchantingTableContainer implements IInventory {

  private static final int STACK_LIMIT = 64;
  private static final double REACH_SQ = 64.0;

  private final TileEntity tile;
  private final IEnchantingTableInventory inventory;

  public EnchantingTableContainer(TileEntity tile, IEnchantingTableInventory inventory) {
    this.tile = tile;
    this.inventory = inventory;
  }

  @Override
  public int getSizeInventory() {
    return IEnchantingTableInventory.SIZE;
  }

  @Override
  public boolean isEmpty() {
    for (int slot = 0; slot < getSizeInventory(); slot++) {
      if (!getStackInSlot(slot).isEmpty()) {
        return false;
      }
    }
    return true;
  }

  @Override
  public ItemStack getStackInSlot(int slot) {
    return inventory.getStack(slot);
  }

  @Override
  public ItemStack decrStackSize(int slot, int amount) {
    ItemStack split = getStackInSlot(slot).splitStack(amount);
    markDirty();
    return split;
  }

  @Override
  public ItemStack removeStackFromSlot(int slot) {
    ItemStack stack = getStackInSlot(slot);
    setInventorySlotContents(slot, ItemStack.EMPTY);
    return stack;
  }

  @Override
  public void setInventorySlotContents(int slot, ItemStack stack) {
    inventory.setStack(slot, stack);
    markDirty();
  }

  @Override
  public int getInventoryStackLimit() {
    return STACK_LIMIT;
  }

  @Override
  public void markDirty() {
    if (tile.getWorld() != null && !tile.getWorld().isRemote) {
      ModPackets.broadcastTableInventory(tile);
    }
  }

  @Override
  public boolean isUsableByPlayer(EntityPlayer player) {
    if (tile.isInvalid() || tile.getWorld() == null) {
      return false;
    }
    BlockPos pos = tile.getPos();
    return player.getDistanceSq(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= REACH_SQ;
  }

  @Override
  public void openInventory(EntityPlayer player) {}

  @Override
  public void closeInventory(EntityPlayer player) {}

  @Override
  public boolean isItemValidForSlot(int slot, ItemStack stack) {
    return true;
  }

  @Override
  public int getField(int id) {
    return 0;
  }

  @Override
  public void setField(int id, int value) {}

  @Override
  public int getFieldCount() {
    return 0;
  }

  @Override
  public void clear() {
    for (int slot = 0; slot < getSizeInventory(); slot++) {
      inventory.setStack(slot, ItemStack.EMPTY);
    }
    markDirty();
  }

  @Override
  public String getName() {
    return "container.enchant";
  }

  @Override
  public boolean hasCustomName() {
    return false;
  }

  @Override
  public ITextComponent getDisplayName() {
    return new TextComponentTranslation(getName());
  }
}
