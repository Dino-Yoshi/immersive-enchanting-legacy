package com.dinoyoshi.immersiveenchanting.gui;

import com.dinoyoshi.immersiveenchanting.util.EnchantingTableContainer;
import com.dinoyoshi.immersiveenchanting.util.IEnchantingTableInventory;
import com.dinoyoshi.immersiveenchanting.util.TableInventoryCapability;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

/** Builds the enchanting table's menu on the server and its screen on the client. */
public final class ModGuiHandler implements IGuiHandler {

  public static final int ENCHANTING_TABLE = 0;

  @Override
  public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
    return menu(id, player, world, new BlockPos(x, y, z));
  }

  @Override
  public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
    EnchantingTableMenu menu = menu(id, player, world, new BlockPos(x, y, z));
    return menu == null ? null : new EnchantingTableScreen(menu);
  }

  private static EnchantingTableMenu menu(int id, EntityPlayer player, World world, BlockPos pos) {
    if (id != ENCHANTING_TABLE) {
      return null;
    }
    TileEntity tile = world.getTileEntity(pos);
    IEnchantingTableInventory inventory = TableInventoryCapability.get(tile);
    if (inventory == null) {
      return null;
    }
    return new EnchantingTableMenu(
        player.inventory, pos, new EnchantingTableContainer(tile, inventory));
  }
}
