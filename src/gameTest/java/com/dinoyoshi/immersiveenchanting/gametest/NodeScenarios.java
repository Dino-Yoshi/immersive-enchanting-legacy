package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.config.ClientConfig;
import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import com.dinoyoshi.immersiveenchanting.config.ServerSettings;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableMenu;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.gui.canvas.Canvas;
import com.dinoyoshi.immersiveenchanting.gui.canvas.CanvasCamera;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.CentralSlot;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.CostRenderer;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.NodeTooltip;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.RenderedCost;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.TooltipDescription;
import com.dinoyoshi.immersiveenchanting.networking.ModPackets;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.init.Items;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.math.BlockPos;

/** Scenarios for the enchanting tab's nodes: which ones show, their state and their tooltips. */
final class NodeScenarios {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String UNBREAKING = "minecraft:unbreaking";
  private static final String SMITE = "minecraft:smite";
  private static final List<String> SWORD_ENCHANTMENTS =
      Arrays.asList(
          SHARPNESS,
          SMITE,
          "minecraft:bane_of_arthropods",
          "minecraft:knockback",
          "minecraft:fire_aspect",
          "minecraft:looting",
          "minecraft:sweeping",
          UNBREAKING);
  private static final int PLAYER_SLOTS_START = 3;
  private static final int SETTLE_TICKS = 10;
  private static final int MOUSE_OFFSET = 13;
  private static final String SCREENSHOT_DIR_PROPERTY = "immersiveenchanting.gameTestDir";
  private static final String DEFAULT_SCREENSHOT_DIR = "build/game-tests";
  private static final int BOX_BOTTOM_TRIM = 6;
  // A 16 pixel icon at the frame's GUI scale of 2.
  private static final int ICON_PIXELS = 32;
  private static final int STABLE_ATTEMPTS = 5;
  private static final String FORMATTING = "§[0-9a-fk-or]";

