package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.block.ModBlocks;
import com.dinoyoshi.immersiveenchanting.block.entity.ChiseledBookshelfBlockEntity;
import com.dinoyoshi.immersiveenchanting.config.ClientConfig;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.gui.core.ScreenState;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.EnchantingTab;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.NodeTooltip;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.networking.EnchantPacket;
import com.dinoyoshi.immersiveenchanting.networking.ModPackets;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * The reference runner's states, each set up and driven as the reference does, with the same
 * screenshot name, so every pair compares directly. The table sits at x, 20 blocks apart per state,
 * and the player stands north of it, looking south, as the reference's player does.
 */
final class FidelityScenarios {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String UNBREAKING = "minecraft:unbreaking";
  private static final String SMITE = "minecraft:smite";
  private static final String MINECRAFT_FILTER = "immersiveenchanting:mod_filter/minecraft";
  private static final Item CACTUS = Item.getItemFromBlock(Blocks.CACTUS);
  private static final int NEUTRAL = -10;
  private static final int BASE_X = 1000;

  /** The hold is caught half way to the 1 s removal, so the progress bar reads half. */
  private static final long HOLD_SHOT_MS = 500L;

  private static final int DEFAULT_CAROUSEL_SPEED = 700;
  private static final int SPACING = 20;

  /** Whether the test holds Tab, read by the screen once per tick in place of the keyboard. */
  private static volatile boolean tabHeld;

  private FidelityScenarios() {}

  static List<Scenario> all() {
    return new ArrayList<>(
        Arrays.asList(
            new Scenario("00-scene", FidelityScenarios::sceneOnly),
            new Scenario("01-table-open", FidelityScenarios::tableOpen),
            new Scenario("02-sword-in-table", FidelityScenarios::swordInTable),
            new Scenario("03-after-enchant", FidelityScenarios::afterEnchant),
            new Scenario("04-book-tab", FidelityScenarios::bookTab),
            new Scenario("05-node-tooltip", FidelityScenarios::nodeTooltip),
            new Scenario("06-locked-tooltip", FidelityScenarios::lockedTooltip),
            new Scenario("07-tooltip-locked-open", FidelityScenarios::tooltipLockedOpen),
            new Scenario("08-remove-hold", FidelityScenarios::removeHold),
            new Scenario("09-ancient-book-nodes", FidelityScenarios::ancientBookNodes),
            new Scenario("10-transmute-tooltip", FidelityScenarios::transmuteTooltip),
            new Scenario("11-replicate-tooltip", FidelityScenarios::replicateTooltip),
            new Scenario("12-book-tab-search", FidelityScenarios::bookTabSearch),
            new Scenario("13-zoomed-panned", FidelityScenarios::zoomedPanned),
            new Scenario("14-empty-table", FidelityScenarios::emptyTable),
            new Scenario("19-mod-filters", FidelityScenarios::modFilters)));
  }

  // The states, in the reference's order.

  static void preview(Harness h) throws Exception {
    open(h, scene(h, 1, true, false));
    h.releasePointer();
  }

  private static String sceneOnly(Harness h) throws Exception {
    scene(h, 0, true, false);
    h.screenshot("00-scene");
    h.releasePointer();
    return "the reference scene, with the loadout in the player's inventory";
  }

  private static String tableOpen(Harness h) throws Exception {
    BlockPos table = scene(h, 1, true, false);
    open(h, table);
    h.screenshot("01-table-open");
    closeScreen(h);
    return "the table offers Sharpness and Unbreaking only";
  }

  private static String swordInTable(Harness h) throws Exception {
    BlockPos table = scene(h, 2, true, false);
    open(h, table);
    loadSwordLapisCactus(h);
    h.screenshot("02-sword-in-table");
    closeScreen(h);
    return "sword, lapis and cactus placed by clicking slots";
  }

