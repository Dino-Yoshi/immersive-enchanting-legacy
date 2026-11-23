package com.dinoyoshi.immersiveenchanting.api.node;

import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import java.util.function.BiConsumer;
import net.minecraft.util.ResourceLocation;

/** The typed value a node carries, and what a left click on the node does with it. */
public final class NodeData<T> {

  private final ResourceLocation type;
  private final T value;
  private final BiConsumer<T, Node> clickHandler;

  public NodeData(ResourceLocation type, T value, BiConsumer<T, Node> clickHandler) {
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

  public void onClick(Node node) {
    clickHandler.accept(value, node);
  }
}
