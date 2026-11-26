package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.api.node.ItemIcon;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableMenu;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.gui.core.ScreenState;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.EnchantingTab;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;
import net.minecraft.client.Minecraft;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;

/** Scenarios for holding Tab on the enchanting tab, which shows the mod filters. */
final class ModFilterScenarios {

  private static final String FILTER = "immersiveenchanting:mod_filter/";
  private static final String MINECRAFT = "minecraft";
  private static final String SME = "somanyenchantments";
  private static final String ALL = "all";
  private static final String SME_TITLE = "Rin's So Many Enchantments?";
  private static final String DISPENSE = "minecraft:block.dispenser.dispense";
  private static final String GRASS = "minecraft:grass";
  private static final String ANCIENT_BOOK = "immersiveenchanting:ancient_book";
  private static final String CREATIVE_BOOKSHELF = "immersiveenchanting:creative_bookshelf";

  /**
   * The mod filter scenarios' tables stand in their own row, each at its own x, since a table keeps
   * the items left in it and other scenarios use the row at z 0.
   */
  private static final int TABLE_ROW_Z = -300;

  private static final int SETTLE_TICKS = 10;

  /** Whether the test holds Tab, read by the screen once per tick in place of the keyboard. */
  private static volatile boolean tabHeld;

  private ModFilterScenarios() {}

  static List<Scenario> all() {
    return Scenario.inLaunch(
        Scenario.Launch.SME_STABLE,
        Arrays.asList(
            new Scenario("tab-shows-mod-filters", ModFilterScenarios::tabShowsModFilters),
            new Scenario("plain-book-lists-every-mod", ModFilterScenarios::plainBookListsEveryMod),
            new Scenario(
                "tab-needs-a-filterable-tool", ModFilterScenarios::tabNeedsAFilterableTool)));
  }

  /**
   * Holding Tab with a sword shows the Minecraft and So Many Enchantments filters, then All. The
   * filters have the right tiers, titles, states and icons, and the tab-down sound plays. Letting
   * go plays the tab-up sound and restores the enchantment tree it had before.
   */
  private static String tabShowsModFilters(Harness h) throws Exception {
    BlockPos table = placeTable(h, 420);
    openWithTool(h, table, "minecraft:diamond_sword", Items.DIAMOND_SWORD);
    try {
      List<String> tree = h.onClient(ModFilterScenarios::tree);
      h.check(!tree.isEmpty(), "the sword shows no enchantment nodes");

      SoundRecorder.clear();
      holdTab(h, true);
      awaitDisplay(h, EnchantingTab.Display.MOD_FILTERS);
      h.awaitTicks(SETTLE_TICKS);
      List<String> branches = h.onClient(ModFilterScenarios::branchIds);
      h.check(
          branches.equals(Arrays.asList(FILTER + MINECRAFT, FILTER + SME, FILTER + ALL)),
          "holding Tab shows " + branches);

      List<NodeView> nodes = h.onClient(ModFilterScenarios::nodes);
      NodeView minecraft = nodes.get(0);
      NodeView sme = nodes.get(1);
      NodeView all = nodes.get(2);
      h.check("Minecraft".equals(minecraft.title), "the Minecraft node is " + minecraft.title);
      h.check(SME_TITLE.equals(sme.title), "the So Many Enchantments node is " + sme.title);
      h.check("All".equals(all.title), "the All node is " + all.title);
      h.check("BASIC".equals(minecraft.tier), "the Minecraft node is " + minecraft.tier);
      h.check("BASIC".equals(sme.tier), "the So Many Enchantments node is " + sme.tier);
      h.check("ELITE".equals(all.tier), "the All node is " + all.tier);
      h.check("OBTAINED".equals(all.state), "All is " + all.state + ", not OBTAINED");
      h.check(
          "UNOBTAINED".equals(minecraft.state) && "UNOBTAINED".equals(sme.state),
          "the mod nodes are " + minecraft.state + " and " + sme.state);
      h.check(
          ANCIENT_BOOK.equals(sme.icon),
          "the So Many Enchantments icon is " + sme.icon + ", not the Ancient Book");
      h.check(GRASS.equals(minecraft.icon), "the Minecraft icon is " + minecraft.icon);
      h.check(CREATIVE_BOOKSHELF.equals(all.icon), "the All icon is " + all.icon);

      List<SoundRecorder.Played> down = dispenses();
      h.check(down.size() == 1, "the tab-down sound played " + down.size() + " times");
      h.check(down.get(0).volume == 0.5F, "tab-down is at volume " + down.get(0).volume);
      h.check(down.get(0).pitch == 0.8F, "tab-down is at pitch " + down.get(0).pitch);
      h.screenshot("mod-filter-nodes");

      SoundRecorder.clear();
      holdTab(h, false);
      awaitDisplay(h, EnchantingTab.Display.ENCHANTMENTS);
      h.awaitTicks(SETTLE_TICKS);
      h.check(
          h.onClient(ModFilterScenarios::tree).equals(tree),
          "releasing Tab did not restore the enchantment tree");

      List<SoundRecorder.Played> up = dispenses();
      h.check(up.size() == 1, "the tab-up sound played " + up.size() + " times");
      h.check(up.get(0).volume == 0.5F, "tab-up is at volume " + up.get(0).volume);
      h.check(up.get(0).pitch == 1.2F, "tab-up is at pitch " + up.get(0).pitch);
    } finally {
      cleanUp(h);
    }
    return "holding Tab shows Minecraft, So Many Enchantments and All; releasing restores the tree";
  }

