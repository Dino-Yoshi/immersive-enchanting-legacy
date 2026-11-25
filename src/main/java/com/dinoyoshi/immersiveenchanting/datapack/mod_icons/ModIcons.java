package com.dinoyoshi.immersiveenchanting.datapack.mod_icons;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/** The mod icon map the enchanting tab draws from, on the client. */
public final class ModIcons {

  private static volatile ModIconMap current;

  private ModIcons() {}

  /** Replaces the map the tab draws from. Config overrides and server sync set it here. */
  public static void set(ModIconMap map) {
    current = map;
  }

  /** Drops the synced map on disconnect, so no server's icons reach the next one. */
  public static void clear() {
    current = null;
  }

  /** The icon for a mod's filter node, or the empty stack when its entry names no item. */
  public static ItemStack stackFor(String modId) {
    if (current == null) {
      current = ModIconMap.bundled();
    }
    return current
        .itemFor(modId, ModIcons::hasItem)
        .map(id -> new ItemStack(Item.REGISTRY.getObject(new ResourceLocation(id))))
        .orElse(ItemStack.EMPTY);
  }

  private static boolean hasItem(String id) {
    return Item.REGISTRY.containsKey(new ResourceLocation(id));
  }
}
