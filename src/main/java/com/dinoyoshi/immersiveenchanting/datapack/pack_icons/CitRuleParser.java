package com.dinoyoshi.immersiveenchanting.datapack.pack_icons;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.util.ResourceLocation;

/** Reads one CIT rule file for enchanted books, in the forms OptiFine documents. */
final class CitRuleParser {

  private static final Set<String> KEYS =
      new HashSet<>(
          Arrays.asList(
              "type",
              "items",
              "enchantments",
              "enchantmentIDs",
              "enchantmentLevels",
              "weight",
              "texture"));
  private static final Pattern DIGITS = Pattern.compile("\\d+");
  private static final Pattern LEVEL = Pattern.compile("(\\d+)(-(\\d*))?");
  private static final String MINECRAFT = "minecraft";
  private static final String ASSETS = "assets/minecraft/";
  private static final String OPTIFINE_ROOT = "assets/minecraft/optifine/";
  private static final String MCPATCHER_ROOT = "assets/minecraft/mcpatcher/";

  private CitRuleParser() {}

  /**
   * The rule in the file, or empty when the file asks for anything this version does not read. The
   * path is the rule file's path inside its pack.
   */
  static Optional<CitRule> parse(String path, String text) {
    Properties properties = new Properties();
    try {
      properties.load(new StringReader(text));
    } catch (IOException e) {
      return Optional.empty();
    }
    if (!KEYS.containsAll(properties.stringPropertyNames())) {
      return Optional.empty();
    }
    String type = properties.getProperty("type");
    if (type != null && !"item".equals(type.trim())) {
      return Optional.empty();
    }
    List<String> items = tokens(properties.getProperty("items"));
    if (!items.contains("enchanted_book") && !items.contains("minecraft:enchanted_book")) {
      return Optional.empty();
    }
    List<String> enchantments = tokens(properties.getProperty("enchantments"));
    enchantments.addAll(tokens(properties.getProperty("enchantmentIDs")));
    if (enchantments.isEmpty()) {
      return Optional.empty();
    }
    List<String> ids = new ArrayList<>();
    List<Integer> numericIds = new ArrayList<>();
    for (String token : enchantments) {
      if (DIGITS.matcher(token).matches()) {
        Integer numericId = integer(token);
        if (numericId == null) {
          return Optional.empty();
        }
        numericIds.add(numericId);
      } else {
        ids.add(token.contains(":") ? token : MINECRAFT + ":" + token);
      }
    }
    List<CitRule.LevelRange> levels = new ArrayList<>();
    if (properties.containsKey("enchantmentLevels")) {
      List<String> tokens = tokens(properties.getProperty("enchantmentLevels"));
      if (tokens.isEmpty()) {
        return Optional.empty();
      }
      for (String token : tokens) {
        CitRule.LevelRange range = levelRange(token);
        if (range == null) {
          return Optional.empty();
        }
        levels.add(range);
      }
    }
    int weight = 0;
    if (properties.containsKey("weight")) {
      Integer value = integer(properties.getProperty("weight").trim());
      if (value == null) {
        return Optional.empty();
      }
      weight = value;
    }
    ResourceLocation texture = texture(path, properties.getProperty("texture"));
    if (texture == null) {
      return Optional.empty();
    }
    return Optional.of(new CitRule(ids, numericIds, levels, weight, texture));
  }

  private static List<String> tokens(String value) {
    List<String> tokens = new ArrayList<>();
    if (value != null && !value.trim().isEmpty()) {
      tokens.addAll(Arrays.asList(value.trim().split("\\s+")));
    }
    return tokens;
  }

  private static Integer integer(String text) {
    try {
      return Integer.valueOf(text);
    } catch (NumberFormatException e) {
      return null;
    }
  }

  /** The levels of one token: n, a-b or a-. Null when the token is none of these. */
  private static CitRule.LevelRange levelRange(String token) {
    Matcher matcher = LEVEL.matcher(token);
    if (!matcher.matches()) {
      return null;
    }
    Integer min = integer(matcher.group(1));
    Integer max;
    if (matcher.group(2) == null) {
      max = min;
    } else if (matcher.group(3).isEmpty()) {
      max = Integer.MAX_VALUE;
    } else {
      max = integer(matcher.group(3));
    }
    if (min == null || max == null || min < 1 || min > max) {
      return null;
    }
    return new CitRule.LevelRange(min, max);
  }

  /**
   * The texture the rule names, with .png added. Null when the value is empty or not a valid
   * location.
   */
  private static ResourceLocation texture(String path, String value) {
    String folder = path.substring(0, path.lastIndexOf('/') + 1);
    String name = path.substring(folder.length()).replaceFirst("\\.properties$", "");
    String root = path.startsWith(OPTIFINE_ROOT) ? OPTIFINE_ROOT : MCPATCHER_ROOT;
    String target;
    if (value == null) {
      target = folder + name;
    } else {
      String trimmed = value.trim();
      if (trimmed.isEmpty()) {
        return null;
      } else if (trimmed.contains(":")) {
        target = trimmed;
      } else if (trimmed.startsWith("./")) {
        target = folder + trimmed.substring(2);
      } else if (trimmed.startsWith("~/")) {
        target = root + trimmed.substring(2);
      } else if (trimmed.contains("/")) {
        target = ASSETS + trimmed;
      } else {
        target = folder + trimmed;
      }
    }
    if (!target.endsWith(".png")) {
      target += ".png";
    }
    try {
      if (target.contains(":")) {
        return new ResourceLocation(target);
      }
      return new ResourceLocation(MINECRAFT, target.substring(ASSETS.length()));
    } catch (RuntimeException e) {
      return null;
    }
  }
}
