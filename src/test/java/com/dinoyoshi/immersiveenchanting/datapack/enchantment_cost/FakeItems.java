package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** An item registry and ore dictionary with a fixed set of names. */
final class FakeItems implements ItemLookup {

  static final Set<String> ITEMS =
      new HashSet<>(
          Arrays.asList(
              "minecraft:air",
              "minecraft:cactus",
              "minecraft:clay_ball",
              "minecraft:dye",
              "minecraft:diamond",
              "minecraft:iron_block",
              "minecraft:obsidian",
              "minecraft:writable_book"));

  static final Set<String> ORES = new HashSet<>(Arrays.asList("gemLapis"));

  private final boolean accepting;

  private FakeItems(boolean accepting) {
    this.accepting = accepting;
  }

  /** The names the tests use. */
  static FakeItems known() {
    return new FakeItems(false);
  }

  /** Accepts every name, for checking files whose exact items are not the point. */
  static FakeItems anything() {
    return new FakeItems(true);
  }

  @Override
  public boolean hasItem(String id) {
    return accepting || ITEMS.contains(id);
  }

  @Override
  public boolean hasOreName(String name) {
    return accepting || ORES.contains(name);
  }
}
