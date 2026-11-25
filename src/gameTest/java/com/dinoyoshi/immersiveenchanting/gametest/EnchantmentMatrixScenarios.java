package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostDefaults;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.ItemLookup;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.Cost;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.CostData;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.ItemCost;
import com.dinoyoshi.immersiveenchanting.datapack.node_sounds.NodeSound;
import com.dinoyoshi.immersiveenchanting.datapack.node_sounds.NodeSoundMap;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import com.dinoyoshi.immersiveenchanting.networking.EnchantPacket;
import com.dinoyoshi.immersiveenchanting.networking.ModPackets;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.oredict.OreDictionary;

/**
 * Scenarios that check every enabled enchantment against the cost files and the node sounds, and
 * buy every level of each one at a real table: the enchantment and level on the item, what was
 * consumed, and the sound heard.
 */
final class EnchantmentMatrixScenarios {

  private static final String DIR_PROPERTY = "immersiveenchanting.gameTestDir";
  private static final String DEFAULT_DIR = "build/game-tests";
  private static final String TABLE_SOUND = "minecraft:block.enchantment_table.use";
  private static final String BEACON_SOUND = "immersiveenchanting:block.beacon.power_select";
  private static final int LAPIS = 20;

  /** Items a survival player cannot obtain, so a cost that asks for one cannot be paid. */
  private static final Set<String> CREATIVE_ONLY =
      new HashSet<>(
          Arrays.asList(
              "minecraft:bedrock",
              "minecraft:barrier",
              "minecraft:command_block",
              "minecraft:chain_command_block",
              "minecraft:repeating_command_block",
              "minecraft:structure_block",
              "minecraft:structure_void",
              "minecraft:mob_spawner",
              "minecraft:monster_egg",
              "minecraft:farmland",
              "minecraft:air"));

  /** A tool, and the enchantments it is the first in the list to take. */
  private static final class Group {
    final String name;
    final String itemId;
    final Item item;

    Group(String name, String itemId, Item item) {
      this.name = name;
      this.itemId = itemId;
      this.item = item;
    }
  }

  /** In the order that decides which group buys an enchantment that several tools take. */
  private static final List<Group> GROUPS =
      Arrays.asList(
          new Group("sword", "minecraft:diamond_sword", Items.DIAMOND_SWORD),
          new Group("bow", "minecraft:bow", Items.BOW),
          new Group("pickaxe", "minecraft:diamond_pickaxe", Items.DIAMOND_PICKAXE),
          new Group("rod", "minecraft:fishing_rod", Items.FISHING_ROD),
          new Group("helmet", "minecraft:diamond_helmet", Items.DIAMOND_HELMET),
          new Group("boots", "minecraft:diamond_boots", Items.DIAMOND_BOOTS));

  /** Every tool the matrix and the branch check know, with its id. */
  private static final Map<String, Item> TOOLS = tools();

  private EnchantmentMatrixScenarios() {}

  private static Map<String, Item> tools() {
    Map<String, Item> tools = new LinkedHashMap<>();
    tools.put("minecraft:diamond_sword", Items.DIAMOND_SWORD);
    tools.put("minecraft:bow", Items.BOW);
    tools.put("minecraft:diamond_pickaxe", Items.DIAMOND_PICKAXE);
    tools.put("minecraft:diamond_axe", Items.DIAMOND_AXE);
    tools.put("minecraft:diamond_shovel", Items.DIAMOND_SHOVEL);
    tools.put("minecraft:diamond_hoe", Items.DIAMOND_HOE);
    tools.put("minecraft:shears", Items.SHEARS);
    tools.put("minecraft:fishing_rod", Items.FISHING_ROD);
    tools.put("minecraft:flint_and_steel", Items.FLINT_AND_STEEL);
    tools.put("minecraft:shield", Items.SHIELD);
    tools.put("minecraft:elytra", Items.ELYTRA);
    tools.put("minecraft:diamond_helmet", Items.DIAMOND_HELMET);
    tools.put("minecraft:diamond_chestplate", Items.DIAMOND_CHESTPLATE);
    tools.put("minecraft:diamond_leggings", Items.DIAMOND_LEGGINGS);
    tools.put("minecraft:diamond_boots", Items.DIAMOND_BOOTS);
    return tools;
  }