  private static String afterEnchant(Harness h) throws Exception {
    BlockPos table = scene(h, 3, true, false);
    open(h, table);
    loadSwordLapisCactus(h);
    ModPackets.sendToServer(new EnchantPacket(SHARPNESS, 1));
    EnchantScenarios.awaitServerEnchant(h, Enchantments.SHARPNESS, 1);
    h.awaitTicks(10);
    h.screenshot("03-after-enchant");
    closeScreen(h);
    return "sharpness I applied for 1 lapis and 1 cactus";
  }

  private static String bookTab(Harness h) throws Exception {
    BlockPos table = scene(h, 4, true, false);
    open(h, table);
    loadSwordLapisCactus(h);
    ModPackets.sendToServer(new EnchantPacket(SHARPNESS, 1));
    EnchantScenarios.awaitServerEnchant(h, Enchantments.SHARPNESS, 1);
    h.awaitTicks(10);
    h.onClient(
        () -> {
          screen().toggleTab();
          return null;
        });
    h.check(
        h.onClient(() -> screen().isState(ScreenState.BOOKS)),
        "the screen did not switch to books");
    h.screenshot("04-book-tab");
    closeScreen(h);
    return "book tab shown";
  }

  private static String nodeTooltip(Harness h) throws Exception {
    BlockPos table = scene(h, 5, true, false);
    open(h, table);
    loadSword(h);
    hover(h, SHARPNESS);
    h.screenshot("05-node-tooltip");
    closeScreen(h);
    return "hovering the sharpness node shows its cost lines";
  }

  private static String lockedTooltip(Harness h) throws Exception {
    BlockPos table = scene(h, 6, true, false);
    open(h, table);
    loadSword(h);
    hover(h, SMITE);
    h.screenshot("06-locked-tooltip");
    closeScreen(h);
    return "hovering a locked node shows its obfuscated title";
  }

  private static String tooltipLockedOpen(Harness h) throws Exception {
    BlockPos table = scene(h, 7, true, false);
    open(h, table);
    loadSword(h);
    int[] at = hover(h, SHARPNESS);
    h.onClient(
        () -> {
          screen().mouseClicked(at[0], at[1], 1);
          return null;
        });
    h.check(
        h.onClient(() -> screen().tooltipManager().isTooltipLocked()),
        "the right click did not lock the tooltip");
    h.screenshot("07-tooltip-locked-open");
    closeScreen(h);
    return "a right click locks the sharpness tooltip open";
  }

  private static String removeHold(Harness h) throws Exception {
    BlockPos table = scene(h, 8, true, false);
    open(h, table);
    loadSwordLapisCactus(h);
    int[] at = hover(h, SHARPNESS);
    click(h, at);
    EnchantScenarios.awaitServerEnchant(h, Enchantments.SHARPNESS, 1);
    h.awaitTicks(20);
    int[] hold = hover(h, SHARPNESS);
    long pressed = System.currentTimeMillis();
    h.onClient(
        () -> {
          screen().mouseClicked(hold[0], hold[1], 0);
          return null;
        });
    while (System.currentTimeMillis() - pressed < HOLD_SHOT_MS) {
      Thread.sleep(5);
    }
    h.screenshot("08-remove-hold", 0);
    h.onClient(
        () -> {
          screen().mouseReleased(hold[0], hold[1], 0);
          return null;
        });
    h.awaitTicks(20);
    h.check(sharpnessOnSword(h) == 1, "sharpness I was removed by a hold released early");
    closeScreen(h);
    return "holding the obtained sharpness node shows the removal progress, nothing removed";
  }

  private static String ancientBookNodes(Harness h) throws Exception {
    BlockPos table = scene(h, 9, true, true);
    open(h, table);
    loadBookToTool(h);
    h.screenshot("09-ancient-book-nodes");
    closeScreen(h);
    return "an Ancient Book in the tool slot shows the transmute and replicate nodes";
  }

