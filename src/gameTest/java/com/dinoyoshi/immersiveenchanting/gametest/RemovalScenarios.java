package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import com.dinoyoshi.immersiveenchanting.config.ServerSettings;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.NodeTooltip;
import com.dinoyoshi.immersiveenchanting.networking.ModPackets;
import com.dinoyoshi.immersiveenchanting.networking.RemoveEnchantmentPacket;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;

/** Scenarios for hold-to-remove: a survival player holds the mouse on an enchantment. */
final class RemovalScenarios {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final Item CACTUS = Item.getItemFromBlock(Blocks.CACTUS);
  private static final String SHARPNESS_TWO = "{ench:[{id:16s,lvl:2s}]}";
  private static final String SHARPNESS_ONE_BOOK = "{StoredEnchantments:[{id:16s,lvl:1s}]}";
  private static final String HINT = "Hold to remove";
  private static final String REMOVING = "Removing...";
  private static final String EQUIPPED = "Equipped.";
  private static final long MID_HOLD_MS = 400L;
  private static final long HOLD_LIMIT_MS = 4000L;
  private static final long REFUSAL_WAIT_MS = 1200L;
  private static final int SETTLE_TICKS = 40;
  private static final int XP_LEVELS = 10;
  private static final String SCREENSHOT_DIR_PROPERTY = "immersiveenchanting.gameTestDir";
  private static final String DEFAULT_SCREENSHOT_DIR = "build/game-tests";

