package com.dinoyoshi.immersiveenchanting.loot;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.world.storage.loot.LootEntry;
import net.minecraft.world.storage.loot.LootPool;
import net.minecraft.world.storage.loot.LootTable;
import net.minecraft.world.storage.loot.RandomValueRange;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import org.junit.jupiter.api.Test;

class LootTableWrapperTest {

  private static final Field POOLS = findPoolsField();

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

  @Test
  void poolAddedThroughWrapperIsInWrappedTable() {
    LootTable delegate = new LootTable(new LootPool[0]);
    LootTable wrapper = new LootTableWrapper("test:table", delegate);
    LootPool added = pool("added");

    wrapper.addPool(added);

    assertSame(poolsOf(delegate), poolsOf(wrapper));
    assertTrue(poolsOf(delegate).contains(added));
  }

  @Test
  void poolAddedToWrappedTableIsInWrapper() {
    LootTable delegate = new LootTable(new LootPool[0]);
    LootTable wrapper = new LootTableWrapper("test:table", delegate);
    LootPool added = pool("added");

    delegate.addPool(added);

    assertSame(poolsOf(delegate), poolsOf(wrapper));
    assertTrue(poolsOf(wrapper).contains(added));
  }

  @Test
  void subclassedTableSharesItsPools() {
    LootPool original = pool("original");
    LootTable delegate = new SubclassTable(new LootPool[] {original});
    LootTable wrapper = new LootTableWrapper("test:table", delegate);
    LootPool added = pool("added");

    wrapper.addPool(added);

    assertSame(poolsOf(delegate), poolsOf(wrapper));
    assertTrue(poolsOf(wrapper).contains(original));
    assertTrue(poolsOf(delegate).contains(added));
  }

  @Test
  void tableRebuiltFromWrapperPoolsKeepsOriginalPools() {
    LootPool original = pool("original");
    LootTable delegate = new LootTable(new LootPool[] {original});
    LootTable wrapper = new LootTableWrapper("test:table", delegate);

    LootTable rebuilt = new LootTable(poolsOf(wrapper).toArray(new LootPool[0]));

    assertNotNull(rebuilt.getPool("original"));
  }

  private static LootPool pool(String name) {
    return new LootPool(
        new LootEntry[0],
        new LootCondition[0],
        new RandomValueRange(1),
        new RandomValueRange(0),
        name);
  }

  @SuppressWarnings("unchecked")
  private static List<LootPool> poolsOf(LootTable table) {
    try {
      return (List<LootPool>) POOLS.get(table);
    } catch (IllegalAccessException e) {
      throw new IllegalStateException(e);
    }
  }

  /** A vanilla table subclass, as another mod may replace a loaded table with. */
  private static final class SubclassTable extends LootTable {
    SubclassTable(LootPool[] pools) {
      super(pools);
    }
  }
}
