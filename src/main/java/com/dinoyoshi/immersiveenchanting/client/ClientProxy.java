package com.dinoyoshi.immersiveenchanting.client;

import com.dinoyoshi.immersiveenchanting.CommonProxy;
import net.minecraft.tileentity.TileEntityEnchantmentTable;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class ClientProxy extends CommonProxy {

  @Override
  public void init() {
    ClientRegistry.bindTileEntitySpecialRenderer(
        TileEntityEnchantmentTable.class, new EnchantingTableItemRenderer());
  }
}
