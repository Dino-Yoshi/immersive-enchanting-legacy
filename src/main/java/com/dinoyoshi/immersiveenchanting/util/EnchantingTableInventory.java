package com.dinoyoshi.immersiveenchanting.util;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.items.ItemStackHandler;

final class EnchantingTableInventory implements IEnchantingTableInventory {

  private final ItemStackHandler stacks = new ItemStackHandler(SIZE);

  @Override
  public ItemStack getStack(int slot) {
    return stacks.getStackInSlot(slot);
  }

  @Override
  public void setStack(int slot, ItemStack stack) {
    stacks.setStackInSlot(slot, stack);
  }

  @Override
  public NBTTagCompound serializeNBT() {
    return stacks.serializeNBT();
  }

  @Override
  public void deserializeNBT(NBTTagCompound nbt) {
    stacks.deserializeNBT(nbt);
  }
}
