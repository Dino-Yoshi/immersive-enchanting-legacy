package com.dinoyoshi.immersiveenchanting.api.node.internal;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.api.node.NodeData;
import net.minecraft.util.ResourceLocation;

/** The value of an enchantment node: the enchantment id and the level it stands for. */
public final class EnchantmentNodeData {

  public static final ResourceLocation TYPE =
      new ResourceLocation(ImmersiveEnchanting.MODID, "enchantment");

  private final String enchantmentId;
  private final int level;

  private EnchantmentNodeData(String enchantmentId, int level) {
    this.enchantmentId = enchantmentId;
    this.level = level;
  }

  public static NodeData<EnchantmentNodeData> create(String enchantmentId, int level) {
    return new NodeData<>(TYPE, new EnchantmentNodeData(enchantmentId, level));
  }

  public String enchantmentId() {
    return enchantmentId;
  }

  public int level() {
    return level;
  }
}
