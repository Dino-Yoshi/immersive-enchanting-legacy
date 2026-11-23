package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** A stack of one item with a count that shrinks when a cost is paid. */
final class FakeStack implements StackView {

  private final String itemId;
  private final int meta;
  private int count;
  private final Set<String> ores;

  private FakeStack(String itemId, int meta, int count, Set<String> ores) {
    this.itemId = itemId;
    this.meta = meta;
    this.count = count;
    this.ores = ores;
  }

  static FakeStack of(String itemId, int count) {
    return new FakeStack(itemId, 0, count, Collections.<String>emptySet());
  }

  static FakeStack of(String itemId, int meta, int count) {
    return new FakeStack(itemId, meta, count, Collections.<String>emptySet());
  }

  static FakeStack ore(String oreName, int count) {
    Set<String> ores = new HashSet<>();
    ores.add(oreName);
    return new FakeStack("minecraft:dye", 4, count, ores);
  }

  static FakeStack empty() {
    return new FakeStack("minecraft:air", 0, 0, Collections.<String>emptySet());
  }

  @Override
  public String itemId() {
    return itemId;
  }

  @Override
  public int meta() {
    return meta;
  }

  @Override
  public int count() {
    return count;
  }

  @Override
  public boolean isOre(String name) {
    return ores.contains(name);
  }

  @Override
  public void shrink(int amount) {
    count -= amount;
  }
}
