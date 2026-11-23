package com.dinoyoshi.immersiveenchanting.event;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.networking.ModPackets;
import com.dinoyoshi.immersiveenchanting.util.TableInventoryCapability;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityEnchantmentTable;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.world.ChunkWatchEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Gives enchanting tables their inventory and sends it to players who start watching a chunk. */
@Mod.EventBusSubscriber(modid = ImmersiveEnchanting.MODID)
public final class EnchantingTableCapabilityHandler {

  private EnchantingTableCapabilityHandler() {}

  @SubscribeEvent
  public static void attach(AttachCapabilitiesEvent<TileEntity> event) {
    if (event.getObject() instanceof TileEntityEnchantmentTable) {
      event.addCapability(TableInventoryCapability.KEY, TableInventoryCapability.newProvider());
    }
  }

  /** The capability is synced on change, so a player who arrives needs the current contents. */
  @SubscribeEvent
  public static void watch(ChunkWatchEvent.Watch event) {
    EntityPlayerMP player = event.getPlayer();
    Chunk chunk = event.getChunkInstance();
    if (chunk == null) {
      chunk = player.world.getChunk(event.getChunk().x, event.getChunk().z);
    }
    for (TileEntity tile : chunk.getTileEntityMap().values()) {
      if (tile instanceof TileEntityEnchantmentTable) {
        ModPackets.sendTableInventory(tile, player);
      }
    }
  }
}