  private RemovalScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario("remove-level", RemovalScenarios::removeLevel),
        new Scenario("remove-last-level-book", RemovalScenarios::removeLastLevelBook),
        new Scenario("remove-disabled", RemovalScenarios::removeDisabled));
  }

  /**
   * Holding on Sharpness II for a full second takes the sword to Sharpness I, with the hint and the
   * progress shown while the mouse is held, and nothing consumed.
   */
  private static String removeLevel(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 520);
    giveEnchanted(
        h,
        "minecraft:diamond_sword",
        SHARPNESS_TWO,
        Items.DIAMOND_SWORD,
        Enchantments.SHARPNESS,
        2);
    EnchantingScenarios.openTable(h, table);
    loadTable(h, Items.DIAMOND_SWORD);
    EnchantScenarios.awaitClientNode(h, SHARPNESS, 2);

    int[] at = hover(h, 2);
    Frame hovered = h.onClient(() -> frame(at[0], at[1]));
    h.check(hovered.lines.contains(HINT), "no hold hint before the hold: " + hovered.lines);
    h.check(
        EQUIPPED.equals(hovered.lines.get(0)), "the first line is not Equipped: " + hovered.lines);

    Frame during =
        holdUntil(
            h,
            at[0],
            at[1],
            "remove-progress",
            stack -> EnchantmentUtil.getEnchantmentLevel(stack, Enchantments.SHARPNESS) == 1);
    h.check(during.holding, "the hold did not start");
    h.check(
        during.lines.size() >= 2
            && REMOVING.equals(during.lines.get(0))
            && EQUIPPED.equals(during.lines.get(1)),
        "during the hold the lines are " + during.lines + ", not Removing... and a progress row");
    h.check(!during.lines.contains(HINT), "the hint still shows during the hold");

    EnchantScenarios.awaitServerEnchant(h, Enchantments.SHARPNESS, 1);
    h.check(EnchantScenarios.fuelCount(h) == 10, "lapis is " + EnchantScenarios.fuelCount(h));
    h.check(EnchantScenarios.costCount(h) == 10, "cactus is " + EnchantScenarios.costCount(h));
    h.check(EnchantScenarios.experience(h) == XP_LEVELS, "experience changed");
    EnchantingScenarios.closeScreen(h);
    return "holding Sharpness II takes the sword to Sharpness I, with the hint and progress shown";
  }

  /** Holding on the only level of an enchanted book turns it back into a plain book. */
  private static String removeLastLevelBook(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 540);
    giveEnchanted(
        h,
        "minecraft:enchanted_book",
        SHARPNESS_ONE_BOOK,
        Items.ENCHANTED_BOOK,
        Enchantments.SHARPNESS,
        1);
    EnchantingScenarios.openTable(h, table);
    loadTable(h, Items.ENCHANTED_BOOK);
    EnchantScenarios.awaitClientNode(h, SHARPNESS, 1);

    int[] at = hover(h, 1);
    Frame hovered = h.onClient(() -> frame(at[0], at[1]));
    h.check(hovered.lines.contains(HINT), "no hold hint on the book: " + hovered.lines);

    holdUntil(h, at[0], at[1], null, stack -> stack.getItem() == Items.BOOK);
    h.awaitUntil(
        "the server to turn the book into a plain book",
        true,
        () -> EnchantScenarios.serverMenu(h).getToolSlot().getStack().getItem() == Items.BOOK,
        200);
    h.check(EnchantScenarios.fuelCount(h) == 10, "lapis is " + EnchantScenarios.fuelCount(h));
    h.check(EnchantScenarios.costCount(h) == 10, "cactus is " + EnchantScenarios.costCount(h));
    h.check(EnchantScenarios.experience(h) == XP_LEVELS, "experience changed");
    EnchantingScenarios.closeScreen(h);
    return "removing the last level turns the enchanted book into a plain book";
  }

  /**
   * With removal switched off on the server, the client shows no hint, a hold does not start, and a
   * removal packet sent straight to the server is refused.
   */
  private static String removeDisabled(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 560);
    giveEnchanted(
        h,
        "minecraft:diamond_sword",
        SHARPNESS_TWO,
        Items.DIAMOND_SWORD,
        Enchantments.SHARPNESS,
        2);
    EnchantingScenarios.openTable(h, table);
    loadTable(h, Items.DIAMOND_SWORD);
    EnchantScenarios.awaitClientNode(h, SHARPNESS, 2);

    setRemoval(h, false);
    try {
      int[] at = hover(h, 2);
      Frame hovered = h.onClient(() -> frame(at[0], at[1]));
      h.check(!hovered.lines.contains(HINT), "the hint shows with removal off: " + hovered.lines);

      h.pointAt(at[0], at[1]);
      h.onClient(
          () -> {
            screen().drawScreen(at[0], at[1], 0F);
            screen().mouseClicked(at[0], at[1], 0);
            return null;
          });
      long start = System.currentTimeMillis();
      while (System.currentTimeMillis() - start < REFUSAL_WAIT_MS) {
        Frame held = h.onClient(() -> frame(at[0], at[1]));
        h.check(!held.holding, "a hold started with removal off");
        h.check(!held.lines.contains(REMOVING), "Removing... shows with removal off");
        h.awaitTicks(1);
      }
      h.onClient(
          () -> {
            screen().mouseReleased(at[0], at[1], 0);
            return null;
          });
      h.releasePointer();

      h.onClient(
          () -> {
            ModPackets.sendToServer(new RemoveEnchantmentPacket(SHARPNESS));
            return null;
          });
      h.awaitTicks(SETTLE_TICKS);
      int level =
          h.onServer(
              () ->
                  EnchantmentUtil.getEnchantmentLevel(
                      EnchantScenarios.serverMenu(h).getToolSlot().getStack(),
                      Enchantments.SHARPNESS));
      h.check(level == 2, "the server removed a level with removal off: sharpness is " + level);
      h.check(EnchantScenarios.fuelCount(h) == 10, "lapis changed");
      h.check(EnchantScenarios.costCount(h) == 10, "cactus changed");
      h.check(EnchantScenarios.experience(h) == XP_LEVELS, "experience changed");
    } finally {
      h.releasePointer();
      EnchantingScenarios.closeScreen(h);
      setRemoval(h, true);
    }
    return "with removal off there is no hint, no hold and the packet is refused";
  }

  // Setup.

  /** Gives the player an enchanted item, as a server owner's /give does, and waits for it. */
  static void giveEnchanted(
      Harness h,
      String id,
      String nbt,
      Item item,
      net.minecraft.enchantment.Enchantment enchant,
      int level)
      throws Exception {
    String player = h.clientPlayerName();
    h.runServerCommand("give " + player + " " + id + " 1 0 " + nbt);
    h.awaitUntil(
        "the " + id + " with " + enchant.getRegistryName() + " to reach the client",
        false,
        () -> clientHas(item, enchant, level),
        200);
  }

  private static boolean clientHas(
      Item item, net.minecraft.enchantment.Enchantment enchant, int level) {
    for (ItemStack stack : Minecraft.getMinecraft().player.inventory.mainInventory) {
      if (stack.getItem() == item && EnchantmentUtil.getEnchantmentLevel(stack, enchant) == level) {
        return true;
      }
    }
    return false;
  }

  /** Loads the item from the player's inventory into the tool slot, with lapis and cactus. */
  static void loadTable(Harness h, Item item) throws Exception {
    EnchantScenarios.load(h, item, 0, EnchantScenarios::tool);
    EnchantScenarios.loadLapis(h);
    EnchantScenarios.load(h, CACTUS, 0, EnchantScenarios::cost);
  }

  /** Turns removal on or off on the server, and waits until the client follows. */
  static void setRemoval(Harness h, boolean on) throws Exception {
    h.onServer(
        () -> {
          ServerConfig.enchantingtable.allowEnchantmentRemoval = on;
          ModPackets.sendCostRegistry(h.serverPlayer());
          return null;
        });
    h.awaitUntil(
        "the client to follow the removal setting",
        false,
        () -> ServerSettings.client().allowEnchantmentRemoval() == on,
        200);
  }

  // Input.

  /** Moves the pointer onto the node at the position, and draws the frame a hover makes. */
  static int[] hover(Harness h, int position) throws Exception {
    return hover(h, SHARPNESS, position);
  }

  /** Moves the pointer onto the node at the position in the branch, and draws the hover frame. */
  static int[] hover(Harness h, String branch, int position) throws Exception {
    return h.onClient(
        () -> {
          EnchantingTableScreen screen = screen();
          Node node = EnchantScenarios.findNode(screen, branch, position);
          EnchantScenarios.panToNode(screen, node);
          int x = (int) screen.canvas().canvasToScreen(node.canvasX() + Node.WIDTH / 2f, 0).x;
          int y = (int) screen.canvas().canvasToScreen(0, node.canvasY() + Node.HEIGHT / 2f).y;
          screen.drawScreen(0, 0, 0F);
          screen.drawScreen(x, y, 0F);
          NodeTooltip tooltip = screen.tooltipManager().getActiveTooltip();
          h.check(
              tooltip != null && branch.equals(tooltip.node().branchId()),
              "hovering " + branch + " " + position + " at " + x + "," + y + " opened no tooltip");
          return new int[] {x, y};
        });
  }

  /**
   * Presses the left button on the node, then draws frames with the mouse held until the tool
   * passes the test. When a name is given, saves a screenshot part way through the hold.
   */
  static Frame holdUntil(Harness h, int x, int y, String shot, Predicate<ItemStack> removed)
      throws Exception {
    h.pointAt(x, y);
    h.onClient(
        () -> {
          screen().drawScreen(x, y, 0F);
          screen().mouseClicked(x, y, 0);
          return null;
        });
    long start = System.currentTimeMillis();
    Frame during = null;
    boolean shotSaved = shot == null;
    Frame last = null;
    while (true) {
      boolean saveNow = !shotSaved && during != null;
      Frame frame =
          h.onClient(
              () -> {
                Minecraft mc = Minecraft.getMinecraft();
                mc.getFramebuffer().bindFramebuffer(true);
                EnchantingTableScreen screen = screen();
                screen.drawScreen(x, y, 0F);
                boolean save = saveNow && System.currentTimeMillis() - start >= MID_HOLD_MS;
                if (save) {
                  saveScreenshot(mc, shot);
                }
                Frame drawn = snapshot(screen);
                drawn.shotSaved = save;
                return drawn;
              });
      shotSaved = shotSaved || frame.shotSaved;
      last = frame;
      if (during == null && frame.holding && frame.lines.contains(REMOVING)) {
        during = frame;
      }
      if (removed.test(frame.tool)) {
        break;
      }
      h.check(
          System.currentTimeMillis() - start < HOLD_LIMIT_MS,
          "the hold did not remove the level in "
              + HOLD_LIMIT_MS
              + " ms; last frame holding="
              + last.holding
              + " lines="
              + last.lines
              + " tool="
              + last.tool);
      h.awaitTicks(1);
    }
    h.onClient(
        () -> {
          screen().mouseReleased(x, y, 0);
          return null;
        });
    h.releasePointer();
    h.check(during != null, "no frame showed the hold");
    h.check(shotSaved, "the mid-hold screenshot was not taken");
    return during;
  }

  /** One frame drawn with the pointer at x, y, and what the tooltip and the tool show in it. */
  private static Frame frame(int x, int y) {
    EnchantingTableScreen screen = screen();
    screen.drawScreen(x, y, 0F);
    return snapshot(screen);
  }

  private static Frame snapshot(EnchantingTableScreen screen) {
    Frame frame = new Frame();
    frame.holding = screen.tooltipManager().isHoldingTooltip();
    NodeTooltip tooltip = screen.tooltipManager().getActiveTooltip();
    if (tooltip != null) {
      for (String line : tooltip.description().getDescriptionLayout().texts()) {
        frame.lines.add(TextFormatting.getTextWithoutFormattingCodes(line));
      }
    }
    frame.tool = screen.getMenu().getToolSlot().getStack().copy();
    return frame;
  }

  private static void saveScreenshot(Minecraft mc, String name) {
    File dir = new File(System.getProperty(SCREENSHOT_DIR_PROPERTY, DEFAULT_SCREENSHOT_DIR));
    ScreenShotHelper.saveScreenshot(
        dir, name + ".png", mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
  }

  private static EnchantingTableScreen screen() {
    return Minecraft.getMinecraft().currentScreen instanceof EnchantingTableScreen
        ? (EnchantingTableScreen) Minecraft.getMinecraft().currentScreen
        : null;
  }

  /** What one drawn frame showed. */
  static final class Frame {
    boolean holding;
    boolean shotSaved;
    List<String> lines = new ArrayList<>();
    ItemStack tool = ItemStack.EMPTY;
  }
}