  /**
   * A plain book lists every namespace that has an enchantment in the registry, in the order they
   * first appear, then All.
   */
  private static String plainBookListsEveryMod(Harness h) throws Exception {
    BlockPos table = placeTable(h, 440);
    openWithTool(h, table, "minecraft:book", Items.BOOK);
    try {
      List<String> expected = new ArrayList<>();
      for (String namespace : h.onClient(ModFilterScenarios::registryNamespaces)) {
        expected.add(FILTER + namespace);
      }
      expected.add(FILTER + ALL);

      holdTab(h, true);
      awaitDisplay(h, EnchantingTab.Display.MOD_FILTERS);
      h.awaitTicks(SETTLE_TICKS);
      List<String> branches = h.onClient(ModFilterScenarios::branchIds);
      h.check(branches.equals(expected), "the book shows " + branches + ", not " + expected);
      h.check(expected.size() > 2, "the registry has only " + expected + " namespaces");
    } finally {
      cleanUp(h);
    }
    return "a book lists every enchantment namespace, then All";
  }

  /**
   * Tab does nothing with an Ancient Book, with an empty tool slot, or on the book tab: the display
   * stays on the enchantments and no tab sound plays.
   */
  private static String tabNeedsAFilterableTool(Harness h) throws Exception {
    BlockPos table = placeTable(h, 460);
    try {
      openWithTool(h, table, ANCIENT_BOOK, ModItems.ANCIENT_BOOK);
      assertTabIgnored(h, "an Ancient Book");

      EnchantingScenarios.closeScreen(h);
      clearInventory(h);
      EnchantingScenarios.openTable(h, table);
      assertTabIgnored(h, "an empty tool slot");

      EnchantingScenarios.closeScreen(h);
      openWithTool(h, table, "minecraft:diamond_sword", Items.DIAMOND_SWORD);
      h.onClient(
          () -> {
            screen().toggleTab();
            return null;
          });
      h.check(
          h.onClient(() -> screen().isState(ScreenState.BOOKS)),
          "the screen did not switch to the book tab");
      assertTabIgnored(h, "the book tab");
    } finally {
      cleanUp(h);
    }
    return "Tab does nothing with an Ancient Book, an empty slot or on the book tab";
  }

  /** Holds Tab for a while and checks the display stayed on the enchantments, with no tab sound. */
  private static void assertTabIgnored(Harness h, String where) throws Exception {
    SoundRecorder.clear();
    holdTab(h, true);
    h.awaitTicks(SETTLE_TICKS);
    h.check(
        h.onClient(() -> screen().enchantingTab().isDisplay(EnchantingTab.Display.ENCHANTMENTS)),
        "holding Tab with " + where + " changed the display");
    h.check(dispenses().isEmpty(), "a tab sound played with " + where);
    holdTab(h, false);
    h.awaitTicks(SETTLE_TICKS);
  }

  // Setup.

  /** Walks next to the table, so the client has its chunk, then sets the table block. */
  static BlockPos placeTable(Harness h, int x) throws Exception {
    BlockPos table = new BlockPos(x, 4, TABLE_ROW_Z);
    h.teleport(table.getX() + 0.5, 4, table.getZ() + 3.5, 180F, 0F);
    h.placeBlock(table, Blocks.ENCHANTING_TABLE.getDefaultState());
    clearInventory(h);
    return table;
  }

