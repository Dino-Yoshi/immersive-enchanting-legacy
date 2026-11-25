package com.dinoyoshi.immersiveenchanting.api.node;

import net.minecraft.util.ResourceLocation;

/** The value a node carries. Its type says which description extensions apply to the node. */
public interface NodePayload {

  ResourceLocation type();
}
