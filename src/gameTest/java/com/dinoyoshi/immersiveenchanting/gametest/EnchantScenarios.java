package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableMenu;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.gui.canvas.Canvas;
import com.dinoyoshi.immersiveenchanting.gui.canvas.CanvasCamera;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.NodeTooltip;
import com.dinoyoshi.immersiveenchanting.networking.EnchantPacket;
import com.dinoyoshi.immersiveenchanting.networking.ModPackets;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;

/**
 * Scenarios for clicking enchantment nodes: what a successful enchant takes, and what a refusal
 * leaves.
 */
final class EnchantScenarios {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String UNBREAKING = "minecraft:unbreaking";
  private static final String LOOTING = "minecraft:looting";
  private static final Item CACTUS = Item.getItemFromBlock(Blocks.CACTUS);
  private static final int XP_LEVELS = 10;
  private static final int PLAYER_SLOTS_START = 3;

  /**
   * How long a refused request is given to arrive and be handled before nothing-happened is read.
   */
  private static final int REFUSAL_TICKS = 10;

  private EnchantScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario("enchant-sharpness-1", EnchantScenarios::sharpnessOne),
        new Scenario("locked-enchantment-refused", EnchantScenarios::lockedRefused),
        new Scenario("enchant-sharpness-2", EnchantScenarios::sharpnessTwo),
        new Scenario("enchant-unaffordable", EnchantScenarios::unaffordable),
        new Scenario("enchant-plain-book", EnchantScenarios::plainBook),
        new Scenario("enchant-creative", EnchantScenarios::creative),
        new Scenario("enchant-enchanted-book", EnchantScenarios::enchantedBook),
        new Scenario("enchant-top-level", EnchantScenarios::topLevel));
  }

  /** Sharpness I costs one cactus and one lapis, and the experience stays at level 10. */
  private static String sharpnessOne(Harness h) throws Exception {
    BlockPos table = setUp(h, 240);
    give(h, "minecraft:diamond_sword", Items.DIAMOND_SWORD, 0, 1);
    EnchantingScenarios.openTable(h, table);
    load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
    loadLapis(h);
    load(h, CACTUS, 0, EnchantScenarios::cost);

    awaitClientNode(h, SHARPNESS, 1);
    clickNode(h, SHARPNESS, 1);
    awaitServerEnchant(h, Enchantments.SHARPNESS, 1);

    h.check(fuelCount(h) == 9, "lapis is " + fuelCount(h) + ", not 9");
    h.check(costCount(h) == 9, "cactus is " + costCount(h) + ", not 9");
    h.check(experience(h) == XP_LEVELS, "experience is " + experience(h) + ", not 10");
    h.screenshot("after-enchant");
    EnchantingScenarios.closeScreen(h);
    return "Sharpness I took 1 cactus and 1 lapis, and the experience stayed at 10";
  }

  /** Looting I is locked, so the packet is refused and nothing is consumed. */
  private static String lockedRefused(Harness h) throws Exception {
    BlockPos table = setUp(h, 260);
    give(h, "minecraft:diamond_sword", Items.DIAMOND_SWORD, 0, 1);
    give(h, "minecraft:diamond", Items.DIAMOND, 0, 2);
    EnchantingScenarios.openTable(h, table);
    load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
    loadLapis(h);
    load(h, Items.DIAMOND, 0, EnchantScenarios::cost);

    h.onClient(
        () -> {
          ModPackets.sendToServer(new EnchantPacket(LOOTING, 1));
          return null;
        });
    awaitRefused(h);

    h.check(enchantLevel(h, Enchantments.LOOTING) == 0, "looting was applied");
    h.check(fuelCount(h) == 10, "lapis is " + fuelCount(h) + ", not 10");
    h.check(costCount(h) == 2, "diamonds are " + costCount(h) + ", not 2");
    h.check(experience(h) == XP_LEVELS, "experience is " + experience(h) + ", not 10");
    EnchantingScenarios.closeScreen(h);
    return "Looting I is refused with nothing consumed";
  }

  /**
   * Sharpness II costs one flint, two lapis and no experience. A packet for Sharpness IV skips a
   * level, so it is refused and nothing is consumed.
   */
  private static String sharpnessTwo(Harness h) throws Exception {
    BlockPos table = setUp(h, 280);
    give(h, "minecraft:diamond_sword", Items.DIAMOND_SWORD, 0, 1);
    EnchantingScenarios.openTable(h, table);
    load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
    loadLapis(h);
    load(h, CACTUS, 0, EnchantScenarios::cost);
    awaitClientNode(h, SHARPNESS, 1);
    clickNode(h, SHARPNESS, 1);
    awaitServerEnchant(h, Enchantments.SHARPNESS, 1);

    clearToPlayer(h, EnchantScenarios::cost);
    give(h, "minecraft:flint", Items.FLINT, 0, 1);
    load(h, Items.FLINT, 0, EnchantScenarios::cost);
    awaitClientEnchant(h, Enchantments.SHARPNESS, 1);
    clickNode(h, SHARPNESS, 2);
    awaitServerEnchant(h, Enchantments.SHARPNESS, 2);

    h.check(costCount(h) == 0, "flint is " + costCount(h) + ", not 0");
    h.check(fuelCount(h) == 7, "lapis is " + fuelCount(h) + ", not 7");
    h.check(experience(h) == XP_LEVELS, "experience is " + experience(h) + ", not 10");

    give(h, "minecraft:flint", Items.FLINT, 0, 1);
    load(h, Items.FLINT, 0, EnchantScenarios::cost);
    h.awaitUntil(
        "the flint to reach the table",
        true,
        () -> serverMenu(h).getCostSlot().getStack().getCount() == 1,
        200);
    h.onClient(
        () -> {
          ModPackets.sendToServer(new EnchantPacket(SHARPNESS, 4));
          return null;
        });
    awaitRefused(h);

    h.check(enchantLevel(h, Enchantments.SHARPNESS) == 2, "sharpness is not still II");
    h.check(costCount(h) == 1, "flint is " + costCount(h) + ", not 1");
    h.check(fuelCount(h) == 7, "lapis is " + fuelCount(h) + ", not 7");
    h.check(experience(h) == XP_LEVELS, "experience is " + experience(h) + ", not 10");
    EnchantingScenarios.closeScreen(h);
    return "Sharpness II took 1 flint and 2 lapis, and skipping to IV was refused";
  }

  /**
   * Sharpness climbs from I to V on its default costs. Each level plays the table's sound, and only
   * the last one plays the beacon sound.
   */
  private static String topLevel(Harness h) throws Exception {
    BlockPos table = setUp(h, 2200);
    give(h, "minecraft:diamond_sword", Items.DIAMOND_SWORD, 0, 1);
    give(h, "minecraft:dye", Items.DYE, 4, 54);
    EnchantingScenarios.openTable(h, table);
    load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
    loadLapis(h);

    Item[] costs = {CACTUS, Items.FLINT, Items.PRISMARINE_SHARD, Items.QUARTZ, Items.DIAMOND};
    String[] ids = {
      "minecraft:cactus",
      "minecraft:flint",
      "minecraft:prismarine_shard",
      "minecraft:quartz",
      "minecraft:diamond"
    };
    for (int level = 1; level <= 5; level++) {
      Item item = costs[level - 1];
      if (h.onServer(() -> !serverMenu(h).getCostSlot().getStack().isEmpty())) {
        clearToPlayer(h, EnchantScenarios::cost);
      }
      if (item != CACTUS) {
        give(h, ids[level - 1], item, 0, 1);
      }
      load(h, item, 0, EnchantScenarios::cost);
      if (level == 1) {
        awaitClientNode(h, SHARPNESS, 1);
      } else {
        awaitClientEnchant(h, Enchantments.SHARPNESS, level - 1);
      }
      SoundRecorder.clear();
      clickNode(h, SHARPNESS, level);
      awaitServerEnchant(h, Enchantments.SHARPNESS, level);
      awaitSynced(h);

      boolean beacon = false;
      boolean tableSound = false;
      for (SoundRecorder.Played played : SoundRecorder.heard()) {
        beacon |= played.name.equals("immersiveenchanting:block.beacon.power_select");
        tableSound |= played.name.equals("minecraft:block.enchantment_table.use");
      }
      if (level < 5) {
        h.check(tableSound && !beacon, "level " + level + " played the wrong sound");
      } else {
        h.check(beacon && !tableSound, "the top level did not play only the beacon sound");
      }
    }
    h.check(
        enchantLevel(h, Enchantments.SHARPNESS) == 5,
        "sharpness is " + enchantLevel(h, Enchantments.SHARPNESS) + ", not V");
    EnchantingScenarios.closeScreen(h);
    return "Sharpness I to V on the default costs, the table sound for each level and the beacon"
        + " sound only for V";
  }

  /** With no cactus in the cost slot, Sharpness I is refused and nothing is consumed. */
  private static String unaffordable(Harness h) throws Exception {
    BlockPos table = setUp(h, 300);
    give(h, "minecraft:diamond_sword", Items.DIAMOND_SWORD, 0, 1);
    EnchantingScenarios.openTable(h, table);
    load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
    loadLapis(h);
    awaitClientNode(h, SHARPNESS, 1);
    clickNode(h, SHARPNESS, 1);
    awaitRefused(h);

    h.check(enchantLevel(h, Enchantments.SHARPNESS) == 0, "sharpness was applied");
    h.check(fuelCount(h) == 10, "lapis is " + fuelCount(h) + ", not 10");
    h.check(experience(h) == XP_LEVELS, "experience is " + experience(h) + ", not 10");
    EnchantingScenarios.closeScreen(h);
    return "Sharpness I without cactus is refused with nothing consumed";
  }

  /** A plain book becomes an enchanted book that stores Sharpness I. */
  private static String plainBook(Harness h) throws Exception {
    BlockPos table = setUp(h, 320);
    give(h, "minecraft:book", Items.BOOK, 0, 1);
    EnchantingScenarios.openTable(h, table);
    load(h, Items.BOOK, 0, EnchantScenarios::tool);
    loadLapis(h);
    load(h, CACTUS, 0, EnchantScenarios::cost);
    awaitClientNode(h, SHARPNESS, 1);
    clickNode(h, SHARPNESS, 1);
    awaitServerEnchant(h, Enchantments.SHARPNESS, 1);

    h.check(
        h.onServer(() -> serverMenu(h).getToolSlot().getStack().getItem() == Items.ENCHANTED_BOOK),
        "the tool is not an enchanted book");
    h.check(fuelCount(h) == 9, "lapis is " + fuelCount(h) + ", not 9");
    h.check(costCount(h) == 9, "cactus is " + costCount(h) + ", not 9");
    EnchantingScenarios.closeScreen(h);
    return "a plain book becomes an enchanted book with Sharpness I, for 1 cactus and 1 lapis";
  }

  /**
   * An enchanted book storing Sharpness I shows its other branches and Sharpness II as the next
   * node, and takes Sharpness II for 1 flint and 2 lapis, staying an enchanted book.
   */
  private static String enchantedBook(Harness h) throws Exception {
    BlockPos table = setUp(h, 580);
    RemovalScenarios.giveEnchanted(
        h,
        "minecraft:enchanted_book",
        "{StoredEnchantments:[{id:16s,lvl:1s}]}",
        Items.ENCHANTED_BOOK,
        Enchantments.SHARPNESS,
        1);
    give(h, "minecraft:flint", Items.FLINT, 0, 1);
    EnchantingScenarios.openTable(h, table);
    load(h, Items.ENCHANTED_BOOK, 0, EnchantScenarios::tool);
    loadLapis(h);
    load(h, Items.FLINT, 0, EnchantScenarios::cost);
    awaitClientNode(h, SHARPNESS, 2);
    h.check(h.onClient(() -> hasBranch(UNBREAKING)), "the book has no unbreaking branch");
    String next = h.onClient(() -> findNode(screen(), SHARPNESS, 2).getState().name());
    h.check("UNOBTAINED".equals(next), "sharpness II is " + next + ", not the next node");

    clickNode(h, SHARPNESS, 2);
    awaitServerEnchant(h, Enchantments.SHARPNESS, 2);
    h.check(
        h.onServer(() -> serverMenu(h).getToolSlot().getStack().getItem() == Items.ENCHANTED_BOOK),
        "the tool stopped being an enchanted book");
    h.check(costCount(h) == 0, "flint is " + costCount(h) + ", not 0");
    h.check(fuelCount(h) == 8, "lapis is " + fuelCount(h) + ", not 8");
    h.check(experience(h) == XP_LEVELS, "experience is " + experience(h) + ", not 10");
    EnchantingScenarios.closeScreen(h);
    return "an enchanted book storing Sharpness I takes Sharpness II for 1 flint and 2 lapis";
  }

  private static boolean hasBranch(String branch) {
    for (Node node : screen().enchantingTab().branchManager().getAllNodes()) {
      if (node.branchId().equals(branch)) {
        return true;
      }
    }
    return false;
  }

  /** Creative players enchant for free: nothing is consumed and the experience stays. */
  private static String creative(Harness h) throws Exception {
    BlockPos table = setUp(h, 340);
    give(h, "minecraft:diamond_sword", Items.DIAMOND_SWORD, 0, 1);
    EnchantingScenarios.openTable(h, table);
    load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
    loadLapis(h);
    load(h, CACTUS, 0, EnchantScenarios::cost);
    String player = h.clientPlayerName();
    h.runServerCommand("gamemode creative " + player);
    try {
      awaitClientNode(h, SHARPNESS, 1);
      clickNode(h, SHARPNESS, 1);
      awaitServerEnchant(h, Enchantments.SHARPNESS, 1);

      h.check(fuelCount(h) == 10, "lapis is " + fuelCount(h) + ", not 10");
      h.check(costCount(h) == 10, "cactus is " + costCount(h) + ", not 10");
      h.check(experience(h) == XP_LEVELS, "experience is " + experience(h) + ", not 10");
    } finally {
      EnchantingScenarios.closeScreen(h);
      h.runServerCommand("gamemode survival " + player);
    }
    return "a creative player enchants Sharpness I and nothing is consumed";
  }

  // Setup.

  /** Places the table and two shelves as the reference does, then gives lapis and cactus and XP. */
  static BlockPos setUp(Harness h, int x, String... extraBooks) throws Exception {
    BlockPos table = new BlockPos(x, 4, 0);
    BlockPos shelf = new BlockPos(x + 2, 4, 0);
    BlockPos empty = new BlockPos(x, 4, -2);
    h.teleport(table.getX() + 0.5, 4, table.getZ() + 3.5, 180F, 0F);
    h.placeBlock(table, Blocks.ENCHANTING_TABLE.getDefaultState());
    Scenarios.placeShelf(h, shelf);
    EnchantingScenarios.insertBook(h, shelf, 0, SHARPNESS);
    EnchantingScenarios.insertBook(h, shelf, 1, UNBREAKING);
    for (int i = 0; i < extraBooks.length; i++) {
      EnchantingScenarios.insertBook(h, shelf, 2 + i, extraBooks[i]);
    }
    Scenarios.placeShelf(h, empty);

    String player = h.clientPlayerName();
    h.runServerCommand("clear " + player);
    h.onServer(
        () -> {
          EntityPlayerMP player1 = h.serverPlayer();
          player1.experienceLevel = 0;
          player1.addExperienceLevel(XP_LEVELS);
          return null;
        });
    give(h, "minecraft:dye", Items.DYE, 4, 10);
    give(h, "minecraft:cactus", CACTUS, 0, 10);
    return table;
  }

  static void give(Harness h, String id, Item item, int meta, int count) throws Exception {
    awaitGiven(h, id, item, meta, count, sendGive(h, id, item, meta, count));
  }

  /** Gives a tool and then its fuel in one go, waiting for both at the end. */
  static void giveBoth(
      Harness h, String toolId, Item tool, String fuelId, Item fuel, int fuelMeta, int fuelCount)
      throws Exception {
    int toolBefore = sendGive(h, toolId, tool, 0, 1);
    int fuelBefore = sendGive(h, fuelId, fuel, fuelMeta, fuelCount);
    awaitGiven(h, toolId, tool, 0, 1, toolBefore);
    awaitGiven(h, fuelId, fuel, fuelMeta, fuelCount, fuelBefore);
  }

  private static int sendGive(Harness h, String id, Item item, int meta, int count)
      throws Exception {
    int before = h.onClient(() -> countOnClient(item, meta));
    h.runServerCommand("give " + h.clientPlayerName() + " " + id + " " + count + " " + meta);
    return before;
  }

  private static void awaitGiven(Harness h, String id, Item item, int meta, int count, int before)
      throws Exception {
    h.awaitUntil(
        "the " + id + " to reach the client",
        false,
        () -> countOnClient(item, meta) == before + count,
        200);
  }

  static void loadLapis(Harness h) throws Exception {
    load(h, Items.DYE, 4, EnchantScenarios::fuel);
  }

  /** Clicks a stack from the player's inventory, then clicks the table slot to put it there. */
  static void load(Harness h, Item item, int meta, Function<EnchantingTableMenu, Slot> target)
      throws Exception {
    moveToTable(h, item, meta, target);
    h.awaitUntil(
        "the " + item.getRegistryName() + " to reach the table",
        true,
        () -> {
          ItemStack stack = target.apply(serverMenu(h)).getStack();
          return stack.getItem() == item && stack.getMetadata() == meta;
        },
        200);
  }

  /** The two clicks of {@link #load}, without waiting for the server. */
  static void moveToTable(
      Harness h, Item item, int meta, Function<EnchantingTableMenu, Slot> target) throws Exception {
    h.onClient(
        () -> {
          Container container = Minecraft.getMinecraft().player.openContainer;
          int from = findPlayerSlot(container, item, meta, true);
          h.check(from >= 0, "no " + item.getRegistryName() + " in the player's inventory");
          click(container, from);
          click(container, target.apply((EnchantingTableMenu) container).slotNumber);
          return null;
        });
  }

  /** Moves whatever the table slot holds back to the first empty slot of the player's inventory. */
  static void clearToPlayer(Harness h, Function<EnchantingTableMenu, Slot> target)
      throws Exception {
    h.onClient(
        () -> {
          Container container = Minecraft.getMinecraft().player.openContainer;
          click(container, target.apply((EnchantingTableMenu) container).slotNumber);
          click(container, findPlayerSlot(container, null, 0, false));
          return null;
        });
    h.awaitUntil(
        "the table slot to empty",
        true,
        () -> target.apply(serverMenu(h)).getStack().isEmpty(),
        200);
  }

  private static void click(Container container, int slot) {
    Minecraft mc = Minecraft.getMinecraft();
    mc.playerController.windowClick(container.windowId, slot, 0, ClickType.PICKUP, mc.player);
  }

  /**
   * The first player-inventory slot holding the item and meta, or the first empty one when the item
   * is null and wantFilled is false.
   */
  private static int findPlayerSlot(Container container, Item item, int meta, boolean wantFilled) {
    for (int i = PLAYER_SLOTS_START; i < container.inventorySlots.size(); i++) {
      Slot slot = container.getSlot(i);
      if (wantFilled) {
        ItemStack stack = slot.getStack();
        if (stack.getItem() == item && stack.getMetadata() == meta && !stack.isEmpty()) {
          return i;
        }
      } else if (!slot.getHasStack()) {
        return i;
      }
    }
    return -1;
  }

  // Clicking.

  /**
   * Drags the canvas into view when the node is off screen, hovers the node, then clicks its centre
   * through the screen, as a mouse does.
   */
  static void clickNode(Harness h, String branch, int position) throws Exception {
    h.onClient(
        () -> {
          EnchantingTableScreen screen = screen();
          Node node = findNode(screen, branch, position);
          panToNode(screen, node);
          int x = (int) screen.canvas().canvasToScreen(node.canvasX() + Node.WIDTH / 2f, 0).x;
          int y = (int) screen.canvas().canvasToScreen(0, node.canvasY() + Node.HEIGHT / 2f).y;
          screen.drawScreen(0, 0, 0F);
          screen.drawScreen(x, y, 0F);
          NodeTooltip tooltip = screen.tooltipManager().getActiveTooltip();
          h.check(
              tooltip != null && branch.equals(tooltip.node().branchId()),
              "hovering the " + branch + " node at " + x + "," + y + " did not open its tooltip");
          screen.mouseClicked(x, y, 0);
          return null;
        });
  }

  /**
   * Drags the canvas so the node's centre is in the middle of the viewport, if it is not in view.
   */
  static void panToNode(EnchantingTableScreen screen, Node node) {
    CanvasCamera camera = screen.camera();
    Canvas.Vector at =
        screen
            .canvas()
            .canvasToScreen(node.canvasX() + Node.WIDTH / 2f, node.canvasY() + Node.HEIGHT / 2f);
    if (camera.isMouseOverViewport((int) at.x, (int) at.y)) {
      return;
    }
    int centreX = camera.VIEWPORT_X + camera.VIEWPORT_WIDTH / 2;
    int centreY = camera.VIEWPORT_Y + camera.VIEWPORT_HEIGHT / 2;
    camera.onMouseClick(centreX, centreY, 0);
    camera.onMouseDrag(centreX + centreX - (int) at.x, centreY + centreY - (int) at.y);
    camera.onMouseRelease();
  }

  static Node findNode(EnchantingTableScreen screen, String branch, int position) {
    Node node = nodeOrNull(screen, branch, position);
    if (node == null) {
      throw new IllegalStateException("no " + branch + " node at level " + position);
    }
    return node;
  }

  private static Node nodeOrNull(EnchantingTableScreen screen, String branch, int position) {
    for (Node node : screen.enchantingTab().branchManager().getAllNodes()) {
      if (node.branchId().equals(branch) && node.getPosition() == position - 1) {
        return node;
      }
    }
    return null;
  }

  // Observation.

  /**
   * Waits until the table offers both reference enchantments, then the node wait covers the screen.
   */
  static void awaitOffer(Harness h) throws Exception {
    h.awaitUntil(
        "the table to offer sharpness and unbreaking",
        false,
        () -> {
          EnchantingTableMenu menu = clientMenu();
          if (menu == null) {
            return false;
          }
          List<String> offered = menu.getAvailableEnchantments();
          return offered.size() == 2 && offered.contains(SHARPNESS) && offered.contains(UNBREAKING);
        },
        200);
  }

  /** Waits for the reference offer, then for the node. */
  static void awaitClientNode(Harness h, String branch, int position) throws Exception {
    awaitOffer(h);
    awaitNode(h, branch, position);
  }

  /** Waits for a node that does not depend on the shelves, such as replicate. */
  static void awaitNode(Harness h, String branch, int position) throws Exception {
    h.awaitUntil(
        "the " + branch + " node at level " + position,
        false,
        () -> {
          EnchantingTableScreen screen = screen();
          if (screen == null) {
            return false;
          }
          Node node = nodeOrNull(screen, branch, position);
          if (node == null) {
            return false;
          }
          panToNode(screen, node);
          return hoverOpensTooltip(screen, node);
        },
        200);
  }

  /** Whether hovering the middle of the node opens its tooltip, which a click needs. */
  private static boolean hoverOpensTooltip(EnchantingTableScreen screen, Node node) {
    int x = (int) screen.canvas().canvasToScreen(node.canvasX() + Node.WIDTH / 2f, 0).x;
    int y = (int) screen.canvas().canvasToScreen(0, node.canvasY() + Node.HEIGHT / 2f).y;
    screen.drawScreen(0, 0, 0F);
    screen.drawScreen(x, y, 0F);
    NodeTooltip tooltip = screen.tooltipManager().getActiveTooltip();
    return tooltip != null && node.branchId().equals(tooltip.node().branchId());
  }

  static void awaitClientEnchant(Harness h, Enchantment enchantment, int level) throws Exception {
    h.awaitUntil(
        "the client to show " + enchantment.getRegistryName() + " " + level,
        false,
        () -> {
          EnchantingTableMenu menu = clientMenu();
          return menu != null
              && EnchantmentUtil.getEnchantmentLevel(menu.getToolSlot().getStack(), enchantment)
                  == level;
        },
        200);
    awaitSynced(h);
  }

  /**
   * Waits until the client's table slots hold what the server's do. A dedicated server cannot be
   * read from here, so there the sync gets a short fixed wait.
   */
  static void awaitSynced(Harness h) throws Exception {
    if (Harness.dedicated()) {
      h.awaitTicks(REFUSAL_TICKS);
      return;
    }
    for (int i = 0; ; i++) {
      List<ItemStack> server = h.onServer(() -> slots(serverMenu(h)));
      boolean same =
          h.onClient(
              () -> {
                EnchantingTableMenu menu = clientMenu();
                return menu != null && sameStacks(server, slots(menu));
              });
      if (same) {
        return;
      }
      if (i >= 200) {
        throw new ScenarioFailed("timed out waiting for the client table to match the server");
      }
      h.awaitTicks(1);
    }
  }

  /**
   * Waits for a request the server refuses. Nothing changes, so there is nothing to wait for: the
   * request is given a few ticks to arrive, then the server is asked to finish what it has queued.
   */
  static void awaitRefused(Harness h) throws Exception {
    h.awaitTicks(REFUSAL_TICKS);
    if (!Harness.dedicated()) {
      h.onServer(() -> null);
    }
    awaitSynced(h);
  }

  /** Waits until the client has started the named sound. */
  static void awaitSound(Harness h, String name) throws Exception {
    h.awaitUntil(
        "the client to play " + name,
        false,
        () -> {
          for (SoundRecorder.Played played : SoundRecorder.heard()) {
            if (played.name.equals(name)) {
              return true;
            }
          }
          return false;
        },
        200);
  }

  private static List<ItemStack> slots(EnchantingTableMenu menu) {
    return Arrays.asList(
        menu.getToolSlot().getStack().copy(),
        menu.getFuelSlot().getStack().copy(),
        menu.getCostSlot().getStack().copy());
  }

  private static boolean sameStacks(List<ItemStack> a, List<ItemStack> b) {
    for (int i = 0; i < a.size(); i++) {
      if (!ItemStack.areItemStacksEqual(a.get(i), b.get(i))) {
        return false;
      }
    }
    return true;
  }

  static void awaitServerEnchant(Harness h, Enchantment enchantment, int level) throws Exception {
    h.awaitUntil(
        "the sword to have " + enchantment.getRegistryName() + " " + level,
        true,
        () ->
            EnchantmentUtil.getEnchantmentLevel(serverMenu(h).getToolSlot().getStack(), enchantment)
                == level,
        200);
  }

  private static int enchantLevel(Harness h, Enchantment enchantment) throws Exception {
    return h.onServer(
        () ->
            EnchantmentUtil.getEnchantmentLevel(
                serverMenu(h).getToolSlot().getStack(), enchantment));
  }

  static int fuelCount(Harness h) throws Exception {
    return h.onServer(() -> serverMenu(h).getFuelSlot().getStack().getCount());
  }

  static int costCount(Harness h) throws Exception {
    return h.onServer(() -> serverMenu(h).getCostSlot().getStack().getCount());
  }

  static int experience(Harness h) throws Exception {
    return h.onServer(() -> h.serverPlayer().experienceLevel);
  }

  private static int countOnClient(Item item, int meta) {
    int total = 0;
    for (ItemStack stack : Minecraft.getMinecraft().player.inventory.mainInventory) {
      if (stack.getItem() == item && stack.getMetadata() == meta) {
        total += stack.getCount();
      }
    }
    return total;
  }

  static EnchantingTableScreen screen() {
    return Minecraft.getMinecraft().currentScreen instanceof EnchantingTableScreen
        ? (EnchantingTableScreen) Minecraft.getMinecraft().currentScreen
        : null;
  }

  static EnchantingTableMenu clientMenu() {
    Container container = Minecraft.getMinecraft().player.openContainer;
    return container instanceof EnchantingTableMenu ? (EnchantingTableMenu) container : null;
  }

  static EnchantingTableMenu serverMenu(Harness h) {
    return (EnchantingTableMenu) h.serverPlayer().openContainer;
  }

  static Slot tool(EnchantingTableMenu menu) {
    return menu.getToolSlot();
  }

  static Slot fuel(EnchantingTableMenu menu) {
    return menu.getFuelSlot();
  }

  static Slot cost(EnchantingTableMenu menu) {
    return menu.getCostSlot();
  }
}