  private NodeScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario("node-description", NodeScenarios::nodeDescription),
        new Scenario("tooltip-cost-counts", NodeScenarios::tooltipCostCounts),
        new Scenario("locked-galactic", NodeScenarios::lockedGalactic),
        new Scenario("carousel-advances", NodeScenarios::carouselAdvances),
        new Scenario("node-hover-sound", NodeScenarios::nodeHoverSound),
        new Scenario("reopen-with-tool", NodeScenarios::reopenWithTool));
  }

  /**
   * The reference setup of the open-table scenario: a table, a chiseled bookshelf two blocks away
   * with Sharpness I and Unbreaking I, an empty shelf, and a diamond sword in the tool slot. Checks
   * the branches and nodes the tab then shows, and takes the open-table-nodes screenshot.
   */
  static String referenceNodes(Harness h) throws Exception {
    BlockPos table = setUpReference(h, 140);
    EnchantingTableScreen screen = openWithSword(h, table);
    h.check(screen != null, "the table did not open with the sword");
    awaitNodes(h);

    List<NodeView> nodes = nodes(h);
    Set<String> branches = new HashSet<>();
    for (NodeView node : nodes) {
      branches.add(node.branch);
    }
    h.check(
        branches.equals(new HashSet<>(SWORD_ENCHANTMENTS)),
        "the branches are " + branches + ", not the eight sword enchantments");
    h.check(nodes.size() == SWORD_ENCHANTMENTS.size(), "there are " + nodes.size() + " nodes");
    for (NodeView node : nodes) {
      h.check(node.position == 0, node.branch + " has a node at level " + (node.position + 1));
      boolean unlocked = node.branch.equals(SHARPNESS) || node.branch.equals(UNBREAKING);
      String want = unlocked ? "UNOBTAINED" : "LOCKED";
      h.check(node.state.equals(want), node.branch + " is " + node.state + ", not " + want);
    }
    h.screenshot("open-table-nodes");
    closeScreen(h);
    return "the sword shows its eight enchantments, with Sharpness and Unbreaking unlocked";
  }

  /** Hovering the sharpness node shows its cost: 1 Cactus as material and 1 Lapis Lazuli fuel. */
  private static String nodeDescription(Harness h) throws Exception {
    BlockPos table = setUpReference(h, 160);
    openWithSword(h, table);
    awaitNodes(h);

    Snapshot s = hover(h, SHARPNESS);
    h.check(
        SHARPNESS.equals(s.tooltipBranch),
        "hovering the sharpness node at "
            + s.mouseX
            + ","
            + s.mouseY
            + " did not open its tooltip (tooltip: "
            + s.tooltipBranch
            + ")");
    h.check(s.lines.contains("Materials: "), "the description has no materials line: " + s.lines);
    h.check(s.lines.contains("Fuel: "), "the description has no fuel line: " + s.lines);
    h.check("1 Cactus".equals(s.material), "the material is " + s.material);
    h.check(
        s.fuelOptions.contains("1 Lapis Lazuli"),
        "the fuel options are " + s.fuelOptions + ", without 1 Lapis Lazuli");

    screenshotWithHover(h, "node-tooltip", s.mouseX, s.mouseY);
    closeScreen(h);
    return "hovering sharpness shows 1 Cactus and 1 Lapis Lazuli";
  }

  /**
   * The material and fuel icons of a node tooltip show how many of the item the level takes, and
   * drawing the number leaves the rest of the box as it was.
   */
  private static String tooltipCostCounts(Harness h) throws Exception {
    BlockPos table = setUpReference(h, 180);
    openWithSword(h, table);
    awaitNodes(h);

    Snapshot s = hover(h, SHARPNESS);
    h.check(SHARPNESS.equals(s.tooltipBranch), "hovering sharpness did not open its tooltip");
    for (boolean material : new boolean[] {true, false}) {
      String name = material ? "material" : "fuel";
      Rectangle changed = h.onClient(() -> changedByCount(s.mouseX, s.mouseY, material));
      h.check(!changed.isEmpty(), "the " + name + " icon looks the same for 1 item and for 4");
      h.check(
          changed.width <= ICON_PIXELS && changed.height <= ICON_PIXELS,
          "the " + name + " count changed more than its icon: " + changed);
    }
    closeScreen(h);
    return "the material and fuel icons draw their counts";
  }

  /** Where the description box differs between 1 and 4 of the cost's item; empty if nowhere. */
  private static Rectangle changedByCount(int mouseX, int mouseY, boolean material) {
    // Real frames since the hover closed the tooltip. Opening it builds new stacks, so draw first.
    drawFrame(mouseX, mouseY);
    CostRenderer renderer = screen().enchantmentCostRenderer();
    // The icon cycles through the options, so each one takes the count under test.
    List<RenderedCost> options =
        material ? renderer.renderedCostOptions() : renderer.renderedFuelOptions();
    List<Integer> counts = new ArrayList<>();
    for (RenderedCost option : options) {
      counts.add(option.stack().getCount());
    }
    try {
      // The icon can move on to its next option between frames. Only a comparison between two
      // equal frames of 1 item counts.
      for (int attempt = 0; attempt < STABLE_ATTEMPTS; attempt++) {
        setCounts(options, 1);
        BufferedImage one = drawFrame(mouseX, mouseY);
        setCounts(options, 4);
        BufferedImage four = drawFrame(mouseX, mouseY);
        setCounts(options, 1);
        if (difference(one, drawFrame(mouseX, mouseY)).isEmpty()) {
          return difference(one, four);
        }
      }
      throw new IllegalStateException("the same tooltip never drew the same frame twice");
    } finally {
      for (int i = 0; i < options.size(); i++) {
        options.get(i).stack().setCount(counts.get(i));
      }
    }
  }

  private static void setCounts(List<RenderedCost> options, int count) {
    for (RenderedCost option : options) {
      option.stack().setCount(count);
    }
  }

  /** The smallest rectangle holding every pixel that differs; empty if none does. */
  private static Rectangle difference(BufferedImage a, BufferedImage b) {
    Rectangle changed = new Rectangle();
    for (int x = 0; x < a.getWidth(); x++) {
      for (int y = 0; y < a.getHeight(); y++) {
        if (a.getRGB(x, y) != b.getRGB(x, y)) {
          Rectangle pixel = new Rectangle(x, y, 1, 1);
          changed = changed.isEmpty() ? pixel : changed.union(pixel);
        }
      }
    }
    return changed;
  }

  /**
   * The pixels of the description box. Item glints elsewhere and the background just under the box
   * animate, so both are left out.
   */
  private static BufferedImage drawFrame(int mouseX, int mouseY) {
    Minecraft mc = Minecraft.getMinecraft();
    mc.getFramebuffer().framebufferClear();
    mc.getFramebuffer().bindFramebuffer(true);
    screen().drawScreen(mouseX, mouseY, 0F);
    BufferedImage frame =
        ScreenShotHelper.createScreenshot(mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
    TooltipDescription box = tooltipNode().description();
    int scale = new ScaledResolution(mc).getScaleFactor();
    int width = box.getWidth() * scale;
    int height = (box.getHeight() - BOX_BOTTOM_TRIM) * scale;
    return frame.getSubimage(box.x() * scale, box.y() * scale, width, height);
  }

  /**
   * A locked node's title is drawn in the galactic alphabet while the server asks for obfuscation,
   * and in the standard font once the server turns that off. The setting is restored afterwards.
   */
  private static String lockedGalactic(Harness h) throws Exception {
    BlockPos table = setUpReference(h, 800);
    openWithSword(h, table);
    awaitNodes(h);

    Snapshot locked = hover(h, SMITE);
    h.check(
        SMITE.equals(locked.tooltipBranch),
        "hovering the smite node at "
            + locked.mouseX
            + ","
            + locked.mouseY
            + " did not open its tooltip (tooltip: "
            + locked.tooltipBranch
            + ")");
    h.check(locked.galactic, "the locked title is not drawn in the galactic font: " + locked.title);
    screenshotWithHover(h, "locked-galactic", locked.mouseX, locked.mouseY);
    closeScreen(h);

    try {
      setObfuscation(h, false);
      openWithSword(h, table);
      awaitNodes(h);
      Snapshot readable = hover(h, SMITE);
      h.check(
          SMITE.equals(readable.tooltipBranch),
          "hovering the smite node did not open its tooltip (tooltip: "
              + readable.tooltipBranch
              + ") at "
              + readable.mouseX
              + ","
              + readable.mouseY
              + ")");
      h.check(!readable.galactic, "the locked title is still galactic: " + readable.title);
      closeScreen(h);
    } finally {
      setObfuscation(h, true);
    }
    return "a locked title is galactic, and standard once the server turns that off";
  }

  /**
   * Hovering a node with several fuel items cycles the fuel: after one carousel interval the shown
   * item is the next one. The test registers emerald as a second gemLapis item.
   */
  private static String carouselAdvances(Harness h) throws Exception {
    BlockPos table = setUpReference(h, 760);
    openWithSword(h, table);
    awaitNodes(h);

    Snapshot s = hover(h, SHARPNESS);
    h.check(
        SHARPNESS.equals(s.tooltipBranch),
        "hovering the sharpness node did not open its tooltip (tooltip: " + s.tooltipBranch + ")");
    h.check(
        s.fuelOptions.contains("1 Lapis Lazuli") && s.fuelOptions.contains("1 Emerald"),
        "the fuel options are " + s.fuelOptions + ", not lapis and emerald");
    String first = h.onClient(() -> describeCost(false));
    h.awaitUntil(
        "the fuel to move on to the next item",
        false,
        () -> !first.equals(describeCost(false)),
        200);
    String next = h.onClient(() -> describeCost(false));
    h.check(!first.equals(next), "the fuel stayed " + first);

    screenshotWithHover(h, "fuel-carousel", s.mouseX, s.mouseY);
    closeScreen(h);
    return "the fuel moves from " + first + " to " + next + " within the carousel interval";
  }

  /**
   * Hovering the sharpness node plays its node sound: the 1.12.2 item.spear.attack under the mod's
   * name, at volume 0.5 and the position's pitch. With the client setting off nothing plays.
   */
  private static String nodeHoverSound(Harness h) throws Exception {
    BlockPos table = setUpReference(h, 780);
    openWithSword(h, table);
    awaitNodes(h);

    Snapshot on = hover(h, SHARPNESS);
    h.check(SHARPNESS.equals(on.tooltipBranch), "the sharpness tooltip did not open");
    SoundRecorder.Played sound = null;
    for (SoundRecorder.Played played : on.sounds) {
      if (played.name.equals("immersiveenchanting:item.spear.attack")) {
        sound = played;
      }
    }
    h.check(sound != null, "no sharpness sound played, heard " + names(on.sounds));
    h.check(sound.volume == 0.5F, "the sharpness sound is at volume " + sound.volume);
    float pitch = Math.min(1.0F + 0.5F * on.position, 2.0F);
    h.check(
        sound.pitch == pitch, "the sharpness sound is at pitch " + sound.pitch + ", not " + pitch);

    h.onClient(
        () -> {
          ClientConfig.playNodeHoverSounds = false;
          return null;
        });
    try {
      Snapshot off = hover(h, SHARPNESS);
      h.check(
          SHARPNESS.equals(off.tooltipBranch), "the sharpness tooltip did not open with sound off");
      h.check(off.sounds.isEmpty(), "sounds played with hover sounds off: " + names(off.sounds));
    } finally {
      h.onClient(
          () -> {
            ClientConfig.playNodeHoverSounds = true;
            return null;
          });
    }
    closeScreen(h);
    return "hovering sharpness plays its node sound, and nothing with the setting off";
  }

  private static List<String> names(List<SoundRecorder.Played> sounds) {
    List<String> names = new ArrayList<>();
    for (SoundRecorder.Played sound : sounds) {
      names.add(sound.name);
    }
    return names;
  }

  /**
   * Reopening the table with the sword already in it centres the canvas: the central slot sits at
   * the viewport's centre and every node's centre is inside the viewport.
   */
  private static String reopenWithTool(Harness h) throws Exception {
    BlockPos table = setUpReference(h, 200);
    openWithSword(h, table);
    awaitNodes(h);
    closeScreen(h);

    EnchantingScenarios.openTable(h, table);
    awaitNodes(h);
    Placement placed = h.onClient(NodeScenarios::placement);
    h.check(
        placed.slotOffsetX <= 1 && placed.slotOffsetY <= 1,
        "the central slot is "
            + placed.slotOffsetX
            + ","
            + placed.slotOffsetY
            + " px from the viewport centre");
    h.check(placed.outside.isEmpty(), "nodes outside the viewport: " + placed.outside);
    float zoomBefore = h.onClient(() -> screen().camera().zoom());
    h.onClient(
        () -> {
          CanvasCamera camera = screen().camera();
          camera.onMouseScrolled(camera.VIEWPORT_X + 12, camera.VIEWPORT_Y + 12, 1.0);
          return null;
        });
    float zoomAfter = h.onClient(() -> screen().camera().zoom());
    h.check(zoomAfter > zoomBefore, "a wheel notch after reopening did not zoom: " + zoomBefore);
    closeScreen(h);
    return "reopening with the sword in the table centres the slot, keeps every node inside and"
        + " still zooms";
  }

  /** Where the central slot sits against the viewport, and which node centres are outside it. */
  private static final class Placement {
    double slotOffsetX;
    double slotOffsetY;
    List<String> outside = new ArrayList<>();
  }

  private static Placement placement() {
    EnchantingTableScreen screen = screen();
    CanvasCamera camera = screen.camera();
    Canvas canvas = screen.canvas();
    CentralSlot slot = screen.enchantingTab().centralSlot();
    Canvas.Vector centre = canvas.canvasToScreen(slot.canvasX() + 16, slot.canvasY() + 16);
    double viewCentreX = camera.VIEWPORT_X + camera.VIEWPORT_WIDTH / 2.0;
    double viewCentreY = camera.VIEWPORT_Y + camera.VIEWPORT_HEIGHT / 2.0;

    Placement placed = new Placement();
    placed.slotOffsetX = Math.abs(centre.x - viewCentreX);
    placed.slotOffsetY = Math.abs(centre.y - viewCentreY);
    for (Node node : nodeList()) {
      Canvas.Vector at =
          canvas.canvasToScreen(
              node.canvasX() + Node.WIDTH / 2f, node.canvasY() + Node.HEIGHT / 2f);
      boolean inside =
          at.x >= camera.VIEWPORT_X
              && at.x <= camera.VIEWPORT_X + camera.VIEWPORT_WIDTH
              && at.y >= camera.VIEWPORT_Y
              && at.y <= camera.VIEWPORT_Y + camera.VIEWPORT_HEIGHT;
      if (!inside) {
        placed.outside.add(node.branchId() + "@" + at.x + "," + at.y);
      }
    }
    return placed;
  }

  // Setup.

  /** Builds the reference table at x and leaves the player beside it. */
  static BlockPos setUpReference(Harness h, int x) throws Exception {
    return setUpReference(h, x, 0);
  }

  /** The reference setup on the row of tables at this z. */
  static BlockPos setUpReference(Harness h, int x, int z) throws Exception {
    BlockPos table = new BlockPos(x, 4, z);
    BlockPos shelf = new BlockPos(x + 2, 4, z);
    BlockPos empty = new BlockPos(x, 4, z - 2);
    h.teleport(table.getX() + 0.5, 4, table.getZ() + 3.5, 180F, 0F);
    h.placeBlock(table, net.minecraft.init.Blocks.ENCHANTING_TABLE.getDefaultState());
    Scenarios.placeShelf(h, shelf);
    EnchantingScenarios.insertBook(h, shelf, 0, SHARPNESS);
    EnchantingScenarios.insertBook(h, shelf, 1, UNBREAKING);
    Scenarios.placeShelf(h, empty);
    giveSword(h);
    return table;
  }

  private static void giveSword(Harness h) throws Exception {
    String player = h.clientPlayerName();
    h.runServerCommand("clear " + player);
    h.runServerCommand("give " + player + " minecraft:diamond_sword 1 0");
    h.awaitUntil(
        "the sword to reach the client",
        false,
        () ->
            Minecraft.getMinecraft()
                .player
                .inventory
                .hasItemStack(new ItemStack(Items.DIAMOND_SWORD)),
        200);
  }

  /** Opens the table and clicks the sword from the player's inventory into the tool slot. */
  static EnchantingTableScreen openWithSword(Harness h, BlockPos table) throws Exception {
    EnchantingScenarios.openTable(h, table);
    boolean inTable = h.onClient(() -> menu() != null && menu().getToolSlot().getHasStack());
    if (!inTable) {
      int slot = h.onClient(() -> swordSlot());
      h.check(slot >= PLAYER_SLOTS_START, "the sword is not in the player's inventory");
      clickSlot(h, slot);
      clickSlot(h, 0);
    }
    h.awaitUntil(
        "the sword to reach the tool slot",
        false,
        () -> {
          EnchantingTableMenu menu = menu();
          return menu != null && menu.getToolSlot().getStack().getItem() == Items.DIAMOND_SWORD;
        },
        200);
    return h.onClient(() -> screen());
  }

  private static void clickSlot(Harness h, int slot) throws Exception {
    h.onClient(
        () -> {
          Minecraft mc = Minecraft.getMinecraft();
          mc.playerController.windowClick(
              mc.player.openContainer.windowId, slot, 0, ClickType.PICKUP, mc.player);
          return null;
        });
  }

  static void closeScreen(Harness h) throws Exception {
    EnchantingScenarios.closeScreen(h);
  }

  private static void setObfuscation(Harness h, boolean on) throws Exception {
    h.onServer(
        () -> {
          ServerConfig.enchantingtable.obfuscateLockedEnchantments = on;
          ModPackets.sendCostRegistry(h.serverPlayer());
          return null;
        });
    h.awaitUntil(
        "the client to follow the obfuscation setting",
        false,
        () -> ServerSettings.client().obfuscateLockedEnchantments() == on,
        200);
  }

  // Observation.

  /** Waits until the server's offer reaches the menu, and the nodes are built from it. */
  static void awaitNodes(Harness h) throws Exception {
    h.awaitUntil(
        "the table to offer sharpness and unbreaking",
        false,
        () -> {
          EnchantingTableMenu menu = menu();
          if (menu == null) {
            return false;
          }
          List<String> offered = menu.getAvailableEnchantments();
          return offered.size() == 2 && offered.contains(SHARPNESS) && offered.contains(UNBREAKING);
        },
        200);
    h.awaitTicks(SETTLE_TICKS);
  }

  /**
   * Moves the mouse over a branch's first node, draws the screen as a hover does, and reads the
   * tooltip in the same client task. Frames drawn later use the real mouse, which clears it.
   */
  static Snapshot hover(Harness h, String branch) throws Exception {
    return h.onClient(
        () -> {
          EnchantingTableScreen screen = screen();
          Node node = firstNode(branch);
          int x = (int) screen.canvas().canvasToScreen(node.canvasX() + Node.WIDTH / 2f, 0).x;
          int y = (int) screen.canvas().canvasToScreen(0, node.canvasY() + Node.HEIGHT / 2f).y;
          // A frame with the mouse away first, so a tooltip left from an earlier hover closes.
          SoundRecorder.clear();
          screen.drawScreen(0, 0, 0F);
          screen.drawScreen(x, y, 0F);
          Snapshot snapshot = new Snapshot(x, y);
          snapshot.sounds = SoundRecorder.heard();
          NodeTooltip tooltip = tooltipNode();
          if (tooltip != null) {
            snapshot.tooltipBranch = tooltip.node().branchId();
            snapshot.title = tooltip.title().getTitleText();
            snapshot.galactic = tooltip.title().usesGalacticFont();
            snapshot.position = tooltip.node().getPosition();
            snapshot.lines = tooltipLines();
            snapshot.material = describeCost(true);
            snapshot.fuelOptions = describeOptions(false);
          }
          return snapshot;
        });
  }

  /** What the tooltip showed right after a hover, and the sounds it started. */
  static final class Snapshot {
    final int mouseX;
    final int mouseY;
    String tooltipBranch;
    String title = "";
    boolean galactic;
    int position;
    List<String> lines = new ArrayList<>();
    String material = "";
    List<String> fuelOptions = new ArrayList<>();
    List<SoundRecorder.Played> sounds = new ArrayList<>();

    Snapshot(int mouseX, int mouseY) {
      this.mouseX = mouseX;
      this.mouseY = mouseY;
    }
  }

  /** Draws the hovered screen and saves the frame in the same client task. */
  static void screenshotWithHover(Harness h, String name, int mouseX, int mouseY) throws Exception {
    h.awaitTicks(SETTLE_TICKS);
    File dir = new File(System.getProperty(SCREENSHOT_DIR_PROPERTY, DEFAULT_SCREENSHOT_DIR));
    h.onClient(
        () -> {
          Minecraft mc = Minecraft.getMinecraft();
          // Draw into the buffer the screenshot reads, not whatever the last frame left bound.
          mc.getFramebuffer().bindFramebuffer(true);
          screen().drawScreen(mouseX, mouseY, 0F);
          ScreenShotHelper.saveScreenshot(
              dir, name + ".png", mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
          return null;
        });
  }

  private static EnchantingTableScreen screen() {
    return Minecraft.getMinecraft().currentScreen instanceof EnchantingTableScreen
        ? (EnchantingTableScreen) Minecraft.getMinecraft().currentScreen
        : null;
  }

  private static EnchantingTableMenu menu() {
    Container container = Minecraft.getMinecraft().player.openContainer;
    return container instanceof EnchantingTableMenu ? (EnchantingTableMenu) container : null;
  }

  private static int swordSlot() {
    Container container = Minecraft.getMinecraft().player.openContainer;
    for (int i = 0; i < container.inventorySlots.size(); i++) {
      Slot slot = container.getSlot(i);
      if (slot.getStack().getItem() == Items.DIAMOND_SWORD) {
        return i;
      }
    }
    return -1;
  }

  private static Node firstNode(String branch) {
    for (Node node : nodeList()) {
      if (node.branchId().equals(branch)) {
        return node;
      }
    }
    throw new IllegalStateException("no node on the " + branch + " branch");
  }

  static List<Node> nodeList() {
    return screen().enchantingTab().branchManager().getAllNodes();
  }

  private static List<NodeView> nodes(Harness h) throws Exception {
    return h.onClient(
        () -> {
          List<NodeView> views = new ArrayList<>();
          for (Node node : nodeList()) {
            views.add(new NodeView(node.branchId(), node.getPosition(), node.getState().name()));
          }
          return views;
        });
  }

  private static NodeTooltip tooltipNode() {
    EnchantingTableScreen screen = screen();
    return screen == null ? null : screen.tooltipManager().getActiveTooltip();
  }

  private static List<String> tooltipLines() {
    List<String> lines = new ArrayList<>();
    NodeTooltip tooltip = tooltipNode();
    if (tooltip != null) {
      for (String line : tooltip.description().getDescriptionLayout().texts()) {
        lines.add(line.replaceAll(FORMATTING, ""));
      }
    }
    return lines;
  }

  /** The item the cost or fuel shows right now, with its count, such as "1 Cactus". */
  private static String describeCost(boolean material) {
    EnchantingTableScreen screen = screen();
    RenderedCost cost =
        material
            ? screen.enchantmentCostRenderer().getCurrentRenderedCost()
            : screen.enchantmentCostRenderer().getCurrentRenderedFuel();
    return cost == null ? "" : describe(cost);
  }

  /** Every item the cost or fuel cycles through, each described as {@link #describeCost} does. */
  private static List<String> describeOptions(boolean material) {
    EnchantingTableScreen screen = screen();
    List<RenderedCost> costs =
        material
            ? screen.enchantmentCostRenderer().renderedCostOptions()
            : screen.enchantmentCostRenderer().renderedFuelOptions();
    List<String> options = new ArrayList<>();
    for (RenderedCost cost : costs) {
      options.add(describe(cost));
    }
    return options;
  }

  private static String describe(RenderedCost cost) {
    ItemStack stack = cost.stack();
    return stack.getCount() + " " + stack.getDisplayName();
  }

  /** One node as the tests read it. */
  private static final class NodeView {
    final String branch;
    final int position;
    final String state;

    NodeView(String branch, int position, String state) {
      this.branch = branch;
      this.position = position;
      this.state = state;
    }
  }
}