  static List<Scenario> all() {
    List<Scenario> scenarios = new ArrayList<>();
    scenarios.add(new Scenario("enchantment-matrix", EnchantmentMatrixScenarios::matrix));
    scenarios.add(new Scenario("enchantment-branches", EnchantmentMatrixScenarios::branches));
    for (int i = 0; i < GROUPS.size(); i++) {
      final int index = i;
      scenarios.add(new Scenario("enchant-all-" + GROUPS.get(i).name, h -> enchantGroup(h, index)));
    }
    List<Map.Entry<String, Item>> tools = new ArrayList<>(TOOLS.entrySet());
    int per = (tools.size() + 2) / 3;
    for (int part = 0; part < 3; part++) {
      final int index = part;
      final List<Map.Entry<String, Item>> slice =
          tools.subList(part * per, Math.min(tools.size(), (part + 1) * per));
      scenarios.add(
          new Scenario("enchant-other-tools-" + (part + 1), h -> enchantOthers(h, index, slice)));
    }
    scenarios.add(new Scenario("enchant-book-direct", EnchantmentMatrixScenarios::bookDirect));
    return scenarios;
  }

  // The matrix.

  /**
   * Checks every registered enchantment against the cost files and node sounds, and writes the
   * enchantment x tool x level x cost x sound table.
   */
  private static String matrix(Harness h) throws Exception {
    h.awaitUntil(
        "the client to receive the cost registry",
        false,
        () -> CostRegistry.client().isRegistered(CostRegistry.ENCHANTING_FUELS),
        400);
    List<String> problems = new ArrayList<>();
    String table = h.onClient(() -> buildMatrix(problems));
    File file = new File(System.getProperty(DIR_PROPERTY, DEFAULT_DIR), "enchantment-matrix.md");
    try {
      if (file.getParentFile() != null) {
        file.getParentFile().mkdirs();
      }
      Files.write(file.toPath(), table.getBytes(StandardCharsets.UTF_8));
    } catch (IOException e) {
      problems.add("could not write " + file + ": " + e.getMessage());
    }
    h.check(problems.isEmpty(), String.join("; ", problems));
    int enabled = h.onClient(() -> CostRegistry.client().enabledEnchantments().size());
    return enabled + " enabled enchantments have costs, node sounds and a tool; table in " + file;
  }

