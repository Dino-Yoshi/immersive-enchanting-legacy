package com.dinoyoshi.immersiveenchanting.api.node.internal;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.api.node.NodeData;
import com.dinoyoshi.immersiveenchanting.networking.ModPackets;
import com.dinoyoshi.immersiveenchanting.networking.TransmutePacket;
import net.minecraft.util.ResourceLocation;

/** The value of the transmute node. A click asks the server to transmute the Ancient Book. */
public final class TransmuteNodeData {

  public static final ResourceLocation TYPE =
      new ResourceLocation(ImmersiveEnchanting.MODID, "transmute");

  private TransmuteNodeData() {}

  public static NodeData<TransmuteNodeData> create() {
    return new NodeData<>(
        TYPE,
        new TransmuteNodeData(),
        (data, node) -> ModPackets.sendToServer(new TransmutePacket()));
  }
}
