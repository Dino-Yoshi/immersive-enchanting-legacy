package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.Cost;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.CostData;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.CostHolder;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.CostParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** The resolved costs for every enchantment and the three special entries. */
public final class CostRegistry {

  public static final String ENCHANTING_FUELS = "immersiveenchanting:enchanting_fuels";
  public static final String REPLICATE = "immersiveenchanting:replicate";
  public static final String TRANSMUTE = "immersiveenchanting:transmute";

  private static final List<String> SPECIALS =
      Arrays.asList(ENCHANTING_FUELS, REPLICATE, TRANSMUTE);
  private static final String FOLDER = "enchantment_costs/";
  private static final String JSON = ".json";

  private static volatile CostRegistry server =
      new CostRegistry(new HashMap<String, CostData>(), Collections.<String>emptyList());

  private final Map<String, CostData> costs;
  private final List<String> problems;

  private CostRegistry(Map<String, CostData> costs, List<String> problems) {
    this.costs = costs;
    this.problems = problems;
  }

  public static CostRegistry server() {
    return server;
  }

  static void setServer(CostRegistry registry) {
    server = registry;
  }

  /**
   * Builds the registry from the default files, then the override files in {@code overrides} (which
   * may be null or missing). Map keys are paths without ".json", such as {@code
   * minecraft/sharpness}.
   */
  public static CostRegistry load(
      Map<String, String> defaults,
      Path overrides,
      ItemLookup items,
      Collection<String> enchantments) {
    List<String> problems = new ArrayList<>();
    Map<String, CostData> costs = new HashMap<>();
    for (Map.Entry<String, String> entry : new TreeMap<>(defaults).entrySet()) {
      parseInto(costs, problems, entry.getKey(), entry.getValue(), items, enchantments);
    }
    if (overrides != null && Files.isDirectory(overrides)) {
      Map<String, String> files = readOverrides(overrides, problems);
      for (Map.Entry<String, String> entry : files.entrySet()) {
        parseInto(costs, problems, entry.getKey(), entry.getValue(), items, enchantments);
      }
    }
    for (String enchantment : enchantments) {
      if (!costs.containsKey(enchantment)) {
        String file = FOLDER + enchantment.replace(':', '/') + JSON;
        problems.add(file + " is missing: no cost file for " + enchantment);
      }
    }
    if (!costs.containsKey(ENCHANTING_FUELS)) {
      problems.add(
          FOLDER
              + "immersiveenchanting/enchanting_fuels.json is missing. "
              + "Please add this file to config/immersiveenchanting/enchantment_costs.");
    }
    if (!costs.containsKey(REPLICATE)) {
      problems.add(
          FOLDER
              + "immersiveenchanting/replicate.json is missing. "
              + "Please add this file to config/immersiveenchanting/enchantment_costs.");
    }
    if (!costs.containsKey(TRANSMUTE)) {
      problems.add(
          FOLDER
              + "immersiveenchanting/transmute.json is missing. "
              + "Please add this file to config/immersiveenchanting/enchantment_costs.");
    }
    return new CostRegistry(costs, problems);
  }

  /** The cost of an enchantment or special entry, or CostData.EMPTY when there is none. */
  public CostData get(String id) {
    CostData data = costs.get(id);
    return data != null ? data : CostData.EMPTY;
  }

  /** Whether the stack is an enchanting fuel at any level, ignoring its count. */
  public boolean isEnchantingFuel(StackView stack) {
    for (Cost cost : get(ENCHANTING_FUELS).levelCosts().getAllLevels()) {
      if (cost.itemCost().matchesKind(stack)) {
        return true;
      }
    }
    return false;
  }

  public boolean isRegistered(String id) {
    return costs.containsKey(id);
  }

  /** Every problem found while loading, each naming its file. */
  public List<String> problems() {
    return Collections.unmodifiableList(problems);
  }

  /**
   * Takes the cost and fuel for one level if they pay for it. The first accepted option of each is
   * taken and its experience levels are removed. Nothing is taken when either is refused. Creative
   * players pay nothing.
   */
  public boolean pay(String costId, int level, StackView cost, StackView fuel, Payer player) {
    if (player.creative()) {
      return true;
    }
    CostHolder costOptions = get(costId).levelCosts().getLevel(level);
    CostHolder fuelOptions = get(ENCHANTING_FUELS).levelCosts().getLevel(level);
    Cost chosenCost = costOptions.firstAccepted(cost, player.experienceLevel());
    Cost chosenFuel = fuelOptions.firstAccepted(fuel, player.experienceLevel());
    if (chosenCost == null || chosenFuel == null) {
      return false;
    }
    chosenCost.itemCost().tryConsume(cost);
    chosenFuel.itemCost().tryConsume(fuel);
    player.addExperienceLevels(-chosenCost.xpLevels());
    return true;
  }

  private static void parseInto(
      Map<String, CostData> costs,
      List<String> problems,
      String key,
      String text,
      ItemLookup items,
      Collection<String> enchantments) {
    String file = FOLDER + key + JSON;
    int slash = key.indexOf('/');
    if (slash <= 0) {
      problems.add(file + " must sit in a namespace folder, such as minecraft/sharpness.json");
      return;
    }
    String id = key.substring(0, slash) + ":" + key.substring(slash + 1);
    if (!SPECIALS.contains(id) && !enchantments.contains(id)) {
      problems.add(file + ": " + id + " is not recognised as an enchantment");
      return;
    }
    try {
      costs.put(id, CostParser.parse(text, items));
    } catch (IllegalArgumentException e) {
      problems.add(file + ": " + e.getMessage());
    }
  }

  private static Map<String, String> readOverrides(Path root, List<String> problems) {
    Map<String, String> files = new TreeMap<>();
    try (Stream<Path> paths = Files.walk(root)) {
      for (Path path : paths.filter(Files::isRegularFile).collect(Collectors.toList())) {
        String relative = root.relativize(path).toString().replace('\\', '/');
        if (!relative.endsWith(JSON)) {
          continue;
        }
        String key = relative.substring(0, relative.length() - JSON.length());
        try {
          files.put(key, new String(Files.readAllBytes(path), StandardCharsets.UTF_8));
        } catch (IOException e) {
          problems.add(FOLDER + relative + " could not be read: " + e.getMessage());
        }
      }
    } catch (IOException e) {
      problems.add(FOLDER + " could not be read: " + e.getMessage());
    }
    return files;
  }
}