  private static String buildMatrix(List<String> problems) {
    CostRegistry registry = shippedCosts(problems);
    NodeSoundMap sounds = NodeSoundMap.bundled();
    Set<String> enabled = new TreeSet<>(registry.enabledEnchantments());
    StringBuilder out = new StringBuilder();
    out.append("# Enchantment matrix\n\n");
    out.append(
        "Generated by the `enchantment-matrix` game test from the enchantment registry, the cost"
            + " files and `node_sounds.json`. Do not edit by hand.\n\n");
    out.append(
        "Enchant sound: `block.enchantment_table.use` for every level but the last, and the"
            + " beacon power-select sound for the top level.\n\n");
    out.append("| Enchantment | Tools | Levels | Costs (material + lapis) | Hover sound |\n");
    out.append("|---|---|---|---|---|\n");

    List<String> registered = new ArrayList<>();
    for (ResourceLocation key : Enchantment.REGISTRY.getKeys()) {
      // SME is a test-only mod with no shipped costs.
      if (!Scenarios.isTestMod(key.toString())) {
        registered.add(key.toString());
      }
    }
    java.util.Collections.sort(registered);
    CostData fuels = registry.get(CostRegistry.ENCHANTING_FUELS);
    for (String id : registered) {
      Enchantment enchantment = Enchantment.REGISTRY.getObject(new ResourceLocation(id));
      if (!registry.isRegistered(id)) {
        problems.add(id + " has no cost file");
        continue;
      }
      CostData data = registry.get(id);
      if (!enabled.contains(id)) {
        out.append("| ").append(id).append(" | disabled | | | |\n");
        continue;
      }
      List<String> toolNames = new ArrayList<>();
      for (Map.Entry<String, Item> tool : TOOLS.entrySet()) {
        if (enchantment.canApply(new ItemStack(tool.getValue()))) {
          toolNames.add(tool.getKey().substring("minecraft:".length()));
        }
      }
      if (toolNames.isEmpty()) {
        problems.add(id + " applies to none of the known tools");
      }
      boolean owned = false;
      for (Group group : GROUPS) {
        owned |= enchantment.canApply(new ItemStack(group.item));
      }
      if (!owned) {
        problems.add(id + " has no group to buy it in");
      }

      int max = data.levelCosts().maxLevel();
      if (max != enchantment.getMaxLevel()) {
        problems.add(
            id
                + " costs go to "
                + max
                + " but the enchantment goes to "
                + enchantment.getMaxLevel());
      }
      StringBuilder costs = new StringBuilder();
      for (int level = 1; level <= max; level++) {
        List<Cost> options = data.levelCosts().getLevel(level).costs();
        if (options.isEmpty()) {
          problems.add(id + " has no cost for level " + level);
          continue;
        }
        if (fuels.levelCosts().getLevel(level).costs().isEmpty()) {
          problems.add("there is no fuel for level " + level + " of " + id);
        }
        costs.append(level).append(": ");
        List<String> shown = new ArrayList<>();
        for (Cost cost : options) {
          shown.add(describe(cost, id, level, problems));
        }
        costs.append(String.join(" or ", shown));
        costs.append(" + ").append(describeFuel(fuels, level)).append("<br>");
      }

      NodeSound sound = sounds.get(id);
      String soundName = "none";
      if (sound == null) {
        problems.add(id + " has no node sound");
      } else {
        soundName = sound.sound() + " (vol " + sound.volume() + ", pitch " + sound.pitch() + ")";
        if (!SoundEvent.REGISTRY.containsKey(new ResourceLocation(sound.sound()))) {
          problems.add(id + " node sound " + sound.sound() + " is not a registered sound");
        }
      }
      out.append("| ")
          .append(id)
          .append(" | ")
          .append(String.join(", ", toolNames))
          .append(" | ")
          .append(max)
          .append(" | ")
          .append(costs)
          .append(" | ")
          .append(soundName)
          .append(" |\n");
    }
    for (String id : enabled) {
      if (!registered.contains(id)) {
        problems.add(id + " has a cost file but is not a registered enchantment");
      }
    }
    return out.toString();
  }

  /**
   * The cost files in the jar, without the game test's override, resolved against the game's items
   * and ore names. Any file that does not parse is a problem.
   */
  private static CostRegistry shippedCosts(List<String> problems) {
    List<String> ids = new ArrayList<>();
    for (ResourceLocation key : Enchantment.REGISTRY.getKeys()) {
      ids.add(key.toString());
    }
    try {
      Map<String, String> defaults = CostDefaults.read();
      addTestModCosts(defaults, ids);
      CostRegistry registry =
          CostRegistry.load(
              defaults,
              null,
              new ItemLookup() {
                @Override
                public boolean hasItem(String id) {
                  return Item.REGISTRY.containsKey(new ResourceLocation(id));
                }

                @Override
                public boolean hasOreName(String name) {
                  return OreDictionary.doesOreNameExist(name);
                }
              },
              ids);
      problems.addAll(registry.problems());
      return registry;
    } catch (IOException e) {
      throw new IllegalStateException("the default cost files could not be read", e);
    }
  }

  /** SME is a test-only mod with no shipped costs, so its disabled test cost files stand in. */
  private static void addTestModCosts(Map<String, String> defaults, List<String> ids)
      throws IOException {
    for (String id : ids) {
      if (!Scenarios.isTestMod(id)) {
        continue;
      }
      String name = id.substring(id.indexOf(':') + 1);
      try (InputStream in =
          EnchantmentMatrixScenarios.class
              .getClassLoader()
              .getResourceAsStream("sme-costs/somanyenchantments/" + name + ".json")) {
        if (in == null) {
          throw new IOException("no test cost file for " + id);
        }
        defaults.put(
            "somanyenchantments/" + name, new Scanner(in, "UTF-8").useDelimiter("\\A").next());
      }
    }
  }

