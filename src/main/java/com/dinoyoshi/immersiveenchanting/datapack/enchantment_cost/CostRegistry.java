package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.Cost;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.CostData;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.CostHolder;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.CostParser;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.CostStreams;
import io.netty.buffer.ByteBuf;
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
import java.util.Random;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;

/** The resolved costs for every enchantment and the three special entries. */
public final class CostRegistry {

  public static final String ENCHANTING_FUELS = "immersiveenchanting:enchanting_fuels";
  public static final String REPLICATE = "immersiveenchanting:replicate";
  public static final String TRANSMUTE = "immersiveenchanting:transmute";

  private static final List<String> SPECIALS =
      Arrays.asList(ENCHANTING_FUELS, REPLICATE, TRANSMUTE);
  private static final String FOLDER = "enchantment_costs/";
  private static final String JSON = ".json";

  private static volatile CostRegistry server = empty();
  private static volatile CostRegistry client = empty();

  private final Map<String, CostData> costs;
  private final List<String> problems;
  private final boolean unrecognised;

  private CostRegistry(Map<String, CostData> costs, List<String> problems, boolean unrecognised) {
    this.costs = costs;
    this.problems = problems;
    this.unrecognised = unrecognised;
  }

  private static CostRegistry empty() {
    return new CostRegistry(
        new HashMap<String, CostData>(), Collections.<String>emptyList(), false);
  }

  public static CostRegistry server() {
    return server;
  }

  static void setServer(CostRegistry registry) {
    server = registry;
  }

  /** The copy the client reads, sent by the server at login. Empty until then. */
  public static CostRegistry client() {
    return client;
  }

  public static void setClient(CostRegistry registry) {
    client = registry;
  }

  public static void clearClient() {
    client = empty();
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
    boolean unrecognised = false;
    for (Map.Entry<String, String> entry : new TreeMap<>(defaults).entrySet()) {
      unrecognised |=
          !parseInto(costs, problems, entry.getKey(), entry.getValue(), items, enchantments);
    }
    if (overrides != null && Files.isDirectory(overrides)) {
      Map<String, String> files = readOverrides(overrides, problems);
      for (Map.Entry<String, String> entry : files.entrySet()) {
        unrecognised |=
            !parseInto(costs, problems, entry.getKey(), entry.getValue(), items, enchantments);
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
    return new CostRegistry(costs, problems, unrecognised);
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

  /** Whether the tree shows this entry: hidden only when its registered entry is disabled. */
  public boolean isShown(String id) {
    return !isRegistered(id) || get(id).enabled();
  }

  /** Whether some cost file names a file that is not an enchantment or a special entry. */
  public boolean hasUnrecognised() {
    return unrecognised;
  }

  /** The ids of the enabled enchantments, sorted. The special entries are left out. */
  public List<String> enabledEnchantments() {
    List<String> ids = new ArrayList<>();
    for (Map.Entry<String, CostData> entry : new TreeMap<>(costs).entrySet()) {
      if (!SPECIALS.contains(entry.getKey()) && entry.getValue().enabled()) {
        ids.add(entry.getKey());
      }
    }
    return ids;
  }

  /**
   * The registered ids that are not enabled, sorted: switched off in their cost file, or with no
   * cost file at all.
   */
  public List<String> disabledEnchantments(Collection<String> registered) {
    List<String> ids = new ArrayList<>();
    for (String id : new TreeSet<>(registered)) {
      CostData data = costs.get(id);
      if (data == null || !data.enabled()) {
        ids.add(id);
      }
    }
    return ids;
  }

  /** A random enabled enchantment id drawn from the given source, or null when none is enabled. */
  @Nullable
  public String randomEnabledEnchantment(Random random) {
    List<String> ids = enabledEnchantments();
    return ids.isEmpty() ? null : ids.get(random.nextInt(ids.size()));
  }

  /** Writes the registry in full: the unrecognised flag, then every id with its cost. */
  public void write(ByteBuf buf) {
    buf.writeBoolean(unrecognised);
    Map<String, CostData> sorted = new TreeMap<>(costs);
    buf.writeInt(sorted.size());
    for (Map.Entry<String, CostData> entry : sorted.entrySet()) {
      CostStreams.writeString(buf, entry.getKey());
      CostStreams.writeCostData(buf, entry.getValue());
    }
  }

  /** Reads a registry written by {@link #write}. Its problem list is empty. */
  public static CostRegistry read(ByteBuf buf) {
    boolean unrecognised = buf.readBoolean();
    int size = buf.readInt();
    Map<String, CostData> costs = new HashMap<>();
    for (int i = 0; i < size; i++) {
      String id = CostStreams.readString(buf);
      costs.put(id, CostStreams.readCostData(buf));
    }
    return new CostRegistry(costs, Collections.<String>emptyList(), unrecognised);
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

  /** Returns false when the file names no enchantment or special entry. */
  private static boolean parseInto(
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
      return false;
    }
    String id = key.substring(0, slash) + ":" + key.substring(slash + 1);
    if (!SPECIALS.contains(id) && !enchantments.contains(id)) {
      problems.add(file + ": " + id + " is not recognised as an enchantment");
      return false;
    }
    try {
      costs.put(id, CostParser.parse(text, items));
    } catch (IllegalArgumentException e) {
      problems.add(file + ": " + e.getMessage());
    }
    return true;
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
