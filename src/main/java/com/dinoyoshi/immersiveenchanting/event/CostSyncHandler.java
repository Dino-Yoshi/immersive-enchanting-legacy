package com.dinoyoshi.immersiveenchanting.event;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.config.ServerSettings;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.datapack.mod_icons.ModIcons;
import com.dinoyoshi.immersiveenchanting.networking.ModPackets;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;

/**
 * Sends the cost registry and mod icons to each player at login, and drops the client copies on
 * disconnect.
 */
@Mod.EventBusSubscriber(modid = ImmersiveEnchanting.MODID)
public final class CostSyncHandler {

  private CostSyncHandler() {}

  @SubscribeEvent
  public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
    if (event.player instanceof EntityPlayerMP) {
      ModPackets.sendCostRegistry((EntityPlayerMP) event.player);
    }
  }

  @SubscribeEvent
  public static void onClientDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
    CostRegistry.clearClient();
    ModIcons.clear();
    ServerSettings.setClient(ServerSettings.DEFAULT);
  }
}
