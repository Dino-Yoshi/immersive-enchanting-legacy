package com.dinoyoshi.immersiveenchanting.api.node;

import net.minecraft.util.ResourceLocation;

/** A 16 by 16 texture drawn on a node. */
public final class SpriteIcon implements NodeIcon {

  private final ResourceLocation id;

  public SpriteIcon(ResourceLocation id) {
    this.id = id;
  }

  public ResourceLocation id() {
    return id;
  }
}
