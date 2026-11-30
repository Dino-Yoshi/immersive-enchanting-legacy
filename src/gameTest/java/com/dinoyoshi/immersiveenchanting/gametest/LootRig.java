package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.item.ModItems;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.storage.loot.LootEntry;
import net.minecraft.world.storage.loot.LootEntryItem;
import net.minecraft.world.storage.loot.LootPool;
import net.minecraft.world.storage.loot.RandomValueRange;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraft.world.storage.loot.functions.LootFunction;
import net.minecraft.world.storage.loot.functions.SetNBT;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Stands in for another mod's loot change. At the default priority, so before the mod's wrapper at
 * the lowest priority, it adds two pools to the Simple Dungeon chest table, the fishing table and
 * the stronghold corridor chest table: a vanilla enchanted book with Sharpness, Looting and
 * Unbreaking, and an Ancient Book with Sharpness.
 */
final class LootRig {

  static final String DUNGEON = "minecraft:chests/simple_dungeon";
  static final String FISHING = "minecraft:gameplay/fishing";
  static final String STRONGHOLD_CHESTS = "minecraft:chests/stronghold_corridor";

  private static final String BOOK_POOL = "ietest_rig_book";
  private static final String ANCIENT_POOL = "ietest_rig_ancient";
  private static final String THREE_ENCHANTMENTS =
      "{StoredEnchantments:[{id:16s,lvl:2s},{id:21s,lvl:1s},{id:34s,lvl:3s}]}";
  private static final String SHARPNESS_ONE = "{StoredEnchantments:[{id:16s,lvl:1s}]}";

  @SubscribeEvent
  public void addRiggedLoot(LootTableLoadEvent event) {
    String name = event.getName().toString();
    if (DUNGEON.equals(name) || FISHING.equals(name) || STRONGHOLD_CHESTS.equals(name)) {
      event.getTable().addPool(pool(BOOK_POOL, Items.ENCHANTED_BOOK, THREE_ENCHANTMENTS));
      event.getTable().addPool(pool(ANCIENT_POOL, ModItems.ANCIENT_BOOK, SHARPNESS_ONE));
    }
  }

  private static LootPool pool(String name, Item item, String storedNbt) {
    LootFunction[] functions = {new SetNBT(new LootCondition[0], storedBook(storedNbt))};
    LootEntry entry =
        new LootEntryItem(item, 1, 0, functions, new LootCondition[0], name + "_entry");
    return new LootPool(
        new LootEntry[] {entry},
        new LootCondition[0],
        new RandomValueRange(1),
        new RandomValueRange(0),
        name);
  }

  private static NBTTagCompound storedBook(String json) {
    try {
      return JsonToNBT.getTagFromJson(json);
    } catch (NBTException e) {
      throw new IllegalStateException(e);
    }
  }
}
