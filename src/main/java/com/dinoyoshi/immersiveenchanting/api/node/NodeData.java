package com.dinoyoshi.immersiveenchanting.api.node;

import java.util.function.Consumer;
import net.minecraft.util.ResourceLocation;

/** The typed value a node carries, and what a left click on the node does with it. */
public final class NodeData<T> {

  private final ResourceLocation type;
  private final T value;
  private final Consumer<T> clickHandler;

  public NodeData(ResourceLocation type, T value, Consumer<T> clickHandler) {
    this.type = type;
    this.value = value;
    this.clickHandler = clickHandler;
  }

  public ResourceLocation type() {
    return type;
  }

  public T value() {
    return value;
  }

  public void onClick() {
    clickHandler.accept(value);
  }
}
