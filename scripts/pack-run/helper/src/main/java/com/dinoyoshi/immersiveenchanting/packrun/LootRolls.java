package com.dinoyoshi.immersiveenchanting.packrun;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldServer;

/** Rolls a loot table through real chests and writes what came out as record rows. */
final class LootRolls {

  private static final long SEED_STEP = 0x9E3779B97F4A7C15L;

  private LootRolls() {}

  /**
   * Gives {@code rolls} chests the table, each with its own well-spread seed, fills each one the
   * way a generated chest is filled, and returns a {@code loot} row per item id and meta, sorted,
   * followed by a {@code rolls} row. Must run on the server thread.
   */
  static List<String> roll(WorldServer world, EntityPlayer player, String table, int rolls) {
    Map<String, Integer> counts = new TreeMap<>();
    for (int i = 0; i < rolls; i++) {
      TileEntityChest chest = new TileEntityChest();
      chest.setWorld(world);
      chest.setLootTable(new ResourceLocation(table), (i + 1) * SEED_STEP);
      chest.fillWithLoot(player);
      for (int slot = 0; slot < chest.getSizeInventory(); slot++) {
        ItemStack stack = chest.getStackInSlot(slot);
        if (!stack.isEmpty()) {
          counts.merge(key(stack), stack.getCount(), Integer::sum);
        }
      }
    }
    List<String> rows = new ArrayList<>();
    for (Map.Entry<String, Integer> entry : counts.entrySet()) {
      rows.add("loot\t" + table + "\t" + entry.getKey() + "\t" + entry.getValue());
    }
    rows.add("rolls\t" + table + "\t" + rolls);
    return rows;
  }

  private static String key(ItemStack stack) {
    return Item.REGISTRY.getNameForObject(stack.getItem()) + ":" + stack.getMetadata();
  }
}
