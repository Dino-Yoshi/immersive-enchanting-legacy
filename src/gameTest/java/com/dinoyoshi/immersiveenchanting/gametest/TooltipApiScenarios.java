package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.EnchantingTab;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.NodeTooltip;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.util.math.BlockPos;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

/** Scenarios for description extensions an addon registers through the tooltip event. */
final class TooltipApiScenarios {

  private static final int TABLE_ROW_Z = -400;
  private static final String MINECRAFT_FILTER = "immersiveenchanting:mod_filter/minecraft";
  private static final String BUILT_IN = "Click to show Minecraft enchantments";
  private static final String FORMATTING = "§[0-9a-fk-or]";
  private static final String MAIN_LOGGER = "immersiveenchanting";
  private static final int SETTLE_TICKS = 10;

  private TooltipApiScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario("tooltip-api-addon-line", TooltipApiScenarios::addonLine),
        new Scenario("tooltip-api-throwing-extension", TooltipApiScenarios::throwingExtension));
  }

  /** An addon's extension adds its line after the built-in lines of a node tooltip. */
  private static String addonLine(Harness h) throws Exception {
    BlockPos table = placeTable(h, 600);
    ModFilterScenarios.openWithTool(h, table, "minecraft:diamond_sword", Items.DIAMOND_SWORD);
    try {
      FakeTooltipAddon.lineEnabled = true;
      showFilters(h);

      Hover minecraft = hover(h, MINECRAFT_FILTER);
      h.check(
          MINECRAFT_FILTER.equals(minecraft.tooltipBranch),
          "hovering the Minecraft filter did not open its tooltip (tooltip: "
              + minecraft.tooltipBranch
              + ")");
      List<String> built = new ArrayList<>(minecraft.lines);
      h.check(
          FakeTooltipAddon.LINE.equals(built.remove(built.size() - 1)),
          "the addon line is not last: " + minecraft.lines);
      h.check(
          BUILT_IN.equals(join(built)),
          "the built-in lines read \"" + join(built) + "\" with the addon line on");
    } finally {
      FakeTooltipAddon.lineEnabled = false;
      ModFilterScenarios.cleanUp(h);
    }
    return "an addon's line shows after the built-in lines of a node tooltip";
  }

  /**
   * An extension that throws is logged under its class name, and the tooltip still draws the
   * built-in lines.
   */
  private static String throwingExtension(Harness h) throws Exception {
    BlockPos table = placeTable(h, 620);
    ModFilterScenarios.openWithTool(h, table, "minecraft:diamond_sword", Items.DIAMOND_SWORD);
    Capture capture = new Capture();
    capture.attach();
    try {
      FakeTooltipAddon.throwEnabled = true;
      showFilters(h);

      Hover minecraft = hover(h, MINECRAFT_FILTER);
      h.check(
          MINECRAFT_FILTER.equals(minecraft.tooltipBranch),
          "a throwing extension stopped the tooltip from opening (tooltip: "
              + minecraft.tooltipBranch
              + ")");
      h.check(
          BUILT_IN.equals(join(minecraft.lines)),
          "the tooltip reads \"" + join(minecraft.lines) + "\" with a throwing extension");
      h.check(
          capture.logged("Tooltip extension failed")
              && capture.logged(FakeTooltipAddon.class.getSimpleName()),
          "no error naming the extension's class was logged: " + capture.messages);
      h.check(
          capture.thrown(FakeTooltipAddon.FAILURE),
          "the logged error does not carry the extension's exception");
    } finally {
      FakeTooltipAddon.throwEnabled = false;
      capture.detach();
      ModFilterScenarios.cleanUp(h);
    }
    return "an extension that throws is logged by class, and the tooltip still draws";
  }

  // Setup.

  /** Walks next to the table, so the client has its chunk, then sets the table block. */
  private static BlockPos placeTable(Harness h, int x) throws Exception {
    BlockPos table = new BlockPos(x, 4, TABLE_ROW_Z);
    h.teleport(table.getX() + 0.5, 4, table.getZ() + 3.5, 180F, 0F);
    h.placeBlock(table, Blocks.ENCHANTING_TABLE.getDefaultState());
    ModFilterScenarios.clearInventory(h);
    return table;
  }

  /** Holds Tab until the mod filters are on screen and the nodes have settled. */
  private static void showFilters(Harness h) throws Exception {
    ModFilterScenarios.holdTab(h, true);
    ModFilterScenarios.awaitDisplay(h, EnchantingTab.Display.MOD_FILTERS);
    h.awaitTicks(SETTLE_TICKS);
  }

  // Observation.

  private static EnchantingTableScreen screen() {
    return Minecraft.getMinecraft().currentScreen instanceof EnchantingTableScreen
        ? (EnchantingTableScreen) Minecraft.getMinecraft().currentScreen
        : null;
  }

  private static String join(List<String> lines) {
    return String.join(" ", lines);
  }

  /** Moves the mouse over a node, draws the screen as a hover does, and reads the tooltip. */
  private static Hover hover(Harness h, String branch) throws Exception {
    return h.onClient(
        () -> {
          EnchantingTableScreen screen = screen();
          Node node = firstNode(branch);
          int x = (int) screen.canvas().canvasToScreen(node.canvasX() + Node.WIDTH / 2f, 0).x;
          int y = (int) screen.canvas().canvasToScreen(0, node.canvasY() + Node.HEIGHT / 2f).y;
          // A frame with the mouse away first, so a tooltip left from an earlier hover closes.
          screen.drawScreen(0, 0, 0F);
          screen.drawScreen(x, y, 0F);
          Hover hover = new Hover();
          NodeTooltip tooltip = screen.tooltipManager().getActiveTooltip();
          if (tooltip != null) {
            hover.tooltipBranch = tooltip.node().branchId();
            for (String line : tooltip.description().getDescriptionLayout().texts()) {
              hover.lines.add(line.replaceAll(FORMATTING, ""));
            }
          }
          return hover;
        });
  }

  private static Node firstNode(String branch) {
    for (Node node : screen().enchantingTab().branchManager().getAllNodes()) {
      if (node.branchId().equals(branch)) {
        return node;
      }
    }
    throw new IllegalStateException("no node on the " + branch + " branch");
  }

  /** What a node's tooltip showed after a hover, with the formatting codes removed. */
  private static final class Hover {
    String tooltipBranch;
    final List<String> lines = new ArrayList<>();
  }

  /** Collects the messages the mod's logger writes while attached. */
  private static final class Capture extends AbstractAppender {
    final List<String> messages = new CopyOnWriteArrayList<>();
    private final List<String> thrown = new CopyOnWriteArrayList<>();

    Capture() {
      super("tooltip-api-capture", null, null, true, Property.EMPTY_ARRAY);
    }

    void attach() {
      start();
      logger().addAppender(this);
    }

    void detach() {
      logger().removeAppender(this);
      stop();
    }

    @Override
    public void append(LogEvent event) {
      messages.add(event.getMessage().getFormattedMessage());
      if (event.getThrown() != null) {
        thrown.add(event.getThrown().getMessage());
      }
    }

    boolean logged(String text) {
      for (String message : messages) {
        if (message.contains(text)) {
          return true;
        }
      }
      return false;
    }

    boolean thrown(String message) {
      return thrown.contains(message);
    }

    private static Logger logger() {
      return (Logger) LogManager.getLogger(MAIN_LOGGER);
    }
  }
}
