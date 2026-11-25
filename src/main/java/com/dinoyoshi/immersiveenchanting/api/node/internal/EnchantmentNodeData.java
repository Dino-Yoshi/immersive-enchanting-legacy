package com.dinoyoshi.immersiveenchanting.api.node.internal;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.api.node.NodeData;
import com.dinoyoshi.immersiveenchanting.api.node.NodePayload;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.NodeState;
import com.dinoyoshi.immersiveenchanting.networking.EnchantPacket;
import com.dinoyoshi.immersiveenchanting.networking.ModPackets;
import net.minecraft.util.ResourceLocation;

/** The value of an enchantment node: the enchantment id and the level it stands for. */
public final class EnchantmentNodeData implements NodePayload {

  public static final ResourceLocation TYPE =
      new ResourceLocation(ImmersiveEnchanting.MODID, "enchantment");

  private final String enchantmentId;
  private final int level;

  private EnchantmentNodeData(String enchantmentId, int level) {
    this.enchantmentId = enchantmentId;
    this.level = level;
  }

  /**
   * A click on an obtained node that can be removed starts the hold to remove. Any other click asks
   * the server to enchant the item; the server decides whether it is allowed.
   */
  public static NodeData<EnchantmentNodeData> create(String enchantmentId, int level) {
    return new NodeData<>(
        new EnchantmentNodeData(enchantmentId, level),
        (data, context) -> {
          if (context.node().isState(NodeState.OBTAINED) && context.node().canRemove()) {
            context.screen().tooltipManager().startHold(context.node());
          } else {
            ModPackets.sendToServer(new EnchantPacket(data.enchantmentId(), data.level()));
          }
        });
  }

  @Override
  public ResourceLocation type() {
    return TYPE;
  }

  public String enchantmentId() {
    return enchantmentId;
  }

  public int level() {
    return level;
  }
}
