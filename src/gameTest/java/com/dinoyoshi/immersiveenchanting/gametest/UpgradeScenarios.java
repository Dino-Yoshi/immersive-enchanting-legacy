package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostDatapack;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.NodeTooltip;
import com.dinoyoshi.immersiveenchanting.networking.EnchantPacket;
import com.dinoyoshi.immersiveenchanting.networking.ModPackets;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.Loader;

/**
 * Tier upgrades in the table, in launch B: the upgrade node on a branch, buying it, and the
 * refusals. The SME cost files for the upgrade targets are disabled in the config, so each scenario
 * writes enabled files for the entries it buys and restores the disabled ones afterwards.
 */
final class UpgradeScenarios {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String FIRE_ASPECT = "minecraft:fire_aspect";
  private static final String ADVANCED_SHARPNESS = "somanyenchantments:advancedsharpness";
  private static final String SUPREME_SHARPNESS = "somanyenchantments:supremesharpness";
  private static final String SUPREME_FIRE_ASPECT = "somanyenchantments:supremefireaspect";
  private static final String EMERALD = "minecraft:emerald";
  private static final String COST_FOLDER = "immersiveenchanting/enchantment_costs/";
  private static final int XP_LEVELS = 10;
  private static final int LAPIS_LEFT_AFTER_ONE_LEVEL = 9;

