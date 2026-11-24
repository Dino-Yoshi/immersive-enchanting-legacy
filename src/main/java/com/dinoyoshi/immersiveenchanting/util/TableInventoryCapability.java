package com.dinoyoshi.immersiveenchanting.util;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import javax.annotation.Nullable;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityInject;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;

/** The capability that holds an enchanting table's inventory and saves it with the tile entity. */
public final class TableInventoryCapability {

  public static final ResourceLocation KEY =
      new ResourceLocation(ImmersiveEnchanting.MODID, "inventory");

  @CapabilityInject(IEnchantingTableInventory.class)
  static Capability<IEnchantingTableInventory> CAPABILITY;

  private TableInventoryCapability() {}

  /** Registers the capability. Call once, before any tile entity is created. */
  public static void register() {
    CapabilityManager.INSTANCE.register(
        IEnchantingTableInventory.class,
        new Capability.IStorage<IEnchantingTableInventory>() {
          @Nullable
          @Override
          public NBTBase writeNBT(
              Capability<IEnchantingTableInventory> capability,
              IEnchantingTableInventory instance,
              EnumFacing side) {
            return null;
          }

          @Override
          public void readNBT(
              Capability<IEnchantingTableInventory> capability,
              IEnchantingTableInventory instance,
              EnumFacing side,
              NBTBase nbt) {}
        },
        EnchantingTableInventory::new);
  }

  /** The inventory of a tile entity or other provider, or null when it has none. */
  @Nullable
  public static IEnchantingTableInventory get(@Nullable ICapabilityProvider provider) {
    if (provider == null || !provider.hasCapability(CAPABILITY, null)) {
      return null;
    }
    return provider.getCapability(CAPABILITY, null);
  }

  public static ICapabilitySerializable<NBTTagCompound> newProvider() {
    return new Provider();
  }

  private static final class Provider implements ICapabilitySerializable<NBTTagCompound> {

    private final IEnchantingTableInventory inventory = new EnchantingTableInventory();

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
      return capability == CAPABILITY;
    }

    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
      return capability == CAPABILITY ? CAPABILITY.cast(inventory) : null;
    }

    @Override
    public NBTTagCompound serializeNBT() {
      return inventory.serializeNBT();
    }

    @Override
    public void deserializeNBT(NBTTagCompound nbt) {
      inventory.deserializeNBT(nbt);
    }
  }
}
