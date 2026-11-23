package com.dinoyoshi.immersiveenchanting.util;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.INBTSerializable;

/** The three stacks an enchanting table holds: the tool, the fuel and the cost. */
public interface IEnchantingTableInventory extends INBTSerializable<NBTTagCompound> {

  int SIZE = 3;

  ItemStack getStack(int slot);

  void setStack(int slot, ItemStack stack);
}