  private static String transmuteTooltip(Harness h) throws Exception {
    BlockPos table = scene(h, 10, true, true);
    open(h, table);
    loadBookToTool(h);
    hover(h, CostRegistry.TRANSMUTE);
    h.screenshot("10-transmute-tooltip");
    closeScreen(h);
    return "hovering the transmute node shows its tooltip";
  }

  private static String replicateTooltip(Harness h) throws Exception {
    BlockPos table = scene(h, 11, true, true);
    open(h, table);
    loadBookToTool(h);
    hover(h, CostRegistry.REPLICATE);
    h.screenshot("11-replicate-tooltip");
    closeScreen(h);
    return "hovering the replicate node shows its tooltip";
  }

  private static String bookTabSearch(Harness h) throws Exception {
    BlockPos table = scene(h, 12, true, false);
    open(h, table);
    loadSword(h);
    h.onClient(
        () -> {
          screen().toggleTab();
          return null;
        });
    for (char c : "sharp".toCharArray()) {
      h.onClient(
          () -> {
            screen().keyTyped(c, 0);
            return null;
          });
    }
    h.awaitUntil(
        "the search to leave only sharpness",
        false,
        () -> screen().bookTab().listed().equals(Arrays.asList(SHARPNESS)),
        200);
    h.pointAt(NEUTRAL, NEUTRAL);
    h.screenshot("12-book-tab-search");
    closeScreen(h);
    return "the book tab with sharp typed in the search bar";
  }

  private static String zoomedPanned(Harness h) throws Exception {
    BlockPos table = scene(h, 13, true, false);
    open(h, table);
    loadSword(h);
    int[] corner =
        h.onClient(
            () -> new int[] {screen().camera().VIEWPORT_X + 12, screen().camera().VIEWPORT_Y + 12});
    float zoomBefore = h.onClient(() -> screen().camera().zoom());
    h.pointAt(corner[0], corner[1]);
    h.onClient(
        () -> {
          screen().camera().onMouseScrolled(corner[0], corner[1], 1.0);
          return null;
        });
    h.awaitTicks(2);
    float zoomAfter = h.onClient(() -> screen().camera().zoom());
    h.check(zoomAfter > zoomBefore, "one wheel notch did not zoom in: " + zoomBefore);
    float cameraBefore = h.onClient(() -> screen().camera().x());
    h.onClient(
        () -> {
          screen().mouseClicked(corner[0], corner[1], 0);
          return null;
        });
    for (int step = 1; step <= 4; step++) {
      int x = corner[0] + step * 12;
      int y = corner[1] + step * 8;
      h.pointAt(x, y);
      h.onClient(
          () -> {
            screen().mouseClickMove(x, y, 0, 0);
            return null;
          });
      h.awaitTicks(2);
    }
    h.onClient(
        () -> {
          screen().mouseReleased(corner[0] + 48, corner[1] + 32, 0);
          return null;
        });
    float cameraAfter = h.onClient(() -> screen().camera().x());
    h.check(cameraAfter != cameraBefore, "the drag did not move the canvas");
    h.pointAt(NEUTRAL, NEUTRAL);
    h.screenshot("13-zoomed-panned");
    closeScreen(h);
    return "one zoom step in and a drag, the canvas moved and zoomed";
  }

  private static String emptyTable(Harness h) throws Exception {
    BlockPos table = scene(h, 14, false, false);
    open(h, table);
    h.pointAt(NEUTRAL, NEUTRAL);
    h.screenshot("14-empty-table");
    closeScreen(h);
    holdCarousel(h, DEFAULT_CAROUSEL_SPEED);
    return "the table open with no tool";
  }

