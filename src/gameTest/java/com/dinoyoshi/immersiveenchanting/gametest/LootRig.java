package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.item.ModItems;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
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
  static final String DEFERRED = "immersiveenchanting:deferred_mixed";

  private static final String BOOK_POOL = "ietest_rig_book";
  private static final String ANCIENT_POOL = "ietest_rig_ancient";
  private static final String THREE_ENCHANTMENTS =
      "{StoredEnchantments:[{id:16s,lvl:2s},{id:21s,lvl:1s},{id:34s,lvl:3s}]}";
  private static final String SHARPNESS_ONE = "{StoredEnchantments:[{id:16s,lvl:1s}]}";
  private static final AtomicInteger DUNGEON_ROLLS = new AtomicInteger();
  private static final AtomicInteger DEFERRED_ROLLS = new AtomicInteger();
  private static final AtomicReference<String> DEFERRED_TRACE = new AtomicReference<>("none");
  private static final AtomicReference<Runnable> DEFERRED_HOOK = new AtomicReference<>();

  static int dungeonRolls() {
    return DUNGEON_ROLLS.get();
  }

  static void resetDungeonRolls() {
    DUNGEON_ROLLS.set(0);
    DEFERRED_ROLLS.set(0);
    DEFERRED_TRACE.set("none");
  }

  static int deferredRolls() {
    return DEFERRED_ROLLS.get();
  }

  static String deferredTrace() {
    return DEFERRED_TRACE.get();
  }

  static void armDeferredHook(Runnable hook) {
    DEFERRED_HOOK.set(hook);
  }

  static void clearDeferredHook() {
    DEFERRED_HOOK.set(null);
  }

  @SubscribeEvent
  public void addRiggedLoot(LootTableLoadEvent event) {
    String name = event.getName().toString();
    if (DUNGEON.equals(name) || FISHING.equals(name) || STRONGHOLD_CHESTS.equals(name)) {
      event.getTable().addPool(pool(BOOK_POOL, Items.ENCHANTED_BOOK, THREE_ENCHANTMENTS));
      event.getTable().addPool(pool(ANCIENT_POOL, ModItems.ANCIENT_BOOK, SHARPNESS_ONE));
      event.getTable().addPool(luckPool());
    }
    if (DEFERRED.equals(name)) {
      event.getTable().addPool(pool("deferred_book", Items.ENCHANTED_BOOK, THREE_ENCHANTMENTS));
      event.getTable().addPool(deferredDiagnosticPool());
      event.getTable().addPool(luckPool());
      event.getTable().addPool(deferredHookPool());
    }
  }

  private static LootPool deferredHookPool() {
    LootCondition[] conditions = {
      (rand, context) -> {
        Runnable hook = DEFERRED_HOOK.getAndSet(null);
        if (hook != null) {
          hook.run();
        }
        return false;
      }
    };
    return new LootPool(
        new LootEntry[0],
        conditions,
        new RandomValueRange(1),
        new RandomValueRange(0),
        "deferred_hook");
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

  private static LootPool luckPool() {
    LootCondition[] conditions = {
      (rand, context) -> {
        DUNGEON_ROLLS.incrementAndGet();
        return context.getLuck() >= 4.0F;
      }
    };
    LootEntry entry =
        new LootEntryItem(
            ModItems.MUSIC_DISC_BIBLIOCLASM,
            1,
            0,
            new LootFunction[0],
            new LootCondition[0],
            "ietest_luck_entry");
    return new LootPool(
        new LootEntry[] {entry},
        conditions,
        new RandomValueRange(1),
        new RandomValueRange(0),
        "ietest_luck");
  }

  private static LootPool deferredDiagnosticPool() {
    LootCondition[] conditions = {
      (rand, context) -> {
        DEFERRED_ROLLS.incrementAndGet();
        StringBuilder trace =
            new StringBuilder("dimension=")
                .append(context.getWorld().provider.getDimension())
                .append(" caller=");
        for (StackTraceElement frame : Thread.currentThread().getStackTrace()) {
          String className = frame.getClassName();
          if (className.endsWith("BlockRedstoneComparator")
              || className.endsWith("BlockChest")
              || className.endsWith("TileEntityLockableLoot")
              || className.endsWith("LootTableWrapper")
              || className.endsWith("LootPool")
              || className.endsWith("LootTable")) {
            int separator = className.lastIndexOf('.');
            trace
                .append(className.substring(separator + 1))
                .append('.')
                .append(frame.getMethodName())
                .append('>');
          }
        }
        DEFERRED_TRACE.set(trace.toString());
        return true;
      }
    };
    LootEntry entry =
        new LootEntryItem(Items.DIAMOND, 1, 0, new LootFunction[0], new LootCondition[0], "entry");
    return new LootPool(
        new LootEntry[] {entry},
        conditions,
        new RandomValueRange(1),
        new RandomValueRange(0),
        "deferred_diagnostic");
  }

  private static NBTTagCompound storedBook(String json) {
    try {
      return JsonToNBT.getTagFromJson(json);
    } catch (NBTException e) {
      throw new IllegalStateException(e);
    }
  }
}