  static void clearInventory(Harness h) throws Exception {
    h.runServerCommand("clear " + h.clientPlayerName());
  }

  /**
   * Gives the player an item, opens the table and moves the item into the tool slot. Installs the
   * Tab reader, which every scenario here relies on.
   */
  static void openWithTool(Harness h, BlockPos table, String itemId, Item item) throws Exception {
    clearInventory(h);
    EnchantScenarios.give(h, itemId, item, 0, 1);
    EnchantingScenarios.openTable(h, table);
    h.onClient(
        () -> {
          EnchantingTableScreen.setTabKeyReader(() -> tabHeld);
          return null;
        });
    EnchantScenarios.moveToTable(h, item, 0, EnchantScenarios::tool);
    h.awaitUntil(
        itemId + " to reach the client's tool slot",
        false,
        () -> {
          EnchantingTableMenu menu = menu();
          return menu != null && menu.getToolSlot().getStack().getItem() == item;
        },
        200);
    h.awaitTicks(SETTLE_TICKS);
  }

  /** Restores the keyboard reader and closes any table screen the scenario left open. */
  static void cleanUp(Harness h) throws Exception {
    tabHeld = false;
    h.onClient(
        () -> {
          EnchantingTableScreen.setTabKeyReader(null);
          if (screen() != null) {
            Minecraft.getMinecraft().player.closeScreen();
          }
          return null;
        });
  }

  static void holdTab(Harness h, boolean held) throws Exception {
    tabHeld = held;
    h.awaitTicks(1);
  }

  static void awaitDisplay(Harness h, EnchantingTab.Display display) throws Exception {
    h.awaitUntil(
        "the display to become " + display,
        false,
        () -> screen() != null && screen().enchantingTab().isDisplay(display),
        200);
  }

  // Observation.

  static EnchantingTableScreen screen() {
    return Minecraft.getMinecraft().currentScreen instanceof EnchantingTableScreen
        ? (EnchantingTableScreen) Minecraft.getMinecraft().currentScreen
        : null;
  }

  static EnchantingTableMenu menu() {
    Container container = Minecraft.getMinecraft().player.openContainer;
    return container instanceof EnchantingTableMenu ? (EnchantingTableMenu) container : null;
  }

  static List<String> branchIds() {
    List<String> ids = new ArrayList<>();
    for (Node node : nodeList()) {
      if (!ids.contains(node.branchId())) {
        ids.add(node.branchId());
      }
    }
    return ids;
  }

  /** The branch, level and state of every node, in the order the tab lists them. */
  static List<String> tree() {
    List<String> tree = new ArrayList<>();
    for (Node node : nodeList()) {
      tree.add(node.branchId() + "@" + node.getPosition() + ":" + node.getState());
    }
    return tree;
  }

  static List<Node> nodeList() {
    return screen().enchantingTab().branchManager().getAllNodes();
  }

  static List<NodeView> nodes() {
    List<NodeView> views = new ArrayList<>();
    for (Node node : nodeList()) {
      views.add(new NodeView(node));
    }
    return views;
  }

  /** The namespaces of the registry's enchantments, in the order their ids sort. */
  private static List<String> registryNamespaces() {
    TreeSet<String> namespaces = new TreeSet<>();
    for (ResourceLocation key : Enchantment.REGISTRY.getKeys()) {
      namespaces.add(key.getNamespace());
    }
    return new ArrayList<>(namespaces);
  }

  private static List<SoundRecorder.Played> dispenses() {
    List<SoundRecorder.Played> played = new ArrayList<>();
    for (SoundRecorder.Played sound : SoundRecorder.heard()) {
      if (sound.name.equals(DISPENSE)) {
        played.add(sound);
      }
    }
    return played;
  }

  /** One node as the tests read it. */
  static final class NodeView {
    final String branch;
    final String title;
    final String tier;
    final String state;
    final String icon;

    NodeView(Node node) {
      this.branch = node.branchId();
      this.title = node.getTitle();
      this.tier = node.getTier().name();
      this.state = node.getState().name();
      this.icon =
          node.getIcon() instanceof ItemIcon
              ? ((ItemIcon) node.getIcon()).stack().getItem().getRegistryName().toString()
              : "";
    }
  }
}