  private static String describe(Cost cost, String id, int level, List<String> problems) {
    ItemCost item = cost.itemCost();
    String what;
    if (item.tag() != null) {
      what = item.tag();
      if (OreDictionary.getOres(item.tag()).isEmpty()) {
        problems.add(id + " level " + level + " needs ore " + item.tag() + " which has no items");
      }
    } else {
      List<String> names = new ArrayList<>();
      for (int i = 0; i < item.items().size(); i++) {
        String name = item.items().get(i);
        names.add(name);
        if (!"minecraft:air".equals(name)
            && Item.REGISTRY.getObject(new ResourceLocation(name)) == null) {
          problems.add(id + " level " + level + " needs " + name + " which is not an item");
        }
        if (CREATIVE_ONLY.contains(name) && !"minecraft:air".equals(name)) {
          problems.add(id + " level " + level + " needs " + name + " which survival cannot get");
        }
      }
      what = String.join("/", names);
    }
    String result = item.count() + "x " + what;
    if (cost.xpLevels() > 0) {
      result += " + " + cost.xpLevels() + " levels";
    }
    return result;
  }

  private static String describeFuel(CostData fuels, int level) {
    List<Cost> options = fuels.levelCosts().getLevel(level).costs();
    return options.isEmpty() ? "no fuel" : options.get(0).itemCost().count() + "x lapis";
  }

  // Which branches each tool shows.

  /**
   * For every tool, the table with the ancient-book requirement off shows exactly the enabled
   * enchantments that apply to it.
   */
  private static String branches(Harness h) throws Exception {
    h.onServer(
        () -> {
          ServerConfig.enchantingtable.disableAncientBookRequirement = true;
          return null;
        });
    List<String> problems = new ArrayList<>();
    int checked = 0;
    try {
      int index = 0;
      for (Map.Entry<String, Item> tool : TOOLS.entrySet()) {
        BlockPos table = setUp(h, 2600 + 10 * index++, tool.getKey(), tool.getValue(), 0);
        EnchantingScenariosAccess.open(h, table);
        EnchantScenarios.load(h, tool.getValue(), 0, EnchantScenarios::tool);
        final Item item = tool.getValue();
        Set<String> expected =
            h.onClient(
                () -> {
                  Set<String> ids = new TreeSet<>();
                  for (String id : CostRegistry.client().enabledEnchantments()) {
                    Enchantment e = Enchantment.REGISTRY.getObject(new ResourceLocation(id));
                    if (e != null && e.canApply(new ItemStack(item))) {
                      ids.add(id);
                    }
                  }
                  return ids;
                });
        Set<String> shown = awaitBranches(h, expected);
        if (!shown.equals(expected)) {
          problems.add(tool.getKey() + " shows " + shown + " but should show " + expected);
        }
        checked++;
        EnchantingScenariosAccess.close(h);
      }
    } finally {
      h.onServer(
          () -> {
            ServerConfig.enchantingtable.disableAncientBookRequirement = false;
            return null;
          });
    }
    h.check(problems.isEmpty(), String.join("; ", problems));
    return checked + " tools each show exactly the enchantments that apply to them";
  }

  /** The branches shown once they are the expected ones, or whatever shows after the wait. */
  private static Set<String> awaitBranches(Harness h, Set<String> expected) throws Exception {
    Set<String> shown = null;
    for (int i = 0; i <= 200; i++) {
      shown = h.onClient(EnchantmentMatrixScenarios::branchIds);
      shown.remove(CostRegistry.REPLICATE);
      shown.remove(CostRegistry.TRANSMUTE);
      if (shown.equals(expected)) {
        break;
      }
      h.awaitTicks(1);
    }
    return shown;
  }

  private static Set<String> branchIds() {
    Set<String> ids = new TreeSet<>();
    for (Node node : EnchantScenarios.screen().enchantingTab().branchManager().getAllNodes()) {
      ids.add(node.branchId());
    }
    return ids;
  }

  // Buying every level.

  /** One enchantment on one tool, at one table. Owners buy every level, the rest only level I. */
  private static final class Plan {
    final String toolId;
    final Item tool;
    final String id;
    final int x;
    final boolean owner;

    Plan(String toolId, Item tool, String id, int x, boolean owner) {
      this.toolId = toolId;
      this.tool = tool;
      this.id = id;
      this.x = x;
      this.owner = owner;
    }
  }

