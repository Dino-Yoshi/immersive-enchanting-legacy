package com.dinoyoshi.immersiveenchanting.packrun;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemFishedEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Catches fish with Fishing Made Better's wooden rod, through the rod's own right click. Each catch
 * gets a fresh rod, a hook that is ready to catch, and the mod's catch state, so the mod's handler
 * rolls its own treasure. Each mode's catches run in short calls, and the events and the drops are
 * counted per mode.
 */
final class Catches {

  static final int CATCHES = 400;
  private static final int CHUNK = 40;
  private static final String ROD = "fishingmadebetter:fishing_rod_wood";

  private Catches() {}

  static void run(Steps steps, MinecraftServer server) throws Exception {
    Object[] saved = steps.call("fishing configure", FmbFishing::configure);
    try {
      for (String mode : BookMode.MODES) {
        steps.step("fishing " + mode, () -> catchMode(steps, server, mode));
      }
    } finally {
      steps.call(
          "fishing restore",
          () -> {
            FmbFishing.restore(saved);
            return null;
          });
    }
  }

  private static void catchMode(Steps steps, MinecraftServer server, String mode) throws Exception {
    Tally tally =
        steps.call(
            "fishing " + mode + " setup",
            () -> {
              BookMode.set(mode);
              Tally started = new Tally();
              MinecraftForge.EVENT_BUS.register(started.counter);
              return started;
            });
    try {
      for (int chunk = 0; chunk < CATCHES / CHUNK; chunk++) {
        steps.call(
            "fishing " + mode + " catches " + chunk,
            () -> {
              catchChunk(server, tally);
              return null;
            });
      }
    } finally {
      steps.call(
          "fishing " + mode + " unregister",
          () -> {
            MinecraftForge.EVENT_BUS.unregister(tally.counter);
            return null;
          });
    }
    steps.rows("fishing " + mode + " rows", () -> tally.rows(mode));
  }

  /** Must run on the server thread. */
  private static void catchChunk(MinecraftServer server, Tally tally) {
    WorldServer world = FlatRolls.world(server);
    EntityPlayer player = FlatRolls.player(server);
    Item rod = Item.REGISTRY.getObject(new ResourceLocation(ROD));
    if (rod == null) {
      throw new IllegalStateException("no item " + ROD);
    }
    for (int i = 0; i < CHUNK; i++) {
      player.setHeldItem(EnumHand.MAIN_HAND, FmbFishing.rod(rod));
      EntityFishHook hook = new EntityFishHook(world, player);
      world.spawnEntity(hook);
      Reflect.set(
          Reflect.field(EntityFishHook.class, "ticksCatchable", "field_146045_ax"), hook, 1);
      FmbFishing.arm(world, player, hook);
      Set<Integer> itemsBefore = Drops.itemIds(world);
      rod.onItemRightClick(world, player, EnumHand.MAIN_HAND);
      for (ItemStack stack : Drops.since(world, itemsBefore)) {
        tally.drops.merge(LootRolls.key(stack), stack.getCount(), Integer::sum);
      }
    }
  }

  /** The events and drops of one mode's catches. */
  private static final class Tally {
    private final Counter counter = new Counter();
    private final Map<String, Integer> drops = new TreeMap<>();

    List<String> rows(String mode) {
      List<String> rows = new ArrayList<>();
      rows.add("catch\t" + mode + "\t" + CATCHES + "\t" + counter.events);
      for (Map.Entry<String, Integer> entry : drops.entrySet()) {
        rows.add("catchdrop\t" + mode + "\t" + entry.getKey() + "\t" + entry.getValue());
      }
      return rows;
    }
  }

  /** Counts every ItemFishedEvent that the rod's catches post. */
  private static final class Counter {
    private int events;

    /** Fishing Made Better cancels the event, so the counter must see canceled events too. */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public void onFished(ItemFishedEvent event) {
      events++;
    }
  }
}