  /**
   * Holds Tab with a sword, picks the Minecraft filter, then lets go, as the reference's 19 does.
   */
  private static String modFilters(Harness h) throws Exception {
    BlockPos table = scene(h, 19, true, false);
    open(h, table);
    loadSword(h);
    h.pointAt(NEUTRAL, NEUTRAL);
    h.screenshot("19a-tree-before-tab");
    h.onClient(
        () -> {
          EnchantingTableScreen.setTabKeyReader(() -> tabHeld);
          return null;
        });
    try {
      tabHeld = true;
      h.awaitUntil(
          "the mod filter view",
          false,
          () -> screen().enchantingTab().isDisplay(EnchantingTab.Display.MOD_FILTERS),
          200);
      h.awaitTicks(10);
      h.screenshot("19b-tab-held");
      int[] at = hover(h, MINECRAFT_FILTER);
      h.screenshot("19c-minecraft-filter-tooltip");
      click(h, at);
      h.awaitTicks(10);
      h.pointAt(NEUTRAL, NEUTRAL);
      h.screenshot("19d-minecraft-filter-selected");
      String filter = h.onClient(() -> String.valueOf(screen().enchantingTab().getFilteredModid()));
      h.check("minecraft".equals(filter), "the click set the filter to " + filter);
      tabHeld = false;
      h.awaitUntil(
          "the enchantment tree",
          false,
          () -> screen().enchantingTab().isDisplay(EnchantingTab.Display.ENCHANTMENTS),
          200);
      h.awaitTicks(10);
      h.screenshot("19e-tree-after-tab");
    } finally {
      tabHeld = false;
      h.onClient(
          () -> {
            EnchantingTableScreen.setTabKeyReader(null);
            return null;
          });
    }
    closeScreen(h);
    return "holding Tab shows the mod filters; clicking Minecraft filters the tree to it";
  }

  // Setup, as the reference does it.

  /** The reference's scene, with its table, shelves and loadout, at x. */
  private static BlockPos scene(Harness h, int index, boolean sword, boolean book)
      throws Exception {
    int x = BASE_X + index * SPACING;
    BlockPos table = new BlockPos(x, 4, 0);
    BlockPos full = new BlockPos(x + 2, 4, 0);
    BlockPos empty = new BlockPos(x - 2, 4, 0);
    h.releasePointer();
    holdCarousel(h, Integer.MAX_VALUE);
    h.teleport(x + 0.5, 4, -1.5, 0F, 25F);
    h.placeBlock(table, Blocks.ENCHANTING_TABLE.getDefaultState());
    h.placeBlock(full, shelf(EnumFacing.WEST));
    h.placeBlock(empty, shelf(EnumFacing.EAST));
    h.onServer(
        () -> {
          World world = Harness.world();
          insertBook(world, full, 0, Enchantments.SHARPNESS);
          insertBook(world, full, 1, Enchantments.UNBREAKING);
          return null;
        });
    loadout(h, sword, book);
    h.pointAt(NEUTRAL, NEUTRAL);
    return table;
  }

  /** The fuel carousel stays on its first option, as the reference's single lapis does. */
  private static void holdCarousel(Harness h, int speed) throws Exception {
    h.onClient(
        () -> {
          ClientConfig.itemCarouselSpeed = speed;
          return null;
        });
  }

  private static IBlockState shelf(EnumFacing facing) {
    return ModBlocks.CHISELED_BOOKSHELF
        .getDefaultState()
        .withProperty(BlockHorizontal.FACING, facing);
  }

  private static void insertBook(
      World world, BlockPos shelf, int slot, net.minecraft.enchantment.Enchantment enchantment) {
    ItemStack book = new ItemStack(ModItems.ANCIENT_BOOK);
    EnchantmentUtil.setStoredEnchantment(book, enchantment);
    ((ChiseledBookshelfBlockEntity) world.getTileEntity(shelf)).insert(slot, book);
  }

