package com.dinoyoshi.immersiveenchanting.api.node.internal;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.api.node.NodeData;
import com.dinoyoshi.immersiveenchanting.networking.ModPackets;
import com.dinoyoshi.immersiveenchanting.networking.ReplicatePacket;
import net.minecraft.util.ResourceLocation;

/** The value of the replicate node. A click asks the server to replicate the Ancient Book. */
public final class ReplicateNodeData {

  public static final ResourceLocation TYPE =
      new ResourceLocation(ImmersiveEnchanting.MODID, "replicate");

  private ReplicateNodeData() {}

  public static NodeData<ReplicateNodeData> create() {
    return new NodeData<>(
        TYPE,
        new ReplicateNodeData(),
        (data, node) -> ModPackets.sendToServer(new ReplicatePacket()));
  }
}
