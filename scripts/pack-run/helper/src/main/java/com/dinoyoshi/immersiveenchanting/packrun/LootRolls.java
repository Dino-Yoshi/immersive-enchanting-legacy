package com.dinoyoshi.immersiveenchanting.packrun;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraft.world.storage.loot.LootTable;

/** Rolls loot tables and writes what came out as record rows. */
final class LootRolls {

  private static final long SEED_STEP = 0x9E3779B97F4A7C15L;
  private static final String STORED_ENCHANTMENTS = "StoredEnchantments";

  private LootRolls() {}

  /**
   * Gives {@code rolls} chests the table, each with its own well-spread seed, fills each one the
   * way a generated chest is filled, and returns the record rows of what came out. Must run on the
   * server thread.
   */
  static List<String> roll(WorldServer world, EntityPlayer player, String table, int rolls) {
    Map<String, Integer> counts = new TreeMap<>();
    for (int i = 0; i < rolls; i++) {
      TileEntityChest chest = new TileEntityChest();
      chest.setWorld(world);
      chest.setLootTable(new ResourceLocation(table), (i + 1) * SEED_STEP);
      chest.fillWithLoot(player);
      for (int slot = 0; slot < chest.getSizeInventory(); slot++) {
        count(counts, chest.getStackInSlot(slot));
      }
    }
    return rows(table, rolls, counts);
  }

  /**
   * Rolls the table {@code rolls} times through a loot context: the player's, and the looted entity
   * when there is one, killed by the player. Returns the record rows of what came out.
   */
  static List<String> rollTable(
      WorldServer world, EntityPlayer player, String table, int rolls, Entity looted) {
    LootTable lootTable =
        world.getLootTableManager().getLootTableFromLocation(new ResourceLocation(table));
    Map<String, Integer> counts = new TreeMap<>();
    for (int i = 0; i < rolls; i++) {
      LootContext.Builder builder = new LootContext.Builder(world).withPlayer(player);
      if (looted != null) {
        builder.withLootedEntity(looted).withDamageSource(DamageSource.causePlayerDamage(player));
      }
      Random random = new Random((i + 1) * SEED_STEP);
      for (ItemStack stack : lootTable.generateLootForPools(random, builder.build())) {
        count(counts, stack);
      }
    }
    return rows(table, rolls, counts);
  }

  private static void count(Map<String, Integer> counts, ItemStack stack) {
    if (!stack.isEmpty()) {
      counts.merge(key(stack), stack.getCount(), Integer::sum);
    }
  }

  private static List<String> rows(String table, int rolls, Map<String, Integer> counts) {
    List<String> rows = new ArrayList<>();
    for (Map.Entry<String, Integer> entry : counts.entrySet()) {
      rows.add("loot\t" + table + "\t" + entry.getKey() + "\t" + entry.getValue());
    }
    rows.add("rolls\t" + table + "\t" + rolls);
    return rows;
  }

  /** The item id and meta, then the enchantments a book stores, as the record names them. */
  static String key(ItemStack stack) {
    String id = Item.REGISTRY.getNameForObject(stack.getItem()) + ":" + stack.getMetadata();
    List<String> enchantments = storedEnchantments(stack);
    return enchantments.isEmpty() ? id : id + "=" + String.join("+", enchantments);
  }

  private static List<String> storedEnchantments(ItemStack stack) {
    List<String> names = new ArrayList<>();
    NBTTagCompound tag = stack.getTagCompound();
    if (tag == null || !tag.hasKey(STORED_ENCHANTMENTS, 9)) {
      return names;
    }
    NBTTagList stored = tag.getTagList(STORED_ENCHANTMENTS, 10);
    for (int i = 0; i < stored.tagCount(); i++) {
      short id = stored.getCompoundTagAt(i).getShort("id");
      names.add(Enchantment.getEnchantmentByID(id).getRegistryName().toString());
    }
    return names;
  }
}
