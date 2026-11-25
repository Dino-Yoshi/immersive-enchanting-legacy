package com.dinoyoshi.immersiveenchanting.loot;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import java.util.List;
import java.util.Random;
import net.minecraft.item.ItemStack;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraft.world.storage.loot.LootPool;
import net.minecraft.world.storage.loot.LootTable;

/**
 * Stands in for a loaded loot table. It generates the loot of the table it wraps, then converts the
 * vanilla enchanted books in that output. It holds no pools of its own, so the pool methods and the
 * freeze state go to the wrapped table.
 */
public final class LootTableWrapper extends LootTable {

  private final LootTable delegate;

  public LootTableWrapper(LootTable delegate) {
    super(new LootPool[0]);
    this.delegate = delegate;
  }

  @Override
  public List<ItemStack> generateLootForPools(Random rand, LootContext context) {
    return EnchantedBookLoot.apply(
        delegate.generateLootForPools(rand, context), ServerConfig.loot.enchantedBookLootMode);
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
