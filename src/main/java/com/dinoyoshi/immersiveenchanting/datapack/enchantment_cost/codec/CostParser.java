package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.ItemLookup;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Reads one cost file in upstream's format. Throws IllegalArgumentException with the problem. */
public final class CostParser {

  private CostParser() {}

  public static CostData parse(String json, ItemLookup items) {
    JsonElement root;
    try {
      root = new JsonParser().parse(json);
    } catch (JsonParseException e) {
      throw new IllegalArgumentException("is not valid JSON");
    }
    if (root == null || !root.isJsonObject()) {
      throw new IllegalArgumentException("must be a JSON object");
    }
    JsonObject file = root.getAsJsonObject();
    boolean enabled = true;
    if (file.has("enabled")) {
      enabled = bool(file.get("enabled"), "enabled");
    }
    if (!file.has("levels") || !file.get("levels").isJsonObject()) {
      throw new IllegalArgumentException("needs a 'levels' object");
    }
    JsonObject levels = file.getAsJsonObject("levels");
    if (levels.entrySet().isEmpty()) {
      throw new IllegalArgumentException("has no levels");
    }
    Map<Integer, CostHolder> map = new HashMap<>();
    for (Map.Entry<String, JsonElement> entry : levels.entrySet()) {
      int level = level(entry.getKey());
      map.put(level, options(level, entry.getValue(), items));
    }
    return new CostData(enabled, new CostLevels(map));
  }

  private static int level(String key) {
    try {
      int level = Integer.parseInt(key);
      if (level >= 1) {
        return level;
      }
    } catch (NumberFormatException e) {
      // reported below
    }
    throw new IllegalArgumentException("level '" + key + "' is not a level number from 1");
  }

  private static CostHolder options(int level, JsonElement value, ItemLookup items) {
    if (!value.isJsonArray() || value.getAsJsonArray().size() == 0) {
      throw new IllegalArgumentException("level " + level + " has no options");
    }
    List<Cost> costs = new ArrayList<>();
    for (JsonElement option : value.getAsJsonArray()) {
      costs.add(option(level, option, items));
    }
    return new CostHolder(costs);
  }

  private static Cost option(int level, JsonElement element, ItemLookup items) {
    if (!element.isJsonObject() || !element.getAsJsonObject().has("item_cost")) {
      throw new IllegalArgumentException("level " + level + " has an option without 'item_cost'");
    }
    JsonObject option = element.getAsJsonObject();
    int xp = 0;
    if (option.has("xp_levels")) {
      xp = nonNegative(option.get("xp_levels"), "xp_levels");
    }
    return new Cost(itemCost(level, option.getAsJsonObject("item_cost"), items), xp);
  }

  private static ItemCost itemCost(int level, JsonObject cost, ItemLookup items) {
    if (cost.has("components")) {
      throw new IllegalArgumentException(
          "level " + level + " uses 'components', which are not supported");
    }
    int present = 0;
    for (String key : new String[] {"item", "items", "tag"}) {
      if (cost.has(key)) {
        present++;
      }
    }
    if (present != 1) {
      throw new IllegalArgumentException(
          "level " + level + ": Exactly one of 'item', 'items', or 'tag' must be present");
    }
    int count = 1;
    if (cost.has("count")) {
      count = nonNegative(cost.get("count"), "count");
    }
    if (cost.has("tag")) {
      String tag = string(cost.get("tag"), "tag");
      if (!items.hasOreName(tag)) {
        throw new IllegalArgumentException("tag '" + tag + "' is not in the ore dictionary");
      }
      return ItemCost.ofTag(tag, count);
    }
    List<ItemRef> refs = new ArrayList<>();
    if (cost.has("item")) {
      refs.add(item(string(cost.get("item"), "item"), items));
    } else {
      if (!cost.has("items")
          || !cost.get("items").isJsonArray()
          || cost.getAsJsonArray("items").size() == 0) {
        throw new IllegalArgumentException("level " + level + " needs a non-empty 'items' list");
      }
      for (JsonElement element : cost.getAsJsonArray("items")) {
        refs.add(item(string(element, "items"), items));
      }
    }
    return ItemCost.ofItems(refs, count);
  }

  private static ItemRef item(String text, ItemLookup items) {
    ItemRef ref = ItemRef.parse(text);
    if (!items.hasItem(ref.id())) {
      throw new IllegalArgumentException("item '" + ref.id() + "' does not exist in this game");
    }
    return ref;
  }

  private static boolean bool(JsonElement value, String key) {
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
      throw new IllegalArgumentException("'" + key + "' must be true or false");
    }
    return value.getAsBoolean();
  }

  private static String string(JsonElement value, String key) {
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
      throw new IllegalArgumentException("'" + key + "' must be text");
    }
    return value.getAsString();
  }

  private static int nonNegative(JsonElement value, String key) {
    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
      throw new IllegalArgumentException("'" + key + "' must be a number");
    }
    int number = value.getAsInt();
    if (number < 0) {
      throw new IllegalArgumentException("'" + key + "' cannot be negative");
    }
    return number;
  }
}
