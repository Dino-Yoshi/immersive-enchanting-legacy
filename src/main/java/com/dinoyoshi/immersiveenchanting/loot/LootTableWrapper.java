package com.dinoyoshi.immersiveenchanting.loot;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import java.util.List;
import java.util.Random;
import net.minecraft.item.ItemStack;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraft.world.storage.loot.LootPool;
import net.minecraft.world.storage.loot.LootTable;

/**
 * Stands in for a loaded loot table. It generates the loot of the table it wraps, injects Ancient
 * Books for that table, then converts the vanilla enchanted books in the output. It holds no pools
 * of its own, so the pool methods and the freeze state go to the wrapped table.
 */
public final class LootTableWrapper extends LootTable {

  private final String table;
  private final LootTable delegate;

  /** The table is the loot table's id, such as {@code minecraft:chests/desert_pyramid}. */
  public LootTableWrapper(String table, LootTable delegate) {
    super(new LootPool[0]);
    this.table = table;
    this.delegate = delegate;
  }

  @Override
  public List<ItemStack> generateLootForPools(Random rand, LootContext context) {
    List<ItemStack> generated = delegate.generateLootForPools(rand, context);
    List<ItemStack> injected = LootInjection.apply(table, generated, rand);
    return EnchantedBookLoot.apply(injected, ServerConfig.loot.enchantedBookLootMode);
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