  /** The index of the first group whose tool takes the enchantment, or -1. */
  private static int ownerGroup(Enchantment enchantment) {
    for (int i = 0; i < GROUPS.size(); i++) {
      if (enchantment.canApply(new ItemStack(GROUPS.get(i).item))) {
        return i;
      }
    }
    return -1;
  }

  /**
   * Every enabled enchantment this group's tool is the first to take: hovers its node, then buys
   * each level and checks the item, what was consumed and the sound.
   */
  private static String enchantGroup(Harness h, int groupIndex) throws Exception {
    final Group group = GROUPS.get(groupIndex);
    List<Plan> plans = new ArrayList<>();
    for (String id : h.onClient(() -> CostRegistry.client().enabledEnchantments())) {
      Enchantment enchantment = Enchantment.REGISTRY.getObject(new ResourceLocation(id));
      if (ownerGroup(enchantment) == groupIndex) {
        plans.add(
            new Plan(
                group.itemId, group.item, id, 3000 + 500 * groupIndex + 20 * plans.size(), true));
      }
    }
    h.check(!plans.isEmpty(), "the " + group.name + " group buys no enchantment");
    return run(h, plans, "on a " + group.name);
  }

  /**
   * Every enabled enchantment each of these tools takes, except the ones the tool's group already
   * bought in full: level I is bought, and the offered branches are checked.
   */
  private static String enchantOthers(Harness h, int part, List<Map.Entry<String, Item>> tools)
      throws Exception {
    List<Plan> plans = new ArrayList<>();
    for (Map.Entry<String, Item> tool : tools) {
      for (String id : h.onClient(() -> CostRegistry.client().enabledEnchantments())) {
        Enchantment enchantment = Enchantment.REGISTRY.getObject(new ResourceLocation(id));
        if (!enchantment.canApply(new ItemStack(tool.getValue()))) {
          continue;
        }
        int owner = ownerGroup(enchantment);
        boolean owned = owner >= 0 && GROUPS.get(owner).itemId.equals(tool.getKey());
        if (!owned) {
          plans.add(
              new Plan(
                  tool.getKey(),
                  tool.getValue(),
                  id,
                  6000 + 1000 * part + 20 * plans.size(),
                  false));
        }
      }
    }
    h.check(!plans.isEmpty(), "these tools buy no extra enchantment");
    return run(h, plans, "on " + tools.size() + " other tools");
  }

  /** Runs the plans with the shipped costs and the ancient-book requirement off. */
  private static String run(Harness h, List<Plan> plans, String where) throws Exception {
    h.onServer(
        () -> {
          ServerConfig.enchantingtable.disableAncientBookRequirement = true;
          return null;
        });
    CostRegistry savedClient = CostRegistry.client();
    CostRegistry savedServer = CostRegistry.server();
    List<String> failures = new ArrayList<>();
    CostRegistry shipped = shippedCosts(failures);
    h.check(failures.isEmpty(), String.join("; ", failures));
    setServerRegistry(shipped);
    CostRegistry.setClient(shipped);
    int levels = 0;
    try {
      for (Plan plan : plans) {
        try {
          levels += buyAllLevels(h, plan);
        } catch (ScenarioFailed | IllegalStateException e) {
          failures.add(plan.toolId + " " + plan.id + ": " + e.getMessage());
          try {
            EnchantingScenariosAccess.close(h);
          } catch (Exception ignored) {
            // The next table opens regardless.
          }
        }
      }
    } finally {
      setServerRegistry(savedServer);
      CostRegistry.setClient(savedClient);
      h.onServer(
          () -> {
            ServerConfig.enchantingtable.disableAncientBookRequirement = false;
            return null;
          });
    }
    h.check(failures.isEmpty(), String.join(" | ", failures));
    return plans.size() + " enchantments (" + levels + " levels) bought " + where;
  }

  /** The server registry's setter is package-private, so the test reaches it by reflection. */
  private static void setServerRegistry(CostRegistry registry) throws Exception {
    java.lang.reflect.Method setter =
        CostRegistry.class.getDeclaredMethod("setServer", CostRegistry.class);
    setter.setAccessible(true);
    setter.invoke(null, registry);
  }