  /** The player's inventory as the reference sets it: sword 9, lapis 10, cactus 11, book 12. */
  private static void loadout(Harness h, boolean sword, boolean book) throws Exception {
    h.onServer(
        () -> {
          EntityPlayerMP player = h.serverPlayer();
          player.inventory.clear();
          if (sword) {
            player.inventory.setInventorySlotContents(9, new ItemStack(Items.DIAMOND_SWORD));
          }
          player.inventory.setInventorySlotContents(10, new ItemStack(Items.DYE, 10, 4));
          player.inventory.setInventorySlotContents(11, new ItemStack(CACTUS, 5));
          if (book) {
            ItemStack stored = new ItemStack(ModItems.ANCIENT_BOOK);
            EnchantmentUtil.setStoredEnchantment(stored, Enchantments.SHARPNESS);
            player.inventory.setInventorySlotContents(12, stored);
          }
          player.experienceLevel = 0;
          player.addExperienceLevel(10);
          return null;
        });
    h.awaitTicks(20);
  }

  private static void open(Harness h, BlockPos table) throws Exception {
    EnumActionResult result = h.rightClick(table, EnumFacing.UP, 0.5, 1.0, 0.5);
    h.check(result == EnumActionResult.SUCCESS, "the right-click was not handled: " + result);
    h.awaitUntil(
        "the table screen to open",
        false,
        () -> Minecraft.getMinecraft().currentScreen instanceof EnchantingTableScreen,
        200);
    EnchantScenarios.awaitOffer(h);
    h.pointAt(NEUTRAL, NEUTRAL);
  }

  private static void closeScreen(Harness h) throws Exception {
    h.releasePointer();
    EnchantingScenarios.closeScreen(h);
  }

  private static void loadSwordLapisCactus(Harness h) throws Exception {
    EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
    EnchantScenarios.loadLapis(h);
    EnchantScenarios.load(h, CACTUS, 0, EnchantScenarios::cost);
    h.awaitTicks(10);
  }

  private static void loadSword(Harness h) throws Exception {
    EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
    h.awaitTicks(10);
  }

  private static void loadBookToTool(Harness h) throws Exception {
    EnchantScenarios.load(h, ModItems.ANCIENT_BOOK, 0, EnchantScenarios::tool);
    h.awaitTicks(10);
  }

  // Pointer, the way a player's mouse moves over the screen.

  /** Holds the pointer over the middle of the node and waits until its tooltip shows. */
  private static int[] hover(Harness h, String branch) throws Exception {
    int[] at =
        h.onClient(
            () -> {
              EnchantingTableScreen screen = screen();
              Node node = node(screen, branch);
              int x = (int) screen.canvas().canvasToScreen(node.canvasX() + Node.WIDTH / 2f, 0).x;
              int y = (int) screen.canvas().canvasToScreen(0, node.canvasY() + Node.HEIGHT / 2f).y;
              return new int[] {x, y};
            });
    h.pointAt(at[0], at[1]);
    h.awaitUntil(
        "the " + branch + " tooltip",
        false,
        () -> {
          NodeTooltip tooltip = screen().tooltipManager().getActiveTooltip();
          return tooltip != null && branch.equals(tooltip.node().branchId());
        },
        200);
    return at;
  }

  /** A left click at the point, the way a player's click arrives: press, then release. */
  private static void click(Harness h, int[] at) throws Exception {
    h.onClient(
        () -> {
          screen().mouseClicked(at[0], at[1], 0);
          return null;
        });
    h.onClient(
        () -> {
          screen().mouseReleased(at[0], at[1], 0);
          return null;
        });
  }

  private static Node node(EnchantingTableScreen screen, String branch) {
    for (Node node : screen.enchantingTab().branchManager().getAllNodes()) {
      if (branch.equals(node.branchId())) {
        return node;
      }
    }
    throw new IllegalStateException("no " + branch + " node");
  }

  /** The Sharpness level on the sword in the table's tool slot, read on the server. */
  private static int sharpnessOnSword(Harness h) throws Exception {
    return h.onServer(
        () ->
            EnchantmentHelper.getEnchantmentLevel(
                Enchantments.SHARPNESS,
                EnchantScenarios.tool(EnchantScenarios.serverMenu(h)).getStack()));
  }

  private static EnchantingTableScreen screen() {
    return (EnchantingTableScreen) Minecraft.getMinecraft().currentScreen;
  }
}
