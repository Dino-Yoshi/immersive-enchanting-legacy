package com.dinoyoshi.immersiveenchanting.api.node;

import java.util.function.BiConsumer;
import net.minecraft.util.ResourceLocation;

/**
 * The typed payload a node carries, and what a left click on the node does with it. The type is the
 * payload's own {@link NodePayload#type()}.
 */
public final class NodeData<T extends NodePayload> {

  private final T value;
  private final BiConsumer<T, NodeClickContext> clickHandler;

  public NodeData(T value, BiConsumer<T, NodeClickContext> clickHandler) {
    this.value = value;
    this.clickHandler = clickHandler;
  }

  /** The payload's type, which selects its description extensions. */
  public ResourceLocation type() {
    return value.type();
  }

  public T value() {
    return value;
  }

  /** Runs the click handler with the payload and the click's context. */
  public void onClick(NodeClickContext context) {
    clickHandler.accept(value, context);
  }
}