  /** Hovers the node, then buys every level. Returns how many levels were bought. */
  private static int buyAllLevels(Harness h, Plan plan) throws Exception {
    final String id = plan.id;
    final int x = plan.x;
    Enchantment enchantment = Enchantment.REGISTRY.getObject(new ResourceLocation(id));
    CostData data = h.onClient(() -> CostRegistry.client().get(id));
    final int top = data.levelCosts().maxLevel();
    int max = plan.owner ? top : 1;
    BlockPos table = setUp(h, x, plan.toolId, plan.tool, LAPIS);
    EnchantingScenariosAccess.open(h, table);
    EnchantScenarios.load(h, plan.tool, 0, EnchantScenarios::tool);
    EnchantScenarios.loadLapis(h);
    EnchantScenarios.awaitNode(h, id, 1);

    if (plan.owner) {
      checkHoverSound(h, id);
    }

    for (int level = 1; level <= max; level++) {
      Cost cost = data.levelCosts().getLevel(level).costs().get(0);
      ItemCost item = cost.itemCost();
      boolean free = item.count() == 0;
      Item costItem = null;
      int costMeta = 0;
      if (!free) {
        if (item.tag() != null) {
          ItemStack ore = OreDictionary.getOres(item.tag()).get(0);
          costItem = ore.getItem();
          costMeta = ore.getMetadata();
        } else {
          costItem = Item.REGISTRY.getObject(new ResourceLocation(item.items().get(0)));
          costMeta = item.metas().get(0);
        }
        if (h.onServer(() -> !EnchantScenarios.serverMenu(h).getCostSlot().getStack().isEmpty())) {
          EnchantScenarios.clearToPlayer(h, EnchantScenarios::cost);
        }
        String costId = costItem.getRegistryName().toString();
        EnchantScenarios.give(h, costId, costItem, costMeta, item.count());
        EnchantScenarios.load(h, costItem, costMeta, EnchantScenarios::cost);
      }
      if (level > 1) {
        EnchantScenarios.awaitClientEnchant(h, enchantment, level - 1);
      }
      int fuelBefore = EnchantScenarios.fuelCount(h);
      int costBefore = free ? 0 : EnchantScenarios.costCount(h);
      int fuelCost = fuelFor(h, level);
      SoundRecorder.clear();
      EnchantScenarios.clickNode(h, id, level);
      EnchantScenarios.awaitServerEnchant(h, enchantment, level);
      EnchantScenarios.awaitSound(h, level < top ? TABLE_SOUND : BEACON_SOUND);
      EnchantScenarios.awaitSynced(h);

      String where = id + " " + level + ": ";
      h.check(
          EnchantScenarios.fuelCount(h) == fuelBefore - fuelCost,
          where + "lapis is " + EnchantScenarios.fuelCount(h) + ", not " + (fuelBefore - fuelCost));
      if (!free) {
        h.check(
            EnchantScenarios.costCount(h) == costBefore - item.count(),
            where
                + "material is "
                + EnchantScenarios.costCount(h)
                + ", not "
                + (costBefore - item.count()));
      }
      boolean beacon = false;
      boolean tableSound = false;
      for (SoundRecorder.Played played : SoundRecorder.heard()) {
        beacon |= played.name.equals(BEACON_SOUND);
        tableSound |= played.name.equals(TABLE_SOUND);
      }
      if (level < top) {
        h.check(tableSound && !beacon, where + "wrong enchant sound, heard " + names());
      } else {
        h.check(beacon && !tableSound, where + "the top level should play only the beacon sound");
      }
      if (level == 1) {
        checkClashes(h, plan.tool, enchantment);
      }
    }
    int finalLevel =
        h.onServer(
            () ->
                EnchantmentUtil.getEnchantmentLevel(
                    EnchantScenarios.serverMenu(h).getToolSlot().getStack(), enchantment));
    h.check(finalLevel == max, id + " ended at level " + finalLevel + ", not " + max);
    EnchantingScenariosAccess.close(h);
    return max;
  }

