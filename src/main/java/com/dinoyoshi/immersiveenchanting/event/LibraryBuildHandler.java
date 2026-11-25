package com.dinoyoshi.immersiveenchanting.event;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.structure.LibraryBuilder;
import com.dinoyoshi.immersiveenchanting.structure.LibraryRecord;
import com.dinoyoshi.immersiveenchanting.structure.LibraryRecords;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Builds pending libraries whose surrounding chunks have finished generating. */
@Mod.EventBusSubscriber(modid = ImmersiveEnchanting.MODID)
public final class LibraryBuildHandler {

  private static final int CHECK_INTERVAL_TICKS = 20;

  private static int ticks;

  private LibraryBuildHandler() {}

  @SubscribeEvent
  public static void onServerTick(TickEvent.ServerTickEvent event) {
    if (event.phase != TickEvent.Phase.END || ++ticks % CHECK_INTERVAL_TICKS != 0) {
      return;
    }
    MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
    if (server == null) {
      return;
    }
    for (WorldServer world : server.worlds) {
      if (world == null) {
        continue;
      }
      for (LibraryRecord record : LibraryRecords.of(world).all()) {
        if (record.state() == LibraryRecord.State.PENDING && LibraryBuilder.ready(world, record)) {
          build(world, record);
        }
      }
    }
  }

  /** A failed build is logged and left pending, so one bad library does not stop the server. */
  private static void build(WorldServer world, LibraryRecord record) {
    try {
      LibraryBuilder.build(world, record);
    } catch (RuntimeException e) {
      ImmersiveEnchanting.LOGGER.error("Could not build the " + record.type().id() + " library", e);
    }
  }
}
