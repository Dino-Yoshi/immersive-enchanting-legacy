package com.dinoyoshi.immersiveenchanting.event;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.loot.LootTableWrapper;
import net.minecraft.world.storage.loot.LootTable;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Wraps every loaded loot table. It runs last, so the tables other mods changed are the ones that
 * get wrapped.
 */
@Mod.EventBusSubscriber(modid = ImmersiveEnchanting.MODID)
public final class LootTableWrapHandler {

  private LootTableWrapHandler() {}

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void onLootTableLoad(LootTableLoadEvent event) {
    LootTable table = event.getTable();
    if (table != null && !(table instanceof LootTableWrapper)) {
      event.setTable(new LootTableWrapper(event.getName().toString(), table));
    }
  }
}