  /**
   * With the enchantment on the item, the table offers every enabled enchantment that applies to
   * the item and does not clash with it, and the enchantment itself.
   */
  private static void checkClashes(Harness h, Item tool, Enchantment bought) throws Exception {
    EnchantScenarios.awaitClientEnchant(h, bought, 1);
    final Set<String> expected =
        h.onClient(
            () -> {
              Set<String> ids = new TreeSet<>();
              for (String id : CostRegistry.client().enabledEnchantments()) {
                Enchantment e = Enchantment.REGISTRY.getObject(new ResourceLocation(id));
                if (e.canApply(new ItemStack(tool))
                    && (e == bought || e.isCompatibleWith(bought))) {
                  ids.add(id);
                }
              }
              return ids;
            });
    Set<String> shown = awaitBranches(h, expected);
    h.check(
        shown.equals(expected),
        bought.getRegistryName() + " I leaves " + shown + " on offer, not " + expected);
  }

  private static int fuelFor(Harness h, int level) throws Exception {
    return h.onClient(
        () ->
            CostRegistry.client()
                .get(CostRegistry.ENCHANTING_FUELS)
                .levelCosts()
                .getLevel(level)
                .costs()
                .get(0)
                .itemCost()
                .count());
  }

  private static String names() {
    List<String> names = new ArrayList<>();
    for (SoundRecorder.Played played : SoundRecorder.heard()) {
      names.add(played.name);
    }
    return names.toString();
  }

  /** Hovering the enchantment's first node plays its mapped sound at the mapped volume. */
  private static void checkHoverSound(Harness h, String id) throws Exception {
    NodeSound want = NodeSoundMap.bundled().get(id);
    h.check(want != null, id + " has no node sound");
    h.onClient(
        () -> {
          EnchantScenarios.panToNode(
              EnchantScenarios.screen(),
              EnchantScenarios.findNode(EnchantScenarios.screen(), id, 1));
          return null;
        });
    NodeScenarios.Snapshot s = NodeScenarios.hover(h, id);
    h.check(id.equals(s.tooltipBranch), id + " hover did not open its tooltip");
    SoundRecorder.Played heard = null;
    for (SoundRecorder.Played played : s.sounds) {
      if (played.name.equals(want.sound())) {
        heard = played;
      }
    }
    h.check(heard != null, id + " hover should play " + want.sound() + ", heard " + names(s));
    h.check(heard.volume == want.volume(), id + " hover volume is " + heard.volume);
    h.check(
        heard.pitch == want.hoverPitch(s.position),
        id + " hover pitch is " + heard.pitch + ", not " + want.hoverPitch(s.position));
  }

  private static String names(NodeScenarios.Snapshot s) {
    List<String> names = new ArrayList<>();
    for (SoundRecorder.Played played : s.sounds) {
      names.add(played.name);
    }
    return names.toString();
  }

  /**
   * A plain book takes any level of any enchantment, paid at that level: each enchantment is bought
   * at its top level, the book turns into an enchanted book storing it, and a second enchantment
   * can then be added.
   */
  private static String bookDirect(Harness h) throws Exception {
    h.onServer(
        () -> {
          ServerConfig.enchantingtable.disableAncientBookRequirement = true;
          return null;
        });
    CostRegistry savedClient = CostRegistry.client();
    CostRegistry savedServer = CostRegistry.server();
    List<String> failures = new ArrayList<>();
    CostRegistry shipped = shippedCosts(failures);
    h.check(failures.isEmpty(), String.join("; ", failures));
    setServerRegistry(shipped);
    CostRegistry.setClient(shipped);
    List<String> ids = new ArrayList<>(shipped.enabledEnchantments());
    try {
      for (int i = 0; i < ids.size(); i++) {
        String id = ids.get(i);
        String second = ids.get((i + 1) % ids.size());
        try {
          bookWith(h, 9000 + 20 * i, id, second);
        } catch (ScenarioFailed | IllegalStateException e) {
          failures.add(id + ": " + e.getMessage());
          try {
            EnchantingScenariosAccess.close(h);
          } catch (Exception ignored) {
            // The next table opens regardless.
          }
        }
      }
    } finally {
      setServerRegistry(savedServer);
      CostRegistry.setClient(savedClient);
      h.onServer(
          () -> {
            ServerConfig.enchantingtable.disableAncientBookRequirement = false;
            return null;
          });
    }
    h.check(failures.isEmpty(), String.join(" | ", failures));
    return ids.size()
        + " enchantments bought at the top level on a plain book, then a second added";
  }

