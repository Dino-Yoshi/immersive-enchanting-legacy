package com.dinoyoshi.immersiveenchanting.networking;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.util.IEnchantingTableInventory;
import com.dinoyoshi.immersiveenchanting.util.TableInventoryCapability;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.management.PlayerChunkMapEntry;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

/** The mod's network channel and the sends that keep table contents in step with clients. */
public final class ModPackets {

  private static final SimpleNetworkWrapper CHANNEL =
      NetworkRegistry.INSTANCE.newSimpleChannel(ImmersiveEnchanting.MODID);

  private ModPackets() {}

  /** Registers the messages. Call once, during pre-init. */
  public static void register() {
    CHANNEL.registerMessage(
        TableInventoryMessage.Handler.class, TableInventoryMessage.class, 0, Side.CLIENT);
    CHANNEL.registerMessage(
        UpdateToolSlotMessage.Handler.class, UpdateToolSlotMessage.class, 1, Side.SERVER);
  }

  /** Sends the contents of a table to one player. */
  public static void sendTableInventory(TileEntity tile, EntityPlayerMP player) {
    IEnchantingTableInventory inventory = TableInventoryCapability.get(tile);
    if (inventory != null) {
      CHANNEL.sendTo(new TableInventoryMessage(tile.getPos(), inventory.serializeNBT()), player);
    }
  }

  /** Sends the contents of a table to every player who has its chunk loaded. */
  public static void broadcastTableInventory(TileEntity tile) {
    World world = tile.getWorld();
    if (!(world instanceof WorldServer)) {
      return;
    }
    BlockPos pos = tile.getPos();
    PlayerChunkMapEntry entry =
        ((WorldServer) world).getPlayerChunkMap().getEntry(pos.getX() >> 4, pos.getZ() >> 4);
    if (entry == null) {
      return;
    }
    for (EntityPlayerMP player : entry.getWatchingPlayers()) {
      sendTableInventory(tile, player);
    }
  }

  /** Sends a message to the server from the client. */
  public static void sendToServer(UpdateToolSlotMessage message) {
    CHANNEL.sendToServer(message);
  }
}
