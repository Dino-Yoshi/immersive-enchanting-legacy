package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.gametest.ModFilterScenarios.NodeView;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.EnchantingTab;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.Loader;

/** Scenarios for clicking a mod filter node, which narrows the enchantment tree to that mod. */
final class ModFilterClickScenarios {

  private static final String FILTER = "immersiveenchanting:mod_filter/";
  private static final String SME = "somanyenchantments";
  private static final String SME_PREFIX = SME + ":";
  private static final String ALL = "all";
  private static final String SWORD = "minecraft:diamond_sword";
  private static final String OTHER_SWORD = "minecraft:iron_sword";
  private static final String BLESSED_EDGE = SME_PREFIX + "blessededge";
  private static final String MORTALITAS = SME_PREFIX + "mortalitas";
  private static final String DISABLED = SME_PREFIX + "darkshadows";
  private static final List<String> ENABLED = Arrays.asList(BLESSED_EDGE, MORTALITAS);
  private static final String COST_FOLDER = "immersiveenchanting/enchantment_costs/" + SME;
  private static final String DISABLED_FLAG = "\"enabled\": false";
  private static final String ENABLED_FLAG = "\"enabled\": true";
  private static final int SETTLE_TICKS = 10;

  private ModFilterClickScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario(
            "click-mod-filter-narrows-tree",
            Scenario.Launch.SME_DEFAULT,
            ModFilterClickScenarios::clickNarrowsTree),
        new Scenario(
            "mod-filter-survives-tool-swap",
            Scenario.Launch.SME_STABLE,
            ModFilterClickScenarios::survivesToolSwap));
  }

  /**
   * Clicking So Many Enchantments narrows the tree to its enchantments that are enabled, and
   * clicking All restores the unfiltered tree. A disabled So Many Enchantments enchantment stays
   * hidden. The enabled cost files are written and the world reloaded, since the server reads the
   * cost files when it starts; the disabled files are put back afterwards.
   */
  private static String clickNarrowsTree(Harness h) throws Exception {
    Map<Path, byte[]> originals = new LinkedHashMap<>();
    try {
      enableCosts(originals);
      h.reloadWorld();
      BlockPos table = ModFilterScenarios.placeTable(h, 540);
      ModFilterScenarios.openWithTool(h, table, SWORD, Items.DIAMOND_SWORD);
      h.check(
          h.onClient(ModFilterClickScenarios::appliesToSword),
          "a listed So Many Enchantments enchantment does not apply to a diamond sword");

      List<String> unfiltered = h.onClient(ModFilterScenarios::tree);

      ModFilterScenarios.holdTab(h, true);
      ModFilterScenarios.awaitDisplay(h, EnchantingTab.Display.MOD_FILTERS);
      h.awaitTicks(SETTLE_TICKS);
      EnchantScenarios.clickNode(h, FILTER + SME, 1);
      List<NodeView> nodes = h.onClient(ModFilterScenarios::nodes);
      h.check(
          SME.equals(h.onClient(ModFilterClickScenarios::filter)),
          "clicking So Many Enchantments set the filter to "
              + h.onClient(ModFilterClickScenarios::filter));
      h.check(
          "OBTAINED".equals(stateOf(nodes, FILTER + SME)),
          "the So Many Enchantments node is " + stateOf(nodes, FILTER + SME));
      h.check(
          "UNOBTAINED".equals(stateOf(nodes, FILTER + ALL)),
          "the All node is " + stateOf(nodes, FILTER + ALL) + " under the filter");

      ModFilterScenarios.holdTab(h, false);
      ModFilterScenarios.awaitDisplay(h, EnchantingTab.Display.ENCHANTMENTS);
      h.awaitTicks(SETTLE_TICKS);
      List<String> narrowed = h.onClient(ModFilterScenarios::branchIds);
      h.check(!narrowed.isEmpty(), "the filtered tree is empty");
      for (String branch : narrowed) {
        h.check(branch.startsWith(SME_PREFIX), branch + " is in the So Many Enchantments tree");
      }
      h.check(narrowed.contains(BLESSED_EDGE), "the enabled blessededge is missing");
      h.check(narrowed.contains(MORTALITAS), "the enabled mortalitas is missing");
      h.check(!narrowed.contains(DISABLED), "the disabled darkshadows is shown");

      ModFilterScenarios.holdTab(h, true);
      ModFilterScenarios.awaitDisplay(h, EnchantingTab.Display.MOD_FILTERS);
      h.awaitTicks(SETTLE_TICKS);
      EnchantScenarios.clickNode(h, FILTER + ALL, 1);
      nodes = h.onClient(ModFilterScenarios::nodes);
      h.check(
          h.onClient(ModFilterClickScenarios::filter) == null,
          "clicking All left the filter at " + h.onClient(ModFilterClickScenarios::filter));
      h.check(
          "OBTAINED".equals(stateOf(nodes, FILTER + ALL)),
          "the All node is " + stateOf(nodes, FILTER + ALL) + " after clicking it");
      h.check(
          "UNOBTAINED".equals(stateOf(nodes, FILTER + SME)),
          "the So Many Enchantments node is " + stateOf(nodes, FILTER + SME) + " after All");

      ModFilterScenarios.holdTab(h, false);
      ModFilterScenarios.awaitDisplay(h, EnchantingTab.Display.ENCHANTMENTS);
      h.awaitTicks(SETTLE_TICKS);
      h.check(
          h.onClient(ModFilterScenarios::tree).equals(unfiltered),
          "clicking All did not restore the unfiltered tree");
    } finally {
      ModFilterScenarios.cleanUp(h);
      if (!originals.isEmpty()) {
        restoreCosts(originals);
        h.reloadWorld();
      }
    }
    return "clicking So Many Enchantments narrows the tree; All restores it; disabled stays hidden";
  }

  /**
   * The filter stays through Tab's release and a tool swap, and is gone after the table is closed
   * and opened again.
   */
  private static String survivesToolSwap(Harness h) throws Exception {
    BlockPos table = ModFilterScenarios.placeTable(h, 560);
    ModFilterScenarios.openWithTool(h, table, SWORD, Items.DIAMOND_SWORD);
    try {
      ModFilterScenarios.holdTab(h, true);
      ModFilterScenarios.awaitDisplay(h, EnchantingTab.Display.MOD_FILTERS);
      h.awaitTicks(SETTLE_TICKS);
      EnchantScenarios.clickNode(h, FILTER + SME, 1);
      ModFilterScenarios.holdTab(h, false);
      ModFilterScenarios.awaitDisplay(h, EnchantingTab.Display.ENCHANTMENTS);
      h.awaitTicks(SETTLE_TICKS);
      h.check(
          SME.equals(h.onClient(ModFilterClickScenarios::filter)),
          "releasing Tab cleared the filter to " + h.onClient(ModFilterClickScenarios::filter));

      EnchantScenarios.clearToPlayer(h, EnchantScenarios::tool);
      EnchantScenarios.give(h, OTHER_SWORD, Items.IRON_SWORD, 0, 1);
      EnchantScenarios.load(h, Items.IRON_SWORD, 0, EnchantScenarios::tool);
      h.awaitUntil(
          "the iron sword to reach the client's tool slot",
          false,
          ModFilterClickScenarios::toolIsIronSword,
          200);
      h.awaitTicks(SETTLE_TICKS);
      h.check(
          h.onClient(ModFilterClickScenarios::displayIsEnchantments),
          "the tool swap did not return the display to the enchantments");
      h.check(
          SME.equals(h.onClient(ModFilterClickScenarios::filter)),
          "the tool swap cleared the filter to " + h.onClient(ModFilterClickScenarios::filter));

      EnchantingScenarios.closeScreen(h);
      ModFilterScenarios.openWithTool(h, table, SWORD, Items.DIAMOND_SWORD);
      h.check(
          h.onClient(ModFilterClickScenarios::filter) == null,
          "reopening the table kept the filter " + h.onClient(ModFilterClickScenarios::filter));
      ModFilterScenarios.holdTab(h, true);
      ModFilterScenarios.awaitDisplay(h, EnchantingTab.Display.MOD_FILTERS);
      h.awaitTicks(SETTLE_TICKS);
      List<NodeView> nodes = h.onClient(ModFilterScenarios::nodes);
      h.check(
          "OBTAINED".equals(stateOf(nodes, FILTER + ALL)),
          "after reopening, All is " + stateOf(nodes, FILTER + ALL));
    } finally {
      ModFilterScenarios.cleanUp(h);
    }
    return "the filter survives Tab's release and a tool swap, and clears on reopening";
  }

  // Setup.

  /** Writes an enabled copy of each cost file, keeping the original bytes to restore. */
  private static void enableCosts(Map<Path, byte[]> originals) throws IOException {
    for (String id : ENABLED) {
      Path file = costFile(id);
      byte[] original = Files.readAllBytes(file);
      String text = new String(original, StandardCharsets.UTF_8);
      if (!text.contains(DISABLED_FLAG)) {
        throw new IllegalStateException(file + " is not disabled to begin with");
      }
      originals.put(file, original);
      Files.write(file, text.replace(DISABLED_FLAG, ENABLED_FLAG).getBytes(StandardCharsets.UTF_8));
    }
  }

  private static void restoreCosts(Map<Path, byte[]> originals) throws IOException {
    for (Map.Entry<Path, byte[]> entry : originals.entrySet()) {
      Files.write(entry.getKey(), entry.getValue());
    }
  }

  /** The file the server reads for an enchantment's cost, in the game's config folder. */
  private static Path costFile(String id) {
    String name = id.substring(SME_PREFIX.length()) + ".json";
    return new File(Loader.instance().getConfigDir(), COST_FOLDER + "/" + name).toPath();
  }

  // Observation.

  /** Whether each listed So Many Enchantments enchantment applies to a diamond sword. */
  private static boolean appliesToSword() {
    ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
    for (String id : Arrays.asList(BLESSED_EDGE, MORTALITAS, DISABLED)) {
      Enchantment enchantment = Enchantment.REGISTRY.getObject(new ResourceLocation(id));
      if (enchantment == null || !enchantment.canApply(sword)) {
        return false;
      }
    }
    return true;
  }

  private static boolean toolIsIronSword() {
    return ModFilterScenarios.menu() != null
        && ModFilterScenarios.menu().getToolSlot().getStack().getItem() == Items.IRON_SWORD;
  }

  private static boolean displayIsEnchantments() {
    return ModFilterScenarios.screen() != null
        && ModFilterScenarios.screen()
            .enchantingTab()
            .isDisplay(EnchantingTab.Display.ENCHANTMENTS);
  }

  /** The mod the screen's tab is filtered to, or null for All. */
  private static String filter() {
    return ModFilterScenarios.screen().enchantingTab().getFilteredModid();
  }

  private static String stateOf(List<NodeView> nodes, String branch) {
    for (NodeView node : nodes) {
      if (node.branch.equals(branch)) {
        return node.state;
      }
    }
    return "missing";
  }
}
