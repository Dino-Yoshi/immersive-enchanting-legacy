package com.dinoyoshi.immersiveenchanting.api.node;

import net.minecraft.util.ResourceLocation;

/** The typed value a node carries, such as which enchantment and level it stands for. */
public final class NodeData<T> {

  private final ResourceLocation type;
  private final T value;

  public NodeData(ResourceLocation type, T value) {
    this.type = type;
    this.value = value;
  }

  public ResourceLocation type() {
    return type;
  }

  public T value() {
    return value;
  }
}
