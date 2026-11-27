package com.dinoyoshi.immersiveenchanting.datapack.pack_icons;

import java.io.IOException;
import java.io.StringReader;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Properties;
import java.util.Set;
import net.minecraft.util.ResourceLocation;

/** Reads one CIT rule file for enchanted books, in the shape RLEB uses. */
final class CitRuleParser {

  private static final Set<String> KEYS =
      new HashSet<>(
          Arrays.asList("type", "items", "enchantmentIDs", "enchantmentLevels", "texture"));

  private CitRuleParser() {}

  /**
   * The rule in the file, or empty when the file asks for anything this version does not read. Only
   * the five keys of the enchanted book rule are accepted, and each in one form.
   */
  static Optional<CitRule> parse(String path, String text) {
    Properties properties = new Properties();
    try {
      properties.load(new StringReader(text));
    } catch (IOException e) {
      return Optional.empty();
    }
    if (!KEYS.containsAll(properties.stringPropertyNames())
        || !"item".equals(properties.getProperty("type"))
        || !"enchanted_book".equals(properties.getProperty("items"))) {
      return Optional.empty();
    }
    String enchantment = properties.getProperty("enchantmentIDs", "").trim();
    OptionalInt level = level(properties.getProperty("enchantmentLevels"));
    ResourceLocation texture = texture(properties.getProperty("texture"));
    if (!enchantment.matches("[^\\s:]+:\\S+") || level == null || texture == null) {
      return Optional.empty();
    }
    return Optional.of(new CitRule(enchantment, level, texture, path));
  }

  /** The level, empty when the key is absent, or null when it is not one positive number. */
  private static OptionalInt level(String value) {
    if (value == null) {
      return OptionalInt.empty();
    }
    try {
      int level = Integer.parseInt(value.trim());
      return level > 0 ? OptionalInt.of(level) : null;
    } catch (NumberFormatException e) {
      return null;
    }
  }

  /** The texture at minecraft:path with .png added, or null when the path is not one. */
  private static ResourceLocation texture(String value) {
    if (value == null || !value.contains("/")) {
      return null;
    }
    String path = value.trim().endsWith(".png") ? value.trim() : value.trim() + ".png";
    try {
      return new ResourceLocation("minecraft", path);
    } catch (RuntimeException e) {
      return null;
    }
  }
}
