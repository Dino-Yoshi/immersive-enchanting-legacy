package com.dinoyoshi.immersiveenchanting.packrun;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;

/** Finds the item entities that a kill, a death or a pickup spawned. */
final class Drops {

  private Drops() {}

  static Set<Integer> itemIds(WorldServer world) {
    Set<Integer> ids = new HashSet<>();
    for (EntityItem item : world.getEntities(EntityItem.class, item -> true)) {
      ids.add(item.getEntityId());
    }
    return ids;
  }

  /**
   * The stacks of the item entities spawned since {@code before}, which are removed from the world.
   */
  static List<ItemStack> since(WorldServer world, Set<Integer> before) {
    List<ItemStack> stacks = new ArrayList<>();
    for (EntityItem item : world.getEntities(EntityItem.class, item -> true)) {
      if (before.contains(item.getEntityId()) || item.isDead) {
        continue;
      }
      ItemStack stack = item.getItem();
      if (!stack.isEmpty()) {
        stacks.add(stack);
      }
      world.removeEntity(item);
    }
    return stacks;
  }
}