  private UpgradeScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario(
            "upgrade-node-shown-at-sharpness-end",
            Scenario.Launch.SME_STABLE,
            UpgradeScenarios::nodeShown),
        new Scenario(
            "upgrade-buy-takes-cost-and-swaps-tree",
            Scenario.Launch.SME_STABLE,
            UpgradeScenarios::buySwaps),
        new Scenario(
            "upgrade-advanced-sharpness-v-to-supreme",
            Scenario.Launch.SME_STABLE,
            UpgradeScenarios::advancedToSupreme),
        new Scenario(
            "upgrade-fire-aspect-ii-to-supreme",
            Scenario.Launch.SME_STABLE,
            UpgradeScenarios::fireAspectToSupreme),
        new Scenario(
            "upgrade-locked-without-book-refused",
            Scenario.Launch.SME_STABLE,
            UpgradeScenarios::lockedWithoutBook),
        new Scenario(
            "upgrade-unaffordable-refused",
            Scenario.Launch.SME_STABLE,
            UpgradeScenarios::unaffordable),
        new Scenario(
            "upgrade-no-cost-data-refused",
            Scenario.Launch.SME_STABLE,
            UpgradeScenarios::noCostData));
  }

  /**
   * The upgrade node follows the source's last level, and scrolling reaches it with its tooltip.
   */
  private static String nodeShown(Harness h) throws Exception {
    BlockPos table = setUp(h, 3000, ADVANCED_SHARPNESS);
    withCosts(
        h,
        enabled(ADVANCED_SHARPNESS, 5),
        () -> {
          giveSword(h, sword(SHARPNESS, 5));
          EnchantingScenarios.openTable(h, table);
          EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
          EnchantScenarios.loadLapis(h);
          EnchantScenarios.awaitNode(h, SHARPNESS, 5);
          EnchantScenarios.awaitNode(h, SHARPNESS, 6);
          String state = h.onClient(() -> node(SHARPNESS, 6).getState().name());
          h.check("UNOBTAINED".equals(state), "the upgrade node is " + state + ", not UNOBTAINED");
          String text = hoverText(h, SHARPNESS, 6);
          h.check(text.contains("Materials:"), "the upgrade tooltip has no cost lines: " + text);
          h.check(
              text.contains("Replaces Sharpness V."),
              "the upgrade tooltip does not name what it replaces: " + text);
          int emeralds =
              h.onClient(
                  () ->
                      EnchantScenarios.screen()
                          .enchantmentCostRenderer()
                          .getCurrentRenderedCost()
                          .stack()
                          .getCount());
          h.check(emeralds == 1, "the upgrade costs " + emeralds + " emeralds, not the file's 1");
          h.screenshot("upgrade-node-shown");
          EnchantingScenarios.closeScreen(h);
        });
    return "Sharpness V shows Advanced Sharpness I as the node after its last level";
  }

  /** Buying the upgrade pays the cost-file cost and replaces Sharpness V with Advanced I. */
  private static String buySwaps(Harness h) throws Exception {
    BlockPos table = setUp(h, 3020, ADVANCED_SHARPNESS);
    withCosts(
        h,
        enabled(ADVANCED_SHARPNESS, 5),
        () -> {
          giveSword(h, sword(SHARPNESS, 5));
          EnchantingScenarios.openTable(h, table);
          EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
          EnchantScenarios.loadLapis(h);
          EnchantScenarios.give(h, EMERALD, Items.EMERALD, 0, 2);
          EnchantScenarios.load(h, Items.EMERALD, 0, EnchantScenarios::cost);
          EnchantScenarios.awaitNode(h, SHARPNESS, 6);
          EnchantScenarios.clickNode(h, SHARPNESS, 6);
          EnchantScenarios.awaitServerEnchant(h, enchantmentOf(ADVANCED_SHARPNESS), 1);

          h.check(level(h, Enchantments.SHARPNESS) == 0, "Sharpness is still on the sword");
          h.check(EnchantScenarios.costCount(h) == 1, "emerald is not 1 (cost 1 of 2)");
          h.check(EnchantScenarios.fuelCount(h) == LAPIS_LEFT_AFTER_ONE_LEVEL, "lapis is wrong");
          h.check(EnchantScenarios.experience(h) == XP_LEVELS, "experience changed");
          EnchantingScenarios.closeScreen(h);
        });
    return "buying the upgrade takes 1 emerald and 1 lapis and swaps Sharpness V for Advanced I";
  }

  /** Advanced Sharpness V continues to Supreme Sharpness I. */
  private static String advancedToSupreme(Harness h) throws Exception {
    BlockPos table = setUp(h, 3040, SUPREME_SHARPNESS);
    withCosts(
        h,
        enabledBoth(ADVANCED_SHARPNESS, SUPREME_SHARPNESS, 5),
        () -> {
          giveSword(h, sword(ADVANCED_SHARPNESS, 5));
          EnchantingScenarios.openTable(h, table);
          EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
          EnchantScenarios.loadLapis(h);
          EnchantScenarios.give(h, EMERALD, Items.EMERALD, 0, 2);
          EnchantScenarios.load(h, Items.EMERALD, 0, EnchantScenarios::cost);
          EnchantScenarios.awaitNode(h, ADVANCED_SHARPNESS, 6);
          EnchantScenarios.clickNode(h, ADVANCED_SHARPNESS, 6);
          EnchantScenarios.awaitServerEnchant(h, enchantmentOf(SUPREME_SHARPNESS), 1);
          h.check(
              level(h, enchantmentOf(ADVANCED_SHARPNESS)) == 0,
              "Advanced Sharpness is still on the sword");
          h.check(EnchantScenarios.costCount(h) == 1, "emerald is not 1 (cost 1 of 2)");
          EnchantingScenarios.closeScreen(h);
        });
    return "Advanced Sharpness V continues to Supreme Sharpness I";
  }

  /** Fire Aspect II continues to Supreme Fire Aspect I, skipping the tier between them. */
  private static String fireAspectToSupreme(Harness h) throws Exception {
    BlockPos table = setUp(h, 3060, SUPREME_FIRE_ASPECT);
    withCosts(
        h,
        enabled(SUPREME_FIRE_ASPECT, 2),
        () -> {
          giveSword(h, sword(FIRE_ASPECT, 2));
          EnchantingScenarios.openTable(h, table);
          EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
          EnchantScenarios.loadLapis(h);
          EnchantScenarios.give(h, EMERALD, Items.EMERALD, 0, 2);
          EnchantScenarios.load(h, Items.EMERALD, 0, EnchantScenarios::cost);
          EnchantScenarios.awaitNode(h, FIRE_ASPECT, 3);
          EnchantScenarios.clickNode(h, FIRE_ASPECT, 3);
          EnchantScenarios.awaitServerEnchant(h, enchantmentOf(SUPREME_FIRE_ASPECT), 1);
          EnchantingScenarios.closeScreen(h);
        });
    return "Fire Aspect II continues to Supreme Fire Aspect I";
  }

  /** Without the Advanced Sharpness book on the shelves the node is locked and a buy is refused. */
  private static String lockedWithoutBook(Harness h) throws Exception {
    BlockPos table = setUp(h, 3080, null);
    withCosts(
        h,
        enabled(ADVANCED_SHARPNESS, 5),
        () -> {
          giveSword(h, sword(SHARPNESS, 5));
          EnchantingScenarios.openTable(h, table);
          EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
          EnchantScenarios.loadLapis(h);
          EnchantScenarios.give(h, EMERALD, Items.EMERALD, 0, 2);
          EnchantScenarios.load(h, Items.EMERALD, 0, EnchantScenarios::cost);
          EnchantScenarios.awaitNode(h, SHARPNESS, 6);
          String state = h.onClient(() -> node(SHARPNESS, 6).getState().name());
          h.check("LOCKED".equals(state), "the upgrade node is " + state + ", not LOCKED");
          refusePurchase(h, ADVANCED_SHARPNESS, 1);
          h.check(level(h, Enchantments.SHARPNESS) == 5, "Sharpness V was changed");
          h.check(EnchantScenarios.costCount(h) == 2, "the emerald was taken");
          EnchantingScenarios.closeScreen(h);
        });
    return "without the Advanced Sharpness book the upgrade node is locked and refused";
  }

  /** With no emerald in the cost slot the upgrade is refused and nothing changes. */
  private static String unaffordable(Harness h) throws Exception {
    BlockPos table = setUp(h, 3100, ADVANCED_SHARPNESS);
    withCosts(
        h,
        enabled(ADVANCED_SHARPNESS, 5),
        () -> {
          giveSword(h, sword(SHARPNESS, 5));
          EnchantingScenarios.openTable(h, table);
          EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
          EnchantScenarios.loadLapis(h);
          EnchantScenarios.awaitNode(h, SHARPNESS, 6);
          refusePurchase(h, ADVANCED_SHARPNESS, 1);
          h.check(level(h, Enchantments.SHARPNESS) == 5, "Sharpness V was changed");
          h.check(EnchantScenarios.fuelCount(h) == XP_LEVELS, "lapis was taken");
          EnchantingScenarios.closeScreen(h);
        });
    return "Advanced Sharpness I without emerald is refused with nothing consumed";
  }

  /**
   * An SME tier with no cost file still gets its node, which shows the table's no-cost-data error,
   * and cannot be bought.
   */
  private static String noCostData(Harness h) throws Exception {
    BlockPos table = setUp(h, 3120, ADVANCED_SHARPNESS);
    withCosts(
        h,
        Collections.singletonMap(ADVANCED_SHARPNESS, (String) null),
        () -> {
          giveSword(h, sword(SHARPNESS, 5));
          EnchantingScenarios.openTable(h, table);
          EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
          EnchantScenarios.loadLapis(h);
          EnchantScenarios.give(h, EMERALD, Items.EMERALD, 0, 2);
          EnchantScenarios.load(h, Items.EMERALD, 0, EnchantScenarios::cost);
          EnchantScenarios.awaitNode(h, SHARPNESS, 6);
          String text = hoverText(h, SHARPNESS, 6);
          h.check(
              text.contains("advancedsharpness"), "the node does not name its cost file: " + text);
          refusePurchase(h, ADVANCED_SHARPNESS, 1);
          h.check(level(h, Enchantments.SHARPNESS) == 5, "Sharpness V was changed");
          EnchantingScenarios.closeScreen(h);
        });
    return "a tier with no cost file shows its node and cannot be bought";
  }

  /** The steps a scenario runs while its cost files are in place. */
  interface Steps {
    void run() throws Exception;
  }

  // Observation and clicks.

  static Enchantment enchantmentOf(String id) {
    return Enchantment.REGISTRY.getObject(new ResourceLocation(id));
  }

  /** The server's level of the enchantment on the tool in the table. */
  static int level(Harness h, Enchantment enchantment) throws Exception {
    return h.onServer(
        () ->
            EnchantmentUtil.getEnchantmentLevel(
                EnchantScenarios.serverMenu(h).getToolSlot().getStack(), enchantment));
  }

  /** Hovers the node as a mouse does, and returns its tooltip's lines joined by bars. */
  static String hoverText(Harness h, String branch, int position) throws Exception {
    return h.onClient(
        () -> {
          EnchantingTableScreen screen = EnchantScenarios.screen();
          Node node = node(branch, position);
          EnchantScenarios.panToNode(screen, node);
          int x = (int) screen.canvas().canvasToScreen(node.canvasX() + Node.WIDTH / 2f, 0).x;
          int y = (int) screen.canvas().canvasToScreen(0, node.canvasY() + Node.HEIGHT / 2f).y;
          screen.drawScreen(0, 0, 0F);
          screen.drawScreen(x, y, 0F);
          NodeTooltip tooltip = screen.tooltipManager().getActiveTooltip();
          return tooltip == null
              ? ""
              : String.join("|", tooltip.description().getDescriptionLayout().texts());
        });
  }

  /** The client's node at the position, the way a click finds it. */
  static Node node(String branch, int position) {
    if (!hasNode(branch, position)) {
      throw new IllegalStateException("no " + branch + " node at level " + position);
    }
    return nodeOrNull(branch, position);
  }

  /** Whether the client's table has a node at the position. Runs on the client thread. */
  static boolean hasNode(String branch, int position) {
    return nodeOrNull(branch, position) != null;
  }

  private static Node nodeOrNull(String branch, int position) {
    for (Node node : EnchantScenarios.screen().enchantingTab().branchManager().getAllNodes()) {
      if (node.branchId().equals(branch) && node.getPosition() == position - 1) {
        return node;
      }
    }
    return null;
  }

  /**
   * Sends the purchase straight to the server, as a click on a locked or unaffordable node does.
   */
  static void refusePurchase(Harness h, String enchantmentId, int level) throws Exception {
    h.onClient(
        () -> {
          ModPackets.sendToServer(new EnchantPacket(enchantmentId, level));
          return null;
        });
    EnchantScenarios.awaitRefused(h);
  }

  // Setup.

  /** A table with a shelf of Sharpness and Unbreaking, and the upgrade book in a third slot. */
  private static BlockPos setUp(Harness h, int x, String upgradeBook) throws Exception {
    return upgradeBook == null
        ? EnchantScenarios.setUp(h, x)
        : EnchantScenarios.setUp(h, x, upgradeBook);
  }

  /** A diamond sword with the one enchantment, as a map for {@link #giveSword}. */
  static Map<Enchantment, Integer> sword(String id, int level) {
    Map<Enchantment, Integer> enchantments = new LinkedHashMap<>();
    enchantments.put(enchantmentOf(id), level);
    return enchantments;
  }

  /**
   * Gives the player a diamond sword and sets its enchantments on the server's copy, then waits for
   * the client to show them. Holding the stack would overwrite whatever the setup put in the hand.
   */
  static void giveSword(Harness h, Map<Enchantment, Integer> enchantments) throws Exception {
    giveItem(h, "minecraft:diamond_sword", Items.DIAMOND_SWORD, enchantments);
  }

  /** Gives the player a diamond item with the enchantments, as {@link #giveSword} does. */
  static void giveItem(Harness h, String id, Item item, Map<Enchantment, Integer> enchantments)
      throws Exception {
    EnchantScenarios.give(h, id, item, 0, 1);
    h.onServer(
        () -> {
          for (ItemStack stack : h.serverPlayer().inventory.mainInventory) {
            if (stack.getItem() == item && EnchantmentUtil.getEnchantments(stack).isEmpty()) {
              EnchantmentUtil.setEnchantments(stack, enchantments);
              return null;
            }
          }
          throw new IllegalStateException("no plain " + id + " in the player's inventory");
        });
    h.awaitUntil(
        "the enchanted " + id + " to reach the client",
        false,
        () -> hasClientItem(item, enchantments),
        200);
  }

  private static boolean hasClientItem(Item item, Map<Enchantment, Integer> enchantments) {
    for (ItemStack stack : Minecraft.getMinecraft().player.inventory.mainInventory) {
      if (stack.getItem() == item && EnchantmentUtil.getEnchantments(stack).equals(enchantments)) {
        return true;
      }
    }
    return false;
  }

  // Cost files.

  /** Enabled cost files for the entries a scenario buys, one level each at the given count. */
  static Map<String, String> enabled(String id, int maxLevel) {
    Map<String, String> files = new LinkedHashMap<>();
    files.put(id, enabledCost(maxLevel));
    return files;
  }

  /** Enabled cost files for two entries at the same max level. */
  static Map<String, String> enabledBoth(String first, String second, int maxLevel) {
    Map<String, String> files = enabled(first, maxLevel);
    files.putAll(enabled(second, maxLevel));
    return files;
  }

  /**
   * Every level costs one emerald, and nothing else. The count is the entry's own, so a buy that
   * takes more than the file asks for shows.
   */
  private static String enabledCost(int maxLevel) {
    StringBuilder json = new StringBuilder("{\n  \"enabled\": true,\n  \"levels\": {\n");
    for (int level = 1; level <= maxLevel; level++) {
      json.append("    \"")
          .append(level)
          .append("\": [{\"item_cost\": {\"item\": \"")
          .append(EMERALD)
          .append("\", \"count\": 1}, \"xp_levels\": 0}]");
      json.append(level < maxLevel ? ",\n" : "\n");
    }
    return json.append("  }\n}\n").toString();
  }

  /**
   * Writes each cost file (a null text removes it), reloads the server's registry and copies it to
   * the client, runs the body, then puts every file back as it was and reloads again.
   */
  static void withCosts(Harness h, Map<String, String> files, Steps body) throws Exception {
    Map<File, byte[]> saved = new LinkedHashMap<>();
    h.onServer(
        () -> {
          for (Map.Entry<String, String> entry : files.entrySet()) {
            File file = costFile(entry.getKey());
            saved.put(file, file.exists() ? Files.readAllBytes(file.toPath()) : null);
            write(file, entry.getValue());
          }
          return null;
        });
    reload(h);
    try {
      body.run();
    } finally {
      h.onServer(
          () -> {
            for (Map.Entry<File, byte[]> entry : saved.entrySet()) {
              write(entry.getKey(), entry.getValue());
            }
            return null;
          });
      reload(h);
    }
  }

  private static void reload(Harness h) throws Exception {
    h.onServer(
        () -> {
          CostDatapack.reload();
          return null;
        });
    h.onClient(
        () -> {
          CostRegistry.setClient(CostRegistry.server());
          return null;
        });
  }

  private static File costFile(String id) {
    String path = COST_FOLDER + id.replace(':', '/') + ".json";
    return new File(Loader.instance().getConfigDir(), path);
  }

  private static void write(File file, String text) throws Exception {
    if (text == null) {
      file.delete();
      return;
    }
    file.getParentFile().mkdirs();
    Files.write(file.toPath(), text.getBytes(StandardCharsets.UTF_8));
  }

  private static void write(File file, byte[] bytes) throws Exception {
    if (bytes == null) {
      file.delete();
      return;
    }
    file.getParentFile().mkdirs();
    Files.write(file.toPath(), bytes);
  }
}