  private static void bookWith(Harness h, int x, String id, String second) throws Exception {
    Enchantment first = Enchantment.REGISTRY.getObject(new ResourceLocation(id));
    Enchantment other = Enchantment.REGISTRY.getObject(new ResourceLocation(second));
    CostRegistry registry = CostRegistry.client();
    int top = registry.get(id).levelCosts().maxLevel();
    BlockPos table = setUp(h, x, "minecraft:book", Items.BOOK, LAPIS);
    EnchantingScenariosAccess.open(h, table);
    EnchantScenarios.load(h, Items.BOOK, 0, EnchantScenarios::tool);
    EnchantScenarios.loadLapis(h);
    EnchantScenarios.awaitNode(h, id, 1);

    buyOne(h, registry, id, first, top);
    h.check(
        h.onServer(
            () ->
                EnchantScenarios.serverMenu(h).getToolSlot().getStack().getItem()
                    == Items.ENCHANTED_BOOK),
        id + " did not turn the book into an enchanted book");
    EnchantScenarios.awaitClientEnchant(h, first, top);
    EnchantScenarios.awaitNode(h, second, 1);
    buyOne(h, registry, second, other, 1);
    int firstKept =
        h.onServer(
            () ->
                EnchantmentUtil.getEnchantmentLevel(
                    EnchantScenarios.serverMenu(h).getToolSlot().getStack(), first));
    h.check(firstKept == top, id + " fell to level " + firstKept + " after adding " + second);
    EnchantingScenariosAccess.close(h);
  }

  /** Puts the level's cost in the cost slot and buys the level, checking the enchantment lands. */
  private static void buyOne(
      Harness h, CostRegistry registry, String id, Enchantment enchantment, int level)
      throws Exception {
    ItemCost item = registry.get(id).levelCosts().getLevel(level).costs().get(0).itemCost();
    if (item.count() > 0) {
      Item costItem;
      int meta = 0;
      if (item.tag() != null) {
        ItemStack ore = OreDictionary.getOres(item.tag()).get(0);
        costItem = ore.getItem();
        meta = ore.getMetadata();
      } else {
        costItem = Item.REGISTRY.getObject(new ResourceLocation(item.items().get(0)));
        meta = item.metas().get(0);
      }
      if (h.onServer(() -> !EnchantScenarios.serverMenu(h).getCostSlot().getStack().isEmpty())) {
        EnchantScenarios.clearToPlayer(h, EnchantScenarios::cost);
      }
      EnchantScenarios.give(h, costItem.getRegistryName().toString(), costItem, meta, item.count());
      EnchantScenarios.load(h, costItem, meta, EnchantScenarios::cost);
    }
    if (level == 1) {
      EnchantScenarios.clickNode(h, id, level);
    } else {
      // The screen offers a plain book only level I; the server takes any level on a plain book.
      h.onClient(
          () -> {
            ModPackets.sendToServer(new EnchantPacket(id, level));
            return null;
          });
    }
    EnchantScenarios.awaitServerEnchant(h, enchantment, level);
  }

  /** A fresh table, the tool, and a stack of lapis, for the player to load. */
  private static BlockPos setUp(Harness h, int x, String toolId, Item tool, int lapis)
      throws Exception {
    BlockPos table = new BlockPos(x, 4, 0);
    h.teleport(x + 0.5, 4, 3.5, 180F, 0F);
    h.placeBlock(table, Blocks.ENCHANTING_TABLE.getDefaultState());
    h.runServerCommand("clear " + h.clientPlayerName());
    if (lapis > 0) {
      EnchantScenarios.giveBoth(h, toolId, tool, "minecraft:dye", Items.DYE, 4, lapis);
    } else {
      EnchantScenarios.give(h, toolId, tool, 0, 1);
    }
    return table;
  }

  /** Reaches the package-private table helpers of {@link EnchantingScenarios}. */
  private static final class EnchantingScenariosAccess {
    static void open(Harness h, BlockPos table) throws Exception {
      EnchantingScenarios.openTable(h, table);
    }

    static void close(Harness h) throws Exception {
      EnchantingScenarios.closeScreen(h);
    }
  }
}
