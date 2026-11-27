package com.dinoyoshi.immersiveenchanting.datapack.pack_icons;

import java.util.OptionalInt;
import net.minecraft.util.ResourceLocation;

/**
 * One CIT rule: the picture a resource pack gives an enchantment's book at one level or every
 * level.
 */
final class CitRule {

  private final String enchantmentId;
  private final OptionalInt level;
  private final ResourceLocation texture;
  private final String path;

  CitRule(String enchantmentId, OptionalInt level, ResourceLocation texture, String path) {
    this.enchantmentId = enchantmentId;
    this.level = level;
    this.texture = texture;
    this.path = path;
  }

  String enchantmentId() {
    return enchantmentId;
  }

  /** The level the rule is for, or empty when it is for every level. */
  OptionalInt level() {
    return level;
  }

  ResourceLocation texture() {
    return texture;
  }

  String path() {
    return path;
  }
}
