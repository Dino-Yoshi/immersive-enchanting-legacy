package com.dinoyoshi.immersiveenchanting.event;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.util.IEnchantingTableInventory;
import com.dinoyoshi.immersiveenchanting.util.TableInventoryCapability;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Drops a table's stored items when the table is broken. */
@Mod.EventBusSubscriber(modid = ImmersiveEnchanting.MODID)
public final class EnchantingTableBreakHandler {

  private EnchantingTableBreakHandler() {}

  @SubscribeEvent
  public static void onBreak(BlockEvent.BreakEvent event) {
    World world = event.getWorld();
    if (event.isCanceled() || world.isRemote) {
      return;
    }
    IEnchantingTableInventory inventory =
        TableInventoryCapability.get(world.getTileEntity(event.getPos()));
    if (inventory == null) {
      return;
    }
    BlockPos pos = event.getPos();
    for (int slot = 0; slot < IEnchantingTableInventory.SIZE; slot++) {
      ItemStack stack = inventory.getStack(slot);
      if (!stack.isEmpty()) {
        InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), stack);
      }
      inventory.setStack(slot, ItemStack.EMPTY);
    }
  }
}
