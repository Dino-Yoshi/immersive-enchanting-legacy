package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Writes stub cost files: every level costs one air and no experience, so a pack maker can copy
 * them into the config folder and edit them.
 */
public final class StubCostFiles {

  private static final int FUEL_LEVELS = 5;
  private static final int ONE_LEVEL = 1;

  private StubCostFiles() {}

  /**
   * Deletes the folder, then writes one stub per enchantment id, with one level per max level, and
   * the three special entries. The files sit directly under the folder, in namespace folders.
   */
  public static void write(Path folder, Map<String, Integer> maxLevels) throws IOException {
    delete(folder);
    Files.createDirectories(folder);
    for (Map.Entry<String, Integer> entry : new TreeMap<>(maxLevels).entrySet()) {
      writeStub(folder, entry.getKey(), entry.getValue());
    }
    writeStub(folder, CostRegistry.ENCHANTING_FUELS, FUEL_LEVELS);
    writeStub(folder, CostRegistry.REPLICATE, ONE_LEVEL);
    writeStub(folder, CostRegistry.TRANSMUTE, ONE_LEVEL);
  }

  private static void writeStub(Path folder, String id, int levels) throws IOException {
    int colon = id.indexOf(':');
    Path file = folder.resolve(id.substring(0, colon)).resolve(id.substring(colon + 1) + ".json");
    Files.createDirectories(file.getParent());
    Files.write(file, stub(levels).getBytes(StandardCharsets.UTF_8));
  }

  private static String stub(int levels) {
    JsonObject byLevel = new JsonObject();
    for (int level = 1; level <= levels; level++) {
      JsonObject itemCost = new JsonObject();
      itemCost.addProperty("item", "minecraft:air");
      itemCost.addProperty("count", 1);
      JsonObject option = new JsonObject();
      option.add("item_cost", itemCost);
      option.addProperty("xp_levels", 0);
      JsonArray options = new JsonArray();
      options.add(option);
      byLevel.add(String.valueOf(level), options);
    }
    JsonObject file = new JsonObject();
    file.addProperty("enabled", true);
    file.add("levels", byLevel);
    return new GsonBuilder().setPrettyPrinting().create().toJson(file) + "\n";
  }

  private static void delete(Path folder) throws IOException {
    if (!Files.exists(folder)) {
      return;
    }
    List<Path> paths;
    try (Stream<Path> walk = Files.walk(folder)) {
      paths = walk.sorted(Comparator.reverseOrder()).collect(Collectors.toList());
    }
    for (Path path : paths) {
      Files.delete(path);
    }
  }
}
