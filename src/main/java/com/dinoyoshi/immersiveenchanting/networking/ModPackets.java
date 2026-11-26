package com.dinoyoshi.immersiveenchanting.networking;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.config.ServerSettings;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.datapack.mod_icons.ModIconDatapack;
import com.dinoyoshi.immersiveenchanting.upgrade.UpgradeList;
import com.dinoyoshi.immersiveenchanting.util.IEnchantingTableInventory;
import com.dinoyoshi.immersiveenchanting.util.TableInventoryCapability;
import java.util.List;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.management.PlayerChunkMapEntry;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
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
        TableInventoryPacket.Handler.class, TableInventoryPacket.class, 0, Side.CLIENT);
    CHANNEL.registerMessage(
        UpdateToolSlotPacket.Handler.class, UpdateToolSlotPacket.class, 1, Side.SERVER);
    CHANNEL.registerMessage(
        AvailableEnchantmentsPacket.Handler.class,
        AvailableEnchantmentsPacket.class,
        2,
        Side.CLIENT);
    CHANNEL.registerMessage(
        CostRegistryPacket.Handler.class, CostRegistryPacket.class, 3, Side.CLIENT);
    CHANNEL.registerMessage(EnchantPacket.Handler.class, EnchantPacket.class, 4, Side.SERVER);
    CHANNEL.registerMessage(ReplicatePacket.Handler.class, ReplicatePacket.class, 5, Side.SERVER);
    CHANNEL.registerMessage(
        RemoveEnchantmentPacket.Handler.class, RemoveEnchantmentPacket.class, 6, Side.SERVER);
    CHANNEL.registerMessage(TransmutePacket.Handler.class, TransmutePacket.class, 7, Side.SERVER);
    CHANNEL.registerMessage(
        UpgradeListPacket.Handler.class, UpgradeListPacket.class, 8, Side.CLIENT);
  }

  /** Sends the enchantments the table offers, found from its bookshelves, to one player. */
  public static void sendAvailableEnchantments(EntityPlayerMP player, List<String> enchantments) {
    CHANNEL.sendTo(new AvailableEnchantmentsPacket(enchantments), player);
  }

  /** Sends the server's cost registry, mod icons and settings to one player, at login. */
  public static void sendCostRegistry(EntityPlayerMP player) {
    CHANNEL.sendTo(
        new CostRegistryPacket(
            CostRegistry.server(), ModIconDatapack.server(), ServerSettings.current()),
        player);
  }

  /** Sends the server's tier upgrades to one player, at login. */
  public static void sendUpgradeList(EntityPlayerMP player) {
    CHANNEL.sendTo(new UpgradeListPacket(UpgradeList.server().upgrades()), player);
  }

  /** Sends the contents of a table to one player. */
  public static void sendTableInventory(TileEntity tile, EntityPlayerMP player) {
    IEnchantingTableInventory inventory = TableInventoryCapability.get(tile);
    if (inventory != null) {
      CHANNEL.sendTo(new TableInventoryPacket(tile.getPos(), inventory.serializeNBT()), player);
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
  public static void sendToServer(IMessage message) {
    CHANNEL.sendToServer(message);
  }
}
