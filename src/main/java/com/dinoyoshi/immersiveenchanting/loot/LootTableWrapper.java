package com.dinoyoshi.immersiveenchanting.loot;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Random;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraft.world.storage.loot.LootPool;
import net.minecraft.world.storage.loot.LootTable;

/**
 * Stands in for a loaded loot table. It generates the loot of the table it wraps, injects Ancient
 * Books for that table, then converts the vanilla enchanted books in the output. Its pool list is
 * the wrapped table's own list, so a pool read or changed through either table is seen by both. The
 * pool methods and the freeze state go to the wrapped table.
 */
public final class LootTableWrapper extends LootTable {

  private static final Field POOLS = findPoolsField();

  private final String table;
  private final LootTable delegate;

  private static Field findPoolsField() {
    for (String name : new String[] {"pools", "field_186466_c"}) {
      try {
        Field field = LootTable.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
      } catch (NoSuchFieldException e) {
        continue;
      }
    }
    throw new IllegalStateException("LootTable has no pools field");
  }

  /** The table is the loot table's id, such as {@code minecraft:chests/desert_pyramid}. */
  public LootTableWrapper(String table, LootTable delegate) {
    super(new LootPool[0]);
    this.table = table;
    this.delegate = delegate;
    try {
      POOLS.set(this, POOLS.get(delegate));
    } catch (IllegalAccessException e) {
      throw new IllegalStateException("Cannot share the pools of " + table, e);
    }
  }

  @Override
  public List<ItemStack> generateLootForPools(Random rand, LootContext context) {
    List<ItemStack> generated = delegate.generateLootForPools(rand, context);
    List<ItemStack> injected = LootInjection.apply(table, generated, rand);
    return EnchantedBookLoot.apply(injected, ServerConfig.loot.enchantedBookLootMode);
  }

  @Override
  public void fillInventory(IInventory inventory, Random rand, LootContext context) {
    DeferredGeneratedBooks.Attempt attempt = DeferredGeneratedBooks.begin(this, inventory, context);
    super.fillInventory(inventory, rand, context);
    DeferredGeneratedBooks.finish(attempt, inventory, context);
  }

  /** The resource id of the loaded table this wrapper represents. */
  String getTableId() {
    return table;
  }

  @Override
  public LootPool getPool(String name) {
    return delegate.getPool(name);
  }

  @Override
  public LootPool removePool(String name) {
    return delegate.removePool(name);
  }

  @Override
  public void addPool(LootPool pool) {
    delegate.addPool(pool);
  }

  @Override
  public void freeze() {
    delegate.freeze();
  }

  @Override
  public boolean isFrozen() {
    return delegate.isFrozen();
  }
}
